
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
import androidx.compose.foundation.layout.*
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
                FiiFiiTronApp()
            }
        }
    }
}

private val Green = Color(0xFFB8F34B)
private val GreenLight = Color(0xFFE5FF91)
private val GreenDark = Color(0xFF42621B)
private val Cyan = Color(0xFF00EFFF)
private val CyanDark = Color(0xFF006B80)
private val Black = Color(0xFF05090B)
private val Panel = Color(0xFF07151B)

@Composable
fun FiiFiiTronApp() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Black
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF10252A),
                            Black,
                            Color(0xFF06130F)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PLAY • LINK • DREAM",
                    color = Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp
                )

                Spacer(Modifier.height(17.dp))

                ConsoleShell()

                Spacer(Modifier.height(20.dp))

                Text(
                    text = "FiiFiiTron  •  RETRO FUTURE SYSTEM",
                    color = Cyan.copy(alpha = 0.75f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ConsoleShell() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(30.dp, RoundedCornerShape(42.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFE9FF9C),
                        Color(0xFFB9F34B),
                        Color(0xFF80B52B),
                        Color(0xFF45671D)
                    )
                ),
                RoundedCornerShape(42.dp)
            )
            .border(
                2.dp,
                Brush.verticalGradient(
                    listOf(GreenLight, Green, GreenDark)
                ),
                RoundedCornerShape(42.dp)
            )
            .padding(9.dp)
    ) {
        // Coque intérieure : deuxième niveau de profondeur
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFD8FF70),
                            Color(0xFF9ACD36),
                            Color(0xFF527B20)
                        )
                    ),
                    RoundedCornerShape(35.dp)
                )
                .border(
                    1.dp,
                    Color(0xFFEDFFAC).copy(alpha = 0.7f),
                    RoundedCornerShape(35.dp)
                )
                .padding(horizontal = 10.dp, vertical = 13.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LightRail()

                Spacer(Modifier.height(16.dp))

                ScreenHousing()

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "FiiFiiTron",
                    color = Color(0xFF263B14),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )

                Text(
                    text = "NEON EDITION",
                    color = Color(0xFF38551C),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DPad()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ActionKey("B")
                        ActionKey("A")
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallKey("SELECT")
                    Spacer(Modifier.width(12.dp))
                    HomeKey()
                    Spacer(Modifier.width(12.dp))
                    SmallKey("START")
                }

                Spacer(Modifier.height(20.dp))

                Speaker()

                Spacer(Modifier.height(17.dp))

                LightRail()
            }
        }
    }
}

