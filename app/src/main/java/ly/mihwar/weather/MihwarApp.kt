package ly.mihwar.weather

import android.app.Application
import android.content.res.Configuration
import java.util.Locale

class MihwarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val locale = Locale("ar", "LY")
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
