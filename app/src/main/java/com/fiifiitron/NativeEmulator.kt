
package com.fiifiitron

class NativeEmulator {

    companion object {
        private var libraryError: String? = null

        private val libraryLoaded: Boolean = try {
            System.loadLibrary("fiifiitron")
            true
        } catch (error: Throwable) {
            libraryError =
                "${error.javaClass.simpleName}: ${error.message}"
            false
        }

        fun getLibraryError(): String? = libraryError
    }

    private var nativeHandle: Long = 0L

    @Volatile
    private var serialByteListener: ((Int) -> Unit)? = null

    val isCreated: Boolean
        get() = nativeHandle != 0L

    fun create(): Boolean {
        if (!libraryLoaded) return false
        if (nativeHandle != 0L) return true

        return try {
            nativeHandle = nativeCreate()
            nativeHandle != 0L
        } catch (error: Throwable) {
            libraryError =
                "${error.javaClass.simpleName}: ${error.message}"
            false
        }
    }

    fun loadRom(data: ByteArray): Boolean {
        if (!isCreated || data.isEmpty()) return false

        return try {
            nativeLoadRom(nativeHandle, data)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Installe le récepteur des octets série envoyés
     * par le moteur natif.
     */
    fun setSerialByteListener(
        listener: ((Int) -> Unit)?
    ) {
        serialByteListener = listener
    }

    /**
     * Point d'entrée appelé par SameBoy via JNI
     * lorsqu'un octet série doit être transmis.
     */
    fun onNativeSerialByte(value: Int) {
        try {
            serialByteListener?.invoke(value and 0xFF)
        } catch (_: Throwable) {
            // Une erreur réseau ne doit pas faire planter l'émulateur.
        }
    }

    /**
     * Injecte dans SameBoy un octet reçu du téléphone distant.
     * Cette fonction sera utilisée par le pont réseau série.
     */
    fun receiveSerialByte(value: Int): Boolean {
        if (!isCreated) return false

        return try {
            nativeQueueSerialByte(
                nativeHandle,
                value and 0xFF
            )
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Renvoie la taille du bloc de sauvegarde SameBoy.
     * Ce bloc contient les données de cartouche et le RTC.
     */
    fun getBatterySaveSize(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetBatterySaveSize(nativeHandle).coerceAtLeast(0)
        } catch (_: Throwable) {
            0
        }
    }

    /**
     * Crée une sauvegarde complète de la cartouche.
     */
    fun saveBattery(): ByteArray? {
        if (!isCreated) return null

        return try {
            nativeSaveBattery(nativeHandle)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Restaure les données de cartouche et le RTC.
     */
    fun loadBattery(data: ByteArray): Boolean {
        if (!isCreated || data.isEmpty()) return false

        return try {
            nativeLoadBattery(nativeHandle, data)
        } catch (_: Throwable) {
            false
        }
    }

    fun runFrame(): IntArray? {
        if (!isCreated) {
            throw IllegalStateException(
                "HANDLE SAMEBOY INVALIDE"
            )
        }

        val frame = nativeRunFrame(nativeHandle)

        if (frame == null) {
            val diagnostic = nativeGetLastFrameError(nativeHandle)

            val message = when (diagnostic) {
                1 -> "DIAGNOSTIC 1 : HANDLE SAMEBOY INVALIDE"
                2 -> "DIAGNOSTIC 2 : MOTEUR SAMEBOY ABSENT"
                3 -> "DIAGNOSTIC 3 : ALLOCATION IMAGE ANDROID IMPOSSIBLE"
                4 -> "DIAGNOSTIC 4 : ERREUR TRANSFERT DES PIXELS JNI"
                else -> "DIAGNOSTIC $diagnostic : ERREUR IMAGE INCONNUE"
            }

            throw IllegalStateException(message)
        }

        return frame
    }

    fun setButton(button: Int, pressed: Boolean) {
        if (!isCreated) return
        nativeSetButton(nativeHandle, button, pressed)
    }

    fun readAudio(frames: Int = 1024): ShortArray? {
        if (!isCreated || frames <= 0) return null
        return nativeReadAudio(nativeHandle, frames)
    }

    fun getWidth(): Int = nativeGetWidth()

    fun getHeight(): Int = nativeGetHeight()

    /**
     * Nombre de transferts série détectés.
     */
    fun getSerialTransferCount(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetSerialTransferCount(nativeHandle)
        } catch (_: Throwable) {
            0
        }
    }

    /**
     * Nombre d'octets série complets détectés.
     */
    fun getSerialByteCount(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetSerialByteCount(nativeHandle)
        } catch (_: Throwable) {
            0
        }
    }

    /**
     * Dernier octet série observé.
     * Renvoie -1 si indisponible.
     */
    fun getLastSerialByte(): Int {
        if (!isCreated) return -1

        return try {
            nativeGetLastSerialByte(nativeHandle)
        } catch (_: Throwable) {
            -1
        }
    }

    fun close() {
        if (nativeHandle == 0L) return

        serialByteListener = null

        nativeDestroy(nativeHandle)
        nativeHandle = 0L
    }

    private external fun nativeCreate(): Long

    private external fun nativeDestroy(handle: Long)

    private external fun nativeLoadRom(
        handle: Long,
        rom: ByteArray
    ): Boolean

    private external fun nativeGetBatterySaveSize(
        handle: Long
    ): Int

    private external fun nativeSaveBattery(
        handle: Long
    ): ByteArray?

    private external fun nativeLoadBattery(
        handle: Long,
        data: ByteArray
    ): Boolean

    private external fun nativeRunFrame(
        handle: Long
    ): IntArray?

    private external fun nativeGetLastFrameError(
        handle: Long
    ): Int

    private external fun nativeSetButton(
        handle: Long,
        button: Int,
        pressed: Boolean
    )

    private external fun nativeReadAudio(
        handle: Long,
        requestedFrames: Int
    ): ShortArray?

    private external fun nativeGetWidth(): Int

    private external fun nativeGetHeight(): Int

    private external fun nativeGetSerialTransferCount(
        handle: Long
    ): Int

    private external fun nativeGetSerialByteCount(
        handle: Long
    ): Int

    private external fun nativeGetLastSerialByte(
        handle: Long
    ): Int

    private external fun nativeQueueSerialByte(
        handle: Long,
        value: Int
    ): Boolean
}
