package tech.archon.datewidget

import android.content.Context

internal object Prefs {
    private const val NAME = "date_widget_prefs"

    /** Stored value meaning "do nothing on tap". Distinct from a missing key. */
    const val TAP_NOTHING = ""

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    private fun darkKey(appWidgetId: Int) = "dark_$appWidgetId"

    private fun tapKey(appWidgetId: Int) = "tap_$appWidgetId"

    fun isDark(context: Context, appWidgetId: Int): Boolean =
        prefs(context).getBoolean(darkKey(appWidgetId), false)

    fun setDark(context: Context, appWidgetId: Int, dark: Boolean) {
        prefs(context).edit().putBoolean(darkKey(appWidgetId), dark).apply()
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
            .remove(tapKey(appWidgetId))
            .apply()
    }
}
