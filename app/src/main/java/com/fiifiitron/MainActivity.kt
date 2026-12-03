
package com.fiifiitron

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                FiiFiiTronConsole()
            }
        }
    }
}

private val NeonGreen = Color(0xFFB7F34A)
private val BrightGreen = Color(0xFF7DDB18)
private val DarkGreen = Color(0xFF354B19)
private val NeonCyan = Color(0xFF00E5F2)
private val DeepBlack = Color(0xFF05090A)
private val PanelBlack = Color(0xFF101719)

@Composable
fun FiiFiiTronConsole() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DeepBlack
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF10201C),
                            DeepBlack,
                            Color(0xFF07151B)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 15.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "FiiFiiTron",
                    color = NeonGreen,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )

                Text(
                    text = "PLAY • LINK • DREAM",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                ConsoleBody()

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "RETRO GAMING • FUTURE DESIGN",
                    color = NeonCyan.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "FiiFiiTron • VERSION 1.0",
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ConsoleBody() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 24.dp,
                shape = RoundedCornerShape(38.dp)
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE0F77C),
                        NeonGreen,
                        Color(0xFF83B72B),
                        Color(0xFF425D1C)
                    )
                ),
                RoundedCornerShape(38.dp)
            )
            .border(
                2.dp,
                Brush.linearGradient(
                    listOf(
                        Color(0xFFE9FF9B),
                        BrightGreen,
                        DarkGreen
                    )
                ),
                RoundedCornerShape(38.dp)
            )
            .padding(13.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barre lumineuse supérieure
            LedBar()

            Spacer(modifier = Modifier.height(13.dp))

            // Écran encastré
            ScreenPanel()

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "FiiFiiTron",
                color = Color(0xFF263719),
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Commandes physiques
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DirectionPad()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    ActionButton("B")
                    ActionButton("A")
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Commandes Select, Home et Start
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallControl("SELECT")

                Spacer(modifier = Modifier.width(13.dp))

                HomeButton()

                Spacer(modifier = Modifier.width(13.dp))

                SmallControl("START")
            }

            Spacer(modifier = Modifier.height(19.dp))

            // Haut-parleur
            SpeakerGrille()

            Spacer(modifier = Modifier.height(15.dp))

            LedBar()
        }
    }
}

@Composable
private fun ScreenPanel() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(22.dp)
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF030607),
                        Color(0xFF11191B),
                        Color(0xFF020506)
                    )
                ),
                RoundedCornerShape(22.dp)
            )
            .border(
                3.dp,
                Color(0xFF202B2C),
                RoundedCornerShape(22.dp)
            )
            .padding(9.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF071B24),
                            Color(0xFF061117),
                            Color(0xFF0B2418)
                        )
                    ),
                    RoundedCornerShape(14.dp)
                )
                .border(
                    1.dp,
                    NeonCyan.copy(alpha = 0.35f),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedDot()
                Text(
                    text = "SYSTEM ONLINE",
                    color = NeonCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                LedDot()
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "FiiFiiTron",
                color = NeonGreen,
                fontSize = 29.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Text(
                text = "PLAY • LINK • DREAM",
                color = NeonCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(17.dp))

            ModePanel(
                title = "CLASSIQUE",
                subtitle = "UNE CONSOLE • UN JOUEUR"
            )

            Spacer(modifier = Modifier.height(9.dp))

            ModePanel(
                title = "LINK SOLO",
                subtitle = "DEUX CONSOLES • UN TÉLÉPHONE"
            )

            Spacer(modifier = Modifier.height(9.dp))

            ModePanel(
                title = "GAME LINK",
                subtitle = "DEUX TÉLÉPHONES • RÉSEAU"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "GAME BOY  •  GAME BOY COLOR",
                color = NeonGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun ModePanel(
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF10221D),
                        Color(0xFF101A20),
                        Color(0xFF10221D)
                    )
                ),
                RoundedCornerShape(12.dp)
            )
            .border(
                1.dp,
                NeonCyan.copy(alpha = 0.65f),
                RoundedCornerShape(12.dp)
            )
            .clickable { }
            .padding(horizontal = 9.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(NeonGreen, CircleShape)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = title,
                color = NeonGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Text(
                text = subtitle,
                color = NeonCyan,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun DirectionPad() {
    Box(
        modifier = Modifier.size(112.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(108.dp)
                .shadow(8.dp, RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF303A3C),
                            Color(0xFF080D0E),
                            Color(0xFF20292A)
                        )
                    ),
                    RoundedCornerShape(8.dp)
                )
                .border(
                    1.dp,
                    NeonCyan.copy(alpha = 0.7f),
                    RoundedCornerShape(8.dp)
                )
        )

        Box(
            modifier = Modifier
                .width(108.dp)
                .height(38.dp)
                .shadow(8.dp, RoundedCornerShape(8.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF303A3C),
                            Color(0xFF080D0E),
                            Color(0xFF20292A)
                        )
                    ),
                    RoundedCornerShape(8.dp)
                )
                .border(
                    1.dp,
                    NeonCyan.copy(alpha = 0.7f),
                    RoundedCornerShape(8.dp)
                )
        )

        Box(
            modifier = Modifier
                .size(27.dp)
                .background(
                    Color(0xFF11191B),
                    CircleShape
                )
                .border(
                    1.dp,
                    Color(0xFF536265),
                    CircleShape
                )
        )
    }
}

@Composable
private fun ActionButton(label: String) {
    Box(
        modifier = Modifier
            .size(62.dp)
            .shadow(12.dp, CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF526267),
                        Color(0xFF151D20),
                        Color(0xFF05090A)
                    )
                ),
                CircleShape
            )
            .border(
                3.dp,
                Brush.linearGradient(
                    listOf(
                        NeonCyan,
                        Color(0xFF087D91),
                        NeonCyan
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = NeonCyan,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SmallControl(label: String) {
    Box(
        modifier = Modifier
            .width(62.dp)
            .height(24.dp)
            .shadow(5.dp, RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF303B3C),
                        Color(0xFF090E10)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                NeonCyan.copy(alpha = 0.8f),
                RoundedCornerShape(20.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = NeonCyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HomeButton() {
    Box(
        modifier = Modifier
            .size(43.dp)
            .shadow(8.dp, CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF29383A),
                        Color(0xFF060B0D)
                    )
                ),
                CircleShape
            )
            .border(
                2.dp,
                NeonCyan,
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⌂",
            color = NeonCyan,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SpeakerGrille() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(3) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(7) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(
                                Color(0xFF25331B),
                                CircleShape
                            )
                            .border(
                                0.5.dp,
                                Color(0xFF647C30),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LedBar() {
    val transition = rememberInfiniteTransition(label = "ledBar")

    val pulse = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1300,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ledPulse"
    )

    Box(
        modifier = Modifier
            .width(115.dp)
            .height(9.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(20.dp)
            )
            .graphicsLayer {
                alpha = pulse.value
            }
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF007D91),
                        NeonCyan,
                        Color(0xFF8AFFFF),
                        NeonCyan,
                        Color(0xFF007D91)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                Color(0xFFB8FFFF),
                RoundedCornerShape(20.dp)
            )
    )
}

@Composable
private fun LedDot() {
    val transition = rememberInfiniteTransition(label = "ledDot")

    val pulse = transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    Box(
        modifier = Modifier
            .size(9.dp)
            .graphicsLayer {
                alpha = pulse.value
                scaleX = 0.85f + pulse.value * 0.25f
                scaleY = 0.85f + pulse.value * 0.25f
            }
            .shadow(8.dp, CircleShape)
            .background(
                NeonCyan,
                CircleShape
            )
    )
}
