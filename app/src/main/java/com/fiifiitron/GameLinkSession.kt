
package com.fiifiitron

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Session GAME LINK partagée dans toute l'application.
 *
 * L'ancien transport Wi-Fi est conservé.
 * Le transport Web prend en charge les messages texte et binaires.
 */
object GameLinkSession {

    private val mainHandler = Handler(Looper.getMainLooper())

    // --------------------------------------------------
    // ANCIENNE CONNEXION WI-FI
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
    // CONNEXION WEB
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

    var webReceivedBinary by mutableStateOf<ByteArray?>(null)
        private set

    // File d'attente pour ne perdre aucun paquet binaire.
    private val webBinaryQueue =
        ConcurrentLinkedQueue<ByteArray>()

    var isWebConnected by mutableStateOf(false)
        private set

    var isWebWaiting by mutableStateOf(false)
        private set

    var isWebConnecting by mutableStateOf(false)
        private set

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

            override fun onBinaryMessageReceived(message: ByteArray) {
                val copy = message.copyOf()

                webBinaryQueue.offer(copy)

                mainHandler.post {
                    webReceivedBinary = copy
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
        webReceivedBinary = null
        webBinaryQueue.clear()

        webConnection.createRoom()
    }

    fun joinWebRoom(code: String) {
        webPlayerNumber = 0
        webReceivedMessage = ""
        webReceivedBinary = null
        webBinaryQueue.clear()

        webConnection.joinRoom(code)
    }

    fun sendWebMessage(message: String) {
        webConnection.sendMessage(message)
    }

    fun sendWebBinaryMessage(message: ByteArray) {
        webConnection.sendBinaryMessage(message)
    }

    /**
     * Récupère le prochain paquet binaire reçu.
     * Chaque paquet est consommé une seule fois.
     */
    fun consumeWebBinaryMessage(): ByteArray? {
        val message = webBinaryQueue.poll()

        if (webBinaryQueue.isEmpty()) {
            webReceivedBinary = null
        }

        return message
    }

    // --------------------------------------------------
    // DÉCONNEXION
    // --------------------------------------------------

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
        webReceivedBinary = null
        webBinaryQueue.clear()

        isWebConnected = false
        isWebWaiting = false
        isWebConnecting = false
    }
}
