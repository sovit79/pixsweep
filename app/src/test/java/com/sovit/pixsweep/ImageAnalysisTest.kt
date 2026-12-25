package com.sovit.pixsweep

import com.sovit.pixsweep.analyze.Clusterer
import com.sovit.pixsweep.analyze.ImageAnalysis
import com.sovit.pixsweep.data.PhotoRow
import org.junit.Assert.*
import org.junit.Test

class ImageAnalysisTest {

    private fun gradient(): IntArray {
        // 9x8, brightness increases left -> right in every row
        val px = IntArray(72)
        for (y in 0 until 8) for (x in 0 until 9) {
            val v = x * 28 // 0..224
            px[y * 9 + x] = (v shl 16) or (v shl 8) or v
        }
        return px
    }

    @Test fun `dHash sets all bits when left is darker than right`() {
        val hash = ImageAnalysis.dHash(gradient())
        assertEquals(-1L, hash) // all 64 bits set
    }

    @Test fun `identical images have zero hamming distance`() {
        val a = ImageAnalysis.dHash(gradient())
        val b = ImageAnalysis.dHash(gradient())
        assertEquals(0, ImageAnalysis.hamming(a, b))
    }

    @Test fun `reversed gradient is maximally different`() {
        val px = IntArray(72)
        for (y in 0 until 8) for (x in 0 until 9) {
            val v = (8 - x) * 28
            px[y * 9 + x] = (v shl 16) or (v shl 8) or v
        }
        assertEquals(64, ImageAnalysis.hamming(ImageAnalysis.dHash(gradient()), ImageAnalysis.dHash(px)))
    }

    @Test fun `blurry flat image scores lower than sharp checkerboard`() {
        val w = 64; val h = 64
        val flat = IntArray(w * h) { 0x7F7F7F.toInt() }
        val sharp = IntArray(w * h) { i ->
            val v = if (((i / w) + (i % w)) % 2 == 0) 0xFF else 0x00
            (v shl 16) or (v shl 8) or v
        }
        val flatScore = ImageAnalysis.blurScore(flat, w, h)
        val sharpScore = ImageAnalysis.blurScore(sharp, w, h)
        assertTrue("flat=$flatScore sharp=$sharpScore", flatScore < 110f && sharpScore > flatScore * 10)
    }

    @Test fun `screenshot buckets detected across locales`() {
        assertTrue(ImageAnalysis.isScreenshot("Screenshots"))
        assertTrue(ImageAnalysis.isScreenshot("스크린샷"))
        assertFalse(ImageAnalysis.isScreenshot("Camera"))
    }
}

class ClustererTest {

    private fun row(id: Long, hash: Long, date: Long, blur: Float, size: Long = 1_000_000) =
        PhotoRow(id, "content://media/external/images/media/$id", date, size, hash, blur,
            qualityScore = -1f,
            isScreenshot = false, isReviewed = false, pendingTrash = false)

    @Test fun `bursts within an hour cluster but distant identical frames do not`() {
        val base = 1_700_000_000_000L
        val photos = listOf(
            row(1, 0L, base, 200f),
            row(2, 3L, base + 10_000, 50f),   // similar, blurrier
            row(3, 1L, base + 20_000, 300f),  // similar, sharpest -> best
            row(4, 0L, base + 4 * 3_600_000, 200f) // same hash, outside time window
        )
        val groups = Clusterer.groupSimilar(photos)
        assertEquals(1, groups.size)
        assertEquals(listOf(1L, 2L, 3L), groups[0].map { it.mediaId }.sorted())
    }

    @Test fun `best shot is sharpest and queued last`() {
        val base = 1_700_000_000_000L
        val groups = listOf(listOf(row(1, 0L, base, 200f), row(2, 1L, base + 5000, 90f)))
        val q = Clusterer.similarQueue(groups)
        assertEquals(2, q.size)
        assertFalse(q[0].isBest)
        assertTrue(q[1].isBest)
        assertEquals(1L, q[1].photo.mediaId)
    }
}
