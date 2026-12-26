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

    /**
     * Light projection used for stats & queue building — avoids pulling full entities.
     * d_hash = -1 unanalyzed, -2 undecodable (excluded from stats/queues so a failed
     * decode never becomes a deletion candidate). Real hashes may be negative.
     */
    @Query(
        """SELECT media_id AS mediaId, content_uri AS contentUri, date_taken AS dateTaken,
           size_bytes AS sizeBytes, d_hash AS dHash, blur_score AS blurScore,
           quality_score AS qualityScore,
           is_screenshot AS isScreenshot, is_reviewed AS isReviewed,
           pending_trash AS pendingTrash
           FROM photo_analysis WHERE d_hash != -1 AND d_hash != -2"""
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

    /** Callers must chunk to <= SAFE_BIND_CHUNK ids (SQLite 999 bind-variable limit). */
    @Query("DELETE FROM photo_analysis WHERE media_id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT media_id FROM photo_analysis")
    suspend fun allIds(): List<Long>

    /** Same filter as observeAnalyzed(): undecodable rows (-2) must not drive reminders. */
    @Query("SELECT COUNT(*) FROM photo_analysis WHERE is_reviewed = 0 AND d_hash != -1 AND d_hash != -2")
    suspend fun countUnreviewed(): Int

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM photo_analysis WHERE is_reviewed = 0 AND d_hash != -1 AND d_hash != -2")
    suspend fun sumUnreviewedBytes(): Long

    companion object {
        /** Conservative chunk size under SQLite's 999 bind-variable limit (Android 10/11). */
        const val SAFE_BIND_CHUNK = 500
    }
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
