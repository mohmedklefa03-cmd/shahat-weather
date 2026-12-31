package ly.nidaa.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ly.nidaa.app.data.model.ThemeModeOption

object NidaaColors {
    val EmeraldDeep = Color(0xFF071D1A)
    val EmeraldSurface = Color(0xFF0C2A25)
    val EmeraldCard = Color(0xFF10332D)
    val EmeraldElevated = Color(0xFF17443C)
    val EmeraldMist = Color(0xFF98B5AF)

    val Gold = Color(0xFFE7C278)
    val GoldBright = Color(0xFFF5D89B)
    val GoldDim = Color(0xFFB3914F)
    val Cream = Color(0xFFF6EFE0)
    val SoftWhite = Color(0xFFE4ECE9)

    val LightBackground = Color(0xFFF4F6F4)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE4ECE9)
    val LightText = Color(0xFF0B2521)
    val LightMuted = Color(0xFF4F6B65)
    val LightGoldAccent = Color(0xFF9E7221)

    val AlertGreen = Color(0xFF5AD2A4)
    val AlertAmber = Color(0xFFF0B45B)
    val AlertRed = Color(0xFFE87A7A)
}

private val NidaaDarkScheme = darkColorScheme(
    primary = NidaaColors.Gold,
    onPrimary = NidaaColors.EmeraldDeep,
    primaryContainer = Color(0xFF2B3F2E),
    onPrimaryContainer = NidaaColors.GoldBright,
    secondary = Color(0xFF6BBAA7),
    onSecondary = NidaaColors.EmeraldDeep,
    secondaryContainer = NidaaColors.EmeraldElevated,
    onSecondaryContainer = NidaaColors.SoftWhite,
    tertiary = NidaaColors.GoldBright,
    background = NidaaColors.EmeraldDeep,
    onBackground = NidaaColors.Cream,
    surface = NidaaColors.EmeraldSurface,
    onSurface = NidaaColors.Cream,
    surfaceVariant = NidaaColors.EmeraldCard,
    onSurfaceVariant = NidaaColors.EmeraldMist,
    outline = Color(0x33E7C278),
    outlineVariant = Color(0x1FFFFFFF)
)

private val NidaaLightScheme = lightColorScheme(
    primary = NidaaColors.LightGoldAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF5E6C4),
    onPrimaryContainer = Color(0xFF422C00),
    secondary = Color(0xFF145E52),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EBE6),
    onSecondaryContainer = Color(0xFF062C25),
    background = NidaaColors.LightBackground,
    onBackground = NidaaColors.LightText,
    surface = NidaaColors.LightSurface,
    onSurface = NidaaColors.LightText,
    surfaceVariant = NidaaColors.LightSurfaceVariant,
    onSurfaceVariant = NidaaColors.LightMuted,
    outline = Color(0x339E7221),
    outlineVariant = Color(0x1F0B2521)
)

private val NidaaTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

private val NidaaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NidaaTheme(
    themeMode: ThemeModeOption = ThemeModeOption.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.DARK -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> NidaaDarkScheme
        else -> NidaaLightScheme
    }

    // Force authentic Arabic RTL layout across the entire app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NidaaTypography,
            shapes = NidaaShapes,
            content = content
        )
    }
}
