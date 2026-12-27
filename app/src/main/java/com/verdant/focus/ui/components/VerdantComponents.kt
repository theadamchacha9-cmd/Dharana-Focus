package com.verdant.focus.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.verdant.focus.data.model.DailyChartPoint
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VerdantCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = elevation,
        shadowElevation = elevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SpringBounceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "spring_scale"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.4f),
        contentColor = contentColor,
        shadowElevation = if (pressed) 2.dp else 6.dp,
        modifier = modifier.scale(scale)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun CircularFocusTimer(
    remainingSec: Int,
    totalSec: Int,
    phase: TimerPhase,
    animationIntensity: Float,
    modifier: Modifier = Modifier
) {
    val targetProgress = if (totalSec > 0) (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

    val isRunning = phase == TimerPhase.FOCUS || phase == TimerPhase.BREAK
    val transition = rememberInfiniteTransition(label = "timer_breathe")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_val"
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_val"
    )

    val glowStrength = if (isRunning) (0.20f + 0.18f * pulse) * animationIntensity else 0.08f
    val activeColor = if (phase == TimerPhase.BREAK) SoftGreen else EmeraldGreen
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val innerSurface = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier.size(278.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(278.dp)) {
            val radius = size.minDimension / 2f - 24.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            // Subtle ambient radial green light
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = glowStrength),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius + 34.dp.toPx() + (if (isRunning) 8.dp.toPx() * pulse * animationIntensity else 0f)
                ),
                radius = radius + 42.dp.toPx(),
                center = center
            )

            // Subtle 3D layered inner disc
            drawCircle(
                color = innerSurface,
                radius = radius - 14.dp.toPx(),
                center = center
            )

            // Background track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            )

            // Progress ring
            if (animatedProgress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(activeColor, SoftGreen, activeColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Minimal subtle floating particles while running (if animation intensity > 0.25)
            if (isRunning && animationIntensity > 0.25f) {
                for (i in 0 until 4) {
                    val angle = orbit + i * (Math.PI.toFloat() / 2f)
                    val pRadius = radius + 16.dp.toPx() + (if (i % 2 == 0) 4.dp.toPx() * pulse else -3.dp.toPx() * pulse)
                    val px = center.x + cos(angle) * pRadius
                    val py = center.y + sin(angle) * pRadius
                    drawCircle(
                        color = SoftGreen.copy(alpha = 0.45f * animationIntensity),
                        radius = (2.5f + i % 2).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when (phase) {
                    TimerPhase.FOCUS -> "FOCUSING"
                    TimerPhase.BREAK -> "GENTLE REST"
                    TimerPhase.PAUSED -> "PAUSED"
                    TimerPhase.IDLE -> "READY"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (phase == TimerPhase.BREAK) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatTime(remainingSec),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Light
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${totalSec / 60} min session",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyFocusBarChart(
    points: List<DailyChartPoint>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(goalMinutes, points.maxOfOrNull { it.minutes } ?: 60, 30)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(145.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { pt ->
            val ratio = (pt.minutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                if (pt.minutes > 0) {
                    Text(
                        text = "${pt.minutes}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height((ratio * 92f).dp.coerceAtLeast(6.dp))
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            if (pt.minutes >= goalMinutes) SoftGreen
                            else if (pt.minutes > 0) EmeraldGreen
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatTime(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatMinutesReadable(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
