
package com.fiifiitron

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private val GameCyan = Color(0xFF00EFFF)
private val GameGreen = Color(0xFFB8F34B)
private val GameBlack = Color(0xFF05090B)

@Composable
fun ClassicGameScreen(
    romData: ByteArray,
    gameName: String,
    onExit: () -> Unit
) {
    var frameImage by remember {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }

    var engineReady by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // Chaque session possède son propre moteur.
    var activeEmulator by remember {
        mutableStateOf<NativeEmulator?>(null)
    }

    // Moteur inactif utilisé uniquement avant le démarrage.
    val inactiveEmulator = remember {
        NativeEmulator()
    }

    val controlsEmulator =
        activeEmulator ?: inactiveEmulator

    LaunchedEffect(romData) {
        var audioTrack: AudioTrack? = null

        // Important : ne jamais partager ce moteur avec une autre session.
        val sessionEmulator = NativeEmulator()

        engineReady = false
        errorMessage = null
        frameImage = null
        activeEmulator = null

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

            engineReady = true

            while (coroutineContext.isActive) {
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

                val bitmap = withContext(Dispatchers.Default) {
                    Bitmap.createBitmap(
                        pixels,
                        160,
                        144,
                        Bitmap.Config.ARGB_8888
                    ).asImageBitmap()
                }

                frameImage = bitmap

                withFrameNanos { }
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Throwable) {
            errorMessage =
                "${exception.javaClass.simpleName}: ${exception.message ?: "ERREUR INCONNUE"}"

        } finally {
            engineReady = false

            // Ne jamais effacer le moteur d'une éventuelle nouvelle session.
            if (activeEmulator === sessionEmulator) {
                activeEmulator = null
            }

            try {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            } catch (_: Exception) {
            }

            // Ferme uniquement le moteur créé par cette session.
            withContext(Dispatchers.Default) {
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
        Text(
            text = gameName.uppercase(),
            color = GameGreen,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color(0xFF101A16),
                    RoundedCornerShape(12.dp)
                )
                .border(
                    2.dp,
                    GameCyan,
                    RoundedCornerShape(12.dp)
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                frameImage != null -> {
                    Image(
                        bitmap = frameImage!!,
                        contentDescription = "Image du jeu",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(160f / 144f),
                        contentScale = ContentScale.Fit
                    )
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage!!,
                        color = Color.Red,
                        fontSize = 12.sp,

package com.fiifiitron

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private val GameGreen = Color(0xFFB8F34B)
private val GameBlack = Color(0xFF05090B)

@Composable
fun ClassicGameScreen(
    romData: ByteArray,
    gameName: String,
    onExit: () -> Unit,
    onEmulatorReady: (NativeEmulator?) -> Unit
) {
    var frameImage by remember {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var activeEmulator by remember {
        mutableStateOf<NativeEmulator?>(null)
    }

    LaunchedEffect(romData) {
        var audioTrack: AudioTrack? = null
        val sessionEmulator = NativeEmulator()

        errorMessage = null
        frameImage = null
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

            while (coroutineContext.isActive) {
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

                val bitmap = withContext(Dispatchers.Default) {
                    Bitmap.createBitmap(
                        pixels,
                        160,
                        144,
                        Bitmap.Config.ARGB_8888
                    ).asImageBitmap()
                }

                frameImage = bitmap
                withFrameNanos { }
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Throwable) {
            errorMessage =
                "${exception.javaClass.simpleName}: ${exception.message ?: "ERREUR INCONNUE"}"

        } finally {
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

            withContext(Dispatchers.Default) {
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
        Text(
            text = gameName.uppercase(),
            color = GameGreen,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(GameBlack),
            contentAlignment = Alignment.Center
        ) {
            when {
                frameImage != null -> {
                    Image(
                        bitmap = frameImage!!,
                        contentDescription = "Image du jeu",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(160f / 144f),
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

                        fontWeight = FontWeight.Bold
                    )
                }

                else -> {
                    Text(
                        "INITIALISATION DU MOTEUR...",
                        color = GameCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                if (engineReady) "SAMEBOY • EN COURS" else "SAMEBOY",
                color = GameCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GameDirectionKey("▲", 2, controlsEmulator)
                Row {
                    GameDirectionKey("◀", 1, controlsEmulator)
                    GameDirectionKey("▼", 3, controlsEmulator)
                    GameDirectionKey("▶", 0, controlsEmulator)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameActionKey("B", 5, controlsEmulator)
                GameActionKey("A", 4, controlsEmulator)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameSmallKey("SELECT", 6, controlsEmulator)
            GameSmallKey("START", 7, controlsEmulator)
        }

        Spacer(Modifier.height(8.dp))

        GameExitKey(onExit)
    }
}

@Composable
private fun GameDirectionKey(
    label: String,
    button: Int,
    emulator: NativeEmulator
) {
    Box(
        modifier = Modifier
            .size(39.dp)
            .padding(2.dp)
            .background(
                Color(0xFF17272A),
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                GameCyan,
                RoundedCornerShape(8.dp)
            )
            .pointerInput(button, emulator) {
                detectTapGestures(
                    onPress = {
                        emulator.setButton(button, true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            emulator.setButton(button, false)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = GameCyan,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun GameActionKey(
    label: String,
    button: Int,
    emulator: NativeEmulator
) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .background(
                Color(0xFF17272A),
