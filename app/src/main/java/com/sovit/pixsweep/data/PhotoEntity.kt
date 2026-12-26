package com.sovit.pixsweep.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photo_analysis",
    indices = [
        Index(value = ["date_taken"]),
        Index(value = ["d_hash"]),
        Index(value = ["pending_trash"])
    ]
)
data class PhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "media_id") val mediaId: Long,
    @ColumnInfo(name = "content_uri") val contentUri: String,
    @ColumnInfo(name = "date_taken") val dateTaken: Long,
    @ColumnInfo(name = "date_modified") val dateModified: Long,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "bucket_name") val bucketName: String,
    /** 64-bit dHash; -1 until analyzed, -2 undecodable (may be negative for real hashes) */
    @ColumnInfo(name = "d_hash") val dHash: Long = -1L,
    /** Laplacian variance; -1 until analyzed */
    @ColumnInfo(name = "blur_score") val blurScore: Float = -1f,
    /** Combined quality (sharpness + resolution + exposure); -1 until analyzed */
    @ColumnInfo(name = "quality_score") val qualityScore: Float = -1f,
    @ColumnInfo(name = "is_screenshot") val isScreenshot: Boolean = false,
    @ColumnInfo(name = "is_reviewed") val isReviewed: Boolean = false,
    @ColumnInfo(name = "pending_trash") val pendingTrash: Boolean = false
)
