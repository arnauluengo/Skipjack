package com.mytube.app

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The launcher icon and header brand (Settings › Appearance): one activity-alias per style in the manifest,
 * only the chosen one enabled. Skipjack red is the default; the original mark and the other styles keep the
 * same bold play energy without borrowing YouTube's logo. The header's brand mark follows this pick too.
 */
object AppIcon {
    enum class Choice(
        val key: String,
        /** The activity-alias in AndroidManifest.xml. */
        val alias: String,
        @StringRes val labelRes: Int,
        @DrawableRes val previewRes: Int,
        /** Glyph only, tinted in the header (no tile behind it). */
        @DrawableRes val markRes: Int,
    ) {
        Original("original", "MainActivityOriginal", R.string.settings_icon_original, R.drawable.ic_icon_original, R.drawable.ic_mark_original),
        OriginalLight("original_light", "MainActivityOriginalLight", R.string.settings_icon_original_light, R.drawable.ic_icon_original_light, R.drawable.ic_mark_original),
        Red("red", "MainActivityRed", R.string.settings_icon_red, R.drawable.ic_icon_red, R.drawable.ic_mark_chevrons),
        Black("black", "MainActivityBlack", R.string.settings_icon_black, R.drawable.ic_icon_black, R.drawable.ic_mark_chevrons),
        Pill("pill", "MainActivityPill", R.string.settings_icon_pill, R.drawable.ic_icon_pill, R.drawable.ic_mark_pill),
        DarkPill("dark_pill", "MainActivityDarkPill", R.string.settings_icon_dark_pill, R.drawable.ic_icon_dark_pill, R.drawable.ic_mark_pill),
    }

    private var prefs: SharedPreferences? = null
    var selected by mutableStateOf(Choice.Red)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        selected = Choice.entries.firstOrNull { it.key == p.getString("icon", null) } ?: Choice.Red
        sync(context.applicationContext, selected, onlyIfNeeded = true)
    }

    fun choose(context: Context, choice: Choice) {
        if (choice == selected) return
        selected = choice
        prefs?.edit()?.putString("icon", choice.key)?.apply()
        sync(context.applicationContext, choice, onlyIfNeeded = false)
    }

    /**
     * Enables the chosen alias before disabling the others, so the app never has no launcher entry.
     * DONT_KILL_APP: changing the icon must not close the Settings page it was picked from.
     */
    private fun sync(context: Context, chosen: Choice, onlyIfNeeded: Boolean) {
        val pm = context.packageManager
        val pkg = context.packageName
        val order = listOf(chosen) + Choice.entries.filter { it != chosen }
        for (choice in order) {
            val component = ComponentName(pkg, "$pkg.${choice.alias}")
            val state = if (choice == chosen) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (onlyIfNeeded && pm.getComponentEnabledSetting(component) == state) continue
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }
}
