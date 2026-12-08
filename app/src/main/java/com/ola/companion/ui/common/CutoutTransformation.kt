package com.ola.companion.ui.common

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation

/**
 * Ola's vehicle PNGs are flat studio shots with an opaque grey/colour backdrop.
 * This knocks that backdrop out by flood-filling inward from every edge, so only
 * the scooter remains. Tolerance follows the smooth studio gradient but stops at
 * the hard silhouette edge. Coil caches the result, so it runs once per image.
 */
class CutoutTransformation(private val tolerance: Int = 56) : Transformation {

    override val cacheKey: String = "cutout_v1_$tolerance"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val source = if (input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            input
        }
        val width = source.width
        val height = source.height
        if (width < 3 || height < 3) return source

        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val out = pixels.copyOf()
        val visited = BooleanArray(width * height)
        val queue = ArrayDeque<Int>()
        val tolSq = tolerance * tolerance

        fun seed(index: Int) {
            if (!visited[index]) {
                visited[index] = true
                out[index] = out[index] and 0x00FFFFFF
                queue.addLast(index)
            }
        }
        for (x in 0 until width) {
            seed(x)
            seed((height - 1) * width + x)
        }
        for (y in 0 until height) {
            seed(y * width)
            seed(y * width + width - 1)
        }

        while (queue.isNotEmpty()) {
            val index = queue.removeLast()
            val base = pixels[index]
            val baseR = (base shr 16) and 0xFF
            val baseG = (base shr 8) and 0xFF
            val baseB = base and 0xFF
            val cx = index % width
            val cy = index / width
            val neighbours = intArrayOf(
                if (cx > 0) index - 1 else -1,
                if (cx < width - 1) index + 1 else -1,
                if (cy > 0) index - width else -1,
                if (cy < height - 1) index + width else -1,
            )
            for (n in neighbours) {
                if (n < 0 || visited[n]) continue
                val c = pixels[n]
                val dr = ((c shr 16) and 0xFF) - baseR
                val dg = ((c shr 8) and 0xFF) - baseG
                val db = (c and 0xFF) - baseB
                if (dr * dr + dg * dg + db * db <= tolSq) {
                    visited[n] = true
                    out[n] = out[n] and 0x00FFFFFF
                    queue.addLast(n)
                }
            }
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, width, 0, 0, width, height)
        }
    }

    override fun equals(other: Any?): Boolean = other is CutoutTransformation && other.tolerance == tolerance

    override fun hashCode(): Int = tolerance
}
