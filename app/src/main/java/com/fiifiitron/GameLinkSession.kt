
package com.fiifiitron

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Session GAME LINK partagée dans toute l'application.
 *
 * L'ancien transport Wi-Fi est conservé.
 * Le nouveau transport Web est ajouté séparément.
 */
object GameLinkSession {

    private val mainHandler = Handler(Looper.getMainLooper())

    // --------------------------------------------------
    // ÉTAT DE L'ANCIENNE CONNEXION WI-FI
    // --------------------------------------------------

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
     * Ancienne connexion Wi-Fi.
     * Conservée pour ne pas casser l'écran actuel.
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

    // --------------------------------------------------
    // NOUVELLE CONNEXION WEB
    // --------------------------------------------------

    var webStatus by mutableStateOf(
        WebLinkConnection.Status.IDLE
    )
        private set

    var webStatusMessage by mutableStateOf(
        "GAME LINK WEB DÉCONNECTÉ"
    )
        private set

    var webRoomCode by mutableStateOf("")
        private set

    var webPlayerNumber by mutableStateOf(0)
        private set

    var webReceivedMessage by mutableStateOf("")
        private set

    var isWebConnected by mutableStateOf(false)
        private set

    var isWebWaiting by mutableStateOf(false)
        private set

    var isWebConnecting by mutableStateOf(false)
        private set

    /**
     * Connexion Web conservée pendant toute la navigation.
     */
    val webConnection = WebLinkConnection(
        object : WebLinkConnection.Listener {

            override fun onStatusChanged(
                status: WebLinkConnection.Status,
                message: String
            ) {
                mainHandler.post {
                    webStatus = status
                    webStatusMessage = message

                    isWebConnected =
                        status == WebLinkConnection.Status.CONNECTED

                    isWebWaiting =
                        status == WebLinkConnection.Status.WAITING_FOR_PLAYER

                    isWebConnecting =
                        status == WebLinkConnection.Status.CONNECTING ||
                        status == WebLinkConnection.Status.CREATING
                }
            }

            override fun onMessageReceived(message: String) {
                mainHandler.post {
                    webReceivedMessage = message
                }
            }

            override fun onRoomCreated(code: String) {
                mainHandler.post {
                    webRoomCode = code
                }
            }

            override fun onPlayerAssigned(player: Int) {
                mainHandler.post {
                    webPlayerNumber = player
                }
            }
        }
    )

    // --------------------------------------------------
    // COMMANDES WEB
    // --------------------------------------------------

    fun createWebRoom() {
        webRoomCode = ""
        webPlayerNumber = 0
        webReceivedMessage = ""
        webConnection.createRoom()
    }

    fun joinWebRoom(code: String) {
        webPlayerNumber = 0
        webReceivedMessage = ""
        webConnection.joinRoom(code)
    }

    fun sendWebMessage(message: String) {
        webConnection.sendMessage(message)
    }

    // --------------------------------------------------
    // DÉCONNEXION
    // --------------------------------------------------

    /**
     * À appeler uniquement lors d'une vraie déconnexion
     * demandée par l'utilisateur.
     */
    fun disconnect() {
        connection.close()
        webConnection.disconnect()

        status = WifiLinkConnection.Status.IDLE
        statusMessage = "GAME LINK DÉCONNECTÉ"
        isConnected = false
        isWaiting = false
        isConnecting = false
        receivedMessage = ""

        webStatus = WebLinkConnection.Status.IDLE
        webStatusMessage = "GAME LINK WEB DÉCONNECTÉ"
        webRoomCode = ""
        webPlayerNumber = 0
        webReceivedMessage = ""
        isWebConnected = false
        isWebWaiting = false
        isWebConnecting = false
    }
}
