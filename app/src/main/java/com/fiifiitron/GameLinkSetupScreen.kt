package com.fiifiitron

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import java.net.Inet4Address
import java.net.NetworkInterface

private val LinkGreen = Color(0xFFB8F34B)
private val LinkCyan = Color(0xFF00EFFF)
private val LinkBlack = Color(0xFF05090B)

@Composable
fun GameLinkSetupScreen(
    onBack: () -> Unit,
    onConnected: () -> Unit = {}
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var hostAddress by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("CHOISIS TON RÔLE") }
    var isConnected by remember { mutableStateOf(false) }
    var isWaiting by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var receivedMessage by remember { mutableStateOf("") }
    var localAddress by remember {
        mutableStateOf(getLocalWifiAddress(context) ?: "IP INDISPONIBLE")
    }

    val connection = remember {
        WifiLinkConnection(
            object : WifiLinkConnection.Listener {
                override fun onStatusChanged(
                    status: WifiLinkConnection.Status,
                    message: String
                ) {
                    mainHandler.post {
                        statusText = message
                        isConnected = status == WifiLinkConnection.Status.CONNECTED
                        isWaiting = status == WifiLinkConnection.Status.WAITING_FOR_PLAYER
                        isConnecting = status == WifiLinkConnection.Status.CONNECTING
                        if (isConnected) onConnected()
                    }
                }

                override fun onMessageReceived(message: String) {
                    mainHandler.post {
                        receivedMessage = message
                    }
                }
            }
        )
    }

    DisposableEffect(connection) {
        onDispose { connection.close() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinkBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            "GAME LINK",
            color = LinkCyan,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )

        Spacer(Modifier.height(5.dp))

        Text(
            "RÉSEAU WI-FI LOCAL",
            color = LinkGreen,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(14.dp))

        Text(
            "TÉLÉPHONE HÔTE",
            color = LinkGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "Adresse IP : $localAddress",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            "Port : ${WifiLinkConnection.DEFAULT_PORT}",
            color = LinkCyan,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(7.dp))

        LinkActionButton(
            text = if (isWaiting) "EN ATTENTE DU JOUEUR..." else "CRÉER UNE PARTIE",
            enabled = !isConnected && !isWaiting && !isConnecting,
            onClick = {
                localAddress = getLocalWifiAddress(context) ?: "IP INDISPONIBLE"
                connection.startHost()
            }
        )

        Spacer(Modifier.height(13.dp))

        Text(
            "REJOINDRE UNE PARTIE",
            color = LinkGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(5.dp))

        OutlinedTextField(
            value = hostAddress,
            onValueChange = { hostAddress = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isConnected && !isConnecting,
            label = { Text("Adresse IP du téléphone hôte") },
            placeholder = { Text("Exemple : 192.168.1.25") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

        Spacer(Modifier.height(7.dp))

        LinkActionButton(
            text = if (isConnecting) "CONNEXION..." else "REJOINDRE",
            enabled = !isConnected && !isConnecting && !isWaiting,
            onClick = { connection.joinHost(hostAddress) }
        )

        Spacer(Modifier.height(13.dp))

        Text(
            statusText,
            color = if (isConnected) LinkGreen else LinkCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        if (receivedMessage.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "REÇU : $receivedMessage",
                color = Color.White,
                fontSize = 9.sp,
                textAlign = TextAlign.Center
            )
        }

        if (isConnected) {
            Spacer(Modifier.height(8.dp))
            Text(
                "LIAISON WI-FI ÉTABLIE",
                color = LinkGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(Modifier.height(12.dp))

        LinkActionButton(
            text = "RETOUR",
            enabled = true,
            onClick = onBack,
            secondary = true
        )

        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Récupère l'adresse IPv4 du Wi-Fi actif.
 * Le repli par interfaces réseau évite de dépendre d'un nom d'interface précis.
 */
private fun getLocalWifiAddress(context: Context): String? {
    try {
        val connectivityManager =
            context.getSystemService(ConnectivityManager::class.java)

        val activeNetwork = connectivityManager?.activeNetwork
        if (activeNetwork != null) {
            val capabilities =
                connectivityManager.getNetworkCapabilities(activeNetwork)
            val isWifi = capabilities?.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI
            ) == true

            if (isWifi) {
                val linkProperties =
                    connectivityManager.getLinkProperties(activeNetwork)

                linkProperties?.linkAddresses?.forEach { linkAddress ->
                    val address = linkAddress.address
                    if (address is Inet4Address &&
                        !address.isLoopbackAddress &&
                        address.isSiteLocalAddress
                    ) {
                        return address.hostAddress
                    }
                }
            }
        }
    } catch (_: Exception) {
    }

    try {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val networkInterface = interfaces.nextElement()
            if (!networkInterface.isUp ||
                networkInterface.isLoopback ||
                networkInterface.name.startsWith("rmnet", ignoreCase = true)
            ) {
                continue
            }

            val addresses = networkInterface.inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement()
                if (address is Inet4Address &&
                    !address.isLoopbackAddress &&
                    address.isSiteLocalAddress
                ) {
                    return address.hostAddress
                }
            }
        }
    } catch (_: Exception) {
    }

    return null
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
            .height(43.dp)
            .border(
                1.dp,
                if (secondary) LinkCyan else LinkGreen,
                RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (secondary) Color(0xFF10262B) else Color(0xFF1B351B),
            contentColor = if (secondary) LinkCyan else LinkGreen,
            disabledContainerColor = Color(0xFF182020),
            disabledContentColor = Color.Gray
        )
    ) {
        Text(
            text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}
