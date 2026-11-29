package com.mytube.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Ambient light (Appearance): the open player's background takes the video's own colours, a wash that follows
 * what's on screen, as YouTube's ambient mode and the browser extensions do. One tiny frame is read a second
 * ([sample]) and its average becomes [tint]; the picture itself is never touched.
 */
object Ambient {
    private var prefs: SharedPreferences? = null
    var on by mutableStateOf(true)
        private set
    /** The video's colour (opaque, ARGB), 0 when nothing has been read yet. */
    var tint by mutableIntStateOf(0)
        private set
    private var last = 0

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("ambient", true)
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean("ambient", value)?.apply()
        if (!value) clear()
    }

    /** A new video: its wash starts over rather than the last one's lingering. */
    fun clear() {
        tint = 0
        last = 0
    }

    /**
     * Reads one small frame of the shared video view and moves [tint] to its average colour (a little more
     * saturated, kept light enough to read on dark pages). Main thread; does nothing when there's no picture.
     */
    fun sample() {
        val view = SharedVideoTexture.shown ?: return
        if (!view.isAvailable || view.width <= 0 || view.height <= 0) return
        val w = 24
        val h = (w * view.height / view.width).coerceIn(1, 24)
        val frame: Bitmap = runCatching { view.getBitmap(w, h) }.getOrNull() ?: return
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        try {
            for (y in 0 until frame.height) for (x in 0 until frame.width) {
                val p = frame.getPixel(x, y)
                r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
            }
        } finally {
            frame.recycle()
        }
        if (n == 0) return
        val avg = Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
        // Skip imperceptible changes (a still frame, a fade), so the wash doesn't shimmer.
        if (last != 0 && abs(Color.red(avg) - Color.red(last)) + abs(Color.green(avg) - Color.green(last)) + abs(Color.blue(avg) - Color.blue(last)) < 10) return
        val hsv = FloatArray(3)
        Color.colorToHSV(avg, hsv)
        hsv[1] = (hsv[1] * 1.2f).coerceAtMost(1f)
        hsv[2] = hsv[2].coerceIn(0.2f, 0.7f)
        last = Color.HSVToColor(hsv)
        tint = last
    }

    private fun abs(x: Int) = if (x < 0) -x else x
}
