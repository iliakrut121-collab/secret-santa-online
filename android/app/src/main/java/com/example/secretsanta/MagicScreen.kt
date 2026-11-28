package com.example.secretsanta

import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun MagicOverlay(match: MagicMatch, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val transition = rememberInfiniteTransition(label = "magic")
        val glow by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "glow"
        )
        val spin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "spin"
        )
        var started by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { started = true }
        val scale by animateFloatAsState(
            targetValue = if (started) 1f else 0.65f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "appear"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .backgroundMagic(glow),
            contentAlignment = Alignment.Center
        ) {
            SnowBackground(Modifier.matchParentSize(), 90)

            Canvas(modifier = Modifier.matchParentSize()) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val base = minOf(size.width, size.height)
                for (index in 0 until 30) {
                    val phase = index * 0.618f
                    val angle = kotlin.math.cos((spin + phase).toDouble()).toFloat()
                    val vertical = kotlin.math.sin((spin + phase).toDouble()).toFloat()
                    val radius = (0.15f + (index % 6) * 0.1f) * base
                    drawCircle(
                        color = Color(0xFFFFF3B0).copy(alpha = 0.25f + 0.4f * glow),
                        radius = 2f + (index % 3).toFloat(),
                        center = Offset(centerX + angle * radius, centerY + vertical * radius)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .scale(scale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("✨ ❄️ 🎁", fontSize = 56.sp)
                Text(
                    text = "МАГИЯ!",
                    style = MaterialTheme.typography.displaySmall,
                    color = SantaGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Откликов стало ровно столько, сколько подарков. Вы выбрали друг друга — держите контакты!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SantaCream,
                    textAlign = TextAlign.Center
                )
                match.participants.forEach { person -> MagicContactCard(person) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
                ) {
                    Text("Забрать контакты 🎁")
                }
            }
        }
    }
}

private fun Modifier.backgroundMagic(glow: Float): Modifier = this.drawBehind {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                SantaGold.copy(alpha = 0.3f + 0.25f * glow),
                SantaRed,
                SantaRedDark
            )
        )
    )
}

@Composable
private fun MagicContactCard(person: Profile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SantaGreen.copy(alpha = 0.94f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "🎅 ${person.name.ifBlank { "Участник" }}",
                style = MaterialTheme.typography.titleMedium,
                color = SantaGold
            )
            Text(
                text = person.contact.ifBlank { "Контакт не указан" },
                style = MaterialTheme.typography.bodyLarge,
                color = SantaCream
            )
            val details = listOfNotNull(
                person.colors.joinToString(", ").takeIf { it.isNotBlank() }?.let { "🎨 $it" },
                person.hobby.takeIf { it.isNotBlank() }?.let { "🧶 $it" },
                person.activity.takeIf { it.isNotBlank() }?.let { "💼 $it" },
                person.character.takeIf { it.isNotBlank() }?.let { "💛 $it" },
                person.about.takeIf { it.isNotBlank() }?.let { "📖 $it" }
            )
            details.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = SantaCream.copy(alpha = 0.85f))
            }
        }
    }
}
