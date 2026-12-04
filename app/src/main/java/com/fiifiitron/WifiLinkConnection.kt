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
 * Cette première version établit une liaison TCP fiable entre deux téléphones
 * sur le même réseau Wi-Fi. Le protocole des bits du câble Link sera ajouté
 * dans une étape suivante.
 */
class WifiLinkConnection(
    private val listener: Listener
) {

    interface Listener {
        fun onStatusChanged(status: Status, message: String)
        fun onMessageReceived(message: String)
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

        fun getLocalWifiAddress(): String? {
            try {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val networkInterface = interfaces.nextElement()
                    if (!networkInterface.isUp || networkInterface.isLoopback) {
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
    }

    private val executor: ExecutorService = Executors.newCachedThreadPool()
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

    fun isConnected(): Boolean = connected.get()

    fun startHost(port: Int = DEFAULT_PORT) {
        if (closed.get()) return

        executor.execute {
            try {
                notifyStatus(Status.WAITING_FOR_PLAYER, "EN ATTENTE DU JOUEUR")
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
                        "ERREUR HÔTE : ${exception.message ?: "CONNEXION IMPOSSIBLE"}"
                    )
                }
            }
        }
    }

    fun joinHost(hostAddress: String, port: Int = DEFAULT_PORT) {
        if (closed.get()) return

        val address = hostAddress.trim()
        if (address.isEmpty()) {
            notifyStatus(Status.ERROR, "ADRESSE IP MANQUANTE")
            return
        }

        executor.execute {
            try {
                notifyStatus(Status.CONNECTING, "CONNEXION EN COURS")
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
                        "CONNEXION IMPOSSIBLE : ${exception.message ?: "VÉRIFIE L'ADRESSE IP"}"
                    )
                }
            }
        }
    }

    private fun establishConnection(client: Socket) {
        try {
            client.tcpNoDelay = true
            client.keepAlive = true
            socket = client
            input = DataInputStream(BufferedInputStream(client.getInputStream()))
            output = DataOutputStream(BufferedOutputStream(client.getOutputStream()))
            connected.set(true)

            notifyStatus(
                Status.CONNECTED,
                "TÉLÉPHONE CONNECTÉ : ${client.inetAddress.hostAddress}"
            )

            listenForMessages()
        } catch (exception: Exception) {
            disconnectWithError(exception)
        }
    }

    /**
     * Envoie un message de test ou de contrôle.
     * Chaque message est préfixé par sa longueur sur 4 octets.
     */
    fun sendMessage(message: String): Boolean {
        if (!connected.get() || closed.get()) return false

        val bytes = message.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_MESSAGE_LENGTH) return false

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

    private fun listenForMessages() {
        executor.execute {
            try {
                while (!closed.get() && connected.get()) {
                    val stream = input ?: break
                    val length = stream.readInt()

                    if (length < 0 || length > MAX_MESSAGE_LENGTH) {
                        throw SocketException("TAILLE DE MESSAGE INVALIDE")
                    }

                    val bytes = ByteArray(length)
                    stream.readFully(bytes)
                    listener.onMessageReceived(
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

    private fun disconnectWithError(exception: Exception) {
        if (connected.getAndSet(false)) {
            closeSocketOnly()
            notifyStatus(
                Status.DISCONNECTED,
                "JOUEUR DÉCONNECTÉ : ${exception.message ?: "LIAISON INTERROMPUE"}"
            )
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return

        connected.set(false)
        closeSocketOnly()

        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null

        notifyStatus(Status.IDLE, "GAME LINK DÉCONNECTÉ")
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

    private fun notifyStatus(status: Status, message: String) {
        listener.onStatusChanged(status, message)
    }

}
