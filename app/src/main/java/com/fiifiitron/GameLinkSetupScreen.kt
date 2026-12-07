
package com.fiifiitron

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LinkGreen = Color(0xFFB8F34B)
private val LinkCyan = Color(0xFF00EFFF)
private val LinkBlack = Color(0xFF05090B)

@Composable
fun GameLinkSetupScreen(
    onBack: () -> Unit,
    onConnected: () -> Unit = {}
) {
    val context = LocalContext.current.applicationContext

    val status = GameLinkSession.status
    val statusText = GameLinkSession.statusMessage
    val isConnected = GameLinkSession.isConnected
    val isWaiting = GameLinkSession.isWaiting
    val isConnecting = GameLinkSession.isConnecting

    var enteredAddress by remember { mutableStateOf("") }

    val localAddress = remember {
        GameLinkSession.getLocalAddress()
    }

    LaunchedEffect(isConnected) {
        if (isConnected) {
            onConnected()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinkBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GAME LINK",
            color = LinkCyan,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = "CONNEXION LOCALE WI-FI",
            color = LinkGreen,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Les deux téléphones doivent être connectés au même Wi-Fi.",
            color = Color.LightGray,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(25.dp))

        Text(
            text = "CRÉER UNE PARTIE",
            color = LinkGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(9.dp))

        LinkActionButton(
            text = when {
                isConnected -> "TÉLÉPHONE CONNECTÉ"
                isWaiting -> "EN ATTENTE DU JOUEUR..."
                isConnecting -> "CONNEXION..."
                else -> "HÉBERGER UNE PARTIE"
            },
            enabled = !isConnected && !isWaiting && !isConnecting,
            onClick = {
                GameLinkKeepAliveService.start(context)
                GameLinkSession.hostLocalGame()
            }
        )

        Spacer(Modifier.height(15.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    LinkCyan.copy(alpha = 0.5f),
                    RoundedCornerShape(12.dp)
                )
                .background(
                    Color(0xFF101A1D),
                    RoundedCornerShape(12.dp)
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ADRESSE IP DE CE TÉLÉPHONE",
                    color = LinkCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = localAddress ?: "IP WI-FI INDISPONIBLE",
                    color = LinkGreen,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Port : ${WifiLinkConnection.DEFAULT_PORT}",
                    color = Color.White,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = "Communique cette adresse IP au deuxième joueur.",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(25.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(LinkGreen.copy(alpha = 0.35f))
        )

        Spacer(Modifier.height(22.dp))

        Text(
            text = "REJOINDRE UNE PARTIE",
            color = LinkGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(9.dp))

        OutlinedTextField(
            value = enteredAddress,
            onValueChange = { value ->
                enteredAddress = value
                    .filter { character ->
                        character.isDigit() || character == '.'
                    }
                    .take(15)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isConnected && !isConnecting && !isWaiting,
            label = {
                Text("Adresse IP du téléphone hôte")
            },
            placeholder = {
                Text("Exemple : 192.168.1.25")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = LinkCyan,
                unfocusedBorderColor = LinkGreen,
                focusedLabelColor = LinkCyan,
                unfocusedLabelColor = LinkGreen,
                cursorColor = LinkCyan
            )
        )

        Spacer(Modifier.height(9.dp))

        LinkActionButton(
            text = if (isConnecting) {
                "CONNEXION..."
            } else {
                "REJOINDRE LA PARTIE"
            },
            enabled = enteredAddress.isNotBlank() &&
                !isConnected &&
                !isConnecting &&
                !isWaiting,
            onClick = {
                GameLinkKeepAliveService.start(context)
                GameLinkSession.joinLocalGame(enteredAddress)
            }
        )

        Spacer(Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    LinkCyan.copy(alpha = 0.5f),
                    RoundedCornerShape(12.dp)
                )
                .background(
                    Color(0xFF101A1D),
                    RoundedCornerShape(12.dp)
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = statusText,
                    color = when {
                        isConnected -> LinkGreen
                        status == WifiLinkConnection.Status.ERROR -> Color.Red
                        status == WifiLinkConnection.Status.DISCONNECTED -> Color.Red
                        else -> LinkCyan
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (isWaiting) {
                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = "En attente du deuxième téléphone...",
                        color = Color.White,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (isConnected) {
                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = "LES DEUX TÉLÉPHONES SONT CONNECTÉS",
                        color = LinkGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        if (isConnected || isWaiting || isConnecting) {
            LinkActionButton(
                text = "DÉCONNECTER",
                enabled = true,
                onClick = {
                    GameLinkSession.disconnect()
                    GameLinkKeepAliveService.stop(context)
                },
                secondary = true
            )

            Spacer(Modifier.height(10.dp))
        }

        LinkActionButton(
            text = "RETOUR",
            enabled = true,
            onClick = onBack,
            secondary = true
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "FiiFiiTron • PLAY • LINK • DREAM",
            color = Color.Gray,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun LinkActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    secondary: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .border(
                1.dp,
                if (secondary) LinkCyan else LinkGreen,
                RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (secondary) {
                Color(0xFF10262B)
            } else {
                Color(0xFF1B351B)
            },
            contentColor = if (secondary) LinkCyan else LinkGreen,
            disabledContainerColor = Color(0xFF182020),
            disabledContentColor = Color.Gray
        )
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}
