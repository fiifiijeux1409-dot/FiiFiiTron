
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val LinkSoloGreen = Color(0xFFB8F34B)
private val LinkSoloCyan = Color(0xFF00EFFF)
private val LinkSoloBlack = Color(0xFF05090B)

private const val LINK_SOLO_AUTO_SAVE_MS = 120_000L

@Composable
fun LinkSoloGameScreen(
    player1Name: String,
    player1Rom: ByteArray,
    player2Name: String,
    player2Rom: ByteArray,
    onExit: () -> Unit,
    onSessionReady: (LinkSoloSession?) -> Unit
) {
    val context = LocalContext.current

    val saveStorage = remember {
        SaveStorage(context)
    }

    val gameSurfaceView = remember(context) {
        LinkSoloSurfaceView(context)
    }

    var folderReady by remember {
        mutableStateOf(saveStorage.hasSelectedDirectory())
    }

    var selectedPlayer by remember {
        mutableIntStateOf(0)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var sessionReady by remember {
        mutableStateOf(false)
    }

    var activeSession by remember {
        mutableStateOf<LinkSoloSession?>(null)
    }

    LaunchedEffect(activeSession, selectedPlayer) {
        activeSession?.selectPlayer(selectedPlayer)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->

        if (uri != null) {
            val saved = saveStorage.setSelectedDirectory(uri)

            if (saved) {
                folderReady = true

                Toast.makeText(
                    context,
                    "DOSSIER DE SAUVEGARDE ENREGISTRÉ",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                folderReady = false

                Toast.makeText(
                    context,
                    "IMPOSSIBLE D'ACCÉDER AU DOSSIER. RÉESSAIE.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            // Annulation : ne surtout pas démarrer sans sauvegardes.
            folderReady = false

            Toast.makeText(
                context,
                "DOSSIER NON SÉLECTIONNÉ : LINK SOLO EN ATTENTE",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!saveStorage.hasSelectedDirectory()) {
            folderPicker.launch(null)
        }
    }

    LaunchedEffect(
        player1Name,
        player2Name,
        folderReady
    ) {
        if (!folderReady) {
            return@LaunchedEffect
        }

        val session = LinkSoloSession(
            saveStorage = saveStorage,
            player1Name = player1Name,
            player1Rom = player1Rom,
            player2Name = player2Name,
            player2Rom = player2Rom
        )

        var audioTrack: AudioTrack? = null

        errorMessage = null
        sessionReady = false
        selectedPlayer = 0
        activeSession = null
        onSessionReady(null)

        try {
            if (player1Rom.isEmpty() || player2Rom.isEmpty()) {
                errorMessage = "UNE DES DEUX ROM EST VIDE"
                return@LaunchedEffect
            }

            val initialized = session.initialize()

            if (!initialized) {
                errorMessage =
                    NativeEmulator.getLibraryError()
                        ?: "IMPOSSIBLE DE DÉMARRER LES DEUX CONSOLES"
                return@LaunchedEffect
            }

            session.selectPlayer(0)
            activeSession = session
            sessionReady = true
            onSessionReady(session)

            Toast.makeText(
                context,
                "LES DEUX GAME BOY SONT DÉMARRÉES",
                Toast.LENGTH_SHORT
            ).show()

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

            var lastSaveTime = System.currentTimeMillis()

            while (coroutineContext.isActive) {
                val currentPlayer = selectedPlayer

                val displayedPixels = withContext(Dispatchers.Default) {
                    val frames = session.runBothFrames()

                    val audio = session.readSelectedAudio(800)

                    if (audio != null && audio.isNotEmpty()) {
                        track.write(
                            audio,
                            0,
                            audio.size,
                            AudioTrack.WRITE_BLOCKING
                        )
                    }

                    if (currentPlayer == 0) {
                        frames.first
                    } else {
                        frames.second
                    }
                }

                if (displayedPixels.size != 160 * 144) {
                    errorMessage = "TAILLE IMAGE LINK SOLO INVALIDE"
                    break
                }

                gameSurfaceView.render(displayedPixels)

                val now = System.currentTimeMillis()

                if (now - lastSaveTime >= LINK_SOLO_AUTO_SAVE_MS) {
                    session.saveAll()
                    lastSaveTime = System.currentTimeMillis()
                }
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Throwable) {
            errorMessage =
                "${exception.javaClass.simpleName}: " +
                    (exception.message ?: "ERREUR LINK SOLO")

        } finally {
            try {
                withContext(NonCancellable) {
                    session.saveAll()
                }
            } catch (_: Exception) {
            }

            activeSession = null
            onSessionReady(null)
            sessionReady = false

            try {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            } catch (_: Exception) {
            }

            withContext(NonCancellable + Dispatchers.Default) {
                session.close()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LinkSoloBlack)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "LINK SOLO",
            color = LinkSoloGreen,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = "DEUX CONSOLES • UN TÉLÉPHONE",
            color = LinkSoloCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerSelector(
                label = "JOUEUR 1",
                gameName = player1Name,
                selected = selectedPlayer == 0,
                enabled = sessionReady,
                modifier = Modifier.weight(1f),
                onClick = {
                    selectedPlayer = 0
                }
            )

            PlayerSelector(
                label = "JOUEUR 2",
                gameName = player2Name,
                selected = selectedPlayer == 1,
                enabled = sessionReady,
                modifier = Modifier.weight(1f),
                onClick = {
                    selectedPlayer = 1
                }
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    LinkSoloBlack,
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                !folderReady -> {
                    Text(
                        text = "CHOISIR LE DOSSIER DE SAUVEGARDE\nAPPUYER ICI POUR RÉESSAYER",
                        color = LinkSoloGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                folderPicker.launch(null)
                            }
                            .padding(16.dp)
                    )
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage!!,
                        color = Color.Red,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                sessionReady -> {
                    AndroidView(
                        factory = {
                            gameSurfaceView
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(160f / 144f)
                    )
                }

                else -> {
                    Text(
                        "DÉMARRAGE DES DEUX CONSOLES...",
                        color = LinkSoloCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(7.dp))

        Text(
            text = if (selectedPlayer == 0) {
                "ÉCRAN ACTUEL : JOUEUR 1"
            } else {
                "ÉCRAN ACTUEL : JOUEUR 2"
            },
            color = LinkSoloGreen,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "LES DEUX CONSOLES RESTENT ACTIVES",
            color = LinkSoloCyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlayerSelector(
    label: String,
    gameName: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) {
                    Color(0xFF173B2A)
                } else {
                    Color(0xFF10191D)
                }
            )
            .clickable(
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            color = if (selected) LinkSoloGreen else LinkSoloCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            text = gameName,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 7.sp,
            maxLines = 1
        )
    }
}

/**
 * Surface vidéo dédiée au LINK SOLO.
 * Elle ne modifie pas le rendu du mode CLASSIQUE.
 */
private class LinkSoloSurfaceView(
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
        if (pixels.size != WIDTH * HEIGHT) return
        if (!holder.surface.isValid) return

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
            // Une surface temporairement indisponible
            // ne doit pas arrêter les deux moteurs.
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
