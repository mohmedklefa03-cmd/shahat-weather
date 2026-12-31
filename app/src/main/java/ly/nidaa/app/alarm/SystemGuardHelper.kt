package ly.nidaa.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

data class PrecisionGuardStatus(
    val notificationsEnabled: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val dndAccessGranted: Boolean
) {
    val allCoreReady: Boolean
        get() = notificationsEnabled && exactAlarmsAllowed && batteryOptimizationIgnored
}

object SystemGuardHelper {

    fun checkStatus(context: Context): PrecisionGuardStatus {
        val notificationsOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryIgnored = pm.isIgnoringBatteryOptimizations(context.packageName)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndOk = nm.isNotificationPolicyAccessGranted

        return PrecisionGuardStatus(
            notificationsEnabled = notificationsOk,
            exactAlarmsAllowed = exactOk,
            batteryOptimizationIgnored = batteryIgnored,
            dndAccessGranted = dndOk
        )
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(fallback) }
            }
    }

    fun openDndPolicySettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    data class OemTip(val brand: String, val tip: String)

    val oemTips: List<OemTip> = listOf(
        OemTip("Samsung", "البطارية ← غير مقيّد (Unrestricted)، واستثناء نداء من التطبيقات النائمة."),
        OemTip("Xiaomi", "تفعيل التشغيل التلقائي (Autostart)، واختيار «لا قيود» في موفر البطارية."),
        OemTip("Huawei", "تشغيل التطبيقات ← إدارة يدوياً ← تفعيل التشغيل التلقائي والعمل بالخلفية."),
        OemTip("Pixel", "إعدادات التطبيق ← استخدام البطارية ← غير مقيّد لضمان دقة الأذان.")
    )
}
