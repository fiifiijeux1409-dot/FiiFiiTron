
package com.fiifiitron

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Connexion réseau locale de FiiFiiTron.
 *
 * Transport TCP pour :
 * - les messages de contrôle GAME LINK ;
 * - les demandes de transfert d'un bit série ;
 * - les réponses aux transferts de bits série.
 *
 * Le moteur SameBoy sera raccordé à ces échanges dans l'étape suivante.
 */
class WifiLinkConnection(
    private val listener: Listener
) {

    interface Listener {
        fun onStatusChanged(status: Status, message: String)
        fun onMessageReceived(message: String)

        /**
         * Appelé lorsqu'un téléphone demande le bit série distant.
         * Le moteur devra fournir la réponse depuis son thread d'émulation.
         */
        fun onSerialBitRequested(sequence: Long, localBit: Boolean) {}

        /**
         * Appelé lorsqu'une réponse de bit série est reçue.
         */
        fun onSerialBitResponse(sequence: Long, remoteBit: Boolean) {}
    }

    enum class Status {
        IDLE,
        WAITING_FOR_PLAYER,
        CONNECTING,
        CONNECTED,
        DISCONNECTED,
        ERROR
    }

    companion object {
        const val DEFAULT_PORT = 56400

        private const val MAX_MESSAGE_LENGTH = 4096

        private const val SERIAL_REQUEST_PREFIX = "SERIAL_REQ:"
        private const val SERIAL_RESPONSE_PREFIX = "SERIAL_RES:"

        fun getLocalWifiAddress(): String? {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces()

                while (interfaces.hasMoreElements()) {
                    val networkInterface = interfaces.nextElement()

                    if (!networkInterface.isUp ||
                        networkInterface.isLoopback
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

                null
            } catch (_: Exception) {
                null
            }
        }
    }

    private val executor: ExecutorService =
        Executors.newCachedThreadPool()

    private val closed = AtomicBoolean(false)
    private val connected = AtomicBoolean(false)

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var socket: Socket? = null

    @Volatile
    private var input: DataInputStream? = null

    @Volatile
    private var output: DataOutputStream? = null

    fun isConnected(): Boolean {
        return connected.get()
    }

    /**
     * Crée une partie et attend le second téléphone.
     */
    fun startHost(port: Int = DEFAULT_PORT) {
        if (closed.get()) return

        executor.execute {
            try {
                notifyStatus(
                    Status.WAITING_FOR_PLAYER,
                    "EN ATTENTE DU JOUEUR"
                )

                val server = ServerSocket(port)
                server.reuseAddress = true
                serverSocket = server

                if (closed.get()) {
                    server.close()
                    return@execute
                }

                val client = server.accept()

                if (closed.get()) {
                    client.close()
                    return@execute
                }

                server.close()
                serverSocket = null

                establishConnection(client)

            } catch (exception: Exception) {
                if (!closed.get()) {
                    notifyStatus(
                        Status.ERROR,
                        "ERREUR HÔTE : ${
                            exception.message
                                ?: "CONNEXION IMPOSSIBLE"
                        }"
                    )
                }
            }
        }
    }

    /**
     * Rejoint une partie avec l'adresse IP de l'hôte.
     */
    fun joinHost(
        hostAddress: String,
        port: Int = DEFAULT_PORT
    ) {
        if (closed.get()) return

        val address = hostAddress.trim()

        if (address.isEmpty()) {
            notifyStatus(
                Status.ERROR,
                "ADRESSE IP MANQUANTE"
            )
            return
        }

        executor.execute {
            try {
                notifyStatus(
                    Status.CONNECTING,
                    "CONNEXION EN COURS"
                )

                val client = Socket()

                client.tcpNoDelay = true
                client.keepAlive = true

                client.connect(
                    java.net.InetSocketAddress(address, port),
                    8000
                )

                if (closed.get()) {
                    client.close()
                    return@execute
                }

                establishConnection(client)

            } catch (exception: Exception) {
                if (!closed.get()) {
                    notifyStatus(
                        Status.ERROR,
                        "CONNEXION IMPOSSIBLE : ${
                            exception.message
                                ?: "VÉRIFIE L'ADRESSE IP"
                        }"
                    )
                }
            }
        }
    }

    /**
     * Prépare les flux réseau et démarre la réception.
     */
    private fun establishConnection(client: Socket) {
        try {
            client.tcpNoDelay = true
            client.keepAlive = true

            socket = client

            input = DataInputStream(
                BufferedInputStream(client.getInputStream())
            )

            output = DataOutputStream(
                BufferedOutputStream(client.getOutputStream())
            )

            connected.set(true)

            notifyStatus(
                Status.CONNECTED,
                "TÉLÉPHONE CONNECTÉ : ${
                    client.inetAddress.hostAddress
                }"
            )

            listenForMessages()

        } catch (exception: Exception) {
            disconnectWithError(exception)
        }
    }

    /**
     * Envoie un message de contrôle classique.
     */
    fun sendMessage(message: String): Boolean {
        if (!connected.get() || closed.get()) {
            return false
        }

        val bytes = message.toByteArray(Charsets.UTF_8)

        if (bytes.size > MAX_MESSAGE_LENGTH) {
            return false
        }

        return sendPacket(bytes)
    }

    /**
     * Demande au téléphone distant son bit série.
     *
     * localBit correspond au bit que le téléphone demandeur
     * souhaite transmettre à l'autre Game Boy.
     */
    fun sendSerialBitRequest(
        sequence: Long,
        localBit: Boolean
    ): Boolean {
        if (sequence < 0L) return false

        val bit = if (localBit) 1 else 0

        val packet = (
            SERIAL_REQUEST_PREFIX +
                sequence +
                ":" +
                bit
            ).toByteArray(Charsets.UTF_8)

        return sendPacket(packet)
    }

    /**
     * Renvoie le bit série demandé par le téléphone distant.
     *
     * Cette méthode devra être appelée lorsque le moteur
     * SameBoy aura déterminé le bit à transmettre.
     */
    fun sendSerialBitResponse(
        sequence: Long,
        remoteBit: Boolean
    ): Boolean {
        if (sequence < 0L) return false

        val bit = if (remoteBit) 1 else 0

        val packet = (
            SERIAL_RESPONSE_PREFIX +
                sequence +
                ":" +
                bit
            ).toByteArray(Charsets.UTF_8)

        return sendPacket(packet)
    }

    /**
     * Écrit un paquet complet.
     *
     * La longueur est envoyée sur quatre octets,
     * suivie du contenu du paquet.
     */
    private fun sendPacket(bytes: ByteArray): Boolean {
        if (!connected.get() || closed.get()) {
            return false
        }

        if (bytes.size > MAX_MESSAGE_LENGTH) {
            return false
        }

        return try {
            synchronized(this) {
                val stream = output ?: return false

                stream.writeInt(bytes.size)
                stream.write(bytes)
                stream.flush()
            }

            true

        } catch (exception: Exception) {
            disconnectWithError(exception)
            false
        }
    }

    /**
     * Écoute les paquets reçus.
     */
    private fun listenForMessages() {
        executor.execute {
            try {
                while (!closed.get() && connected.get()) {
                    val stream = input ?: break

                    val length = stream.readInt()

                    if (length <= 0 ||
                        length > MAX_MESSAGE_LENGTH
                    ) {
                        throw SocketException(
                            "TAILLE DE PAQUET INVALIDE"
                        )
                    }

                    val bytes = ByteArray(length)

                    stream.readFully(bytes)

                    processPacket(
                        String(bytes, Charsets.UTF_8)
                    )
                }

            } catch (exception: Exception) {
                if (!closed.get()) {
                    disconnectWithError(exception)
                }
            }
        }
    }

    /**
     * Distingue les paquets série des messages classiques.
     */
    private fun processPacket(packet: String) {
        when {
            packet.startsWith(SERIAL_REQUEST_PREFIX) -> {
                processSerialRequest(packet)
            }

            packet.startsWith(SERIAL_RESPONSE_PREFIX) -> {
                processSerialResponse(packet)
            }

            else -> {
                listener.onMessageReceived(packet)
            }
        }
    }

    /**
     * Traite une demande de bit série.
     */
    private fun processSerialRequest(packet: String) {
        val content = packet.removePrefix(
            SERIAL_REQUEST_PREFIX
        )

        val separator = content.lastIndexOf(':')

        if (separator <= 0) return

        val sequence = content
            .substring(0, separator)
            .toLongOrNull()
            ?: return

        val bitValue = content
            .substring(separator + 1)
            .toIntOrNull()
            ?: return

        if (sequence < 0L || bitValue !in 0..1) {
            return
        }

        listener.onSerialBitRequested(
            sequence,
            bitValue == 1
        )
    }

    /**
     * Traite la réponse du téléphone distant.
     */
    private fun processSerialResponse(packet: String) {
        val content = packet.removePrefix(
            SERIAL_RESPONSE_PREFIX
        )

        val separator = content.lastIndexOf(':')

        if (separator <= 0) return

        val sequence = content
            .substring(0, separator)
            .toLongOrNull()
            ?: return

        val bitValue = content
            .substring(separator + 1)
            .toIntOrNull()
            ?: return

        if (sequence < 0L || bitValue !in 0..1) {
            return
        }

        listener.onSerialBitResponse(
            sequence,
            bitValue == 1
        )
    }

    /**
     * Gère une interruption de la connexion.
     */
    private fun disconnectWithError(exception: Exception) {
        if (connected.getAndSet(false)) {
            closeSocketOnly()

            notifyStatus(
                Status.DISCONNECTED,
                "JOUEUR DÉCONNECTÉ : ${
                    exception.message
                        ?: "LIAISON INTERROMPUE"
                }"
            )
        }
    }

    /**
     * Ferme la connexion et libère les ressources.
     */
    fun close() {
        if (!closed.compareAndSet(false, true)) {
            return
        }

        connected.set(false)

        closeSocketOnly()

        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }

        serverSocket = null

        notifyStatus(
            Status.IDLE,
            "GAME LINK DÉCONNECTÉ"
        )

        executor.shutdownNow()
    }

    private fun closeSocketOnly() {
        try {
            input?.close()
        } catch (_: Exception) {
        }

        try {
            output?.close()
        } catch (_: Exception) {
        }

        try {
            socket?.close()
        } catch (_: Exception) {
        }

        input = null
        output = null
        socket = null
    }

    private fun notifyStatus(
        status: Status,
        message: String
    ) {
        listener.onStatusChanged(status, message)
    }
}
