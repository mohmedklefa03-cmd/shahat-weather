package ly.mihwar.weather.data.cities

import ly.mihwar.weather.data.model.LibyanCity

/**
 * Manual privacy-first Libyan Cities database (Shahat default — NO forced GPS).
 * Cities north of 30°N automatically select ICON-EU (~6.5 km); southern cities fall back to ICON-Global.
 */
object LibyanCities {
    val all: List<LibyanCity> = listOf(
        LibyanCity("shahat", "شحات", "الجبل الأخضر", 32.8278, 21.8622, 621, isCoastal = false),
        LibyanCity("al_bayda", "البيضاء", "الجبل الأخضر", 32.7627, 21.7551, 610, isCoastal = false),
        LibyanCity("susa", "سوسة", "ساحل الجبل الأخضر", 32.8997, 21.9647, 15, isCoastal = true),
        LibyanCity("derna", "درنة", "الجبل الأخضر", 32.7670, 22.6367, 26, isCoastal = true),
        LibyanCity("al_marj", "المرج", "الجبل الأخضر", 32.4926, 20.8291, 290, isCoastal = false),
        LibyanCity("benghazi", "بنغازي", "الشرق", 32.1194, 20.0868, 13, isCoastal = true),
        LibyanCity("tobruk", "طبرق", "البطنان", 32.0836, 23.9764, 48, isCoastal = true),
        LibyanCity("misrata", "مصراتة", "الوسطى", 32.3754, 15.0925, 18, isCoastal = true),
        LibyanCity("tripoli", "طرابلس", "الغرب", 32.8872, 13.1913, 21, isCoastal = true),
        LibyanCity("sebha", "سبها", "فزان والجنوب", 27.0377, 14.4283, 430, isCoastal = false),
        LibyanCity("al_kufrah", "الكفرة", "الجنوب الشرقي", 24.1333, 23.3167, 412, isCoastal = false),
        LibyanCity("ghat", "غات", "الجنوب الغربي", 24.9633, 10.1728, 690, isCoastal = false)
    )

    val defaultCity: LibyanCity = all.first() // Shahat

    fun byId(id: String): LibyanCity = all.find { it.id == id } ?: defaultCity
}
