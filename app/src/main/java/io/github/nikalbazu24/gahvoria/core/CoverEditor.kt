package io.github.nikalbazu24.gahvoria.core

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure crop/framing math for Gahvoria's built-in cartridge cover editor.
 * Keeps zoom and offset clamped safely and computes the exact source rectangle to render onto the output cover.
 */
data class CoverCrop(
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val bgArgb: Long = DEFAULT_BG,
) {
    fun clamped() = CoverCrop(
        zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM),
        offsetX = offsetX.coerceIn(-0.5f, 0.5f),
        offsetY = offsetY.coerceIn(-0.5f, 0.5f),
        bgArgb = bgArgb,
    )

    fun encode(): String {
        val c = clamped()
        return String.format(Locale.ROOT, "%.3f,%.4f,%.4f,%08X", c.zoom, c.offsetX, c.offsetY, c.bgArgb and 0xFFFFFFFFL)
    }

    companion object {
        const val MIN_ZOOM = 0.8f
        const val MAX_ZOOM = 2.5f
        const val DEFAULT_BG = 0xFF1C1D26L

        val BG_SWATCHES = listOf(
            0xFF1C1D26L,
            0xFF2A193DL,
            0xFF1B2D3AL,
            0xFF3A1D24L,
            0xFF1A3327L,
            0xFF2B2518L,
        )

        fun decode(spec: String?): CoverCrop {
            if (spec.isNullOrBlank()) return CoverCrop()
            val f = spec.split(',')
            if (f.size < 4) return CoverCrop()
            val z = f[0].toFloatOrNull() ?: return CoverCrop()
            val ox = f[1].toFloatOrNull() ?: return CoverCrop()
            val oy = f[2].toFloatOrNull() ?: return CoverCrop()
            val bg = f[3].toLongOrNull(16)?.let { it or 0xFF000000L } ?: DEFAULT_BG
            if (z.isNaN() || ox.isNaN() || oy.isNaN()) return CoverCrop()
            return CoverCrop(z, ox, oy, bg).clamped()
        }

        /** Pure rectangle (left, top, right, bottom) in source image pixels for a 3:4 cartridge cover. */
        data class RectI(val left: Int, val top: Int, val right: Int, val bottom: Int) {
            val width get() = right - left
            val height get() = bottom - top
        }

        /**
         * Computes destination coordinates (in output canvas pixels) where the source bitmap should be drawn so
         * cover-fit + [crop] zoom/pan behave identically in live preview and saved JPEG.
         */
        fun destRect(srcW: Int, srcH: Int, outW: Int, outH: Int, crop: CoverCrop): RectI {
            if (srcW <= 0 || srcH <= 0 || outW <= 0 || outH <= 0) return RectI(0, 0, outW, outH)
            val c = crop.clamped()
            val baseScale = maxOf(outW.toFloat() / srcW, outH.toFloat() / srcH)
            val scale = baseScale * c.zoom
            val dw = (srcW * scale).roundToInt().coerceAtLeast(1)
            val dh = (srcH * scale).roundToInt().coerceAtLeast(1)
            val cx = outW / 2f + c.offsetX * outW
            val cy = outH / 2f + c.offsetY * outH
            val left = (cx - dw / 2f).roundToInt()
            val top = (cy - dh / 2f).roundToInt()
            return RectI(left, top, left + dw, top + dh)
        }
    }
}
