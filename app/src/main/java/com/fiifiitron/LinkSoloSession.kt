package com.fiifiitron

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Deux consoles SameBoy indépendantes reliées localement.
 *
 * Les sauvegardes utilisent directement SaveStorage :
 * aucun dossier ni nom de fichier spécial LINK SOLO.
 */
class LinkSoloSession(
    private val saveStorage: SaveStorage,
    private val player1Name: String,
    private val player1Rom: ByteArray,
    private val player2Name: String,
    private val player2Rom: ByteArray
) {
    private val player1 = NativeEmulator()
    private val player2 = NativeEmulator()

    @Volatile
    private var initialized = false

    @Volatile
    var selectedPlayer: Int = 0
        private set

    val isReady: Boolean
        get() = initialized

    /**
     * Crée les deux moteurs, charge les ROM et restaure
     * les sauvegardes habituelles de chaque cartouche.
     */
    suspend fun initialize(): Boolean {
        if (initialized) return true

        return try {
            val created1 = withContext(Dispatchers.Default) {
                player1.create()
            }

            if (!created1) {
                close()
                return false
            }

            val created2 = withContext(Dispatchers.Default) {
                player2.create()
            }

            if (!created2) {
                close()
                return false
            }

            val loaded1 = withContext(Dispatchers.Default) {
                player1.loadRom(player1Rom)
            }

            if (!loaded1) {
                close()
                return false
            }

            val loaded2 = withContext(Dispatchers.Default) {
                player2.loadRom(player2Rom)
            }

            if (!loaded2) {
                close()
                return false
            }

            // Restauration de la sauvegarde habituelle du joueur 1.
            val saved1 = withContext(Dispatchers.IO) {
                saveStorage.readSave(player1Name, player1Rom)
            }

            if (saved1 != null) {
                val restored = withContext(Dispatchers.Default) {
                    player1.loadBattery(saved1)
                }

                if (!restored) {
                    close()
                    return false
                }
            }

            // Restauration de la sauvegarde habituelle du joueur 2.
            val saved2 = withContext(Dispatchers.IO) {
                saveStorage.readSave(player2Name, player2Rom)
            }

            if (saved2 != null) {
                val restored = withContext(Dispatchers.Default) {
                    player2.loadBattery(saved2)
                }

                if (!restored) {
                    close()
                    return false
                }
            }

            // Câble série virtuel entre les deux consoles.
            player1.setSerialByteListener { value ->
                player2.receiveSerialByte(value)
            }

            player2.setSerialByteListener { value ->
                player1.receiveSerialByte(value)
            }

            initialized = true
            true

        } catch (_: Throwable) {
            close()
            false
        }
    }

    /**
     * Fait avancer les deux Game Boy EN PARALLÈLE.
     *
     * Cela permet à chaque moteur de traiter les échanges
     * série pendant que l'autre console avance également.
     */
    suspend fun runBothFrames(): Pair<IntArray, IntArray> {
        check(initialized) {
            "LES DEUX CONSOLES NE SONT PAS INITIALISÉES"
        }

        return withContext(Dispatchers.Default) {
            coroutineScope {
                val frame1 = async {
                    player1.runFrame()
                        ?: throw IllegalStateException(
                            "IMAGE JOUEUR 1 INDISPONIBLE"
                        )
                }

                val frame2 = async {
                    player2.runFrame()
                        ?: throw IllegalStateException(
                            "IMAGE JOUEUR 2 INDISPONIBLE"
                        )
                }

                Pair(
                    frame1.await(),
                    frame2.await()
                )
            }
        }
    }
        /**
     * Change uniquement l'écran affiché.
     * Les deux moteurs continuent de tourner.
     */
    fun selectPlayer(player: Int) {
        selectedPlayer = if (player == 1) 1 else 0
    }

    /**
     * Envoie les commandes à la console sélectionnée.
     */
    fun setButton(button: Int, pressed: Boolean) {
        if (!initialized) return

        if (selectedPlayer == 0) {
            player1.setButton(button, pressed)
        } else {
            player2.setButton(button, pressed)
        }
    }

    /**
     * Récupère le son du joueur sélectionné.
     */
    fun readSelectedAudio(frames: Int = 800): ShortArray? {
        if (!initialized) return null

        return if (selectedPlayer == 0) {
            player1.readAudio(frames)
        } else {
            player2.readAudio(frames)
        }
    }

    /**
     * Écrit les deux sauvegardes dans les fichiers communs
     * aux modes CLASSIQUE, LINK SOLO et GAME LINK.
     */
    suspend fun saveAll(): Boolean {
        if (!initialized) return false

        return try {
            val save1 = withContext(Dispatchers.Default) {
                player1.saveBattery()
            }

            val save2 = withContext(Dispatchers.Default) {
                player2.saveBattery()
            }

            if (save1 == null || save2 == null) {
                return false
            }

            val result1 = withContext(Dispatchers.IO) {
                saveStorage.writeSave(
                    player1Name,
                    player1Rom,
                    save1
                )
            }

            val result2 = withContext(Dispatchers.IO) {
                saveStorage.writeSave(
                    player2Name,
                    player2Rom,
                    save2
                )
            }

            result1 && result2

        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Libère proprement les deux moteurs.
     */
    fun close() {
        initialized = false

        player1.setSerialByteListener(null)
        player2.setSerialByteListener(null)

        player1.close()
        player2.close()
    }
}
