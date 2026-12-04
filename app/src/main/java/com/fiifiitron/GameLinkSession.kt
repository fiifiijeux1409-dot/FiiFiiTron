
package com.fiifiitron

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Session GAME LINK partagée dans toute l'application.
 *
 * La connexion Wi-Fi reste active lorsque l'utilisateur
 * quitte l'écran de connexion pour ouvrir la bibliothèque
 * ou lancer une partie.
 */
object GameLinkSession {

    private val mainHandler = Handler(Looper.getMainLooper())

    var status by mutableStateOf(
        WifiLinkConnection.Status.IDLE
    )
        private set

    var statusMessage by mutableStateOf(
        "GAME LINK DÉCONNECTÉ"
    )
        private set

    var isConnected by mutableStateOf(false)
        private set

    var isWaiting by mutableStateOf(false)
        private set

    var isConnecting by mutableStateOf(false)
        private set

    var receivedMessage by mutableStateOf("")
        private set

    /**
     * Instance unique conservée pendant toute la navigation.
     * Ne pas la fermer lorsque l'écran GAME LINK disparaît.
     */
    val connection = WifiLinkConnection(
        object : WifiLinkConnection.Listener {

            override fun onStatusChanged(
                status: WifiLinkConnection.Status,
                message: String
            ) {
                mainHandler.post {
                    this@GameLinkSession.status = status
                    statusMessage = message

                    isConnected =
                        status == WifiLinkConnection.Status.CONNECTED

                    isWaiting =
                        status == WifiLinkConnection.Status.WAITING_FOR_PLAYER

                    isConnecting =
                        status == WifiLinkConnection.Status.CONNECTING
                }
            }

            override fun onMessageReceived(message: String) {
                mainHandler.post {
                    receivedMessage = message
                }
            }
        }
    )

    /**
     * À utiliser uniquement lors d'une vraie déconnexion
     * demandée par l'utilisateur, pas lors d'un changement d'écran.
     */
    fun disconnect() {
        connection.close()

        status = WifiLinkConnection.Status.IDLE
        statusMessage = "GAME LINK DÉCONNECTÉ"
        isConnected = false
        isWaiting = false
        isConnecting = false
        receivedMessage = ""
    }
}
