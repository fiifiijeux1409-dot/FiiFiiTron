package com.fiifiitron

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NeonEngravedTitle(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "engravedNeon")

    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 3200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "engravedNeonSweep"
    )

    Column(
        modifier = modifier.wrapContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EngravedNeonLine(
            text = "FiiFiiTron",
            fontSize = 21,
            letterSpacing = 2,
            sweep = sweep
        )

        EngravedNeonLine(
            text = "NEON EDITION",
            fontSize = 8,
            letterSpacing = 3,
            sweep = (sweep + 0.32f) % 1f
        )
    }
}

@Composable
private fun EngravedNeonLine(
    text: String,
    fontSize: Int,
    letterSpacing: Int,
    sweep: Float
) {
    val animatedBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF203612),
            Color(0xFF203612),
            Color(0xFF79B82B),
            Color(0xFF00EFFF),
            Color(0xFFE8FF9B),
            Color(0xFF00EFFF),
            Color(0xFF79B82B),
            Color(0xFF203612)
        ),
        startX = sweep * 420f - 210f,
        endX = sweep * 420f + 210f
    )

    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.Center
    ) {
        // Ombre intérieure basse : donne l'impression d'une gravure dans la coque.
        Text(
            text = text,
            modifier = Modifier.offset(x = 1.dp, y = 1.4.dp),
            color = Color(0xFF263B14),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )

        // Bord supérieur éclairé, comme le rebord du plastique découpé.
        Text(
            text = text,
            modifier = Modifier.offset(x = (-0.7).dp, y = (-0.7).dp),
            color = Color(0xFFDFFF91).copy(alpha = 0.72f),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )

        // La lumière traverse les lettres en continu, sans clignotement.
        Text(
            text = text,
            style = TextStyle(
                brush = animatedBrush,
                shadow = Shadow(
                    color = Color(0xFF00EFFF).copy(alpha = 0.42f),
                    offset = Offset.Zero,
                    blurRadius = 9f
                )
            ),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )
    }
}
