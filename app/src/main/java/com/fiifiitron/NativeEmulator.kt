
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

    fun close() {
        if (nativeHandle == 0L) return

        nativeDestroy(nativeHandle)
        nativeHandle = 0L
    }

    private external fun nativeCreate(): Long

    private external fun nativeDestroy(handle: Long)

    private external fun nativeLoadRom(
        handle: Long,
        rom: ByteArray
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
}
