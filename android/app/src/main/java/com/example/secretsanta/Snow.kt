package com.example.secretsanta

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private data class SnowFlake(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float
)

@Composable
fun SnowBackground(modifier: Modifier = Modifier, flakeCount: Int = 55) {
    val transition = rememberInfiniteTransition(label = "snow")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Restart),
        label = "snowProgress"
    )
    val flakes = remember(flakeCount) {
        List(flakeCount) {
            SnowFlake(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = Random.nextFloat() * 0.7f + 0.3f,
                radius = Random.nextFloat() * 2.2f + 1f,
                alpha = Random.nextFloat() * 0.5f + 0.3f
            )
        }
    }

    Canvas(modifier = modifier) {
        val height = size.height
        val width = size.width
        flakes.forEach { flake ->
            val y = ((flake.y + progress * flake.speed) % 1f) * height
            val x = ((flake.x + kotlin.math.sin((y / 120f)) * 0.015f) % 1f) * width
            drawCircle(
                color = Color.White.copy(alpha = flake.alpha),
                radius = flake.radius,
                center = Offset(x, y)
            )
        }
    }
}
