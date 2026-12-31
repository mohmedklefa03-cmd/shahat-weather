package ly.nidaa.app.data.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class LibyaRegion(val arabicName: String) {
    TRIPOLI_WEST("طرابلس والغرب"),
    WESTERN_MOUNTAIN("الجبل الغربي"),
    BENGHAZI_EAST("بنغازي والشرق"),
    GREEN_MOUNTAIN("الجبل الأخضر"),
    CENTRAL("الوسطى"),
    OASES("الواحات"),
    AL_JUFRA("الجفرة"),
    SOUTH_FEZZAN("الجنوب وفزان")
}

data class LibyanCity(
    val id: String,
    val nameAr: String,
    val region: LibyaRegion,
    val latitude: Double,
    val longitude: Double
)

enum class Prayer(val arabicName: String, val isFard: Boolean = true) {
    FAJR("الفجر"),
    SUNRISE("الشروق", isFard = false),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء");

    fun displayNameFor(date: LocalDate): String =
        if (this == DHUHR && date.dayOfWeek == DayOfWeek.FRIDAY) "الجمعة" else arabicName

    companion object {
        val fivePrayers: List<Prayer> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
    }
}

enum class PrayerSoundType(val arabicName: String) {
    ADHAN_CLASSIC("صوت الأذان"),
    FAJR_FIRST_SOFT("نداء الفجر الأول"),
    TAKBIR("تكبير"),
    SOFT_CHIME("نغمة هادئة"),
    SYSTEM_ALARM("نغمة النظام"),
    VIBRATE_ONLY("اهتزاز فقط"),
    SILENT("صامت"),
    CUSTOM_URI("ملف صوتي من الهاتف")
}

enum class IqamaAlertMode(val arabicName: String) {
    SOFT_SOUND("صوت خفيف"),
    VIBRATE("اهتزاز فقط"),
    SILENT("صامت")
}

enum class AutoSilentTrigger(val arabicName: String) {
    AT_ADHAN("عند الأذان"),
    AT_IQAMA("عند الإقامة")
}

enum class ThemeModeOption(val arabicName: String) {
    DARK("الداكن (الزمردي)"),
    LIGHT("النهاري"),
    SYSTEM("حسب النظام")
}

enum class AdhkarCategory(val arabicName: String, val subtitle: String) {
    MORNING("أذكار الصباح", "من طلوع الفجر حتى الظهر"),
    EVENING("أذكار المساء", "من بعد العصر حتى الليل"),
    AFTER_PRAYER("بعد الصلاة", "أذكار ختام الصلوات المفروضة"),
    SLEEP("أذكار النوم", "حصن السكينة قبل المنام"),
    MISC("أذكار متنوعة", "أدعية اليوم والليلة")
}

data class DhikrItem(
    val id: String,
    val category: AdhkarCategory,
    val text: String,
    val benefit: String,
    val targetCount: Int,
    val reference: String
)

enum class SunnahReminderType(val arabicName: String, val description: String) {
    FRIDAY_KAHF("سورة الكهف", "تذكير صباح يوم الجمعة"),
    QIYAM_AL_LAYL("قيام الليل", "تذكير في الثلث الأخير من الليل"),
    MON_THU_FAST("صيام الإثنين والخميس", "تذكير مساء الأحد والأربعاء"),
    WHITE_DAYS("الأيام البيض", "13 و14 و15 من كل شهر هجري"),
    ASHURA_ARAFAH("عاشوراء وعرفة", "تذكير قبل 10 محرم و9 ذو الحجة")
}

data class PrayerAlertConfig(
    val enabled: Boolean = true,
    val soundType: PrayerSoundType = PrayerSoundType.ADHAN_CLASSIC,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val preAdhanMinutes: Int = 0,
    val iqamaMinutes: Int = 15,
    val iqamaEnabled: Boolean = false,
    val iqamaAlertMode: IqamaAlertMode = IqamaAlertMode.SOFT_SOUND,
    val manualOffsetMinutes: Int = 0
)

