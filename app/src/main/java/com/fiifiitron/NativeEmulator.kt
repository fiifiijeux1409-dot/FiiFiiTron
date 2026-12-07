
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

    @Volatile
    private var serialBitRequestListener:
        ((Long, Boolean) -> Unit)? = null

    @Volatile
    private var serialBitResponseListener:
        ((Long, Boolean) -> Unit)? = null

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

    // =====================================================
    // ACTION REPLAY / GAMESHARK / GAME GENIE
    // =====================================================

    /**
     * Supprime tous les codes actuellement chargés.
     */
    fun resetCheats(): Boolean {
        if (!isCreated) return false

        return try {
            nativeResetCheats(nativeHandle)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Ajoute un code GameShark ou Game Genie.
     *
     * Formats pris en charge par SameBoy :
     * GameShark : 8 caractères hexadécimaux.
     * Game Genie : 6 ou 9 caractères.
     */
    fun addCheat(
        code: String,
        description: String,
        enabled: Boolean = true
    ): Boolean {
        if (!isCreated) return false

        val cleanCode = code.trim()
            .replace("-", "")
            .replace(" ", "")
            .uppercase()

        if (cleanCode.isEmpty()) return false

        return try {
            nativeImportCheat(
                nativeHandle,
                cleanCode,
                description,
                enabled
            )
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Active ou désactive globalement les triches.
     */
    fun setCheatsEnabled(enabled: Boolean): Boolean {
        if (!isCreated) return false

        return try {
            nativeSetCheatsEnabled(
                nativeHandle,
                enabled
            )
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Recharge une liste complète de codes.
     * Permet de gérer les activations individuelles :
     * on efface puis on réimporte chaque code avec son état.
     */
    fun applyCheats(
        cheats: List<ReplayCheat>,
        globallyEnabled: Boolean = true
    ): Boolean {
        if (!isCreated) return false

        if (!resetCheats()) return false

        for (cheat in cheats) {
            if (!addCheat(
                    code = cheat.code,
                    description = cheat.name,
                    enabled = cheat.enabled
                )
            ) {
                return false
            }
        }

        return setCheatsEnabled(globallyEnabled)
    }

    // =====================================================
    // GAME LINK
    // =====================================================

    fun setSerialByteListener(
        listener: ((Int) -> Unit)?
    ) {
        serialByteListener = listener
    }

    fun setSerialBitRequestListener(
        listener: ((Long, Boolean) -> Unit)?
    ) {
        serialBitRequestListener = listener
    }

    fun setSerialBitResponseListener(
        listener: ((Long, Boolean) -> Unit)?
    ) {
        serialBitResponseListener = listener
    }

    fun onNativeSerialByte(value: Int) {
        try {
            serialByteListener?.invoke(value and 0xFF)
        } catch (_: Throwable) {
        }
    }

    fun onNativeSerialBitRequested(
        sequence: Long,
        localBit: Boolean
    ) {
        try {
            serialBitRequestListener?.invoke(
                sequence,
                localBit
            )
        } catch (_: Throwable) {
        }
    }

    fun onNativeSerialBitResponse(
        sequence: Long,
        remoteBit: Boolean
    ) {
        try {
            serialBitResponseListener?.invoke(
                sequence,
                remoteBit
            )
        } catch (_: Throwable) {
        }

        receiveSerialBitResponse(sequence, remoteBit)
    }

    fun receiveSerialBitResponse(
        sequence: Long,
        remoteBit: Boolean
    ): Boolean {
        if (!isCreated || sequence < 0L) return false

        return try {
            nativeProvideSerialBit(
                nativeHandle,
                sequence,
                remoteBit
            )
            true
        } catch (_: Throwable) {
            false
        }
    }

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

    // =====================================================
    // SAUVEGARDES
    // =====================================================

    fun getBatterySaveSize(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetBatterySaveSize(nativeHandle).coerceAtLeast(0)
        } catch (_: Throwable) {
            0
        }
    }

    fun saveBattery(): ByteArray? {
        if (!isCreated) return null

        return try {
            nativeSaveBattery(nativeHandle)
        } catch (_: Throwable) {
            null
        }
    }

    fun loadBattery(data: ByteArray): Boolean {
        if (!isCreated || data.isEmpty()) return false

        return try {
            nativeLoadBattery(nativeHandle, data)
        } catch (_: Throwable) {
            false
        }
    }

    // =====================================================
    // EMULATION
    // =====================================================

    fun runFrame(): IntArray? {
        if (!isCreated) {
            throw IllegalStateException(
                "HANDLE SAMEBOY INVALIDE"
            )
        }

        val frame = nativeRunFrame(nativeHandle)

        if (frame == null) {
            val diagnostic =
                nativeGetLastFrameError(nativeHandle)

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

    fun runLinkedFrames(
        other: NativeEmulator
    ): Pair<IntArray, IntArray> {
        if (!isCreated || !other.isCreated) {
            throw IllegalStateException(
                "LES DEUX HANDLES SAMEBOY DOIVENT ÊTRE CRÉÉS"
            )
        }

        if (this === other || nativeHandle == other.nativeHandle) {
            throw IllegalArgumentException(
                "LES DEUX JOUEURS DOIVENT UTILISER DEUX CONSOLES DISTINCTES"
            )
        }

        val combined = nativeRunLinkedFrames(
            nativeHandle,
            other.nativeHandle
        ) ?: throw IllegalStateException(
            "ERREUR : IMAGE LINK SOLO SYNCHRONISÉE INDISPONIBLE"
        )

        val frameSize = getWidth() * getHeight()
        val expectedSize = frameSize * 2

        if (combined.size != expectedSize) {
            throw IllegalStateException(
                "IMAGE LINK SOLO INVALIDE : " +
                    "${combined.size} PIXELS AU LIEU DE $expectedSize"
            )
        }

        val frame1 = combined.copyOfRange(0, frameSize)
        val frame2 = combined.copyOfRange(frameSize, expectedSize)

        return Pair(frame1, frame2)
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

    // =====================================================
    // DIAGNOSTICS GAME LINK
    // =====================================================

    fun getSerialTransferCount(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetSerialTransferCount(nativeHandle)
        } catch (_: Throwable) {
            0
        }
    }

    fun getSerialByteCount(): Int {
        if (!isCreated) return 0

        return try {
            nativeGetSerialByteCount(nativeHandle)
        } catch (_: Throwable) {
            0
        }
    }

    fun getLastSerialByte(): Int {
        if (!isCreated) return -1

        return try {
            nativeGetLastSerialByte(nativeHandle)
        } catch (_: Throwable) {
            -1
        }
    }

    // =====================================================
    // FERMETURE
    // =====================================================

    fun close() {
        if (nativeHandle == 0L) return

        serialByteListener = null
        serialBitRequestListener = null
        serialBitResponseListener = null

        nativeDestroy(nativeHandle)
        nativeHandle = 0L
    }

    // =====================================================
    // JNI NATIF
    // =====================================================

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

    private external fun nativeRunLinkedFrames(
        firstHandle: Long,
        secondHandle: Long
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

    private external fun nativeProvideSerialBit(
        handle: Long,
        sequence: Long,
        remoteBit: Boolean
    )

    // =====================================================
    // JNI ACTION REPLAY
    // =====================================================

    private external fun nativeResetCheats(
        handle: Long
    ): Boolean

    private external fun nativeImportCheat(
        handle: Long,
        code: String,
        description: String,
        enabled: Boolean
    ): Boolean

    private external fun nativeSetCheatsEnabled(
        handle: Long,
        enabled: Boolean
    ): Boolean
}

/**
 * Représente un code de triche enregistré.
 */
data class ReplayCheat(
    val name: String,
    val code: String,
    val enabled: Boolean = true
)
