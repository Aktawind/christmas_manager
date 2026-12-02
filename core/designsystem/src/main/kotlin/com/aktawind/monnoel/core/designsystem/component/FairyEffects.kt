package com.aktawind.monnoel.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aktawind.monnoel.core.designsystem.theme.LocalFairyAnimations
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Neige légère qui tombe. [intensity] de 0 à 1 : quelques flocons fin novembre, de plus en plus
 * jusqu'à Noël. Les flocons restent petits et translucides pour qu'on lise toujours le texte.
 */
@Composable
fun SnowFall(intensity: Float, modifier: Modifier = Modifier) {
    if (!LocalFairyAnimations.current) return
    val count = (6 + 64 * intensity.coerceIn(0f, 1f)).toInt()
    val flakes = remember(count) {
        val random = Random(2026)
        List(count) {
            Flake(
                x = random.nextFloat(),
                phase = random.nextFloat(),
                speed = 0.035f + random.nextFloat() * 0.05f,
                radius = 1.2f + random.nextFloat() * 2.2f,
                sway = random.nextFloat() * 0.02f,
                alpha = 0.35f + random.nextFloat() * 0.4f,
            )
        }
    }
    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { time = it - start }
    }
    val density = LocalDensity.current.density
    Canvas(modifier) {
        val seconds = time / 1000f
        flakes.forEach { f ->
            val y = ((f.phase + seconds * f.speed) % 1f) * (size.height + 12f) - 6f
            val x = (f.x + sin((seconds + f.phase * 10) * 0.8f) * f.sway) * size.width
            drawCircle(Color.White.copy(alpha = f.alpha), radius = f.radius * density, center = Offset(x, y))
        }
    }
}

private data class Flake(val x: Float, val phase: Float, val speed: Float, val radius: Float, val sway: Float, val alpha: Float)

/**
 * Petite étincelle dorée quand [active] passe à vrai (un cadeau emballé, une tradition faite…).
 * Rien à l'ouverture de l'écran, seulement au moment où l'on coche.
 */
@Composable
fun SparkleBurst(active: Boolean, modifier: Modifier = Modifier) {
    if (!LocalFairyAnimations.current) return
    val gold = LocalMonNoelColors.current.gold
    val progress = remember { Animatable(1f) }
    val previous = remember { booleanArrayOf(active) }
    LaunchedEffect(active) {
        if (active && !previous[0]) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 650, easing = LinearEasing))
        }
        previous[0] = active
    }
    val p = progress.value
    if (p >= 1f) return
    val maxRadius = with(LocalDensity.current) { 28.dp.toPx() }
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        repeat(8) { i ->
            val angle = (i / 8f) * 2 * PI.toFloat()
            val distance = maxRadius * p
            val point = center + Offset(cos(angle) * distance, sin(angle) * distance)
            drawCircle(gold.copy(alpha = 1f - p), radius = (3.5f - 2f * p) * density, center = point)
        }
    }
}

/**
 * Le ciel de la nuit étoilée : de toutes petites étoiles semées sur l'écran (toujours aux mêmes
 * places), dessinées par-dessus le contenu, très discrètes, sans gêner la lecture ni le toucher.
 */
fun Modifier.starrySky(enabled: Boolean, color: Color): Modifier = if (!enabled) {
    this
} else {
    this.drawWithContent {
        drawContent()
        val random = Random(2026)
        repeat(70) {
            val point = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
            val radius = (0.6f + random.nextFloat() * 1.2f) * density
            drawCircle(color.copy(alpha = 0.10f + random.nextFloat() * 0.18f), radius = radius, center = point)
        }
    }
}
