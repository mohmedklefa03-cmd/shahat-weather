package ly.nidaa.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import ly.nidaa.app.R
import ly.nidaa.app.alarm.NotificationHelper
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.prefs.NidaaPreferences
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import java.time.format.DateTimeFormatter
import java.util.Locale

class NidaaCompactWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            WidgetUpdater.updateCompact(context, appWidgetManager, id)
        }
    }
}

class NidaaMediumWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            WidgetUpdater.updateMedium(context, appWidgetManager, id)
        }
    }
}

object WidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, NidaaCompactWidget::class.java))
        for (id in compactIds) updateCompact(context, manager, id)

        val mediumIds = manager.getAppWidgetIds(ComponentName(context, NidaaMediumWidget::class.java))
        for (id in mediumIds) updateMedium(context, manager, id)
    }

    private fun remainingLabel(millis: Long): String {
        val mins = millis / 60_000L
        val h = mins / 60L
        val m = mins % 60L
        return when {
            h > 0 -> "بعد $h س $m د"
            m > 0 -> "بعد $m دقيقة"
            else -> "الآن"
        }
    }

    fun updateCompact(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val settings = NidaaPreferences(context).getCurrentSettings()
        val city = LibyaCities.byId(settings.selectedCityId)
        val now = PrayerTimeCalculator.nowInLibya()
        val today = now.toLocalDate()
        val todayTimes = PrayerTimeCalculator.calculate(today, city, settings)
        val tomorrowTimes = PrayerTimeCalculator.calculate(today.plusDays(1), city, settings)
        val activeIqama = PrayerTimeCalculator.activeIqama(now, todayTimes, settings)
        val next = PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
        val hijri = HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)
        val fmt = DateTimeFormatter.ofPattern(
            if (settings.use24HourFormat) "HH:mm" else "hh:mm", Locale.ENGLISH
        )

        val views = RemoteViews(context.packageName, R.layout.widget_compact)
        if (activeIqama != null) {
            views.setTextViewText(R.id.tv_compact_prayer_name, "إقامة ${activeIqama.label}")
            views.setTextViewText(R.id.tv_compact_time, activeIqama.iqamaTime.format(fmt))
            views.setTextViewText(R.id.tv_compact_countdown, remainingLabel(activeIqama.remainingMillis))
        } else {
            views.setTextViewText(R.id.tv_compact_prayer_name, next.label)
            views.setTextViewText(R.id.tv_compact_time, next.targetTime.format(fmt))
            views.setTextViewText(R.id.tv_compact_countdown, remainingLabel(next.remainingMillis))
        }
        views.setTextViewText(R.id.tv_compact_hijri, "${city.nameAr} • ${hijri.day} ${hijri.monthNameAr}")
        views.setOnClickPendingIntent(R.id.widget_compact_root, NotificationHelper.openAppPendingIntent(context))
        manager.updateAppWidget(widgetId, views)
    }

    fun updateMedium(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val settings = NidaaPreferences(context).getCurrentSettings()
        val city = LibyaCities.byId(settings.selectedCityId)
        val now = PrayerTimeCalculator.nowInLibya()
        val today = now.toLocalDate()
        val todayTimes = PrayerTimeCalculator.calculate(today, city, settings)
        val tomorrowTimes = PrayerTimeCalculator.calculate(today.plusDays(1), city, settings)
        val activeIqama = PrayerTimeCalculator.activeIqama(now, todayTimes, settings)
        val next = PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
        val hijri = HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)
        val fmt = DateTimeFormatter.ofPattern(
            if (settings.use24HourFormat) "HH:mm" else "hh:mm", Locale.ENGLISH
        )

        val views = RemoteViews(context.packageName, R.layout.widget_medium)
        views.setTextViewText(R.id.tv_medium_city_hijri, "${city.nameAr} • ${hijri.formatted()}")
        if (activeIqama != null) {
            views.setTextViewText(R.id.tv_medium_next_title, "الإقامة: ${activeIqama.label}")
            views.setTextViewText(R.id.tv_medium_next_time, activeIqama.iqamaTime.format(fmt))
            views.setTextViewText(R.id.tv_medium_countdown, remainingLabel(activeIqama.remainingMillis))
        } else {
            views.setTextViewText(R.id.tv_medium_next_title, "الصلاة القادمة: ${next.label}")
            views.setTextViewText(R.id.tv_medium_next_time, next.targetTime.format(fmt))
            views.setTextViewText(R.id.tv_medium_countdown, remainingLabel(next.remainingMillis))
        }

        val rows = listOf(
            Triple(Prayer.FAJR, R.id.ll_w_fajr, R.id.tv_w_fajr_time to R.id.tv_w_fajr_label),
            Triple(Prayer.DHUHR, R.id.ll_w_dhuhr, R.id.tv_w_dhuhr_time to R.id.tv_w_dhuhr_label),
            Triple(Prayer.ASR, R.id.ll_w_asr, R.id.tv_w_asr_time to R.id.tv_w_asr_label),
            Triple(Prayer.MAGHRIB, R.id.ll_w_maghrib, R.id.tv_w_maghrib_time to R.id.tv_w_maghrib_label),
            Triple(Prayer.ISHA, R.id.ll_w_isha, R.id.tv_w_isha_time to R.id.tv_w_isha_label)
        )

        for ((prayer, containerId, ids) in rows) {
            val (timeId, labelId) = ids
            views.setTextViewText(labelId, prayer.displayNameFor(today))
            views.setTextViewText(timeId, todayTimes.timeOf(prayer).format(fmt))
            val isActive = prayer == next.prayer && !next.isTomorrow
            if (isActive) {
                views.setInt(containerId, "setBackgroundResource", R.drawable.widget_active_pill)
                views.setTextColor(labelId, 0xFFF2C96B.toInt())
                views.setTextColor(timeId, 0xFFF2C96B.toInt())
            } else {
                views.setInt(containerId, "setBackgroundResource", 0)
                views.setTextColor(labelId, 0xFFA7BDB7.toInt())
                views.setTextColor(timeId, 0xFFF8FAF9.toInt())
            }
        }

        views.setOnClickPendingIntent(R.id.widget_medium_root, NotificationHelper.openAppPendingIntent(context))
        manager.updateAppWidget(widgetId, views)
    }
}
