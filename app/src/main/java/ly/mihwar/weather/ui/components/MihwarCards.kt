package ly.mihwar.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.ui.theme.LocalMoodPalette
import ly.mihwar.weather.ui.theme.MihwarColors

/**
 * 2027 Editorial Tonal Surface (Eliminates "Box Soup"):
 * - Default state is BORDERLESS, relying on tonal depth (#CC0B141E / #D90B141E) & negative space.
 * - Expanded/Active state shifts smoothly into #E60C342F with a delicate mood-accent hairline border.
 */
@Composable
fun MihwarTonalSurface(
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val moodPalette = LocalMoodPalette.current
    val shape = RoundedCornerShape(cornerRadius)

    val surfaceColor by animateColorAsState(
        targetValue = if (expanded) MihwarColors.ExpandedCardSurface else MihwarColors.adaptiveCardSurface,
        animationSpec = tween(260),
        label = "tonalSurface"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) moodPalette.accent.copy(alpha = 0.72f) else Color.Transparent,
        animationSpec = tween(260),
        label = "tonalBorder"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(surfaceColor)
            .then(
                if (expanded) Modifier.border(BorderStroke(1.dp, borderColor), shape)
                else Modifier
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun MihwarHairline(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.6.dp,
        color = Color(0x18FFFFFF)
    )
}

/**
 * Sculptural Living AI Orb — designed to overlap the top-center of the borderless AI Brief surface.
 * Features a slow-breathing outer atmospheric bloom, subtle orbiting shimmer arc, and luminous core.
 */
@Composable
fun SculpturalAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    reducedMotion: Boolean = false
) {
    val moodPalette = LocalMoodPalette.current
    val pulse: Float
    val orbitDeg: Float
    if (reducedMotion) {
        pulse = 1.0f
        orbitDeg = 35f
    } else {
        val infinite = rememberInfiniteTransition(label = "sculpturalOrb")
        val animPulse by infinite.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbBreath"
        )
        val animOrbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbOrbit"
        )
        pulse = animPulse
        orbitDeg = animOrbit
    }

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f

        // 1) Breathing atmospheric bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    moodPalette.accent.copy(alpha = 0.42f),
                    MihwarColors.SeafoamMint.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = center,
                radius = r * pulse
            ),
            radius = r * pulse,
            center = center
        )

        // 2) Subtle orbiting crescent shimmer ring
        rotate(degrees = orbitDeg, pivot = center) {
            val arcR = r * 0.68f
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        moodPalette.accent.copy(alpha = 0.78f),
                        Color.White.copy(alpha = 0.9f),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - arcR, center.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }

        // 3) Sculptural glass sphere core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    moodPalette.accent.copy(alpha = 0.84f),
                    MihwarColors.EmeraldTeal.copy(alpha = 0.85f),
                    MihwarColors.EmeraldDark
                ),
                center = Offset(center.x - r * 0.14f, center.y - r * 0.16f),
                radius = r * 0.60f
            ),
            radius = r * 0.48f,
            center = center
        )
    }
}

enum class MihwarTab(val labelAr: String, val icon: ImageVector) {
    HOME("الطقس", Icons.Rounded.WbCloudy),
    MODELS("النماذج", Icons.Rounded.AutoGraph),
    MAP("الخريطة", Icons.Rounded.Map)
}

/**
 * 3-Tab Floating Pill Bottom Navigation resting over a smooth bottom fade scrim so scrolling
 * content never collides visually with the pill on shorter Android 10/11 viewports.
 */
@Composable
fun FloatingPillBottomNavWithScrim(
    selectedTab: MihwarTab,
    onSelectTab: (MihwarTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val moodPalette = LocalMoodPalette.current
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.42f to MihwarColors.BaseBackground.copy(alpha = 0.82f),
                        1.0f to MihwarColors.BaseBackground.copy(alpha = 0.98f)
                    )
                )
            )
            .navigationBarsPadding()
            .padding(top = 24.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = Color(0xF00B141E),
            border = BorderStroke(0.8.dp, Color(0x22FFFFFF)),
            shadowElevation = 18.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MihwarTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    val bg = if (active) moodPalette.accent else Color.Transparent
                    val fg = if (active) moodPalette.onAccent else MihwarColors.TextSecondary

                    Row(
                        modifier = Modifier
                            .clip(shape)
                            .background(bg)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.labelAr,
                            tint = fg,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}
