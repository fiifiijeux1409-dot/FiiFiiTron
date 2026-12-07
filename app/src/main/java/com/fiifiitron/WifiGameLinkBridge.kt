
package com.fiifiitron

import java.util.concurrent.ConcurrentHashMap

/**
 * Pont entre SameBoy et le Game Link local Wi-Fi.
 *
 * Les échanges série utilisent désormais les bits individuels.
 * Link Solo et les sauvegardes ne sont pas modifiés.
 */
class WifiGameLinkBridge(
    private val emulator: NativeEmulator,
    private val onStatus: (WifiLinkConnection.Status, String) -> Unit
) : WifiLinkConnection.Listener {

    private val connection = WifiLinkConnection(this)

    /**
     * Bits que notre Game Boy prépare à transmettre,
     * indexés par le numéro de séquence.
     */
    private val localBits =
        ConcurrentHashMap<Long, Boolean>()

    init {
        emulator.setSerialByteListener(null)

        emulator.setSerialBitRequestListener { sequence, localBit ->
            if (sequence >= 0L && connection.isConnected()) {
                localBits[sequence] = localBit

                // Évite de conserver des entrées anciennes.
                if (localBits.size > 64) {
                    val oldest = localBits.keys
                        .filter { it < sequence - 32L }

                    oldest.forEach { localBits.remove(it) }
                }

                connection.sendSerialBitRequest(
                    sequence,
                    localBit
                )
            }
        }
    }

    fun host(port: Int = WifiLinkConnection.DEFAULT_PORT) {
        localBits.clear()
        connection.startHost(port)
    }

    fun join(
        address: String,
        port: Int = WifiLinkConnection.DEFAULT_PORT
    ) {
        localBits.clear()
        connection.joinHost(address, port)
    }

    fun isConnected(): Boolean = connection.isConnected()

    override fun onStatusChanged(
        status: WifiLinkConnection.Status,
        message: String
    ) {
        if (status != WifiLinkConnection.Status.CONNECTED) {
            localBits.clear()
        }

        onStatus(status, message)
    }

    override fun onMessageReceived(message: String) {
        // Aucun échange série par octets ici.
        // Les paquets série sont traités par WifiLinkConnection.
    }

    /**
     * Le téléphone distant demande le bit que notre console
     * doit lui renvoyer pour cette séquence.
     */
    override fun onSerialBitRequested(
        sequence: Long,
        localBit: Boolean
    ) {
        if (!connection.isConnected()) return

        val bitToReturn = localBits.remove(sequence) ?: true

        connection.sendSerialBitResponse(
            sequence,
            bitToReturn
        )
    }

    /**
     * Le téléphone distant nous renvoie son bit.
     */
    override fun onSerialBitResponse(
        sequence: Long,
        remoteBit: Boolean
    ) {
        emulator.receiveSerialBitResponse(
            sequence,
            remoteBit
        )
    }

    fun close() {
        localBits.clear()

        emulator.setSerialByteListener(null)
        emulator.setSerialBitRequestListener(null)
        emulator.setSerialBitResponseListener(null)

        connection.close()
    }
}
