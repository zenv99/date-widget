package tech.archon.datewidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import kotlin.math.min
import kotlin.math.roundToInt

class DateWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, id)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            Prefs.delete(context, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, DateWidgetProvider::class.java)
                )
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        private const val IOS_RED = 0xFFFF3B30.toInt()
        private const val IOS_RED_DARK = 0xFFFF453A.toInt()
        private const val LIGHT_BG = 0xFFFFFFFF.toInt()
        private const val DARK_BG = 0xFF1C1C1E.toInt()
        private const val LIGHT_NUMERAL = 0xFF000000.toInt()
        private const val DARK_NUMERAL = 0xFFFFFFFF.toInt()
        private const val CORNER_FRACTION = 0.22f

        // SAT is the standout: ~2.1× the day number, capped so "WED"/"MON" fit a 1×1 tile.
        private const val WEEKDAY_SIZE_FRACTION = 0.33f
        private const val WEEKDAY_TO_DAY_RATIO = 2.1f
        // Inter Bold + 0.06 tracking: "MON" is slightly wider than "WED" (~2.58 em). 2.65 includes slop.
        private const val WIDEST_WEEKDAY_EM = 2.65f
        private const val HORIZONTAL_PAD_DP = 8f
        // Pull the day number up. includeFontPadding=false still leaves ~0.35 em of leftover
        // above/below the glyphs; this margin targets a ~0.07×weekday visual gap.
        private const val DAY_MARGIN_FRACTION = -0.28f
        private const val DEFAULT_DP = 110

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val dark = Prefs.isDark(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_date)

            val opts = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val maxW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW)
            val maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH)

            val wDp = sizeDp(minW, maxW)
            val hDp = sizeDp(minH, maxH)
            val sideDp = min(wDp, hDp).coerceAtLeast(40).toFloat()

            val rawWeekday = sideDp * WEEKDAY_SIZE_FRACTION
            val availWidth = (wDp.toFloat() - HORIZONTAL_PAD_DP).coerceAtLeast(1f)
            val weekdayDp = min(rawWeekday, availWidth / WIDEST_WEEKDAY_EM)
            val dayDp = weekdayDp / WEEKDAY_TO_DAY_RATIO

            views.setTextViewTextSize(R.id.weekday, TypedValue.COMPLEX_UNIT_DIP, weekdayDp)
            views.setTextViewTextSize(R.id.day, TypedValue.COMPLEX_UNIT_DIP, dayDp)

            if (Build.VERSION.SDK_INT >= 31) {
                views.setViewLayoutMargin(
                    R.id.day,
                    RemoteViews.MARGIN_TOP,
                    weekdayDp * DAY_MARGIN_FRACTION,
                    TypedValue.COMPLEX_UNIT_DIP
                )
            }

            // TextClock updates itself at midnight with no permissions, regardless of 12/24-hour setting.
            views.setCharSequence(R.id.weekday, "setFormat12Hour", "EEE")
            views.setCharSequence(R.id.weekday, "setFormat24Hour", "EEE")
            views.setCharSequence(R.id.day, "setFormat12Hour", "d")
            views.setCharSequence(R.id.day, "setFormat24Hour", "d")

            views.setTextColor(R.id.weekday, if (dark) IOS_RED_DARK else IOS_RED)
            views.setTextColor(R.id.day, if (dark) DARK_NUMERAL else LIGHT_NUMERAL)

            val density = context.resources.displayMetrics.density
            val wPx = (wDp * density).roundToInt().coerceAtLeast(1)
            val hPx = (hDp * density).roundToInt().coerceAtLeast(1)
            val bg = if (dark) DARK_BG else LIGHT_BG
            views.setImageViewBitmap(R.id.tile_background, roundedTile(wPx, hPx, bg))

            // No click PendingIntent: tapping the widget does nothing.

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun sizeDp(minDp: Int, maxDp: Int): Int {
            if (minDp <= 0 && maxDp <= 0) return DEFAULT_DP
            if (maxDp > minDp && minDp > 0) return (minDp + maxDp) / 2
            return (if (minDp > 0) minDp else maxDp).coerceAtLeast(40)
        }

        private fun roundedTile(width: Int, height: Int, color: Int): Bitmap {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            val radius = min(width, height) * CORNER_FRACTION
            canvas.drawRoundRect(
                RectF(0f, 0f, width.toFloat(), height.toFloat()),
                radius,
                radius,
                paint
            )
            return bitmap
        }
    }
}
