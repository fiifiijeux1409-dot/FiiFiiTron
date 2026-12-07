
package com.fiifiitron

/**
 * Relie les octets série de SameBoy à la connexion TCP locale.
 *
 * Ne modifie ni Link Solo ni les sauvegardes.
 */
class WifiGameLinkBridge(
    private val emulator: NativeEmulator,
    private val onStatus: (WifiLinkConnection.Status, String) -> Unit
) : WifiLinkConnection.Listener {

    companion object {
        private const val SERIAL_BYTE_PREFIX = "LOCAL_SERIAL_BYTE:"
    }

    private val connection = WifiLinkConnection(this)

    init {
        emulator.setSerialByteListener { value ->
            if (connection.isConnected()) {
                connection.sendMessage(
                    SERIAL_BYTE_PREFIX + (value and 0xFF)
                )
            }
        }
    }

    fun host(port: Int = WifiLinkConnection.DEFAULT_PORT) {
        connection.startHost(port)
    }

    fun join(
        address: String,
        port: Int = WifiLinkConnection.DEFAULT_PORT
    ) {
        connection.joinHost(address, port)
    }

    fun isConnected(): Boolean = connection.isConnected()

    override fun onStatusChanged(
        status: WifiLinkConnection.Status,
        message: String
    ) {
        onStatus(status, message)
    }

    override fun onMessageReceived(message: String) {
        if (!message.startsWith(SERIAL_BYTE_PREFIX)) return

        val value = message
            .removePrefix(SERIAL_BYTE_PREFIX)
            .toIntOrNull()
            ?: return

        if (value in 0..255) {
            emulator.receiveSerialByte(value)
        }
    }

    override fun onSerialBitRequested(
        sequence: Long,
        localBit: Boolean
    ) {
        // Réservé à la synchronisation bit par bit.
    }

    override fun onSerialBitResponse(
        sequence: Long,
        remoteBit: Boolean
    ) {
        // Réservé à la synchronisation bit par bit.
    }

    fun close() {
        emulator.setSerialByteListener(null)
        connection.close()
    }
}
