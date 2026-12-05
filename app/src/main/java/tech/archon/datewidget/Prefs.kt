package tech.archon.datewidget

import android.content.Context
import android.content.res.Configuration

internal object Prefs {
    private const val NAME = "date_widget_prefs"

    /** Stored value meaning "do nothing on tap". Distinct from a missing key. */
    const val TAP_NOTHING = ""

    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_AUTO = "auto"

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    private fun darkKey(appWidgetId: Int) = "dark_$appWidgetId"

    private fun themeKey(appWidgetId: Int) = "theme_$appWidgetId"

    private fun tapKey(appWidgetId: Int) = "tap_$appWidgetId"

    /**
     * Per-widget theme.
     * - [THEME_AUTO] if no theme was stored (new widget, skipped config, or
     *   upgraded from 1.2 with no configure Done press).
     * - If only the legacy `dark_*` boolean from 1.2/1.3 is present, it is
     *   mapped to [THEME_LIGHT] or [THEME_DARK] so that choice is kept.
     */
    fun getTheme(context: Context, appWidgetId: Int): String {
        val p = prefs(context)
        if (p.contains(themeKey(appWidgetId))) {
            return p.getString(themeKey(appWidgetId), THEME_AUTO) ?: THEME_AUTO
        }
        if (p.contains(darkKey(appWidgetId))) {
            return if (p.getBoolean(darkKey(appWidgetId), false)) THEME_DARK else THEME_LIGHT
        }
        return THEME_AUTO
    }

    fun setTheme(context: Context, appWidgetId: Int, theme: String) {
        prefs(context).edit()
            .putString(themeKey(appWidgetId), theme)
            .remove(darkKey(appWidgetId))
            .apply()
    }

    fun isSystemNight(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    /** Resolved dark/light after applying Auto from the current system night mode. */
    fun isDark(context: Context, appWidgetId: Int): Boolean {
        return when (getTheme(context, appWidgetId)) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> isSystemNight(context)
        }
    }

    /**
     * Per-widget tap target.
     * - `null`: no choice stored (new widget, skipped config, or upgraded from 1.2).
     *   The widget then defaults to the system calendar VIEW intent, or does nothing
     *   if none resolves.
     * - [TAP_NOTHING]: the user chose "Nothing (do nothing on tap)".
     * - any other string: the chosen app's package name.
     */
    fun getTapPackage(context: Context, appWidgetId: Int): String? {
        val p = prefs(context)
        if (!p.contains(tapKey(appWidgetId))) return null
        return p.getString(tapKey(appWidgetId), TAP_NOTHING) ?: TAP_NOTHING
    }

    fun setTapPackage(context: Context, appWidgetId: Int, packageName: String?) {
        prefs(context).edit()
            .putString(tapKey(appWidgetId), packageName ?: TAP_NOTHING)
            .apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        prefs(context).edit()
            .remove(darkKey(appWidgetId))
            .remove(themeKey(appWidgetId))
            .remove(tapKey(appWidgetId))
            .apply()
    }
}
