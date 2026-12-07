
package com.fiifiitron

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StartupGreen = Color(0xFFB8F34B)
private val StartupCyan = Color(0xFF00EFFF)
private val StartupBlack = Color(0xFF020607)

@Composable
fun StartupScreen(onFinished: () -> Unit) {
    var logoVisible by remember { mutableStateOf(false) }
    var menuHintVisible by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "startupPulse")

    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "startupGlow"
    )

    val logoScale by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0.55f,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "startupLogoScale"
    )

    val logoAlpha by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0f,
        animationSpec = tween(850),
        label = "startupLogoAlpha"
    )

    LaunchedEffect(Unit) {
        val tone = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 78)
        } catch (_: Throwable) {
            null
        }

        val soundJob = launch {
            try {
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 220)
                delay(330)
                tone?.startTone(ToneGenerator.TONE_PROP_ACK, 420)
                delay(470)
                tone?.startTone(ToneGenerator.TONE_PROP_PROMPT, 520)
            } catch (_: Throwable) {
                // L'animation continue même si le son est indisponible.
            }
        }

        try {
            delay(350)
            logoVisible = true
            delay(1900)
            menuHintVisible = true
            delay(2350)
            onFinished()
        } finally {
            soundJob.cancel()
            try {
                tone?.stopTone()
                tone?.release()
            } catch (_: Throwable) {
                // Nettoyage audio.
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF102323),
                        Color(0xFF061011),
                        StartupBlack
                    )
                )
            )
            .clickable { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val points = listOf(
                Offset(0.12f, 0.20f),
                Offset(0.82f, 0.16f),
                Offset(0.22f, 0.72f),
                Offset(0.88f, 0.76f),
                Offset(0.08f, 0.48f),
                Offset(0.92f, 0.42f),
                Offset(0.35f, 0.12f),
                Offset(0.68f, 0.88f),
                Offset(0.50f, 0.08f),
                Offset(0.14f, 0.88f)
            )

            points.forEachIndexed { index, point ->
                val color =
                    if (index % 2 == 0) StartupGreen else StartupCyan

                drawRect(
                    color = color.copy(alpha = glowAlpha),
                    topLeft = Offset(
                        size.width * point.x,
                        size.height * point.y
                    ),
                    size = Size(7.dp.toPx(), 7.dp.toPx())
                )
            }

            drawLine(
                color = StartupCyan.copy(alpha = glowAlpha * 0.22f),
                start = Offset(size.width * 0.12f, size.height * 0.5f),
                end = Offset(size.width * 0.88f, size.height * 0.5f),
                strokeWidth = 2.dp.toPx()
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "▣",
                color = StartupGreen.copy(alpha = logoAlpha),
                fontSize = 92.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(logoAlpha)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "FiiFiiTron",
                color = StartupGreen,
                fontSize = 39.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(logoAlpha)
            )

            Text(
                text = "PLAY  •  LINK  •  DREAM",
                color = StartupCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.alpha(logoAlpha)
            )

            Spacer(Modifier.height(48.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.alpha(
                    if (menuHintVisible) glowAlpha else 0f
                )
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .size(if (index == 1) 10.dp else 7.dp)
                            .background(
                                if (index == 1) StartupCyan else StartupGreen
                            )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "TOUCHE L'ÉCRAN POUR PASSER",
                color = StartupCyan.copy(
                    alpha = if (menuHintVisible) 0.9f else 0f
                ),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
        }
    }
}
