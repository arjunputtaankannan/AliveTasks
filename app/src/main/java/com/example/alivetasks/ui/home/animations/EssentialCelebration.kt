package com.example.alivetasks.ui.home.animations
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

private data class CelebrationParticle(
    val fromLeft: Boolean,
    val launchY: Float,
    val drift: Float,
    val lift: Float,
    val delay: Float,
    val spin: Float,
    val length: Float,
    val color: Color,
    val sparkle: Boolean
)

@Composable
internal fun EssentialCelebration(modifier: Modifier, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val palette = listOf(RailRed, RailPlum, Accent, Color(0xFFDC9A38), Color(0xFF289B88), Color(0xFF5789C5))
    val particles = remember(palette) {
        val random = Random(71)
        List(144) { index ->
            CelebrationParticle(
                fromLeft = index % 2 == 0,
                launchY = 0.12f + random.nextFloat() * 0.55f,
                drift = 0.35f + random.nextFloat() * 0.65f,
                lift = 0.14f + random.nextFloat() * 0.42f,
                delay = random.nextFloat() * 0.22f,
                spin = (random.nextFloat() - 0.5f) * 900f,
                length = 5f + random.nextFloat() * 8f,
                color = palette[index % palette.size],
                sparkle = index % 7 == 0
            )
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2300, easing = LinearEasing))
        onFinished()
    }

    Canvas(modifier) {
        particles.forEach { particle ->
            val t = ((progress.value - particle.delay) / (1f - particle.delay)).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) return@forEach
            val displacement = (t * (2f - t)) * particle.drift
            val x = if (particle.fromLeft) displacement else 1f - displacement
            val y = particle.launchY - particle.lift * t + 0.88f * t * t
            val center = Offset(x * size.width, y * size.height)
            val alpha = ((1f - t) * 3f).coerceAtMost(1f)
            val length = particle.length.dp.toPx()
            val flutter = 0.45f + 0.55f * kotlin.math.abs(sin(t * particle.spin / 34f))
            rotate(particle.spin * t, center) {
                if (particle.sparkle) {
                    val ray = length * 0.45f
                    val horizontal = Offset(ray, 0f)
                    val vertical = Offset(0f, ray)
                    drawLine(particle.color, center - horizontal, center + horizontal, 1.5.dp.toPx(), StrokeCap.Round, alpha = alpha)
                    drawLine(particle.color, center - vertical, center + vertical, 1.5.dp.toPx(), StrokeCap.Round, alpha = alpha)
                } else {
                    val width = 4.dp.toPx() * flutter
                    drawRect(particle.color, center - Offset(width / 2, length / 2), Size(width, length), alpha)
                }
            }
        }
    }
}
