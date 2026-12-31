package ly.nidaa.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.AutoSilentTrigger
import ly.nidaa.app.data.model.IqamaAlertMode
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerAlertConfig
import ly.nidaa.app.data.model.PrayerSoundType
import ly.nidaa.app.data.model.PrayerTrackStatus
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.data.model.ThemeModeOption
import org.json.JSONArray
import org.json.JSONObject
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
            val iqamaModeName = prefs.getString("p_${key}_iqama_mode", default.iqamaAlertMode.name)
            val iqamaMode = runCatching { IqamaAlertMode.valueOf(iqamaModeName ?: "") }
                .getOrDefault(default.iqamaAlertMode)
            PrayerAlertConfig(
                enabled = prefs.getBoolean("p_${key}_enabled", default.enabled),
                soundType = soundType,
                customAudioUri = prefs.getString("p_${key}_uri", null),
                customAudioName = prefs.getString("p_${key}_uri_name", null),
                preAdhanMinutes = prefs.getInt("p_${key}_pre", default.preAdhanMinutes),
                iqamaMinutes = prefs.getInt("p_${key}_iqama_min", default.iqamaMinutes).coerceIn(5, 45),
                iqamaEnabled = prefs.getBoolean("p_${key}_iqama_on", default.iqamaEnabled),
                iqamaAlertMode = iqamaMode,
                manualOffsetMinutes = prefs.getInt("p_${key}_offset", 0).coerceIn(-30, 30)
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

        val silentTrigger = runCatching {
            AutoSilentTrigger.valueOf(
                prefs.getString("auto_silent_trigger", AutoSilentTrigger.AT_ADHAN.name) ?: ""
            )
        }.getOrDefault(AutoSilentTrigger.AT_ADHAN)

        val defaultSunnah = setOf(
            SunnahReminderType.FRIDAY_KAHF.name,
            SunnahReminderType.WHITE_DAYS.name,
            SunnahReminderType.ASHURA_ARAFAH.name
        )
        val sunnahSet = (prefs.getStringSet("sunnah_enabled", defaultSunnah) ?: defaultSunnah)
            .mapNotNull { runCatching { SunnahReminderType.valueOf(it) }.getOrNull() }
            .toSet()

        val favCities = prefs.getStringSet("fav_cities", emptySet())?.toSet() ?: emptySet()

        return AppSettings(
            selectedCityId = prefs.getString("city_id", "tripoli") ?: "tripoli",
            favoriteCityIds = favCities,
            onboardingCompleted = prefs.getBoolean("onboarding_done", false),
            firstFajrEnabled = prefs.getBoolean("first_fajr_enabled", true),
            firstFajrOffsetMinutes = prefs.getInt("first_fajr_offset", 20).coerceIn(5, 60),
            firstFajrSoundType = firstSound,
            firstFajrCustomUri = prefs.getString("first_fajr_uri", null),
            firstFajrCustomName = prefs.getString("first_fajr_uri_name", null),
            prayerConfigs = configs,
            fridayEarlyReminderMinutes = prefs.getInt("friday_early_min", 60).coerceIn(0, 120),
            skipFridayIqama = prefs.getBoolean("skip_friday_iqama", true),
            autoSilentEnabled = prefs.getBoolean("auto_silent_enabled", false),
            autoSilentDurationMinutes = prefs.getInt("auto_silent_duration", 15).coerceIn(5, 45),
            autoSilentTrigger = silentTrigger,
            hijriOffsetDays = prefs.getInt("hijri_offset", 0).coerceIn(-2, 2),
            use24HourFormat = prefs.getBoolean("use_24h", true),
            ongoingNotificationEnabled = prefs.getBoolean("ongoing_notif", true),
            liveUpdatesEnabled = prefs.getBoolean("live_updates", true),
            smartCallQuietEnabled = prefs.getBoolean("smart_call_quiet", true),
            flipToMuteEnabled = prefs.getBoolean("flip_to_mute", true),
            themeMode = themeMode,
            dynamicColorEnabled = prefs.getBoolean("dynamic_color", false),
            enabledSunnahReminders = sunnahSet,
            useArabicDigits = prefs.getBoolean("arabic_digits", false),
            adhkarFontScale = prefs.getFloat("adhkar_font_scale", 1.0f).coerceIn(0.9f, 1.6f)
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
        editor.putStringSet("fav_cities", s.favoriteCityIds)
        editor.putBoolean("onboarding_done", s.onboardingCompleted)
        editor.putBoolean("first_fajr_enabled", s.firstFajrEnabled)
        editor.putInt("first_fajr_offset", s.firstFajrOffsetMinutes.coerceIn(5, 60))
        editor.putString("first_fajr_sound", s.firstFajrSoundType.name)
        editor.putString("first_fajr_uri", s.firstFajrCustomUri)
        editor.putString("first_fajr_uri_name", s.firstFajrCustomName)
        editor.putInt("friday_early_min", s.fridayEarlyReminderMinutes.coerceIn(0, 120))
        editor.putBoolean("skip_friday_iqama", s.skipFridayIqama)
        editor.putBoolean("auto_silent_enabled", s.autoSilentEnabled)
        editor.putInt("auto_silent_duration", s.autoSilentDurationMinutes.coerceIn(5, 45))
        editor.putString("auto_silent_trigger", s.autoSilentTrigger.name)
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
        editor.putFloat("adhkar_font_scale", s.adhkarFontScale.coerceIn(0.9f, 1.6f))

        for (p in Prayer.fivePrayers) {
            val c = s.configFor(p)
            val key = p.name.lowercase()
            editor.putBoolean("p_${key}_enabled", c.enabled)
            editor.putString("p_${key}_sound", c.soundType.name)
            editor.putString("p_${key}_uri", c.customAudioUri)
            editor.putString("p_${key}_uri_name", c.customAudioName)
            editor.putInt("p_${key}_pre", c.preAdhanMinutes)
            editor.putInt("p_${key}_iqama_min", c.iqamaMinutes.coerceIn(5, 45))
            editor.putBoolean("p_${key}_iqama_on", c.iqamaEnabled)
            editor.putString("p_${key}_iqama_mode", c.iqamaAlertMode.name)
            editor.putInt("p_${key}_offset", c.manualOffsetMinutes.coerceIn(-30, 30))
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

    // --- Saved previous ringer mode & active window for Auto Silent restore ---
    fun saveAutoSilentSession(previousRingerMode: Int, activeUntilEpochMs: Long) {
        prefs.edit()
            .putInt("saved_ringer_mode", previousRingerMode)
            .putLong("auto_silent_until_ms", activeUntilEpochMs)
            .apply()
    }

    fun consumePreviousRingerMode(): Int? {
        if (!prefs.contains("saved_ringer_mode")) {
            prefs.edit().remove("auto_silent_until_ms").apply()
            return null
        }
        val mode = prefs.getInt("saved_ringer_mode", -1)
        prefs.edit()
            .remove("saved_ringer_mode")
            .remove("auto_silent_until_ms")
            .apply()
        return if (mode >= 0) mode else null
    }

    fun isAutoSilentCurrentlyActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val until = prefs.getLong("auto_silent_until_ms", 0L)
        return until > nowEpochMs
    }

    fun autoSilentUntilEpochMs(): Long = prefs.getLong("auto_silent_until_ms", 0L)

    // --- Local Offline JSON Backup & Restore ---
    fun exportBackupJson(): String {
        return BackupCodec.encode(
            settings = getCurrentSettings(),
            favoriteDhikrIds = _favoriteDhikrIds.value,
            qadaCounts = _qadaCounts.value
        )
    }

    fun importBackupJson(jsonString: String): Boolean {
        val parsed = BackupCodec.decode(jsonString) ?: return false
        saveSettings(parsed.settings.copy(onboardingCompleted = true))
        _settings.value = parsed.settings.copy(onboardingCompleted = true)

        prefs.edit().putStringSet("dhikr_favs", parsed.favoriteDhikrIds).apply()
        _favoriteDhikrIds.value = parsed.favoriteDhikrIds

        val qadaEditor = prefs.edit()
        for (p in Prayer.fivePrayers) {
            qadaEditor.putInt("qada_${p.name}", (parsed.qadaCounts[p] ?: 0).coerceAtLeast(0))
        }
        qadaEditor.apply()
        _qadaCounts.value = loadQada()
        return true
    }

    companion object {
        private const val PREFS_NAME = "nidaa_prefs"
    }
}

data class NidaaBackupPayload(
    val settings: AppSettings,
    val favoriteDhikrIds: Set<String>,
    val qadaCounts: Map<Prayer, Int>
)

object BackupCodec {
    fun encode(
        settings: AppSettings,
        favoriteDhikrIds: Set<String>,
        qadaCounts: Map<Prayer, Int>
    ): String {
        val root = JSONObject()
        root.put("app", "ly.nidaa.app")
        root.put("schemaVersion", 1)

        val s = JSONObject()
        s.put("selectedCityId", settings.selectedCityId)
        s.put("favoriteCityIds", JSONArray(settings.favoriteCityIds.toList()))
        s.put("firstFajrEnabled", settings.firstFajrEnabled)
        s.put("firstFajrOffsetMinutes", settings.firstFajrOffsetMinutes)
        s.put("firstFajrSoundType", settings.firstFajrSoundType.name)
        s.put("fridayEarlyReminderMinutes", settings.fridayEarlyReminderMinutes)
        s.put("skipFridayIqama", settings.skipFridayIqama)
        s.put("autoSilentEnabled", settings.autoSilentEnabled)
        s.put("autoSilentDurationMinutes", settings.autoSilentDurationMinutes)
        s.put("autoSilentTrigger", settings.autoSilentTrigger.name)
        s.put("hijriOffsetDays", settings.hijriOffsetDays)
        s.put("use24HourFormat", settings.use24HourFormat)
        s.put("ongoingNotificationEnabled", settings.ongoingNotificationEnabled)
        s.put("liveUpdatesEnabled", settings.liveUpdatesEnabled)
        s.put("smartCallQuietEnabled", settings.smartCallQuietEnabled)
        s.put("flipToMuteEnabled", settings.flipToMuteEnabled)
        s.put("themeMode", settings.themeMode.name)
        s.put("dynamicColorEnabled", settings.dynamicColorEnabled)
        s.put("enabledSunnahReminders", JSONArray(settings.enabledSunnahReminders.map { it.name }))
        s.put("useArabicDigits", settings.useArabicDigits)
        s.put("adhkarFontScale", settings.adhkarFontScale.toDouble())

        val prayersObj = JSONObject()
        for (p in Prayer.fivePrayers) {
            val c = settings.configFor(p)
            val po = JSONObject()
            po.put("enabled", c.enabled)
            po.put("soundType", c.soundType.name)
            po.put("preAdhanMinutes", c.preAdhanMinutes)
            po.put("iqamaMinutes", c.iqamaMinutes)
            po.put("iqamaEnabled", c.iqamaEnabled)
            po.put("iqamaAlertMode", c.iqamaAlertMode.name)
            po.put("manualOffsetMinutes", c.manualOffsetMinutes)
            prayersObj.put(p.name, po)
        }
        s.put("prayerConfigs", prayersObj)
        root.put("settings", s)

        root.put("favoriteDhikrIds", JSONArray(favoriteDhikrIds.toList()))

        val qadaObj = JSONObject()
        for (p in Prayer.fivePrayers) {
            qadaObj.put(p.name, qadaCounts[p] ?: 0)
        }
        root.put("qadaCounts", qadaObj)

        return root.toString(2)
    }

    fun decode(jsonString: String): NidaaBackupPayload? = runCatching {
        val root = JSONObject(jsonString)
        if (root.optString("app") != "ly.nidaa.app") return null
        val s = root.getJSONObject("settings")

        val favCities = mutableSetOf<String>()
        s.optJSONArray("favoriteCityIds")?.let { arr ->
            for (i in 0 until arr.length()) favCities += arr.getString(i)
        }

        val sunnah = mutableSetOf<SunnahReminderType>()
        s.optJSONArray("enabledSunnahReminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                runCatching { SunnahReminderType.valueOf(arr.getString(i)) }.getOrNull()?.let { sunnah += it }
            }
        }

        val prayersJson = s.optJSONObject("prayerConfigs")
        val configs = Prayer.fivePrayers.associateWith { p ->
            val def = AppSettings.defaultPrayerConfigs()[p] ?: PrayerAlertConfig()
            val po = prayersJson?.optJSONObject(p.name)
            if (po == null) def else PrayerAlertConfig(
                enabled = po.optBoolean("enabled", def.enabled),
                soundType = runCatching { PrayerSoundType.valueOf(po.optString("soundType", def.soundType.name)) }
                    .getOrDefault(def.soundType),
                preAdhanMinutes = po.optInt("preAdhanMinutes", def.preAdhanMinutes).coerceIn(0, 60),
                iqamaMinutes = po.optInt("iqamaMinutes", def.iqamaMinutes).coerceIn(5, 45),
                iqamaEnabled = po.optBoolean("iqamaEnabled", def.iqamaEnabled),
                iqamaAlertMode = runCatching { IqamaAlertMode.valueOf(po.optString("iqamaAlertMode", def.iqamaAlertMode.name)) }
                    .getOrDefault(def.iqamaAlertMode),
                manualOffsetMinutes = po.optInt("manualOffsetMinutes", 0).coerceIn(-30, 30)
            )
        }

        val settings = AppSettings(
            selectedCityId = s.optString("selectedCityId", "tripoli"),
            favoriteCityIds = favCities,
            onboardingCompleted = true,
            firstFajrEnabled = s.optBoolean("firstFajrEnabled", true),
            firstFajrOffsetMinutes = s.optInt("firstFajrOffsetMinutes", 20).coerceIn(5, 60),
            firstFajrSoundType = runCatching { PrayerSoundType.valueOf(s.optString("firstFajrSoundType")) }
                .getOrDefault(PrayerSoundType.FAJR_FIRST_SOFT),
            prayerConfigs = configs,
            fridayEarlyReminderMinutes = s.optInt("fridayEarlyReminderMinutes", 60).coerceIn(0, 120),
            skipFridayIqama = s.optBoolean("skipFridayIqama", true),
            autoSilentEnabled = s.optBoolean("autoSilentEnabled", false),
            autoSilentDurationMinutes = s.optInt("autoSilentDurationMinutes", 15).coerceIn(5, 45),
            autoSilentTrigger = runCatching { AutoSilentTrigger.valueOf(s.optString("autoSilentTrigger")) }
                .getOrDefault(AutoSilentTrigger.AT_ADHAN),
            hijriOffsetDays = s.optInt("hijriOffsetDays", 0).coerceIn(-2, 2),
            use24HourFormat = s.optBoolean("use24HourFormat", true),
            ongoingNotificationEnabled = s.optBoolean("ongoingNotificationEnabled", true),
            liveUpdatesEnabled = s.optBoolean("liveUpdatesEnabled", true),
            smartCallQuietEnabled = s.optBoolean("smartCallQuietEnabled", true),
            flipToMuteEnabled = s.optBoolean("flipToMuteEnabled", true),
            themeMode = runCatching { ThemeModeOption.valueOf(s.optString("themeMode")) }
                .getOrDefault(ThemeModeOption.DARK),
            dynamicColorEnabled = s.optBoolean("dynamicColorEnabled", false),
            enabledSunnahReminders = sunnah,
            useArabicDigits = s.optBoolean("useArabicDigits", false),
            adhkarFontScale = s.optDouble("adhkarFontScale", 1.0).toFloat().coerceIn(0.9f, 1.6f)
        )

        val favDhikrs = mutableSetOf<String>()
        root.optJSONArray("favoriteDhikrIds")?.let { arr ->
            for (i in 0 until arr.length()) favDhikrs += arr.getString(i)
        }

        val qadaJson = root.optJSONObject("qadaCounts")
        val qada = Prayer.fivePrayers.associateWith { p ->
            (qadaJson?.optInt(p.name, 0) ?: 0).coerceAtLeast(0)
        }

        NidaaBackupPayload(settings, favDhikrs, qada)
    }.getOrNull()
}
