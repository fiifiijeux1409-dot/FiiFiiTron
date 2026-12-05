
package com.fiifiitron

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    var folderReady by remember {
        mutableStateOf(saveStorage.hasSelectedDirectory())
    }

    var frameImage by remember {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }

    var frameVersion by remember {
        mutableStateOf(0)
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
        frameImage = null
        frameVersion = 0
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

            // Un seul Bitmap pour toute la partie.
            val outputBitmap = withContext(Dispatchers.Default) {
                Bitmap.createBitmap(
                    160,
                    144,
                    Bitmap.Config.ARGB_8888
                )
            }

            frameImage = outputBitmap.asImageBitmap()

            while (coroutineContext.isActive) {

                // Synchronisation au début de chaque image.
                withFrameNanos { }

                val pixels = withContext(Dispatchers.Default) {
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

                // Mise à jour du Bitmap existant.
                outputBitmap.setPixels(
                    pixels,
                    0,
                    160,
                    0,
                    0,
                    160,
                    144
                )

                // Invalidation du dessin sans recréer Image.
                frameVersion++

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

                frameImage != null -> {
                    Image(
                        bitmap = frameImage!!,
                        contentDescription = "Image du jeu",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(160f / 144f)
                            .drawWithContent {
                                // Cette lecture déclenche uniquement
                                // un nouveau dessin, pas une recomposition.
                                val currentVersion = frameVersion
                                drawContent()
                            },
                        contentScale = ContentScale.Fit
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
                    Text(
                        "CHARGEMENT...",
                        color = GameGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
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
