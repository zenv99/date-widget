package tech.archon.datewidget

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri

internal data class AppChoice(
    /** Null means the "Nothing (do nothing on tap)" row. */
    val packageName: String?,
    val label: String,
    val icon: Drawable?,
    val isCalendar: Boolean
)

internal object LaunchTargets {

    /**
     * Known calendar-like packages, listed first when installed.
     * Also any package that resolves ACTION_VIEW on content://com.android.calendar/time.
     */
    val KNOWN_CALENDAR_PACKAGES = listOf(
        "com.google.android.calendar",
        "com.samsung.android.calendar",
        "org.fossify.calendar",
        "ws.xsoh.etar",
        "com.simplemobiletools.calendar.pro",
        "com.simplemobiletools.calendar",
        "me.proton.android.calendar",
        "com.microsoft.office.outlook"
    )

    const val SYSTEM_CALENDAR_URI = "content://com.android.calendar/time"

    fun systemCalendarIntent(): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("$SYSTEM_CALENDAR_URI/${System.currentTimeMillis()}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    }

    /** Package-visibility query / resolve without a unique time suffix. */
    fun systemCalendarQueryIntent(): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(SYSTEM_CALENDAR_URI))
    }

    fun defaultCalendarPackage(context: Context): String? {
        val component = systemCalendarQueryIntent().resolveActivity(context.packageManager) ?: return null
        return component.packageName
    }

    fun launchIntent(context: Context, packageName: String): Intent? {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return intent
    }

    /**
     * Intent to fire when the widget is tapped, or null to do nothing.
     * Uninstalled packages fall back to doing nothing. A missing preference
     * defaults to [systemCalendarIntent], or nothing if it does not resolve.
     */
    fun resolveTapIntent(context: Context, appWidgetId: Int): Intent? {
        val stored = Prefs.getTapPackage(context, appWidgetId)
        val pm = context.packageManager
        return when (stored) {
            null -> {
                val query = systemCalendarQueryIntent()
                if (query.resolveActivity(pm) != null) systemCalendarIntent() else null
            }
            Prefs.TAP_NOTHING -> null
            else -> launchIntent(context, stored)
        }
    }

    fun listChoices(context: Context): List<AppChoice> {
        val pm = context.packageManager
        val calendarPackages = calendarPackages(pm)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = pm.queryIntentActivities(launcher, 0)
        val seen = HashSet<String>()
        val calendars = mutableListOf<AppChoice>()
        val others = mutableListOf<AppChoice>()

        for (ri in activities) {
            val pkg = ri.activityInfo.packageName
            if (!seen.add(pkg)) continue
            val label = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)
            val isCal = pkg in calendarPackages
            val choice = AppChoice(pkg, label, icon, isCal)
            if (isCal) calendars.add(choice) else others.add(choice)
        }

        val knownIndex = KNOWN_CALENDAR_PACKAGES.withIndex().associate { it.value to it.index }
        calendars.sortWith(
            compareBy<AppChoice> { knownIndex[it.packageName] ?: Int.MAX_VALUE }
                .thenBy { it.label.lowercase() }
        )
        others.sortBy { it.label.lowercase() }

        val nothing = AppChoice(
            packageName = null,
            label = context.getString(R.string.tap_nothing),
            icon = context.getDrawable(R.drawable.ic_tap_nothing),
            isCalendar = false
        )
        return listOf(nothing) + calendars + others
    }

    private fun calendarPackages(pm: PackageManager): Set<String> {
        val set = KNOWN_CALENDAR_PACKAGES.toMutableSet()
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(SYSTEM_CALENDAR_URI))
        for (ri in pm.queryIntentActivities(view, 0)) {
            set.add(ri.activityInfo.packageName)
        }
        return set
    }
}
