package ly.nidaa.app.alarm

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import ly.nidaa.app.R
import ly.nidaa.app.data.model.PrayerSoundType
import ly.nidaa.app.data.prefs.NidaaPreferences

/**
 * Plays Adhan / First Fajr Adhan audio in a foreground service with:
 * - Privacy-friendly active call detection via AudioManager.getMode() only (NO READ_PHONE_STATE)
 * - Flip-to-Mute accelerometer sensor registered ONLY during playback and immediately unregistered
 * - One-tap mute notification action
 * - Safe built-in WAV tones + RingtoneManager TYPE_ALARM fallback + custom MP3/OGG support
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
            unregisterFlipToMute()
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
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_nidaa_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setColor(0xFFF2C96B.toInt())
            .setContentIntent(NotificationHelper.openAppPendingIntent(this))
            .addAction(0, "إيقاف الصوت", NotificationHelper.stopAdhanPendingIntent(this))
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
            when {
                soundType == PrayerSoundType.CUSTOM_URI && !customUriStr.isNullOrBlank() -> {
                    mp.setDataSource(this, Uri.parse(customUriStr))
                }
                soundType == PrayerSoundType.SYSTEM_ALARM -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    mp.setDataSource(this, uri)
                }
                else -> {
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
            }
            mp.setOnCompletionListener {
                unregisterFlipToMute()
                stopSelf()
            }
            mp.setOnErrorListener { _, _, _ ->
                unregisterFlipToMute()
                stopSelf()
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            true
        }.getOrDefault(false)

        if (!started) {
            // Safe fallback to system default alarm tone if custom URI or raw asset fails
            runCatching {
                val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val mp = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(this@AdhanPlaybackService, fallbackUri)
                    setOnCompletionListener {
                        unregisterFlipToMute()
                        stopSelf()
                    }
                    prepare()
                    start()
                }
                mediaPlayer = mp
            }
        }
        // Safety max duration 90s
        mainHandler.postDelayed(stopRunnable, 90_000L)
    }

    /**
     * Detects active voice/VoIP calls strictly via AudioManager.getMode() without READ_PHONE_STATE.
     */
    private fun isPhoneCallActive(): Boolean {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = audioManager.mode
        return mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
    }

    private fun vibrateGentle(pulses: Int) {
        val pattern = LongArray(pulses * 2) { idx -> if (idx % 2 == 0) 0L else 400L }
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

    private fun unregisterFlipToMute() {
        flipToMuteArmed = false
        runCatching { sensorManager?.unregisterListener(this) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!flipToMuteArmed || event == null) return
        val z = event.values[2]
        if (z > 6.5f) {
            sawFaceUp = true
        } else if (sawFaceUp && z < -6.5f) {
            // User flipped the phone face down -> immediately unregister sensor & mute
            unregisterFlipToMute()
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
        unregisterFlipToMute()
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
