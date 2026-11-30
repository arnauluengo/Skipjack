package com.mytube.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Ambient light (Appearance): the open player's page is washed with the video itself — a tiny frame of its
 * lower edge, stretched and blurred by the scaling, so the background takes the picture's colours and follows
 * them as it plays (like YouTube's ambient mode and the browser extensions). One 32 px frame a second; the
 * picture on screen is never touched.
 */
object Ambient {
    private var prefs: SharedPreferences? = null
    var on by mutableStateOf(true)
        private set
    /** The lower band of the last frame, already tiny: drawn stretched, so it reads as a blur. Null until one is read. */
    var image by mutableStateOf<ImageBitmap?>(null)
        private set
    /** Its average colour (opaque ARGB), 0 until a frame is read; for the status strip and fallbacks. */
    var tint by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("ambient", true)
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean("ambient", value)?.apply()
        if (!value) clear()
    }

    /** A new video: the wash starts over instead of the last one's lingering. */
    fun clear() {
        image = null
        tint = 0
    }

    /**
     * Reads one small frame and keeps its lower band (the colour under the picture's edge, which is what the
     * eye sees below the video). Main thread; does nothing when there's no picture yet.
     */
    fun sample() {
        val view = SharedVideoTexture.shown ?: return
        if (!view.isAvailable || view.width <= 0 || view.height <= 0) return
        val w = 32
        val h = (w * view.height / view.width).coerceIn(12, 32)
        val full: Bitmap = runCatching { view.getBitmap(w, h) }.getOrNull() ?: return
        val band: Bitmap
        try {
            // The lower 40%: the part of the picture that sits just above the page.
            val top = (full.height * 0.6f).toInt().coerceIn(0, full.height - 1)
            band = Bitmap.createBitmap(full, 0, top, full.width, full.height - top)
        } finally {
            full.recycle()
        }
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        for (y in 0 until band.height) for (x in 0 until band.width) {
            val p = band.getPixel(x, y)
            r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
        }
        if (n == 0) return
        val hsv = FloatArray(3)
        Color.colorToHSV(Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt()), hsv)
        // A touch more colour and never pitch black: a wash, not a hole.
        hsv[1] = (hsv[1] * 1.25f).coerceAtMost(1f)
        hsv[2] = hsv[2].coerceIn(0.16f, 0.7f)
        tint = Color.HSVToColor(hsv)
        image = band.asImageBitmap()
    }
}
