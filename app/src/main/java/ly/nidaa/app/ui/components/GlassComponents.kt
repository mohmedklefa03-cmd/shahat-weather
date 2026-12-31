package ly.nidaa.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ly.nidaa.app.R
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.ui.theme.NidaaColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Official geometric Vector Brand Mark (uses the exact Adaptive Icon background + foreground vectors).
 */
@Composable
fun NidaaGeometricLogo(
    size: Dp = 42.dp,
    cornerRadius: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, NidaaColors.Gold.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "شعار نداء",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    accentBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor = if (isDark) {
        if (highlighted) Color(0xEB132E29) else Color(0xDE0E2420)
    } else {
        if (highlighted) Color(0xFAFFFDF7) else Color(0xF5FFFFFF)
    }
    val borderColor = when {
        accentBorderColor != null -> accentBorderColor
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        isDark -> NidaaColors.DarkBorder // #FFFFFF 10%
        else -> NidaaColors.LightBorder // #E2E5E2
    }

    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), shape)
            .then(clickableMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Thin luminous timeline progress bar for the Hero Focus card (Prayer / Iqamah progress).
 */
@Composable
fun LuminousTimelineBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 6.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "timeline"
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val glowColor = accentColor.copy(alpha = 0.45f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + 6.dp)
    ) {
        val barH = height.toPx()
        val cy = size.height / 2f
        val top = cy - barH / 2f
        val r = CornerRadius(barH / 2f, barH / 2f)

        // Track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, top),
            size = Size(size.width, barH),
            cornerRadius = r
        )

        val fillW = (size.width * animatedProgress).coerceAtLeast(barH)
        // RTL fill starts from right edge
        val fillLeft = size.width - fillW

        // Soft luminous glow behind active progress
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(accentColor, glowColor),
                startX = fillLeft,
                endX = size.width
            ),
            topLeft = Offset(fillLeft, top - 1.5f),
            size = Size(fillW, barH + 3f),
            cornerRadius = CornerRadius((barH + 3f) / 2f, (barH + 3f) / 2f),
            alpha = 0.45f
        )

        // Crisp luminous bar
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(NidaaColors.GoldBright, accentColor),
                startX = fillLeft,
                endX = size.width
            ),
            topLeft = Offset(fillLeft, top),
            size = Size(fillW, barH),
            cornerRadius = r
        )

        // Glowing indicator dot at the leading edge
        drawCircle(
            color = Color.White,
            radius = barH * 0.65f,
            center = Offset(fillLeft + barH / 2f, cy)
        )
    }
}

@Composable
fun PillBadge(
    text: String,
    active: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    activeTextColor: Color = MaterialTheme.colorScheme.onPrimary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    val bg = if (active) activeColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val fg = if (active) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = bg,
        contentColor = fg,
        shape = shape,
        border = if (!active) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

object NidaaFormatter {
    private val fmt24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val fmt12 = DateTimeFormatter.ofPattern("hh:mm", Locale.ENGLISH)

    fun formatTime(dt: LocalDateTime, settings: AppSettings): String {
        val raw = if (settings.use24HourFormat) {
            dt.format(fmt24)
        } else {
            val suffix = if (dt.hour < 12) "ص" else "م"
            "${dt.format(fmt12)} $suffix"
        }
        return if (settings.useArabicDigits) toArabicDigits(raw) else raw
    }

    fun formatCountdown(remainingMillis: Long, useArabicDigits: Boolean): String {
        val totalSec = (remainingMillis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        val raw = String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
        return if (useArabicDigits) toArabicDigits(raw) else raw
    }

    fun formatShortCountdown(remainingMillis: Long, useArabicDigits: Boolean): String {
        val totalSec = (remainingMillis / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        val raw = String.format(Locale.ENGLISH, "%02d:%02d", m, s)
        return if (useArabicDigits) toArabicDigits(raw) else raw
    }

    fun toArabicDigits(input: String): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
            }
        }
    }
}
