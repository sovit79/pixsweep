package com.sovit.pixsweep.analyze

import android.content.ContentResolver
import android.graphics.Bitmap
import android.util.Size
import androidx.core.net.toUri
import kotlin.math.max
import kotlin.math.min

/**
 * Decodes a small bitmap for a media item without ever loading a full-size image
 * into memory (ContentResolver.loadThumbnail, API 29+), then derives dHash + blur
 * from the same pixels.
 */
object ThumbDecode {

    const val HASH_W = 9
    const val HASH_H = 8
    const val BLUR_EDGE = 128

    /** Returns (dHash, blurScore, qualityScore) or null when undecodable. */
    fun analyze(resolver: ContentResolver, uri: String): Triple<Long, Float, Float>? {
        val bmp: Bitmap = try {
            resolver.loadThumbnail(uri.toUri(), Size(BLUR_EDGE, BLUR_EDGE), null)
        } catch (e: Exception) {
            return null
        }
        return try {
            val w = min(bmp.width, BLUR_EDGE)
            val h = min(bmp.height, BLUR_EDGE)
            if (w < 3 || h < 3) return null
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val blur = ImageAnalysis.blurScore(pixels, w, h)
            val quality = ImageAnalysis.qualityScore(blur, w, h, pixels)
            val hashPixels = sampleNearest(pixels, w, h, HASH_W, HASH_H)
            Triple(ImageAnalysis.dHash(hashPixels), blur, quality)
        } finally {
            bmp.recycle()
        }
    }

    /** Nearest-neighbour resample of a packed pixel buffer to (tw x th). */
    fun sampleNearest(src: IntArray, sw: Int, sh: Int, tw: Int, th: Int): IntArray {
        val out = IntArray(tw * th)
        for (y in 0 until th) {
            val sy = min(sh - 1, y * sh / th)
            for (x in 0 until tw) {
                val sx = min(sw - 1, x * sw / tw)
                out[y * tw + x] = src[sy * sw + sx]
            }
        }
        return out
    }

    fun maxEdge(bmp: Bitmap): Int = max(bmp.width, bmp.height)
}
