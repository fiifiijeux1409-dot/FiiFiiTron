
package com.fiifiitron

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "COLLECTION",
            color = CartGreen,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )

        Text(
            text = "GAME BOY  •  GAME BOY COLOR",
            color = CartCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (game == null) {
                EmptyCartridge(onAddGame)
            } else {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val cartridgeHeight =
                        (maxHeight * 0.94f).coerceAtMost(180.dp)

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
                            game = currentGame,
                            modifier = Modifier
                                .height(cartridgeHeight)
                                .width(cartridgeHeight * 0.73f)
                        )
                    }
                }
            }
        }

        if (game != null) {
            Text(
                text = game.name,
                color = CartGreen,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = game.system,
                color = CartCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                maxLines = 1
            )

            Text(
                text = "${selectedIndex + 1} / ${games.size}",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Navigation des cartouches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryControl(
                label = "‹",
                onClick = onPrevious,
                modifier = Modifier.width(54.dp).fillMaxHeight(),
                fontSize = 29
            )

            LibraryControl(
                label = "AJOUTER",
                onClick = onAddGame,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = 12,
                highlighted = true
            )

            LibraryControl(
                label = "›",
                onClick = onNext,
                modifier = Modifier.width(54.dp).fillMaxHeight(),
                fontSize = 29
            )
        }

        // Actions de la cartouche sélectionnée
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryControl(
                label = "B  •  RETOUR",
                onClick = onBack,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = 10
            )

            LibraryControl(
                label = "A  •  JOUER",
                onClick = onPlay,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = 10,
                highlighted = true
            )
        }
    }
}

@Composable
private fun GameCartridgeView(
    game: CartridgeGame,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(15.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF53636A),
                        Color(0xFF202C32),
                        Color(0xFF11191E),
                        Color(0xFF45545B)
                    )
                ),
                RoundedCornerShape(15.dp)
            )
            .border(
                2.dp,
                CartCyan.copy(alpha = 0.9f),
                RoundedCornerShape(15.dp)
            )
            .padding(8.dp),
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
                            .width(12.dp)
                            .height(5.dp)
                            .background(
                                Color(0xFF080D10),
                                RoundedCornerShape(3.dp)
                            )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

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
                        RoundedCornerShape(9.dp)
                    )
                    .border(
                        1.5.dp,
                        CartGreen,
                        RoundedCornerShape(9.dp)
                    )
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "FiiFiiTron",
                        color = CartGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = game.name.uppercase(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = game.system,
                        color = CartCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = "GAME CARTRIDGE",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun EmptyCartridge(
    onAddGame: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "AUCUNE CARTOUCHE",
            color = CartGreen,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "TA COLLECTION T'ATTEND",
            color = CartCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))

        LibraryControl(
            label = "AJOUTER UN JEU",
            onClick = onAddGame,
            modifier = Modifier
                .width(180.dp)
                .height(46.dp),
            fontSize = 12,
            highlighted = true
        )
    }
}

@Composable
private fun LibraryControl(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 12,
    highlighted: Boolean = false
) {
    Box(
        modifier = modifier
            .shadow(7.dp, RoundedCornerShape(18.dp))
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
                2.dp,
                if (highlighted) CartGreen else CartCyan,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (highlighted) CartGreen else CartCyan,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}
