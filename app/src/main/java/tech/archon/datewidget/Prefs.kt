package tech.archon.datewidget

import android.content.Context

internal object Prefs {
    private const val NAME = "date_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    private fun key(appWidgetId: Int) = "dark_$appWidgetId"

    fun isDark(context: Context, appWidgetId: Int): Boolean =
        prefs(context).getBoolean(key(appWidgetId), false)

    fun setDark(context: Context, appWidgetId: Int, dark: Boolean) {
        prefs(context).edit().putBoolean(key(appWidgetId), dark).apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        prefs(context).edit().remove(key(appWidgetId)).apply()
    }
}