data class DayPrayerTimes(
    val date: LocalDate,
    val fajrFirstAdhan: LocalDateTime,
    val fajr: LocalDateTime,
    val sunrise: LocalDateTime,
    val dhuhr: LocalDateTime,
    val asr: LocalDateTime,
    val maghrib: LocalDateTime,
    val isha: LocalDateTime
) {
    fun timeOf(prayer: Prayer): LocalDateTime = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    /**
     * Islamic Midnight (منتصف الليل الشرعي): exact midpoint between Maghrib and next Fajr.
     */
    val islamicMidnight: LocalDateTime
        get() {
            val nextFajr = fajr.plusDays(1)
            val nightMinutes = Duration.between(maghrib, nextFajr).toMinutes()
            return maghrib.plusMinutes(nightMinutes / 2L)
        }

    /**
     * Last Third of the Night (ثلث الليل الأخير): Maghrib + 2/3 of the night duration until next Fajr.
     */
    val lastThirdOfNight: LocalDateTime
        get() {
            val nextFajr = fajr.plusDays(1)
            val nightMinutes = Duration.between(maghrib, nextFajr).toMinutes()
            return maghrib.plusMinutes((nightMinutes * 2L) / 3L)
        }

    fun iqamaTimeOf(prayer: Prayer, settings: AppSettings): LocalDateTime? {
        if (!prayer.isFard) return null
        if (prayer == Prayer.DHUHR && date.dayOfWeek == DayOfWeek.FRIDAY && settings.skipFridayIqama) {
            return null
        }
        val offset = settings.configFor(prayer).iqamaMinutes.coerceIn(5, 45).toLong()
        return timeOf(prayer).plusMinutes(offset)
    }
}

data class NextPrayerState(
    val prayer: Prayer,
    val targetTime: LocalDateTime,
    val previousTime: LocalDateTime,
    val isTomorrow: Boolean,
    val label: String,
    val remainingMillis: Long,
    val progressFraction: Float
)

data class ActiveIqamaState(
    val prayer: Prayer,
    val label: String,
    val adhanTime: LocalDateTime,
    val iqamaTime: LocalDateTime,
    val remainingMillis: Long,
    val progressFraction: Float
)

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthNameAr: String
        get() = HIJRI_MONTHS.getOrElse(month - 1) { "" }

    fun formatted(): String = "$day $monthNameAr $year هـ"

    companion object {
        val HIJRI_MONTHS = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
    }
}

data class IslamicOccasion(
    val title: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val hijriYear: Int,
    val gregorianDate: LocalDate,
    val daysRemaining: Long,
    val description: String
)

enum class PrayerTrackStatus(val arabicName: String) {
    NONE("غير مسجلة"),
    ON_TIME("في وقتها"),
    LATE("أُديت"),
    MISSED("فاتت")
}

data class AppSettings(
    val selectedCityId: String = "tripoli",
    val favoriteCityIds: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = false,
    val firstFajrEnabled: Boolean = true,
    val firstFajrOffsetMinutes: Int = 20,
    val firstFajrSoundType: PrayerSoundType = PrayerSoundType.FAJR_FIRST_SOFT,
    val firstFajrCustomUri: String? = null,
    val firstFajrCustomName: String? = null,
    val prayerConfigs: Map<Prayer, PrayerAlertConfig> = defaultPrayerConfigs(),
    val fridayEarlyReminderMinutes: Int = 60,
    val skipFridayIqama: Boolean = true,
    val autoSilentEnabled: Boolean = false,
    val autoSilentDurationMinutes: Int = 15,
    val autoSilentTrigger: AutoSilentTrigger = AutoSilentTrigger.AT_ADHAN,
    val hijriOffsetDays: Int = 0,
    val use24HourFormat: Boolean = true,
    val ongoingNotificationEnabled: Boolean = true,
    val liveUpdatesEnabled: Boolean = true,
    val smartCallQuietEnabled: Boolean = true,
    val flipToMuteEnabled: Boolean = true,
    val themeMode: ThemeModeOption = ThemeModeOption.DARK,
    val dynamicColorEnabled: Boolean = false,
    val enabledSunnahReminders: Set<SunnahReminderType> = setOf(
        SunnahReminderType.FRIDAY_KAHF,
        SunnahReminderType.WHITE_DAYS,
        SunnahReminderType.ASHURA_ARAFAH
    ),
    val useArabicDigits: Boolean = false,
    val adhkarFontScale: Float = 1.0f
) {
    fun configFor(prayer: Prayer): PrayerAlertConfig =
        prayerConfigs[prayer] ?: PrayerAlertConfig()

    companion object {
        fun defaultPrayerConfigs(): Map<Prayer, PrayerAlertConfig> = mapOf(
            Prayer.FAJR to PrayerAlertConfig(iqamaMinutes = 20),
            Prayer.DHUHR to PrayerAlertConfig(iqamaMinutes = 15),
            Prayer.ASR to PrayerAlertConfig(iqamaMinutes = 15),
            Prayer.MAGHRIB to PrayerAlertConfig(iqamaMinutes = 10),
            Prayer.ISHA to PrayerAlertConfig(iqamaMinutes = 15)
        )
    }
}
