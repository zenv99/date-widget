package tech.archon.datewidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup

class DateWidgetConfigureActivity : Activity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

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

        val dark = Prefs.isDark(this, appWidgetId)
        findViewById<RadioButton>(
            if (dark) R.id.theme_dark else R.id.theme_light
        ).isChecked = true

        findViewById<Button>(R.id.btn_done).setOnClickListener {
            val group = findViewById<RadioGroup>(R.id.theme_group)
            val isDark = group.checkedRadioButtonId == R.id.theme_dark
            Prefs.setDark(this, appWidgetId, isDark)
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
}
