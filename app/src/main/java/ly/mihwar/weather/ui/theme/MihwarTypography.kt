package ly.mihwar.weather.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ly.mihwar.weather.R

/**
 * Bundled offline Display font: Readex Pro (Light 300, Regular 400, Medium 500, SemiBold 600, Bold 700).
 * Hero temperatures use Light (300) with tight tracking for a sculptural, calm 2027 editorial presence.
 */
val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro_light, FontWeight.Light),
    Font(R.font.readex_pro_regular, FontWeight.Normal),
    Font(R.font.readex_pro_medium, FontWeight.Medium),
    Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold)
)

/**
 * Bundled offline Body font: IBM Plex Sans Arabic (Regular 400, Medium 500, SemiBold 600, Bold 700).
 * Used for actionable AI Weather Briefs, labels, 7-day outlook, and tabular numeric metrics.
 */
val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

/**
 * Strictly separated 2027 Editorial Hierarchy with Tabular Numerals ("tnum") on all numbers:
 * - Hero Temp (displayLarge): Readex Pro Light 92sp, tight tracking
 * - Primary Metric Values (displaySmall): Readex Pro SemiBold 28sp
 * - Section Headers (headlineSmall / titleLarge): Readex Pro Medium 18–20sp
 * - Body / AI Brief (bodyLarge): IBM Plex Sans Arabic Regular 15.5sp, airy 26sp line-height
 * - Muted Meta (labelMedium / labelSmall): IBM Plex Sans Arabic Medium 12–13sp (minimum readable floor)
 */
val MihwarTypography = Typography(
    // Sculptural Hero Temperature (e.g. 2°) — Light 300 with tight tracking
    displayLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 92.sp,
        lineHeight = 94.sp,
        letterSpacing = (-3.0).sp,
        fontFeatureSettings = "tnum"
    ),
    // Secondary Display / Model Convergence %
    displayMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    // Primary Bento Hero Values (e.g. 1.8 سم, 34 كم/س)
    displaySmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    // Screen Title
    headlineMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    // Hero Weather Condition Headline
    headlineSmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 27.sp
    ),
    // Section Headers & City Name
    titleLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    // Card / Row Primary Label
    titleMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    // Actionable AI Brief & Primary Body Copy
    bodyLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum"
    ),
    // Secondary Body Copy
    bodyMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    // Switch Chips, Pills, Tabular Numbers
    labelLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    // Muted Meta (floor 12.5sp for crisp Arabic readability)
    labelMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    // Micro Metadata & Footer Attribution (floor 12sp)
    labelSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)
