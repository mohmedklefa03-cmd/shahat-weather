package ly.nidaa.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerAlertConfig
import ly.nidaa.app.data.model.PrayerSoundType
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.data.model.ThemeModeOption
import java.time.LocalDate

class NidaaPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _favoriteDhikrIds = MutableStateFlow(loadFavorites())
    val favoriteDhikrIds: StateFlow<Set<String>> = _favoriteDhikrIds.asStateFlow()

    private val _qadaCounts = MutableStateFlow(loadQada())
    val qadaCounts: StateFlow<Map<Prayer, Int>> = _qadaCounts.asStateFlow()

    private val _todayLog = MutableStateFlow(loadDayLog(LocalDate.now()))
    val todayLog: StateFlow<Map<Prayer, PrayerTrackStatus>> = _todayLog.asStateFlow()

    private fun loadSettings(): AppSettings {
        val configs = Prayer.fivePrayers.associateWith { p ->
            val key = p.name.lowercase()
            val default = AppSettings.defaultPrayerConfigs()[p] ?: PrayerAlertConfig()
            val soundName = prefs.getString("p_${key}_sound", default.soundType.name)
            val soundType = runCatching { PrayerSoundType.valueOf(soundName ?: "") }
                .getOrDefault(default.soundType)
            PrayerAlertConfig(
                enabled = prefs.getBoolean("p_${key}_enabled", default.enabled),
                soundType = soundType,
                customAudioUri = prefs.getString("p_${key}_uri", null),
                customAudioName = prefs.getString("p_${key}_uri_name", null),
                preAdhanMinutes = prefs.getInt("p_${key}_pre", default.preAdhanMinutes),
                iqamaMinutes = prefs.getInt("p_${key}_iqama_min", default.iqamaMinutes),
                iqamaEnabled = prefs.getBoolean("p_${key}_iqama_on", default.iqamaEnabled),
                manualOffsetMinutes = prefs.getInt("p_${key}_offset", 0)
            )
        }

        val firstSound = runCatching {
            PrayerSoundType.valueOf(
                prefs.getString("first_fajr_sound", PrayerSoundType.FAJR_FIRST_SOFT.name) ?: ""
            )
        }.getOrDefault(PrayerSoundType.FAJR_FIRST_SOFT)

        val themeMode = runCatching {
            ThemeModeOption.valueOf(
                prefs.getString("theme_mode", ThemeModeOption.DARK.name) ?: ""
            )
        }.getOrDefault(ThemeModeOption.DARK)

        val defaultSunnah = setOf(
            SunnahReminderType.FRIDAY_KAHF.name,
            SunnahReminderType.WHITE_DAYS.name,
            SunnahReminderType.ASHURA_ARAFAH.name
        )
        val sunnahSet = (prefs.getStringSet("sunnah_enabled", defaultSunnah) ?: defaultSunnah)
            .mapNotNull { runCatching { SunnahReminderType.valueOf(it) }.getOrNull() }
            .toSet()

        return AppSettings(
            selectedCityId = prefs.getString("city_id", "tripoli") ?: "tripoli",
            firstFajrEnabled = prefs.getBoolean("first_fajr_enabled", true),
            firstFajrOffsetMinutes = prefs.getInt("first_fajr_offset", 20).coerceIn(5, 60),
            firstFajrSoundType = firstSound,
            firstFajrCustomUri = prefs.getString("first_fajr_uri", null),
            firstFajrCustomName = prefs.getString("first_fajr_uri_name", null),
            prayerConfigs = configs,
            autoSilentEnabled = prefs.getBoolean("auto_silent_enabled", false),
            autoSilentDurationMinutes = prefs.getInt("auto_silent_duration", 20).coerceIn(5, 60),
            hijriOffsetDays = prefs.getInt("hijri_offset", 0).coerceIn(-2, 2),
            use24HourFormat = prefs.getBoolean("use_24h", true),
            ongoingNotificationEnabled = prefs.getBoolean("ongoing_notif", true),
            liveUpdatesEnabled = prefs.getBoolean("live_updates", true),
            smartCallQuietEnabled = prefs.getBoolean("smart_call_quiet", true),
            flipToMuteEnabled = prefs.getBoolean("flip_to_mute", true),
            themeMode = themeMode,
            dynamicColorEnabled = prefs.getBoolean("dynamic_color", false),
            enabledSunnahReminders = sunnahSet,
            useArabicDigits = prefs.getBoolean("arabic_digits", false)
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        saveSettings(next)
        _settings.value = next
    }

    private fun saveSettings(s: AppSettings) {
        val editor = prefs.edit()
        editor.putString("city_id", s.selectedCityId)
        editor.putBoolean("first_fajr_enabled", s.firstFajrEnabled)
        editor.putInt("first_fajr_offset", s.firstFajrOffsetMinutes.coerceIn(5, 60))
        editor.putString("first_fajr_sound", s.firstFajrSoundType.name)
        editor.putString("first_fajr_uri", s.firstFajrCustomUri)
        editor.putString("first_fajr_uri_name", s.firstFajrCustomName)
        editor.putBoolean("auto_silent_enabled", s.autoSilentEnabled)
        editor.putInt("auto_silent_duration", s.autoSilentDurationMinutes.coerceIn(5, 60))
        editor.putInt("hijri_offset", s.hijriOffsetDays.coerceIn(-2, 2))
        editor.putBoolean("use_24h", s.use24HourFormat)
        editor.putBoolean("ongoing_notif", s.ongoingNotificationEnabled)
        editor.putBoolean("live_updates", s.liveUpdatesEnabled)
        editor.putBoolean("smart_call_quiet", s.smartCallQuietEnabled)
        editor.putBoolean("flip_to_mute", s.flipToMuteEnabled)
        editor.putString("theme_mode", s.themeMode.name)
        editor.putBoolean("dynamic_color", s.dynamicColorEnabled)
        editor.putStringSet("sunnah_enabled", s.enabledSunnahReminders.map { it.name }.toSet())
        editor.putBoolean("arabic_digits", s.useArabicDigits)

        for (p in Prayer.fivePrayers) {
            val c = s.configFor(p)
            val key = p.name.lowercase()
            editor.putBoolean("p_${key}_enabled", c.enabled)
            editor.putString("p_${key}_sound", c.soundType.name)
            editor.putString("p_${key}_uri", c.customAudioUri)
            editor.putString("p_${key}_uri_name", c.customAudioName)
            editor.putInt("p_${key}_pre", c.preAdhanMinutes)
            editor.putInt("p_${key}_iqama_min", c.iqamaMinutes)
            editor.putBoolean("p_${key}_iqama_on", c.iqamaEnabled)
            editor.putInt("p_${key}_offset", c.manualOffsetMinutes)
        }
        editor.apply()
    }

    fun getCurrentSettings(): AppSettings = loadSettings()

    // --- Adhkar Favorites ---
    private fun loadFavorites(): Set<String> =
        prefs.getStringSet("dhikr_favs", emptySet())?.toSet() ?: emptySet()

    fun toggleFavoriteDhikr(id: String) {
        val current = _favoriteDhikrIds.value.toMutableSet()
        if (!current.add(id)) current.remove(id)
        prefs.edit().putStringSet("dhikr_favs", current).apply()
        _favoriteDhikrIds.value = current
    }

    // --- Qada (قضاء الفوائت) ---
    private fun loadQada(): Map<Prayer, Int> =
        Prayer.fivePrayers.associateWith { p -> prefs.getInt("qada_${p.name}", 0).coerceAtLeast(0) }

    fun adjustQada(prayer: Prayer, delta: Int) {
        val current = _qadaCounts.value.toMutableMap()
        val nextVal = ((current[prayer] ?: 0) + delta).coerceAtLeast(0)
        current[prayer] = nextVal
        prefs.edit().putInt("qada_${prayer.name}", nextVal).apply()
        _qadaCounts.value = current
    }

    // --- Daily Prayer Log ---
    fun loadDayLog(date: LocalDate): Map<Prayer, PrayerTrackStatus> {
        val prefix = "log_${date}_"
        return Prayer.fivePrayers.associateWith { p ->
            val raw = prefs.getString("$prefix${p.name}", PrayerTrackStatus.NONE.name)
            runCatching { PrayerTrackStatus.valueOf(raw ?: "") }.getOrDefault(PrayerTrackStatus.NONE)
        }
    }

    fun refreshTodayLog() {
        _todayLog.value = loadDayLog(LocalDate.now())
    }

    fun setPrayerStatus(date: LocalDate, prayer: Prayer, status: PrayerTrackStatus) {
        val key = "log_${date}_${prayer.name}"
        prefs.edit().putString(key, status.name).apply()
        if (date == LocalDate.now()) {
            val next = _todayLog.value.toMutableMap()
            next[prayer] = status
            _todayLog.value = next
        }
    }

    // --- Saved previous ringer mode for Auto Silent restore ---
    fun savePreviousRingerMode(mode: Int) {
        prefs.edit().putInt("saved_ringer_mode", mode).apply()
    }

    fun consumePreviousRingerMode(): Int? {
        if (!prefs.contains("saved_ringer_mode")) return null
        val mode = prefs.getInt("saved_ringer_mode", -1)
        prefs.edit().remove("saved_ringer_mode").apply()
        return if (mode >= 0) mode else null
    }

    companion object {
        private const val PREFS_NAME = "nidaa_prefs"
    }
}
