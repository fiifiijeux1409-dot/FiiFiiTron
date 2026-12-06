
package com.fiifiitron

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private val GameGreen = Color(0xFFB8F34B)
private val GameBlack = Color(0xFF05090B)

private const val AUTO_SAVE_INTERVAL_MS = 120_000L

@Composable
fun ClassicGameScreen(
    romData: ByteArray,
    gameName: String,
    onExit: () -> Unit,
    onEmulatorReady: (NativeEmulator?) -> Unit = {}
) {
    val context = LocalContext.current

    val saveStorage = remember {
        SaveStorage(context)
    }

    // Surface vidéo Android dédiée.
    val gameSurfaceView = remember(context) {
        GameFrameSurfaceView(context)
    }

    var folderReady by remember {
        mutableStateOf(saveStorage.hasSelectedDirectory())
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var activeEmulator by remember {
        mutableStateOf<NativeEmulator?>(null)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->

        if (uri != null) {
            val saved = saveStorage.setSelectedDirectory(uri)

            if (saved) {
                Toast.makeText(
                    context,
                    "DOSSIER DE SAUVEGARDE ENREGISTRÉ",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    context,
                    "IMPOSSIBLE D'ACCÉDER AU DOSSIER",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                "DOSSIER NON SÉLECTIONNÉ : SAUVEGARDES INACTIVES",
                Toast.LENGTH_LONG
            ).show()
        }

        folderReady = true
    }

    LaunchedEffect(Unit) {
        if (!saveStorage.hasSelectedDirectory()) {
            folderPicker.launch(null)
        }
    }

    LaunchedEffect(romData, gameName, folderReady) {
        if (!folderReady) {
            return@LaunchedEffect
        }

        var audioTrack: AudioTrack? = null
        val sessionEmulator = NativeEmulator()

        errorMessage = null
        activeEmulator = null
        onEmulatorReady(null)

        try {
            val created = withContext(Dispatchers.Default) {
                sessionEmulator.create()
            }

            if (!created) {
                errorMessage =
                    NativeEmulator.getLibraryError()
                        ?: "ÉCHEC CRÉATION DU MOTEUR NATIF"
                return@LaunchedEffect
            }

            activeEmulator = sessionEmulator
            onEmulatorReady(sessionEmulator)

            if (romData.isEmpty()) {
                errorMessage = "ROM VIDE : 0 OCTET"
                return@LaunchedEffect
            }

            val loaded = withContext(Dispatchers.Default) {
                sessionEmulator.loadRom(romData)
            }

            if (!loaded) {
                errorMessage =
                    "ÉCHEC CHARGEMENT ROM : ${romData.size} OCTETS"
                return@LaunchedEffect
            }

            // --------------------------------------------------
            // GAME LINK WEB : ENVOI DES OCTETS SÉRIE
            // --------------------------------------------------

            sessionEmulator.setSerialByteListener { value ->
                if (
                    GameLinkSession.isWebConnected &&
                    GameLinkSession.webPlayerNumber in 1..2
                ) {
                    GameLinkSession.sendWebBinaryMessage(
                        byteArrayOf((value and 0xFF).toByte())
                    )
                }
            }

            // Recherche d'une sauvegarde existante.
            val savedData = withContext(Dispatchers.IO) {
                saveStorage.readSave(gameName, romData)
            }

            // Restauration des données de cartouche et du RTC.
            if (savedData != null) {
                val restored = withContext(Dispatchers.Default) {
                    sessionEmulator.loadBattery(savedData)
                }

                if (restored) {
                    Toast.makeText(
                        context,
                        "SAUVEGARDE RESTAURÉE",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "IMPOSSIBLE DE RESTAURER LA SAUVEGARDE",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            suspend fun saveCurrentGame() {
                val batteryData = withContext(Dispatchers.Default) {
                    sessionEmulator.saveBattery()
                } ?: return

                withContext(Dispatchers.IO) {
                    saveStorage.writeSave(
                        gameName,
                        romData,
                        batteryData
                    )
                }
            }

            var lastSaveTime = System.currentTimeMillis()

            val minBuffer = AudioTrack.getMinBufferSize(
                48000,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(48000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            // Boucle de jeu : réseau, moteur, audio et vidéo.
            while (coroutineContext.isActive) {

                val pixels = withContext(Dispatchers.Default) {

                    // --------------------------------------------------
                    // GAME LINK WEB : RÉCEPTION DES OCTETS SÉRIE
                    // --------------------------------------------------

                    if (
                        GameLinkSession.isWebConnected &&
                        GameLinkSession.webPlayerNumber in 1..2
                    ) {
                        while (true) {
                            val packet =
                                GameLinkSession.consumeWebBinaryMessage()
                                    ?: break

                            for (byte in packet) {
                                sessionEmulator.receiveSerialByte(
                                    byte.toInt() and 0xFF
                                )
                            }
                        }
                    }

                    val result = sessionEmulator.runFrame()
                    val audio = sessionEmulator.readAudio(800)

                    if (audio != null && audio.isNotEmpty()) {
                        track.write(
                            audio,
                            0,
                            audio.size,
                            AudioTrack.WRITE_BLOCKING
                        )
                    }

                    // Dessin direct sur la surface vidéo.
                    if (result != null) {
                        gameSurfaceView.render(result)
                    }

                    result
                }

                if (pixels == null) {
                    errorMessage = "SAMEBOY NE RENVOIE AUCUNE IMAGE"
                    break
                }

                if (pixels.size != 160 * 144) {
                    errorMessage =
                        "TAILLE IMAGE INVALIDE : ${pixels.size} PIXELS"
                    break
                }

                // Sauvegarde automatique toutes les deux minutes.
                val now = System.currentTimeMillis()

                if (now - lastSaveTime >= AUTO_SAVE_INTERVAL_MS) {
                    saveCurrentGame()
                    lastSaveTime = System.currentTimeMillis()
                }
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Throwable) {
            errorMessage =
                "${exception.javaClass.simpleName}: ${exception.message ?: "ERREUR INCONNUE"}"

        } finally {
            // Désactive le transfert réseau avant de fermer le moteur.
            sessionEmulator.setSerialByteListener(null)

            // Sauvegarde finale.
            try {
                withContext(NonCancellable) {
                    val batteryData = withContext(Dispatchers.Default) {
                        sessionEmulator.saveBattery()
                    }

                    if (batteryData != null) {
                        withContext(Dispatchers.IO) {
                            saveStorage.writeSave(
                                gameName,
                                romData,
                                batteryData
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }

            if (activeEmulator === sessionEmulator) {
                activeEmulator = null
                onEmulatorReady(null)
            }

            try {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            } catch (_: Exception) {
            }

            withContext(NonCancellable + Dispatchers.Default) {
                sessionEmulator.close()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GameBlack)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(GameBlack),
            contentAlignment = Alignment.Center
        ) {
            when {
                !folderReady -> {
                    Text(
                        "CHOISIS TON DOSSIER...",
                        color = GameGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage!!,
                        color = Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                else -> {
                    AndroidView(
                        factory = {
                            gameSurfaceView
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(160f / 144f)
                    )
                }
            }
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(6.dp))

            Text(
                text = errorMessage!!,
                color = Color.Red,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Surface vidéo indépendante de Compose.
 * La fréquence demandée correspond à celle
 * de la Game Boy : environ 59,73 images/seconde.
 */
private class GameFrameSurfaceView(
    context: Context
) : SurfaceView(context), SurfaceHolder.Callback {

    companion object {
        private const val WIDTH = 160
        private const val HEIGHT = 144
        private const val GAMEBOY_FPS = 59.7275f
    }

    private val frameBitmap = Bitmap.createBitmap(
        WIDTH,
        HEIGHT,
        Bitmap.Config.ARGB_8888
    )

    private val paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }

    private val destination = RectF()

    init {
        holder.addCallback(this)
        holder.setFormat(android.graphics.PixelFormat.OPAQUE)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                holder.surface.setFrameRate(
                    GAMEBOY_FPS,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                )
            } catch (_: Exception) {
            }
        }
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
    }

    @Synchronized
    fun render(pixels: IntArray) {
        if (pixels.size != WIDTH * HEIGHT) {
            return
        }

        if (!holder.surface.isValid) {
            return
        }

        var canvas: Canvas? = null

        try {
            frameBitmap.setPixels(
                pixels,
                0,
                WIDTH,
                0,
                0,
                WIDTH,
                HEIGHT
            )

            canvas = holder.lockCanvas()

            if (canvas != null) {
                canvas.drawColor(android.graphics.Color.BLACK)

                val scale = minOf(
                    canvas.width.toFloat() / WIDTH,
                    canvas.height.toFloat() / HEIGHT
                )

                val drawWidth = WIDTH * scale
                val drawHeight = HEIGHT * scale

                val left = (canvas.width - drawWidth) / 2f
                val top = (canvas.height - drawHeight) / 2f

                destination.set(
                    left,
                    top,
                    left + drawWidth,
                    top + drawHeight
                )

                canvas.drawBitmap(
                    frameBitmap,
                    null,
                    destination,
                    paint
                )
            }

        } catch (_: Exception) {
            // Une surface momentanément indisponible
            // ne doit pas arrêter l'émulateur.
        } finally {
            if (canvas != null) {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                }
            }
        }
    }
}
