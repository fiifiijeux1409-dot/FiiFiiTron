
package com.fiifiitron

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Session GAME LINK locale de FiiFiiTron.
 *
 * Un téléphone héberge la partie.
 * Le deuxième téléphone rejoint avec son adresse IP.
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

            override fun onSerialBitRequested(
                sequence: Long,
                localBit: Boolean
            ) {
                // Le raccordement au moteur SameBoy
                // sera effectué dans le pont Game Link.
            }

            override fun onSerialBitResponse(
                sequence: Long,
                remoteBit: Boolean
            ) {
                // Le raccordement au moteur SameBoy
                // sera effectué dans le pont Game Link.
            }
        }
    )

    fun hostLocalGame(port: Int = WifiLinkConnection.DEFAULT_PORT) {
        receivedMessage = ""
        connection.startHost(port)
    }

    fun joinLocalGame(
        address: String,
        port: Int = WifiLinkConnection.DEFAULT_PORT
    ) {
        receivedMessage = ""
        connection.joinHost(address, port)
    }

    fun sendMessage(message: String): Boolean {
        return connection.sendMessage(message)
    }

    fun isLocalConnected(): Boolean {
        return connection.isConnected()
    }

    fun getLocalAddress(): String? {
        return WifiLinkConnection.getLocalWifiAddress()
    }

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
