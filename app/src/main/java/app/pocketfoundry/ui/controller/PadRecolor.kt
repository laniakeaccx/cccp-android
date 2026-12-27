package app.pocketfoundry.ui.controller

import android.graphics.Bitmap

/** The pad speaks the game's language: grey rubber becomes the blue skin, bright labels become gold. */
private val RAMP = IntArray(256) { i ->
    val t = i / 255f
    val stops = floatArrayOf(0f, 0.50f, 0.74f, 0.82f, 1f)
    val cols = intArrayOf(0x0C1427, 0x3B4153, 0x6C76A8, 0xFCD113, 0xFFFF9E)
    var k = 0
    while (k < stops.size - 2 && t > stops[k + 1]) k++
    val f = ((t - stops[k]) / (stops[k + 1] - stops[k])).coerceIn(0f, 1f)
    val c0 = cols[k]; val c1 = cols[k + 1]
    val r = ((c0 shr 16 and 255) + f * ((c1 shr 16 and 255) - (c0 shr 16 and 255))).toInt()
    val g = ((c0 shr 8 and 255) + f * ((c1 shr 8 and 255) - (c0 shr 8 and 255))).toInt()
    val b = ((c0 and 255) + f * ((c1 and 255) - (c0 and 255))).toInt()
    (r shl 16) or (g shl 8) or b
}

internal fun recolor(bitmap: Bitmap) {
    val w = bitmap.width; val h = bitmap.height
    val px = IntArray(w * h)
    bitmap.getPixels(px, 0, w, 0, 0, w, h)
    for (i in px.indices) {
        val c = px[i]
        val a = c ushr 24
        if (a == 0) continue
        val l = (0.299f * (c shr 16 and 255) + 0.587f * (c shr 8 and 255) + 0.114f * (c and 255)) / 255f
        px[i] = (a shl 24) or RAMP[(l * 255).toInt().coerceIn(0, 255)]
    }
    bitmap.setPixels(px, 0, w, 0, 0, w, h)
}
