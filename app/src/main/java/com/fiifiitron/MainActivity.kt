package com.fiifiitron

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                FiiFiiTronHome()
            }
        }
    }
}

private val NeonGreen = Color(0xFFB7F34A)
private val NeonCyan = Color(0xFF00E5F2)
private val DeepBlack = Color(0xFF080B0B)
private val DarkPanel = Color(0xFF151C1B)

@Composable
fun FiiFiiTronHome() {

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DeepBlack
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF17201A),
                            DeepBlack,
                            Color(0xFF071317)
                        )
                    )
                )
                .padding(24.dp)
        ) {

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "FiiFiiTron",
                    color = NeonGreen,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "PLAY • LINK • DREAM",
                    color = NeonCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(modifier = Modifier.height(55.dp))

                ModeButton(
                    title = "CLASSIQUE",
                    subtitle = "UNE CONSOLE • UN JOUEUR"
                )

                Spacer(modifier = Modifier.height(20.dp))

                ModeButton(
                    title = "LINK SOLO",
                    subtitle = "DEUX GAME BOY • UN TÉLÉPHONE"
                )

                Spacer(modifier = Modifier.height(20.dp))

                ModeButton(
                    title = "GAME LINK",
                    subtitle = "DEUX TÉLÉPHONES • UNE PARTIE"
                )

                Spacer(modifier = Modifier.height(55.dp))

                Text(
                    text = "SYSTÈME FiiFiiTron INITIALISÉ",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "VERSION 1.0",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ModeButton(
    title: String,
    subtitle: String
) {
    Button(
        onClick = {
            // Les modes seront activés dans les prochaines étapes.
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DarkPanel,
            contentColor = NeonGreen
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = subtitle,
                color = NeonCyan,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
