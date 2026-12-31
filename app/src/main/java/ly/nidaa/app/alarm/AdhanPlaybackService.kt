package ly.nidaa.app.alarm

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import ly.nidaa.app.R
import ly.nidaa.app.data.model.PrayerSoundType
import ly.nidaa.app.data.prefs.NidaaPreferences

/**
 * Plays Adhan / First Fajr Adhan audio in a foreground service with:
 * - Smart active phone call detection (soft vibration instead of loud interruption)
 * - Flip-to-Mute accelerometer sensor
 * - One-tap mute notification action
 * - Safe WakeLock & automatic stop after playback
 */
class AdhanPlaybackService : Service(), SensorEventListener {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var flipToMuteArmed = false
    private var sawFaceUp = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "حان وقت الصلاة"
        val body = intent?.getStringExtra(EXTRA_BODY) ?: "نداء — ليبيا"
        val channelId = intent?.getStringExtra(EXTRA_CHANNEL_ID) ?: NotificationHelper.CH_PRAYERS
        val soundTypeName = intent?.getStringExtra(EXTRA_SOUND_TYPE) ?: PrayerSoundType.ADHAN_CLASSIC.name
        val customUriStr = intent?.getStringExtra(EXTRA_CUSTOM_URI)
        val soundType = runCatching { PrayerSoundType.valueOf(soundTypeName) }
            .getOrDefault(PrayerSoundType.ADHAN_CLASSIC)

        val prefs = NidaaPreferences(this)
        val settings = prefs.getCurrentSettings()

        val notif = buildForegroundNotification(channelId, title, body)
        startForeground(NotificationHelper.NOTIF_ID_ADHAN, notif)
        isPlaying = true

        acquireWakeLock()

        val inCall = settings.smartCallQuietEnabled && isPhoneCallActive()
        val effectiveSound = if (inCall && soundType != PrayerSoundType.SILENT) {
            PrayerSoundType.VIBRATE_ONLY
        } else {
            soundType
        }

        when (effectiveSound) {
            PrayerSoundType.SILENT -> {
                mainHandler.postDelayed(stopRunnable, 8_000L)
            }
            PrayerSoundType.VIBRATE_ONLY -> {
                vibrateGentle(if (inCall) 2 else 4)
                mainHandler.postDelayed(stopRunnable, 8_000L)
            }
            else -> {
                if (settings.flipToMuteEnabled) {
                    registerFlipToMute()
                }
                vibrateGentle(2)
                playAudio(effectiveSound, customUriStr)
            }
        }

        return START_NOT_STICKY
    }

    private fun buildForegroundNotification(channelId: String, title: String, body: String): Notification {
        val stopAction = Notification.Action.Builder(
            null,
            "إيقاف الصوت",
            NotificationHelper.stopAdhanPendingIntent(this)
        ).build()

        return Notification.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_nidaa_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setColor(0xFFE7C278.toInt())
            .setContentIntent(NotificationHelper.openAppPendingIntent(this))
            .addAction(stopAction)
            .build()
    }

    private fun playAudio(soundType: PrayerSoundType, customUriStr: String?) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val started = runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(attrs)
            if (soundType == PrayerSoundType.CUSTOM_URI && !customUriStr.isNullOrBlank()) {
                mp.setDataSource(this, Uri.parse(customUriStr))
            } else {
                val resId = when (soundType) {
                    PrayerSoundType.FAJR_FIRST_SOFT -> R.raw.adhan_fajr_first
                    PrayerSoundType.TAKBIR -> R.raw.takbir_tone
                    PrayerSoundType.SOFT_CHIME -> R.raw.soft_chime
                    else -> R.raw.adhan_classic
                }
                val afd = resources.openRawResourceFd(resId)
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            }
            mp.setOnCompletionListener { stopSelf() }
            mp.setOnErrorListener { _, _, _ ->
                stopSelf()
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            true
        }.getOrDefault(false)

        if (!started) {
            // Fallback to built-in tone if custom URI is unavailable
            runCatching {
                val mp = MediaPlayer.create(this, R.raw.adhan_classic)
                mp?.setOnCompletionListener { stopSelf() }
                mp?.start()
                mediaPlayer = mp
            }
        }
        // Safety max duration 90s
        mainHandler.postDelayed(stopRunnable, 90_000L)
    }

    private fun isPhoneCallActive(): Boolean {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = audioManager.mode
        if (mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        ) {
            return true
        }
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_PHONE_STATE)
            == PackageManager.PERMISSION_GRANTED
        ) {
            return runCatching {
                val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                @Suppress("DEPRECATION")
                tm.callState != TelephonyManager.CALL_STATE_IDLE
            }.getOrDefault(false)
        }
        return false
    }

    private fun vibrateGentle(pulses: Int) {
        val pattern = LongArray(pulses * 2) { idx -> if (idx % 2 == 0) 0L else 420L }
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        runCatching {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    private fun registerFlipToMute() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        accelerometer?.let {
            flipToMuteArmed = true
            sawFaceUp = false
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!flipToMuteArmed || event == null) return
        val z = event.values[2]
        if (z > 6.5f) {
            sawFaceUp = true
        } else if (sawFaceUp && z < -6.5f) {
            // User flipped the phone face down -> mute immediately
            stopSelf()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Nidaa:AdhanWakeLock").apply {
            acquire(95_000L)
        }
    }

    override fun onDestroy() {
        isPlaying = false
        mainHandler.removeCallbacks(stopRunnable)
        runCatching { sensorManager?.unregisterListener(this) }
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
        }
        wakeLock = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "ly.nidaa.app.ACTION_PLAY_ADHAN"
        const val ACTION_STOP = "ly.nidaa.app.ACTION_STOP_ADHAN"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_SOUND_TYPE = "extra_sound_type"
        const val EXTRA_CUSTOM_URI = "extra_custom_uri"

        @Volatile
        var isPlaying: Boolean = false
            private set

        fun stop(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
