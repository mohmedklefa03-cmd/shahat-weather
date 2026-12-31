package ly.nidaa.app

import android.app.Application
import android.content.res.Configuration
import ly.nidaa.app.alarm.AlarmScheduler
import ly.nidaa.app.alarm.NotificationHelper
import ly.nidaa.app.widget.WidgetUpdater
import java.util.Locale

class NidaaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        enforceArabicLocale()
        NotificationHelper.createChannels(this)
        AlarmScheduler.rescheduleAll(this)
        WidgetUpdater.updateAll(this)
    }

    private fun enforceArabicLocale() {
        val locale = Locale("ar", "LY")
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
