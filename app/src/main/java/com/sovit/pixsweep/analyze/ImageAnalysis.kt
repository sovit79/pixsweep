package com.sovit.pixsweep.analyze

/**
 * Pure-Kotlin image analysis. Operates on packed-int pixel arrays (as returned by
 * Bitmap.getPixels) so the exact code paths run in JVM unit tests without Android.
 */
object ImageAnalysis {

    fun luma(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (r * 30 + g * 59 + b * 11) / 100
    }

    /**
     * 64-bit dHash from a pixels array of size at least 9x8 (row-major, width first).
     * Bit i is set when the left pixel is darker than its right neighbor.
     */
    fun dHash(pixels: IntArray): Long {
        require(pixels.size >= 72) { "need >= 9x8 pixels" }
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                if (luma(pixels[y * 9 + x]) < luma(pixels[y * 9 + x + 1])) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hamming(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    /**
     * Laplacian variance sharpness score over a square-ish pixels array.
     * Lower = blurrier. ~<110 on 128px grayscale is a practical blurry cutoff.
     */
    fun blurScore(pixels: IntArray, width: Int, height: Int): Float {
        if (width < 3 || height < 3) return 0f
        val gray = IntArray(width * height) { i -> luma(pixels[i]) }
        var sum = 0.0
        var sqSum = 0.0
        var count = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val idx = row + x
                val lap = gray[idx - width] + gray[idx + width] +
                        gray[idx - 1] + gray[idx + 1] - 4 * gray[idx]
                sum += lap
                sqSum += lap.toDouble() * lap
                count++
            }
        }
        if (count == 0) return 0f
        val mean = sum / count
        return ((sqSum / count) - mean * mean).toFloat()
    }

    /**
     * Overall quality score: sharpness (blur variance) + resolution bonus +
     * exposure balance. Used to pick the best photo inside a similar cluster.
     */
    fun qualityScore(blur: Float, width: Int, height: Int, pixels: IntArray): Float {
        if (width < 3 || height < 3 || pixels.isEmpty()) return blur
        val mp = (width.toLong() * height.toLong()) / 1_000_000.0
        val resolutionBonus = (mp.coerceAtMost(12.0) / 12.0).toFloat() * 40f
        // brightness balance: mean luma near mid-grey (128) is better
        var sum = 0L
        for (p in pixels) sum += luma(p)
        val mean = sum.toDouble() / pixels.size
        val exposureBonus = (1.0 - kotlin.math.abs(mean - 128.0) / 128.0).coerceIn(0.0, 1.0).toFloat() * 20f
        return blur + resolutionBonus + exposureBonus
    }

    /** Bucket names that indicate screenshots across OEM/locale variants. */
    private val screenshotBuckets = setOf(
        "screenshots", "스크린샷", "画面截图", "スクリーンショット",
        "capturas de pantalla", "captures d'écran", "screenshot"
    )

    fun isScreenshot(bucketName: String): Boolean =
        screenshotBuckets.any { bucketName.equals(it, ignoreCase = true) }
}
