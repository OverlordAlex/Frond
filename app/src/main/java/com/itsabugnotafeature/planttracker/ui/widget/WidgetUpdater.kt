package com.itsabugnotafeature.planttracker.ui.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun updateAllWidgets(context: Context) {
    withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val manager = GlanceAppWidgetManager(appContext)
            val smallWidget = SmallWateringWidget()
            manager.getGlanceIds(SmallWateringWidget::class.java).forEach { id ->
                smallWidget.update(appContext, id)
            }
            val largeWidget = LargeWateringWidget()
            manager.getGlanceIds(LargeWateringWidget::class.java).forEach { id ->
                largeWidget.update(appContext, id)
            }
        } catch (_: Exception) {
            // Widget might not be placed yet
        }
    }
}
