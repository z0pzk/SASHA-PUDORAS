package com.example.materialyouclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

class MaterialClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            ClockPrefs.delete(context, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val cfg = ClockPrefs.load(context, appWidgetId)
            val colors = ClockPrefs.resolveColors(context, cfg)
            val views = RemoteViews(context.packageName, R.layout.widget_clock)

            val dialIcon = Icon.createWithBitmap(ClockRenderer.renderDialBitmap(cfg, colors))
            val hourIcon = Icon.createWithBitmap(ClockRenderer.renderHourHandBitmap(cfg, colors))
            val minuteIcon = Icon.createWithBitmap(ClockRenderer.renderMinuteHandBitmap(cfg, colors))
            val secondIcon = Icon.createWithBitmap(ClockRenderer.renderSecondHandBitmap(cfg, colors))

            views.setIcon(R.id.analog_clock, "setDial", dialIcon)
            views.setIcon(R.id.analog_clock, "setHourHand", hourIcon)
            views.setIcon(R.id.analog_clock, "setMinuteHand", minuteIcon)
            views.setIcon(R.id.analog_clock, "setSecondHand", secondIcon)

            if (cfg.showDate) {
                views.setViewVisibility(R.id.date_text, View.VISIBLE)
                views.setCharSequence(R.id.date_text, "setFormat12Hour", cfg.dateFormat)
                views.setCharSequence(R.id.date_text, "setFormat24Hour", cfg.dateFormat)
                views.setTextColor(R.id.date_text, colors.dateText)
                views.setTextViewTextSize(
                    R.id.date_text,
                    TypedValue.COMPLEX_UNIT_SP,
                    cfg.dateSizeSp
                )
            } else {
                views.setViewVisibility(R.id.date_text, View.GONE)
            }

            val clickIntent = when (cfg.tapAction) {
                TapAction.OPEN_CLOCK -> Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                TapAction.OPEN_SETTINGS -> Intent(context, ClockConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
