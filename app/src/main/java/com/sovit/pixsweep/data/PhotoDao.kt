package com.sovit.pixsweep.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(photos: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(photos: List<PhotoEntity>)

    /** Light projection used for stats & queue building — avoids pulling full entities. */
    @Query(
        """SELECT media_id AS mediaId, content_uri AS contentUri, date_taken AS dateTaken,
           size_bytes AS sizeBytes, d_hash AS dHash, blur_score AS blurScore,
           quality_score AS qualityScore,
           is_screenshot AS isScreenshot, is_reviewed AS isReviewed,
           pending_trash AS pendingTrash
           FROM photo_analysis WHERE d_hash != -1"""
    )
    fun observeAnalyzed(): Flow<List<PhotoRow>>

    @Query("SELECT COUNT(*) FROM photo_analysis")
    fun observeTotal(): Flow<Int>

    @Query("SELECT COUNT(*) FROM photo_analysis WHERE d_hash = -1")
    suspend fun unanalyzedCount(): Int

    @Query("SELECT COUNT(*) FROM photo_analysis")
    suspend fun totalCount(): Int

    @Query("SELECT media_id FROM photo_analysis WHERE d_hash = -1 LIMIT :limit")
    suspend fun unanalyzedIds(limit: Int): List<Long>

    @Query("SELECT * FROM photo_analysis WHERE media_id = :id")
    suspend fun byId(id: Long): PhotoEntity?

    @Query("UPDATE photo_analysis SET is_reviewed = :reviewed, pending_trash = :pending WHERE media_id = :id")
    suspend fun setDecision(id: Long, reviewed: Boolean, pending: Boolean)

    @Query("DELETE FROM photo_analysis WHERE media_id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    /** Remove rows for media that no longer exists in MediaStore. */
    @Query("DELETE FROM photo_analysis WHERE media_id NOT IN (:liveIds)")
    suspend fun deleteMissingExcept(liveIds: List<Long>)

    @Query("SELECT media_id FROM photo_analysis")
    suspend fun allIds(): List<Long>

    @Query("SELECT COUNT(*) FROM photo_analysis WHERE is_reviewed = 0")
    suspend fun countUnreviewed(): Int

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM photo_analysis WHERE is_reviewed = 0")
    suspend fun sumUnreviewedBytes(): Long
}

data class PhotoRow(
    val mediaId: Long,
    val contentUri: String,
    val dateTaken: Long,
    val sizeBytes: Long,
    val dHash: Long,
    val blurScore: Float,
    val qualityScore: Float,
    val isScreenshot: Boolean,
    val isReviewed: Boolean,
    val pendingTrash: Boolean
)
