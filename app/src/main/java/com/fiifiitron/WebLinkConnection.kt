
package com.fiifiitron

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Connexion GAME LINK par Internet.
 *
 * Premier téléphone : joueur 1, en attente.
 * Deuxième téléphone : joueur 2.
 *
 * Transporte les messages texte de contrôle et les paquets
 * binaires destinés au futur transfert série SameBoy.
 */
class WebLinkConnection(
    private val listener: Listener
) {

    interface Listener {
        fun onStatusChanged(status: Status, message: String)
        fun onMessageReceived(message: String)
        fun onBinaryMessageReceived(message: ByteArray) {}
        fun onRoomCreated(code: String) {}
        fun onPlayerAssigned(player: Int) {}
    }

    enum class Status {
        IDLE,
        CREATING,
        WAITING_FOR_PLAYER,
        CONNECTING,
        CONNECTED,
        DISCONNECTED,
        ERROR
    }

    companion object {
        const val SERVER_URL =
            "https://fiifiitron.philippe-pruneau62440.workers.dev"

        private const val ROOM_CODE_LENGTH = 8
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val closed = AtomicBoolean(false)

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    var roomCode: String = ""
        private set

    @Volatile
    var playerNumber: Int = 0
        private set

    @Volatile
    private var intentionalClose = false

    fun createRoom() {
        if (closed.get()) return

        closeSocket()
        intentionalClose = false
        roomCode = ""
        playerNumber = 0

        notifyStatus(
            Status.CREATING,
            "CRÉATION DE LA SALLE..."
        )

        val request = Request.Builder()
            .url("$SERVER_URL/api/create")
            .get()
            .build()

        client.newCall(request).enqueue(
            object : okhttp3.Callback {

                override fun onFailure(
                    call: okhttp3.Call,
                    exception: java.io.IOException
                ) {
                    if (closed.get()) return

                    notifyStatus(
                        Status.ERROR,
                        "ERREUR SERVEUR : ${exception.message ?: "CONNEXION IMPOSSIBLE"}"
                    )
                }

                override fun onResponse(
                    call: okhttp3.Call,
                    response: Response
                ) {
                    response.use {
                        if (closed.get()) return

                        if (!it.isSuccessful) {
                            notifyStatus(
                                Status.ERROR,
                                "ERREUR CRÉATION SALLE : HTTP ${it.code}"
                            )
                            return
                        }

                        try {
                            val body = it.body?.string()
                                ?: throw IllegalStateException(
                                    "RÉPONSE SERVEUR VIDE"
                                )

                            val json = JSONObject(body)

                            if (!json.optBoolean("success")) {
                                throw IllegalStateException(
                                    "CRÉATION DE SALLE REFUSÉE"
                                )
                            }

                            val code = json.getString("roomCode")
                            val wsUrl = json.getString("websocketUrl")

                            if (!code.matches(
                                    Regex("[A-Z0-9]{$ROOM_CODE_LENGTH}")
                                )
                            ) {
                                throw IllegalStateException(
                                    "CODE DE SALLE INVALIDE"
                                )
                            }

                            roomCode = code
                            notifyRoomCreated(code)

                            connectWebSocket(
                                wsUrl,
                                waitingForPlayer = true
                            )

                        } catch (exception: Exception) {
                            notifyStatus(
                                Status.ERROR,
                                "RÉPONSE SERVEUR INVALIDE : ${exception.message}"
                            )
                        }
                    }
                }
            }
        )
    }

    fun joinRoom(codeInput: String) {
        if (closed.get()) return

        val code = codeInput
            .trim()
            .uppercase()

        if (!code.matches(
                Regex("[A-Z0-9]{$ROOM_CODE_LENGTH}")
            )
        ) {
            notifyStatus(
                Status.ERROR,
                "LE CODE DOIT CONTENIR 8 CARACTÈRES"
            )
            return
        }

        closeSocket()
        intentionalClose = false

        roomCode = code
        playerNumber = 0

        notifyStatus(
            Status.CONNECTING,
            "RECHERCHE DE LA SALLE $code..."
        )

        val wsUrl =
            "wss://fiifiitron.philippe-pruneau62440.workers.dev/room/$code"

        connectWebSocket(
            wsUrl,
            waitingForPlayer = false
        )
    }

    private fun connectWebSocket(
        url: String,
        waitingForPlayer: Boolean
    ) {
        if (closed.get()) return

        val request = Request.Builder()
            .url(url)
            .build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response
                ) {
                    if (closed.get()) {
                        webSocket.close(1000, "Application fermée")
                        return
                    }

                    notifyStatus(
                        if (waitingForPlayer) {
                            Status.WAITING_FOR_PLAYER
                        } else {
                            Status.CONNECTING
                        },
                        if (waitingForPlayer) {
                            "SALLE CRÉÉE : EN ATTENTE DU JOUEUR"
                        } else {
                            "SERVEUR CONTACTÉ : IDENTIFICATION..."
                        }
                    )
                }

                override fun onMessage(
                    webSocket: WebSocket,
                    text: String
                ) {
                    if (closed.get()) return

                    processServerMessage(
                        text,
                        waitingForPlayer
                    )
                }

                /**
                 * Réception des paquets binaires envoyés
                 * par le téléphone distant.
                 */
                override fun onMessage(
                    webSocket: WebSocket,
                    bytes: ByteString
                ) {
                    if (closed.get()) return

                    try {
                        listener.onBinaryMessageReceived(
                            bytes.toByteArray()
                        )
                    } catch (_: Exception) {
                        // Une erreur de traitement ne doit pas
                        // faire tomber la connexion WebSocket.
                    }
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    throwable: Throwable,
                    response: Response?
                ) {
                    if (closed.get() || intentionalClose) return

                    val detail = response?.let {
                        "HTTP ${it.code}"
                    } ?: (throwable.message ?: "ERREUR RÉSEAU")

                    notifyStatus(
                        Status.ERROR,
                        "CONNEXION WEB IMPOSSIBLE : $detail"
                    )
                }

                override fun onClosed(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    if (closed.get() || intentionalClose) return

                    notifyStatus(
                        Status.DISCONNECTED,
                        "CONNEXION FERMÉE : $reason"
                    )
                }
            }
        )
    }

    private fun processServerMessage(
        message: String,
        waitingForPlayer: Boolean
    ) {
        try {
            val json = JSONObject(message)

            when (json.optString("type")) {

                "CONNECTED" -> {
                    playerNumber = json.optInt("player", 0)

                    notifyPlayerAssigned(playerNumber)

                    if (waitingForPlayer) {
                        notifyStatus(
                            Status.WAITING_FOR_PLAYER,
                            "JOUEUR $playerNumber : EN ATTENTE DU DEUXIÈME JOUEUR"
                        )
                    } else {
                        notifyStatus(
                            Status.CONNECTED,
                            "JOUEUR $playerNumber CONNECTÉ"
                        )
                    }
                }

                "PLAYER_JOINED" -> {
                    notifyStatus(
                        Status.CONNECTED,
                        "LES DEUX JOUEURS SONT CONNECTÉS"
                    )
                }

                "PLAYER_DISCONNECTED" -> {
                    notifyStatus(
                        Status.DISCONNECTED,
                        "L'AUTRE JOUEUR S'EST DÉCONNECTÉ"
                    )
                }

                else -> {
                    listener.onMessageReceived(message)
                }
            }

        } catch (_: Exception) {
            listener.onMessageReceived(message)
        }
    }

    /**
     * Envoie un message texte de contrôle.
     */
    fun sendMessage(message: String): Boolean {
        if (closed.get()) return false

        return try {
            webSocket?.send(message) == true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Envoie un paquet binaire au téléphone distant.
     *
     * Le Worker Cloudflare relaie les trames binaires
     * sans les modifier.
     */
    fun sendBinaryMessage(message: ByteArray): Boolean {
        if (closed.get() || message.isEmpty()) return false

        return try {
            webSocket?.send(
                ByteString.of(*message)
            ) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun closeSocket() {
        intentionalClose = true

        try {
            webSocket?.close(1000, "Nouvelle connexion")
        } catch (_: Exception) {
        }

        webSocket = null
    }

    fun disconnect() {
        if (!closed.compareAndSet(false, true)) return

        intentionalClose = true

        try {
            webSocket?.close(1000, "Déconnexion demandée")
        } catch (_: Exception) {
        }

        webSocket = null

        notifyStatus(
            Status.IDLE,
            "GAME LINK WEB DÉCONNECTÉ"
        )
    }

    private fun notifyStatus(
        status: Status,
        message: String
    ) {
        listener.onStatusChanged(status, message)
    }

    private fun notifyRoomCreated(code: String) {
        listener.onRoomCreated(code)
    }

    private fun notifyPlayerAssigned(player: Int) {
        listener.onPlayerAssigned(player)
    }
}
