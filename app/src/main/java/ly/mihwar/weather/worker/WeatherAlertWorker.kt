package ly.mihwar.weather.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ly.mihwar.weather.MainActivity
import ly.mihwar.weather.R
import ly.mihwar.weather.data.cache.MihwarCacheStore
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.MihwarSettings
import ly.mihwar.weather.data.remote.OpenMeteoClient
import ly.mihwar.weather.widget.MihwarGlanceWidget
import java.util.concurrent.TimeUnit

/**
 * WorkManager periodic background worker checking configurable local thresholds for Libya:
 * - Heavy Rain (>= 10 mm in next 24h)
 * - Snow / Frost Risk (<= 2°C or snowfall > 0.3 cm in Shahat/Al Bayda)
 * - Saharan Dust / Ghibli (dust >= 220 µg/m³ or AOD >= 0.75)
 * - Strong Wind Gusts (>= 55 km/h)
 * - Optional Daily Weather Brief notification
 * Also refreshes offline DataStore cache and Glance Home Screen widget.
 */
class WeatherAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val cache = MihwarCacheStore(applicationContext)
        val settings = cache.getSettings()
        val city = LibyanCities.byId(settings.defaultCityId)

        val scenario = runCatching { OpenMeteoClient.fetchLiveScenario(city) }.getOrNull()
            ?: return Result.retry()

        cache.saveScenario(scenario)
        runCatching { MihwarGlanceWidget().updateAll(applicationContext) }

        if (!settings.anyAlertEnabled) return Result.success()

        ensureChannel(applicationContext)
        val next24h = scenario.hourlyPoints
        val minTemp = next24h.minOfOrNull { it.tempC } ?: 15
        val maxGust = next24h.maxOfOrNull { it.windGustsKmh } ?: 0
        val totalRain = next24h.sumOf { it.rainMm }
        val totalSnow = next24h.sumOf { it.snowfallCm }
        val maxDust = next24h.maxOfOrNull { it.dustUgM3 } ?: 0
        val maxAod = next24h.maxOfOrNull { it.aerosolOpticalDepth } ?: 0.0

        val alerts = mutableListOf<Pair<String, String>>()

        if (settings.alertSnowFrost && (minTemp <= 2 || totalSnow >= 0.3)) {
            alerts += "تنبيه صقيع وثلوج — ${city.nameAr}" to
                "تنخفض الحرارة إلى $minTemp° مع احتمال صقيع أو زخات ثلجية. احمِ المزروعات وتوخَّ الحذر على الطرق."
        }
        if (settings.alertHeavyRain && totalRain >= 10.0) {
            alerts += "تنبيه أمطار غزيرة — ${city.nameAr}" to
                "تراكم مطري متوقع يتجاوز ${totalRain.toInt()} مم خلال الساعات القادمة — تجنّب الأودية."
        }
        if (settings.alertDustGhibli && (maxDust >= 220 || maxAod >= 0.75)) {
            alerts += "تنبيه قبلي وغبار صحراوي — ${city.nameAr}" to
                "ارتفاع مؤشر الغبار CAMS إلى $maxDust µg/m³ — يُنصح بإغلاق النوافذ لمرضى الحساسية."
        }
        if (settings.alertStrongWind && maxGust >= 55) {
            alerts += "تنبيه هبّات رياح قوية — ${city.nameAr}" to
                "هبّات رياح نشطة تصل $maxGust كم/س في ${city.nameAr}."
        }

        if (alerts.isNotEmpty()) {
            val (title, body) = alerts.first()
            postNotification(applicationContext, NOTIF_ID_HAZARD, title, body)
        } else if (settings.alertDailyBrief) {
            val brief = scenario.briefFor(AiBriefTopic.ROAD_TONIGHT)
            postNotification(
                applicationContext,
                NOTIF_ID_DAILY,
                "موجز مِحور — ${city.nameAr} (${scenario.hourlyPoints.first().tempC}°)",
                brief.decisionLine1
            )
        }

        return Result.success()
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ALERTS,
            "تنبيهات مِحور الجوية",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تنبيهات الأمطار الغزيرة، الصقيع والثلوج، الغبار الصحراوي، وهبّات الرياح"
        }
        nm.createNotificationChannel(ch)
    }

    private fun postNotification(context: Context, id: Int, title: String, body: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_weather_clear)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFFF5B971.toInt())
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(id, notif) }
    }

    companion object {
        private const val WORK_NAME = "mihwar_smart_weather_alerts"
        private const val CHANNEL_ALERTS = "mihwar_weather_alerts"
        private const val NOTIF_ID_HAZARD = 4101
        private const val NOTIF_ID_DAILY = 4102

        fun syncSchedule(context: Context, settings: MihwarSettings) {
            val wm = WorkManager.getInstance(context)
            if (!settings.anyAlertEnabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<WeatherAlertWorker>(3, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
