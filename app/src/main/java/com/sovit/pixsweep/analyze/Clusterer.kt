package com.sovit.pixsweep.analyze

import com.sovit.pixsweep.data.PhotoRow

/** A swipeable queue item plus grouping hints for the UI. */
data class QueueItem(
    val photo: PhotoRow,
    val groupSize: Int = 1,
    val isBest: Boolean = false,
    /** other members of the same similar-cluster (ids), for the filmstrip */
    val groupIds: List<Long> = emptyList()
)

object Clusterer {

    /**
     * Greedy clustering of burst/similar photos.
     * Photos are sorted ascending by date; only neighbours inside [windowMs]
     * are compared, so this is ~O(N * k) instead of O(N^2).
     */
    fun groupSimilar(
        photos: List<PhotoRow>,
        maxDistance: Int = 6,
        windowMs: Long = 60L * 60_000L,
        blurCutoff: Float = 110f
    ): List<List<PhotoRow>> {
        val sorted = photos.sortedBy { it.dateTaken }
        val visited = BooleanArray(sorted.size)
        val groups = ArrayList<List<PhotoRow>>()
        for (i in sorted.indices) {
            if (visited[i]) continue
            val base = sorted[i]
            val group = ArrayList<PhotoRow>()
            group.add(base)
            var lastChange = i
            for (j in i + 1 until sorted.size) {
                val c = sorted[j]
                if (c.dateTaken - base.dateTaken > windowMs) break
                if (!visited[j] && ImageAnalysis.hamming(base.dHash, c.dHash) <= maxDistance) {
                    visited[j] = true
                    group.add(c)
                    lastChange = j
                }
            }
            if (group.size >= 2) {
                visited[i] = true
                groups.add(group)
            }
        }
        return groups
    }

    /**
     * Build a swipe queue from clusters: within each cluster the sharpest photo
     * (highest blur score) is flagged `isBest` and pushed last so the user
     * clears the redundant ones first.
     */
    fun similarQueue(
        groups: List<List<PhotoRow>>,
        limitPhotos: Int = 30
    ): List<QueueItem> {
        val items = ArrayList<QueueItem>()
        for (g in groups) {
            if (g.size < 2) continue
            fun score(p: PhotoRow): Float =
                if (p.qualityScore >= 0f) p.qualityScore else p.blurScore
            val best = g.maxByOrNull { score(it) }
            val ordered = g.sortedBy { score(it) } // worst first, best last
            val ids = g.map { it.mediaId }
            for (p in ordered) {
                items.add(QueueItem(p, g.size, p.mediaId == best?.mediaId, ids))
            }
        }
        return items.take(limitPhotos)
    }
}
