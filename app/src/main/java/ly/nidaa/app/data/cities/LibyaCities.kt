package ly.nidaa.app.data.cities

import ly.nidaa.app.data.model.LibyaRegion
import ly.nidaa.app.data.model.LibyanCity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object LibyaCities {

    val all: List<LibyanCity> = listOf(
        // 1) طرابلس والغرب
        LibyanCity("tripoli", "طرابلس", LibyaRegion.TRIPOLI_WEST, 32.8872, 13.1913),
        LibyanCity("tajoura", "تاجوراء", LibyaRegion.TRIPOLI_WEST, 32.8817, 13.3506),
        LibyanCity("janzour", "جنزور", LibyaRegion.TRIPOLI_WEST, 32.8172, 13.0089),
        LibyanCity("ain_zara", "عين زارة", LibyaRegion.TRIPOLI_WEST, 32.8208, 13.2683),
        LibyanCity("qasr_bin_ghashir", "قصر بن غشير", LibyaRegion.TRIPOLI_WEST, 32.6817, 13.1753),
        LibyanCity("suq_al_jumaa", "سوق الجمعة", LibyaRegion.TRIPOLI_WEST, 32.8936, 13.2492),
        LibyanCity("zawiya", "الزاوية", LibyaRegion.TRIPOLI_WEST, 32.7571, 12.7276),
        LibyanCity("sabratha", "صبراتة", LibyaRegion.TRIPOLI_WEST, 32.7934, 12.4885),
        LibyanCity("surman", "صرمان", LibyaRegion.TRIPOLI_WEST, 32.7567, 12.5716),
        LibyanCity("zuwara", "زوارة", LibyaRegion.TRIPOLI_WEST, 32.9312, 12.0820),
        LibyanCity("ajaylat", "العجيلات", LibyaRegion.TRIPOLI_WEST, 32.7572, 12.3763),
        LibyanCity("jumayl", "الجميل", LibyaRegion.TRIPOLI_WEST, 32.8531, 12.0612),
        LibyanCity("riqdalin", "رقدالين", LibyaRegion.TRIPOLI_WEST, 32.8906, 12.0117),
        LibyanCity("zaltan", "زلطن", LibyaRegion.TRIPOLI_WEST, 32.9469, 11.8669),
        LibyanCity("aziziya", "العزيزية", LibyaRegion.TRIPOLI_WEST, 32.5319, 13.0175),
        LibyanCity("al_maya", "الماية", LibyaRegion.TRIPOLI_WEST, 32.7950, 12.8850),
        LibyanCity("tarhuna", "ترهونة", LibyaRegion.TRIPOLI_WEST, 32.4350, 13.6332),
        LibyanCity("msallata", "مسلاتة", LibyaRegion.TRIPOLI_WEST, 32.5831, 14.0419),
        LibyanCity("khoms", "الخمس", LibyaRegion.TRIPOLI_WEST, 32.6486, 14.2619),
        LibyanCity("zliten", "زليتن", LibyaRegion.TRIPOLI_WEST, 32.4674, 14.5687),
        LibyanCity("qarabulli", "القره بوللي", LibyaRegion.TRIPOLI_WEST, 32.7536, 13.7114),
        LibyanCity("al_asabaa", "الأصابعة", LibyaRegion.TRIPOLI_WEST, 32.0372, 12.8744),

        // 2) الجبل الغربي
        LibyanCity("gharyan", "غريان", LibyaRegion.WESTERN_MOUNTAIN, 32.1722, 13.0203),
        LibyanCity("yefren", "يفرن", LibyaRegion.WESTERN_MOUNTAIN, 32.0633, 12.5286),
        LibyanCity("zintan", "الزنتان", LibyaRegion.WESTERN_MOUNTAIN, 31.9316, 12.2529),
        LibyanCity("nalut", "نالوت", LibyaRegion.WESTERN_MOUNTAIN, 31.8685, 10.9812),
        LibyanCity("jadu", "جادو", LibyaRegion.WESTERN_MOUNTAIN, 31.9553, 12.0258),
        LibyanCity("kabaw", "كاباو", LibyaRegion.WESTERN_MOUNTAIN, 31.8442, 11.3397),
        LibyanCity("ryayna", "الرياينة", LibyaRegion.WESTERN_MOUNTAIN, 31.9694, 12.3578),
        LibyanCity("rujban", "الرجبان", LibyaRegion.WESTERN_MOUNTAIN, 31.9467, 12.1558),
        LibyanCity("kikla", "ككلة", LibyaRegion.WESTERN_MOUNTAIN, 32.0681, 12.6947),
        LibyanCity("qalaa", "القلعة", LibyaRegion.WESTERN_MOUNTAIN, 32.0781, 12.5872),
        LibyanCity("mizdah", "مزدة", LibyaRegion.WESTERN_MOUNTAIN, 31.4493, 12.9803),
        LibyanCity("badr", "بدر", LibyaRegion.WESTERN_MOUNTAIN, 31.9344, 11.5311),
        LibyanCity("tiji", "تيجي", LibyaRegion.WESTERN_MOUNTAIN, 32.0128, 11.3592),
        LibyanCity("al_haraba", "الحرابة", LibyaRegion.WESTERN_MOUNTAIN, 31.8706, 11.5889),
        LibyanCity("al_rihabat", "الرحيبات", LibyaRegion.WESTERN_MOUNTAIN, 31.8167, 11.8333),
        LibyanCity("shgeega", "الشقيقة", LibyaRegion.WESTERN_MOUNTAIN, 31.3478, 12.7117),
        LibyanCity("darj", "درج", LibyaRegion.WESTERN_MOUNTAIN, 30.1686, 10.4614),
        LibyanCity("ghadames", "غدامس", LibyaRegion.WESTERN_MOUNTAIN, 30.1337, 9.5007),

        // 3) بنغازي والشرق
        LibyanCity("benghazi", "بنغازي", LibyaRegion.BENGHAZI_EAST, 32.1194, 20.0868),
        LibyanCity("tocra", "توكرة", LibyaRegion.BENGHAZI_EAST, 32.5333, 20.5667),
        LibyanCity("qaminis", "قمينس", LibyaRegion.BENGHAZI_EAST, 31.6561, 20.0156),
        LibyanCity("soluq", "سلوق", LibyaRegion.BENGHAZI_EAST, 31.6682, 20.2521),
        LibyanCity("al_abyar", "الأبيار", LibyaRegion.BENGHAZI_EAST, 32.1900, 20.5967),
        LibyanCity("ajdabiya", "أجدابيا", LibyaRegion.BENGHAZI_EAST, 30.7554, 20.2263),
        LibyanCity("brega", "البريقة", LibyaRegion.BENGHAZI_EAST, 30.4062, 19.5739),
        LibyanCity("zueitina", "الزويتينة", LibyaRegion.BENGHAZI_EAST, 30.9469, 20.1233),
        LibyanCity("tobruk", "طبرق", LibyaRegion.BENGHAZI_EAST, 32.0836, 23.9764),
        LibyanCity("musaid", "امساعد", LibyaRegion.BENGHAZI_EAST, 31.5944, 25.1344),
        LibyanCity("jaghboub", "الجغبوب", LibyaRegion.BENGHAZI_EAST, 29.7425, 24.5169),
        LibyanCity("bir_al_ashhab", "بئر الأشهب", LibyaRegion.BENGHAZI_EAST, 31.8386, 24.4775),

        // 4) الجبل الأخضر
        LibyanCity("shahat", "شحات", LibyaRegion.GREEN_MOUNTAIN, 32.8278, 21.8622),
        LibyanCity("bayda", "البيضاء", LibyaRegion.GREEN_MOUNTAIN, 32.7627, 21.7551),
        LibyanCity("marj", "المرج", LibyaRegion.GREEN_MOUNTAIN, 32.4926, 20.8291),
        LibyanCity("derna", "درنة", LibyaRegion.GREEN_MOUNTAIN, 32.7670, 22.6367),
        LibyanCity("susa", "سوسة", LibyaRegion.GREEN_MOUNTAIN, 32.8997, 21.9647),
        LibyanCity("al_qubba", "القبة", LibyaRegion.GREEN_MOUNTAIN, 32.7568, 22.2411),
        LibyanCity("masah", "مسة", LibyaRegion.GREEN_MOUNTAIN, 32.7519, 21.6214),
        LibyanCity("tolmeitha", "طلميثة", LibyaRegion.GREEN_MOUNTAIN, 32.7103, 20.9486),
        LibyanCity("al_abrak", "الأبرق", LibyaRegion.GREEN_MOUNTAIN, 32.7900, 21.9956),
        LibyanCity("al_faydiya", "الفايدية", LibyaRegion.GREEN_MOUNTAIN, 32.6908, 21.9114),
        LibyanCity("slonta", "سلنطة", LibyaRegion.GREEN_MOUNTAIN, 32.5936, 21.7117),
        LibyanCity("al_quwayrah", "وردامة", LibyaRegion.GREEN_MOUNTAIN, 32.7250, 21.6820),
        LibyanCity("umm_al_rizam", "أم الرزم", LibyaRegion.GREEN_MOUNTAIN, 32.5361, 23.0056),
        LibyanCity("al_tamimi", "التميمي", LibyaRegion.GREEN_MOUNTAIN, 32.3333, 23.0500),
        LibyanCity("raas_al_hilal", "رأس الهلال", LibyaRegion.GREEN_MOUNTAIN, 32.8781, 22.1778),

        // 5) الوسطى
        LibyanCity("misrata", "مصراتة", LibyaRegion.CENTRAL, 32.3754, 15.0925),
        LibyanCity("sirte", "سرت", LibyaRegion.CENTRAL, 31.2089, 16.5887),
        LibyanCity("bani_walid", "بني وليد", LibyaRegion.CENTRAL, 31.7615, 13.9942),
        LibyanCity("tawergha", "تاورغاء", LibyaRegion.CENTRAL, 32.0125, 15.0508),
        LibyanCity("abu_grein", "أبو قرين", LibyaRegion.CENTRAL, 31.4333, 15.2333),
        LibyanCity("bin_jawad", "بن جواد", LibyaRegion.CENTRAL, 30.7931, 18.0819),
        LibyanCity("ras_lanuf", "رأس لانوف", LibyaRegion.CENTRAL, 30.5019, 18.5161),
        LibyanCity("sidra", "السدرة", LibyaRegion.CENTRAL, 30.6308, 18.3522),
        LibyanCity("al_wishka", "الوشكة", LibyaRegion.CENTRAL, 31.1167, 15.5667),
        LibyanCity("hrawa", "هراوة", LibyaRegion.CENTRAL, 31.0736, 17.2836),

        // 6) الواحات
        LibyanCity("jalu", "جالو", LibyaRegion.OASES, 29.0333, 21.5500),
        LibyanCity("awjila", "أوجلة", LibyaRegion.OASES, 29.1081, 21.2869),
        LibyanCity("ajkhira", "إجخرة", LibyaRegion.OASES, 29.2950, 21.5008),
        LibyanCity("maradah", "مرادة", LibyaRegion.OASES, 29.2225, 19.2053),
        LibyanCity("kufra", "الكفرة", LibyaRegion.OASES, 24.1333, 23.3167),
        LibyanCity("tazirbu", "تازربو", LibyaRegion.OASES, 25.6667, 21.1333),
        LibyanCity("rabyanah", "ربيانة", LibyaRegion.OASES, 24.2167, 22.0500),

        // 7) الجفرة
        LibyanCity("hun", "هون", LibyaRegion.AL_JUFRA, 29.1268, 15.9477),
        LibyanCity("waddan", "ودان", LibyaRegion.AL_JUFRA, 29.1614, 16.1390),
        LibyanCity("sokna", "سوكنة", LibyaRegion.AL_JUFRA, 29.0694, 15.7836),
        LibyanCity("zella", "زلة", LibyaRegion.AL_JUFRA, 28.5458, 17.5508),
        LibyanCity("al_fuqaha", "الفقهاء", LibyaRegion.AL_JUFRA, 27.8397, 16.3944),

        // 8) الجنوب وفزان
        LibyanCity("sabha", "سبها", LibyaRegion.SOUTH_FEZZAN, 27.0377, 14.4283),
        LibyanCity("murzuq", "مرزق", LibyaRegion.SOUTH_FEZZAN, 25.9155, 13.9184),
        LibyanCity("ubari", "أوباري", LibyaRegion.SOUTH_FEZZAN, 26.5921, 12.7751),
        LibyanCity("brack", "براك الشاطئ", LibyaRegion.SOUTH_FEZZAN, 27.5496, 14.2714),
        LibyanCity("ghat", "غات", LibyaRegion.SOUTH_FEZZAN, 24.9633, 10.1728),
        LibyanCity("al_qatroun", "القطرون", LibyaRegion.SOUTH_FEZZAN, 24.9514, 14.6486),
        LibyanCity("tragan", "تراغن", LibyaRegion.SOUTH_FEZZAN, 25.9325, 14.4167),
        LibyanCity("umm_al_aranib", "أم الأرانب", LibyaRegion.SOUTH_FEZZAN, 26.1381, 14.7458),
        LibyanCity("bint_baya", "بنت بية", LibyaRegion.SOUTH_FEZZAN, 26.6833, 13.6833),
        LibyanCity("al_ghurayfa", "الغريفة", LibyaRegion.SOUTH_FEZZAN, 26.5333, 12.9667),
        LibyanCity("al_shati_adri", "أدري الشاطئ", LibyaRegion.SOUTH_FEZZAN, 27.5167, 13.2167),
        LibyanCity("tamnahant", "تمنهنت", LibyaRegion.SOUTH_FEZZAN, 27.2356, 14.6203),
        LibyanCity("samnu", "سمنو", LibyaRegion.SOUTH_FEZZAN, 27.2833, 14.9500),
        LibyanCity("al_barkat", "البركت", LibyaRegion.SOUTH_FEZZAN, 24.9000, 10.1833),
        LibyanCity("al_awaynat", "العوينات", LibyaRegion.SOUTH_FEZZAN, 25.7833, 10.5500),
        LibyanCity("wau_al_namus", "واو الكبير", LibyaRegion.SOUTH_FEZZAN, 25.3167, 16.5833)
    )

    val defaultCity: LibyanCity = all.first()

    fun byId(id: String): LibyanCity = all.find { it.id == id } ?: defaultCity

    fun byRegion(region: LibyaRegion): List<LibyanCity> = all.filter { it.region == region }

    fun search(query: String, region: LibyaRegion? = null): List<LibyanCity> {
        val pool = if (region == null) all else byRegion(region)
        val norm = normalizeArabic(query)
        if (norm.isBlank()) return pool
        return pool.filter { city ->
            normalizeArabic(city.nameAr).contains(norm) ||
                normalizeArabic(city.region.arabicName).contains(norm)
        }
    }

    fun normalizeArabic(text: String): String {
        return text
            .trim()
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "") // remove tashkeel & tatweel
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .lowercase()
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun nearestCity(latitude: Double, longitude: Double): Pair<LibyanCity, Double> {
        var best = defaultCity
        var bestDist = Double.MAX_VALUE
        for (city in all) {
            val d = distanceKm(latitude, longitude, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return best to bestDist
    }
}