@Composable
private fun ScreenHousing() {
    // Le cadre noir extérieur donne l'impression d'un écran enfoncé.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(15.dp, RoundedCornerShape(27.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF354548),
                        Color(0xFF05090B),
                        Color(0xFF202C30)
                    )
                ),
                RoundedCornerShape(27.dp)
            )
            .border(
                3.dp,
                Color(0xFF10191C),
                RoundedCornerShape(27.dp)
            )
            .padding(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF071C23),
                            Color(0xFF02090D),
                            Color(0xFF0B2119)
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .border(
                    1.5.dp,
                    Cyan.copy(alpha = 0.65f),
                    RoundedCornerShape(20.dp)
                )
                .padding(13.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusLed()

                    Text(
                        text = "SYSTEM ONLINE",
                        color = Cyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.5.sp
                    )

                    StatusLed()
                }

                Spacer(Modifier.height(17.dp))

                Text(
                    text = "FiiFiiTron",
                    color = Green,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "PLAY • LINK • DREAM",
                    color = Cyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(20.dp))

                ModeButton(
                    "CLASSIQUE",
                    "UNE CONSOLE • UN JOUEUR",
                    Green
                )

                Spacer(Modifier.height(10.dp))

                ModeButton(
                    "LINK SOLO",
                    "DEUX CONSOLES • UN TÉLÉPHONE",
                    Cyan
                )

                Spacer(Modifier.height(10.dp))

                ModeButton(
                    "GAME LINK",
                    "DEUX TÉLÉPHONES • RÉSEAU",
                    Cyan
                )

                Spacer(Modifier.height(17.dp))

                Text(
                    text = "GAME BOY  •  GAME BOY COLOR",
                    color = Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun ModeButton(
    title: String,
    subtitle: String,
    glow: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(7.dp, RoundedCornerShape(13.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF17272A),
                        Color(0xFF071115),
                        Color(0xFF101E20)
                    )
                ),
                RoundedCornerShape(13.dp)
            )
            .border(
                1.5.dp,
                glow.copy(alpha = 0.85f),
                RoundedCornerShape(13.dp)
            )
            .clickable { }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .shadow(7.dp, CircleShape)
                    .background(glow, CircleShape)
            )

            Spacer(Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    color = Green,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    color = Cyan,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DPad() {
    Box(
        modifier = Modifier
            .size(126.dp)
            .shadow(13.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFFBFFF55),
                        Color(0xFF79A92B),
                        Color(0xFF38551A)
                    )
                ),
                CircleShape
            )
            .border(
                2.dp,
                Color(0xFFDAFF79),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(112.dp)
                .shadow(8.dp, RoundedCornerShape(9.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF46565A),
                            Color(0xFF101719),
                            Color(0xFF303E41)
                        )
                    ),
                    RoundedCornerShape(9.dp)
                )
                .border(
                    1.5.dp,
                    Cyan.copy(alpha = 0.9f),
                    RoundedCornerShape(9.dp)
                )
        )

        Box(
            modifier = Modifier
                .width(112.dp)
                .height(42.dp)
                .shadow(8.dp, RoundedCornerShape(9.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF46565A),
                            Color(0xFF101719),
                            Color(0xFF303E41)
                        )
                    ),
                    RoundedCornerShape(9.dp)
                )
                .border(
                    1.5.dp,
                    Cyan.copy(alpha = 0.9f),
                    RoundedCornerShape(9.dp)
                )
        )

        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF354449),
                            Color(0xFF070C0E)
                        )
                    ),
                    CircleShape
                )
                .border(1.dp, Color(0xFF65777A), CircleShape)
        )
    }
}

@Composable
private fun ActionKey(label: String) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .shadow(14.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF52676B),
                        Color(0xFF182428),
                        Color(0xFF030809)
                    )
                ),
                CircleShape
            )
            .border(
                4.dp,
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF9CFFFF),
                        Cyan,
                        CyanDark,
                        Color(0xFF003B4A)
                    )
                ),
                CircleShape
            )
            .padding(5.dp)
            .border(
                1.dp,
                Color(0xFF8AFFFF).copy(alpha = 0.65f),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Cyan,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SmallKey(label: String) {
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(29.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF506064),
                        Color(0xFF10191C),
                        Color(0xFF05090A)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                2.dp,
                Cyan.copy(alpha = 0.85f),
                RoundedCornerShape(20.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Cyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun HomeKey() {
    Box(
        modifier = Modifier
            .size(53.dp)
            .shadow(13.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF3A565B),
                        Color(0xFF101A1D),
                        Color(0xFF030708)
                    )
                ),
                CircleShape
            )
            .border(
                3.dp,
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFB9FFFF),
                        Cyan,
                        CyanDark
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⌂",
            color = Cyan,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun Speaker() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(3) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(9) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .shadow(2.dp, CircleShape)
                            .background(
                                Color(0xFF263B19),
                                CircleShape
                            )
                            .border(
                                0.5.dp,
                                Color(0xFF799C38),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LightRail() {
    val transition = rememberInfiniteTransition(label = "rail")

    val brightness = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "railBrightness"
    )

    Box(
        modifier = Modifier
            .width(125.dp)
            .height(10.dp)
            .graphicsLayer {
                alpha = brightness.value
            }
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        CyanDark,
                        Cyan,
                        Color(0xFFD4FFFF),
                        Cyan,
                        CyanDark
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                Color(0xFFC9FFFF),
                RoundedCornerShape(20.dp)
            )
    )
}

@Composable
private fun StatusLed() {
    val transition = rememberInfiniteTransition(label = "status")

    val alpha = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusAlpha"
    )

    Box(
        modifier = Modifier
            .size(10.dp)
            .graphicsLayer {
                this.alpha = alpha.value
                scaleX = 0.8f + alpha.value * 0.2f
                scaleY = 0.8f + alpha.value * 0.2f
            }
            .shadow(9.dp, CircleShape)
            .background(Cyan, CircleShape)
    )
}
