package tech.archon.datewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_PACKAGE_REMOVED,
            Intent.ACTION_PACKAGE_FULLY_REMOVED -> {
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

        // iOS Calendar-style layout, as a fraction of the square short side S.
        // Zen's 1.2 sizes: SAT 0.17*S and the day 0.64*S, slightly up from the
        // reference mock (0.15 / 0.58). Cap top and gap match that mock.
        const val CORNER_FRACTION = 0.22f
        const val WEEKDAY_FONT_FRACTION = 0.17f
        const val DAY_FONT_FRACTION = 0.64f
        const val WEEKDAY_CAP_TOP_FRACTION = 0.13f
        const val GAP_FRACTION = 0.09f

        // Inter SemiBold / Inter Display Light, measured from the bundled TTFs.
        const val SEMIBOLD_TYPO_TO_CAP_EM = 0.231f
        const val SEMIBOLD_CAP_TO_INK_BOTTOM_EM = 0.750f
        const val LIGHT_TYPO_TO_GLYPH_TOP_EM = 0.241f
        const val LIGHT_TWO_DIGIT_EM = 1.15f // "28" advance is ~1.114em; slop for safety
        const val WIDTH_SAFETY_FRACTION = 0.02f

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

            val wDp = sizeDp(minW, maxW).toFloat()
            val hDp = sizeDp(minH, maxH).toFloat()
            val layout = layoutFor(wDp, hDp)

            views.setTextViewTextSize(
                R.id.weekday,
                TypedValue.COMPLEX_UNIT_DIP,
                layout.weekdayDp
            )
            views.setTextViewTextSize(
                R.id.day,
                TypedValue.COMPLEX_UNIT_DIP,
                layout.dayDp
            )

            val density = context.resources.displayMetrics.density
            views.setViewPadding(
                R.id.weekday,
                0,
                (layout.weekdayPadTopDp * density).roundToInt(),
                0,
                0
            )
            views.setViewPadding(
                R.id.day,
                0,
                (layout.dayPadTopDp * density).roundToInt(),
                0,
                0
            )

            // TextClock updates itself at midnight with no permissions, regardless of 12/24-hour setting.
            views.setCharSequence(R.id.weekday, "setFormat12Hour", "EEE")
            views.setCharSequence(R.id.weekday, "setFormat24Hour", "EEE")
            views.setCharSequence(R.id.day, "setFormat12Hour", "d")
            views.setCharSequence(R.id.day, "setFormat24Hour", "d")

            views.setTextColor(R.id.weekday, if (dark) IOS_RED_DARK else IOS_RED)
            views.setTextColor(R.id.day, if (dark) DARK_NUMERAL else LIGHT_NUMERAL)

            val wPx = (wDp * density).roundToInt().coerceAtLeast(1)
            val hPx = (hDp * density).roundToInt().coerceAtLeast(1)
            val bg = if (dark) DARK_BG else LIGHT_BG
            views.setImageViewBitmap(R.id.tile_background, roundedTile(wPx, hPx, bg))

            bindTapPendingIntent(context, views, appWidgetId)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        /**
         * Shared layout math. Positions are in the same dp units as [widthDp]/[heightDp].
         * The typography is laid out on a square of side S = min(w, h), centered in the tile.
         */
        fun layoutFor(widthDp: Float, heightDp: Float): Layout {
            val w = widthDp.coerceAtLeast(1f)
            val h = heightDp.coerceAtLeast(1f)
            val s = min(w, h)
            val weekdayDp = s * WEEKDAY_FONT_FRACTION
            val capTop = offsetY(h, s) + s * WEEKDAY_CAP_TOP_FRACTION
            val satInkBottom = capTop + weekdayDp * SEMIBOLD_CAP_TO_INK_BOTTOM_EM
            val dayInkTop = satInkBottom + s * GAP_FRACTION
            val radius = s * CORNER_FRACTION

            var dayDp = s * DAY_FONT_FRACTION
            // Cap a 2-digit day ("28") so it stays inside the rounded rect.
            val dayInkBottomGuess = dayInkTop + dayDp * 0.75f
            val avail = availableWidth(w, h, radius, dayInkTop, dayInkBottomGuess)
            val maxDay = avail / LIGHT_TWO_DIGIT_EM
            if (dayDp > maxDay) dayDp = maxDay

            val weekdayPadTopDp = capTop - weekdayDp * SEMIBOLD_TYPO_TO_CAP_EM
            val dayPadTopDp = dayInkTop - dayDp * LIGHT_TYPO_TO_GLYPH_TOP_EM
            return Layout(s, weekdayDp, dayDp, weekdayPadTopDp, dayPadTopDp, radius)
        }

        private fun offsetY(height: Float, s: Float) = (height - s) / 2f

        private fun availableWidth(
            width: Float,
            height: Float,
            radius: Float,
            yTop: Float,
            yBottom: Float
        ): Float {
            var inset = 0f
            val steps = 6
            for (i in 0..steps) {
                val y = yTop + (yBottom - yTop) * i / steps
                inset = max(inset, cornerInset(y, height, radius))
            }
            val safety = min(width, height) * WIDTH_SAFETY_FRACTION
            return (width - 2f * inset - safety).coerceAtLeast(1f)
        }

        private fun cornerInset(y: Float, height: Float, radius: Float): Float {
            if (radius <= 0f) return 0f
            val fromTop = y
            val fromBottom = height - y
            val d = when {
                fromTop < radius -> radius - fromTop
                fromBottom < radius -> radius - fromBottom
                else -> return 0f
            }
            val inside = radius * radius - d * d
            if (inside <= 0f) return radius
            return radius - sqrt(inside)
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

        /**
         * Attach a FLAG_IMMUTABLE PendingIntent on the root view.
         * If the chosen app is gone, or the user picked "Nothing", a no-op
         * broadcast replaces any earlier click so the widget does nothing.
         */
        private fun bindTapPendingIntent(
            context: Context,
            views: RemoteViews,
            appWidgetId: Int
        ) {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val tapIntent = LaunchTargets.resolveTapIntent(context, appWidgetId)
            val pending = if (tapIntent != null) {
                PendingIntent.getActivity(context, appWidgetId, tapIntent, flags)
            } else {
                val noop = Intent(context, DateWidgetProvider::class.java).apply {
                    action = ACTION_TAP_NOOP
                    data = Uri.parse("datewidget://noop/$appWidgetId")
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                PendingIntent.getBroadcast(context, appWidgetId, noop, flags)
            }
            // Set on the root and the views that fill the tile, so a tap
            // registers on the clocks as well as the background.
            for (viewId in intArrayOf(
                R.id.widget_root,
                R.id.tile_background,
                R.id.weekday,
                R.id.day
            )) {
                views.setOnClickPendingIntent(viewId, pending)
            }
        }

        private const val ACTION_TAP_NOOP = "tech.archon.datewidget.action.TAP_NOOP"
    }

    data class Layout(
        val s: Float,
        val weekdayDp: Float,
        val dayDp: Float,
        val weekdayPadTopDp: Float,
        val dayPadTopDp: Float,
        val radius: Float
    )
}
