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

/**
 * Lettres gravées dans la coque : biseau sombre côté haut/gauche,
 * rebord éclairé côté bas/droite et lumière animée contenue dans les lettres.
 */
@Composable
fun NeonEngravedTitle(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "engravedNeon")

    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 3600,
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
    // La bande lumineuse se déplace dans le remplissage des lettres.
    val innerLight = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF142510),
            Color(0xFF142510),
            Color(0xFF174B35),
            Color(0xFF00AEBB),
            Color(0xFFB8F75B),
            Color(0xFF00DCEB),
            Color(0xFF287A35),
            Color(0xFF142510),
            Color(0xFF142510)
        ),
        startX = sweep * 520f - 260f,
        endX = sweep * 520f + 260f
    )

    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.Center
    ) {
        // Fond de la cavité : les lettres paraissent creusées dans le plastique.
        Text(
            text = text,
            modifier = Modifier.offset(x = 0.8.dp, y = 0.8.dp),
            color = Color(0xFF172512),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )

        // Ombre du rebord intérieur, inversée par rapport à un effet embossé.
        Text(
            text = text,
            modifier = Modifier.offset(x = (-1.1).dp, y = (-1.1).dp),
            style = TextStyle(
                color = Color(0xFF182313),
                shadow = Shadow(
                    color = Color(0xFF080D08).copy(alpha = 0.95f),
                    offset = Offset(1.2f, 1.2f),
                    blurRadius = 1.5f
                )
            ),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )

        // Fine lumière sur le rebord opposé : elle donne la profondeur du trou.
        Text(
            text = text,
            modifier = Modifier.offset(x = 1.0.dp, y = 1.0.dp),
            color = Color(0xFFDAF58A).copy(alpha = 0.48f),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )

        // LED animée dans la découpe, sans halo extérieur excessif.
        Text(
            text = text,
            style = TextStyle(
                brush = innerLight,
                shadow = Shadow(
                    color = Color(0xFF00DDEB).copy(alpha = 0.24f),
                    offset = Offset.Zero,
                    blurRadius = 2.2f
                )
            ),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing.sp
        )
    }
}
