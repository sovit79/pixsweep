package com.sovit.pixsweep.data

import android.content.Context
import android.provider.MediaStore
import com.sovit.pixsweep.analyze.ImageAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** MediaStore -> Room sync (metadata only; hashing happens in AnalysisWorker). */
class MediaScanner(
    private val context: Context,
    private val dao: PhotoDao
) {

    suspend fun scan(onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): Int =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME
            )
            val sort = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
            val live = ArrayList<Long>(20_000)
            val batch = ArrayList<PhotoEntity>(500)
            var total = 0
            var done = 0

            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection,
                null, null, sort
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val modCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                total = c.count
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    live.add(id)
                    val takenMs = c.getLong(takenCol)
                    val modSec = c.getLong(modCol)
                    val bucket = c.getString(bucketCol) ?: ""
                    batch.add(
                        PhotoEntity(
                            mediaId = id,
                            contentUri = "content://media/external/images/media/$id",
                            dateTaken = if (takenMs > 0) takenMs else modSec * 1000L,
                            dateModified = modSec,
                            sizeBytes = c.getLong(sizeCol),
                            bucketName = bucket,
                            isScreenshot = ImageAnalysis.isScreenshot(bucket)
                        )
                    )
                    if (batch.size >= 500) {
                        dao.insertIfMissing(batch)
                        batch.clear()
                        done += 500
                        onProgress(done, total)
                    }
                }
            }
            if (batch.isNotEmpty()) dao.insertIfMissing(batch)
            // Prune photos the user deleted outside the app (only when we actually got a list,
            // otherwise a permission-restricted empty query would wipe the DB).
            // Diff in Kotlin and delete in chunks: a single `NOT IN (:liveIds)` binds one
            // variable per id and throws "too many SQL variables" past SQLite's 999 limit.
            if (live.isNotEmpty()) {
                val liveSet = live.toHashSet()
                val stale = dao.allIds().filterNot { it in liveSet }
                for (chunk in stale.chunked(PhotoDao.SAFE_BIND_CHUNK)) {
                    dao.deleteByIds(chunk)
                }
            }
            onProgress(total, total)
            live.size
        }
}
