package tech.archon.datewidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

class DateWidgetConfigureActivity : Activity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    /** Null means "Nothing (do nothing on tap)". */
    private var selectedPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContentView(R.layout.activity_configure)

        val themeRadio = when (Prefs.getTheme(this, appWidgetId)) {
            Prefs.THEME_DARK -> R.id.theme_dark
            Prefs.THEME_LIGHT -> R.id.theme_light
            else -> R.id.theme_auto
        }
        findViewById<RadioButton>(themeRadio).isChecked = true

        selectedPackage = when (val stored = Prefs.getTapPackage(this, appWidgetId)) {
            null -> LaunchTargets.defaultCalendarPackage(this)
            Prefs.TAP_NOTHING -> null
            else -> stored
        }

        val choices = LaunchTargets.listChoices(this)
        val list = findViewById<ListView>(R.id.app_list)
        val adapter = AppChoiceAdapter(this, choices) { selectedPackage }
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            selectedPackage = choices[position].packageName
            adapter.notifyDataSetChanged()
        }

        val initialIndex = choices.indexOfFirst { it.packageName == selectedPackage }
        if (initialIndex >= 0) {
            list.setSelection(initialIndex)
        }

        findViewById<Button>(R.id.btn_done).setOnClickListener {
            val group = findViewById<RadioGroup>(R.id.theme_group)
            val theme = when (group.checkedRadioButtonId) {
                R.id.theme_dark -> Prefs.THEME_DARK
                R.id.theme_light -> Prefs.THEME_LIGHT
                else -> Prefs.THEME_AUTO
            }
            Prefs.setTheme(this, appWidgetId, theme)
            Prefs.setTapPackage(this, appWidgetId, selectedPackage)
            DateWidgetProvider.updateAppWidget(
                this,
                AppWidgetManager.getInstance(this),
                appWidgetId
            )
            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, result)
            finish()
        }
    }

    private class AppChoiceAdapter(
        context: Context,
        private val items: List<AppChoice>,
        private val selected: () -> String?
    ) : BaseAdapter() {

        private val inflater = LayoutInflater.from(context)

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): AppChoice = items[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: inflater.inflate(R.layout.item_app, parent, false)
            val item = items[position]
            view.findViewById<ImageView>(R.id.app_icon).setImageDrawable(item.icon)
            view.findViewById<TextView>(R.id.app_label).text = item.label
            view.findViewById<RadioButton>(R.id.app_selected).isChecked =
                item.packageName == selected()
            return view
        }
    }
}
