package com.fiifiitron

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class CartridgeGame(
    val name: String,
    val system: String,
    val fileName: String
)

private val CartGreen = Color(0xFFB8F34B)
private val CartCyan = Color(0xFF00EFFF)
private val CartBlack = Color(0xFF05090B)

@Composable
fun CartridgeLibrary(
    games: List<CartridgeGame>,
    selectedIndex: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAddGame: () -> Unit,
    onPlay: () -> Unit,
    onBack: () -> Unit
) {
    val game = games.getOrNull(selectedIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071C23),
                        CartBlack,
                        Color(0xFF0B2119)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.5.dp,
                CartCyan.copy(alpha = 0.7f),
                RoundedCornerShape(20.dp)
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            "COLLECTION",
            color = CartGreen,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )

        Text(
            "GAME BOY  •  GAME BOY COLOR",
            color = CartCyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        if (game == null) {
            EmptyCartridge(
                onAddGame = onAddGame
            )
        } else {
            AnimatedContent(
                targetState = game,
                transitionSpec = {
                    slideInHorizontally(
                        animationSpec = tween(220),
                        initialOffsetX = { it }
                    ) togetherWith slideOutHorizontally(
                        animationSpec = tween(220),
                        targetOffsetX = { -it }
                    )
                },
                label = "cartridgeChange"
            ) { currentGame ->
                GameCartridgeView(
                    game = currentGame
                )
            }

            Text(
                game.name,
                color = CartGreen,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            Text(
                game.system,
                color = CartCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "${selectedIndex + 1} / ${games.size}",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryControl("◀", onPrevious)

            LibraryControl(
                "AJOUTER",
                onAddGame,
                wide = true
            )

            LibraryControl("▶", onNext)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LibraryControl("B • RETOUR", onBack, wide = true)

            LibraryControl(
                "A • JOUER",
                onPlay,
                wide = true,
                highlighted = true
            )
        }
    }
}

@Composable
private fun GameCartridgeView(
    game: CartridgeGame
) {
    Box(
        modifier = Modifier
            .width(150.dp)
            .height(205.dp)
            .shadow(
                18.dp,
                RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                )
            )
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF53636A),
                        Color(0xFF202C32),
                        Color(0xFF11191E),
                        Color(0xFF45545B)
                    )
                ),
                RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                )
            )
            .border(
                2.dp,
                CartCyan.copy(alpha = 0.8f),
                RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                )
            )
            .padding(9.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(5) {
                    Box(
                        Modifier
                            .width(13.dp)
                            .height(5.dp)
                            .background(
                                Color(0xFF080D10),
                                RoundedCornerShape(3.dp)
                            )
                    )
                }
            }

            Spacer(Modifier.height(15.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF173A35),
                                Color(0xFF071713),
                                Color(0xFF102B27)
                            )
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    .border(
                        1.5.dp,
                        CartGreen,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "FiiFiiTron",
                        color = CartGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        game.name.uppercase(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        game.system,
                        color = CartCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "GAME CARTRIDGE",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun EmptyCartridge(
    onAddGame: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "AUCUNE CARTOUCHE",
            color = CartGreen,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "TA COLLECTION T'ATTEND",
            color = CartCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        LibraryControl(
            "AJOUTER UN JEU",
            onAddGame,
            wide = true,
            highlighted = true
        )
    }
}

@Composable
private fun LibraryControl(
    label: String,
    onClick: () -> Unit,
    wide: Boolean = false,
    highlighted: Boolean = false
) {
    Box(
        modifier = Modifier
            .then(
                if (wide) {
                    Modifier.widthIn(min = 85.dp)
                } else {
                    Modifier.size(43.dp)
                }
            )
            .height(if (wide) 34.dp else 43.dp)
            .shadow(
                7.dp,
                RoundedCornerShape(18.dp)
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF34464B),
                        Color(0xFF10191D),
                        Color(0xFF05090B)
                    )
                ),
                RoundedCornerShape(18.dp)
            )
            .border(
                1.5.dp,
                if (highlighted) CartGreen else CartCyan,
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.clickable(
            onClick = onClick
        )

        Text(
            label,
            color = if (highlighted) CartGreen else CartCyan,
            fontSize = if (wide) 8.sp else 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}
