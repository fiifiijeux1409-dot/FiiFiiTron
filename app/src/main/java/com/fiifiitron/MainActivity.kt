
package com.fiifiitron

import android.os.Bundle
import android.net.Uri
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    @Suppress("DEPRECATION")
    private fun activateImmersiveMode() {
        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activateImmersiveMode()

        setContent {
            MaterialTheme {
                FiiFiiTronApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) activateImmersiveMode()
    }
}

private val Green = Color(0xFFB8F34B)
private val GreenLight = Color(0xFFE8FF9B)
private val GreenDark = Color(0xFF45651D)
private val Cyan = Color(0xFF00EFFF)
private val CyanDark = Color(0xFF006B80)
private val Black = Color(0xFF05090B)

@Composable
fun FiiFiiTronApp() {
    val context = LocalContext.current
    val storage = remember { CartridgeStorage(context) }

    var cartridges by remember {
        mutableStateOf(storage.getAll())
    }

    var selectedCartridge by remember {
        mutableIntStateOf(0)
    }

    var selectedMenu by remember {
        mutableIntStateOf(0)
    }

    var activeMode by remember {
        mutableStateOf<String?>(null)
    }

    var playingRom by remember {
        mutableStateOf<ByteArray?>(null)
    }

    var playingGameName by remember {
        mutableStateOf("")
    }

    var gameEmulator by remember {
        mutableStateOf<NativeEmulator?>(null)
    }

    val coroutineScope = rememberCoroutineScope()

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->

        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // L'accès peut déjà être accordé.
            }

            val imported = storage.add(uri)
            cartridges = storage.getAll()

            if (imported != null) {
                selectedCartridge = cartridges.indexOfFirst {
                    it.uri == imported.uri
                }.coerceAtLeast(0)
            } else {
                Toast.makeText(
                    context,
                    "Format non accepté. Choisis une ROM GB ou GBC.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun importCartridge() {
        importLauncher.launch(arrayOf("*/*"))
    }

    fun moveSelection(direction: Int) {
        if (activeMode == null) {
            selectedMenu = (selectedMenu + direction + 3) % 3
        }
    }

    fun moveCartridge(direction: Int) {
        if (cartridges.isNotEmpty()) {
            selectedCartridge =
                (selectedCartridge + direction + cartridges.size) %
                    cartridges.size
        }
    }

    fun playSelectedCartridge() {
        val cartridge = cartridges.getOrNull(selectedCartridge)

        if (cartridge == null) {
            Toast.makeText(
                context,
                "Ajoute d'abord une cartouche.",
                Toast.LENGTH_SHORT
            ).show()
            importCartridge()
            return
        }

        coroutineScope.launch {
            Toast.makeText(
                context,
                "Chargement de la cartouche...",
                Toast.LENGTH_SHORT
            ).show()

            val rom = withContext(Dispatchers.IO) {
                storage.readRom(cartridge)
            }

            if (rom == null || rom.isEmpty()) {
                Toast.makeText(
                    context,
                    "Impossible de lire cette cartouche.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                playingGameName = cartridge.name
                playingRom = rom
            }
        }
    }

    fun validateSelection() {
        if (activeMode == null) {
            activeMode = when (selectedMenu) {
                0 -> "CLASSIQUE"
                1 -> "LINK SOLO"
                else -> "GAME LINK"
            }
        } else {
            playSelectedCartridge()
        }
    }

    fun goBack() {
        activeMode = null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Black
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF142C2D),
                            Color(0xFF071313),
                            Black
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val scale = minOf(
                maxWidth.value / 390f,
                maxHeight.value / 850f
            )

            Box(
                modifier = Modifier.size(
                    width = (390f * scale).dp,
                    height = (850f * scale).dp
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(390.dp, 850.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    ConsoleShell(
                        selectedMenu = selectedMenu,
                        activeMode = activeMode,
                        games = cartridges.map {
                            it.toCartridgeGame()
                        },
                        selectedCartridge = selectedCartridge,
                        playingRom = playingRom,
                        playingGameName = playingGameName,
                        gameEmulator = gameEmulator,
                        onEmulatorReady = { gameEmulator = it },
                        onExitGame = {
                            playingRom = null
                        },
                        onImport = {
                            importCartridge()
                        },
                        onPlay = {
                            playSelectedCartridge()
                        },
                        onPrevious = {
                            moveCartridge(-1)
                        },
                        onNext = {
                            moveCartridge(1)
                        },
                        onUp = {
                            moveSelection(-1)
                        },
                        onDown = {
                            moveSelection(1)
                        },
                        onValidate = {
                            // Le bouton A ne doit pas relancer la ROM en cours.
                            if (playingRom == null) {
                                validateSelection()
                            }
                        },
                        onBack = {
                            goBack()
                        },
                        onHome = {
                            if (playingRom == null) {
                                activeMode = null
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsoleShell(
    selectedMenu: Int,
    activeMode: String?,
    games: List<CartridgeGame>,
    selectedCartridge: Int,
    playingRom: ByteArray?,
    playingGameName: String,
    gameEmulator: NativeEmulator?,
    onEmulatorReady: (NativeEmulator?) -> Unit,
    onExitGame: () -> Unit,
    onImport: () -> Unit,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onValidate: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .shadow(30.dp, RoundedCornerShape(43.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFE8FF9B),
                        Color(0xFFB8F34B),
                        Color(0xFF85B92E),
                        Color(0xFF42621C)
                    )
                ),
                RoundedCornerShape(43.dp)
            )
            .border(
                2.dp,
                Brush.verticalGradient(
                    listOf(GreenLight, Green, GreenDark)
                ),
                RoundedCornerShape(43.dp)
            )
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFDFFF80),
                            Color(0xFF9BCF39),
                            Color(0xFF527A21)
                        )
                    ),
                    RoundedCornerShape(35.dp)
                )
                .border(
                    1.dp,
                    GreenLight.copy(alpha = 0.8f),
                    RoundedCornerShape(35.dp)
                )
                .padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LightRail()

                Spacer(Modifier.height(12.dp))

                ScreenHousing(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    selectedMenu = selectedMenu,
                    activeMode = activeMode,
                    onSelect = { },
                    games = games,
                    selectedCartridge = selectedCartridge,
                    playingRom = playingRom,
                    playingGameName = playingGameName,
                    gameEmulator = gameEmulator,
                    onEmulatorReady = onEmulatorReady,
                    onExitGame = onExitGame,
                    onImport = onImport,
                    onPlay = onPlay,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onValidate = onValidate,
                    onBack = onBack
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "FiiFiiTron",
                    color = Color(0xFF263B14),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )

                Text(
                    "NEON EDITION",
                    color = Color(0xFF38551C),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(Modifier.height(15.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DPad(
                        onUp = onUp,
                        onDown = onDown,
                        onLeft = onPrevious,
                        onRight = onNext,
                        onGameDirection = if (playingRom != null) { button, pressed ->
                            gameEmulator?.setButton(button, pressed)
                        } else null
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActionKey(
                            "B",
                            onBack,
                            onGamePress = if (playingRom != null) { pressed ->
                                gameEmulator?.setButton(5, pressed)
                            } else null
                        )

                        ActionKey(
                            "A",
                            onValidate,
                            onGamePress = if (playingRom != null) { pressed ->
                                gameEmulator?.setButton(4, pressed)
                            } else null
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallKey(
                        "SELECT",
                        onImport,
                        onGamePress = if (playingRom != null) { pressed ->
                            gameEmulator?.setButton(6, pressed)
                        } else null
                    )

                    Spacer(Modifier.width(12.dp))

                    HomeKey(if (playingRom != null) onExitGame else onHome)

                    Spacer(Modifier.width(12.dp))

                    SmallKey(
                        "START",
                        onValidate,
                        onGamePress = if (playingRom != null) { pressed ->
                            gameEmulator?.setButton(7, pressed)
                        } else null
                    )
                }

                Spacer(Modifier.height(13.dp))

                Speaker()

                Spacer(Modifier.height(13.dp))

                LightRail()
            }
        }
    }
}

@Composable
private fun ScreenHousing(
    modifier: Modifier = Modifier,
    selectedMenu: Int,
    activeMode: String?,
    onSelect: (Int) -> Unit,
    games: List<CartridgeGame>,
    selectedCartridge: Int,
    playingRom: ByteArray?,
    playingGameName: String,
    gameEmulator: NativeEmulator?,
    onEmulatorReady: (NativeEmulator?) -> Unit,
    onExitGame: () -> Unit,
    onImport: () -> Unit,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onValidate: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(27.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF354548),
                        Color(0xFF05090B),
                        Color(0xFF202C30)
                    )
                ),
                RoundedCornerShape(27.dp)
            )
            .border(
                3.dp,
                Color(0xFF10191C),
                RoundedCornerShape(27.dp)
            )
            .padding(7.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF071C23),
                            Color(0xFF02090D),
                            Color(0xFF0B2119)
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .border(
                    1.5.dp,
                    Cyan.copy(alpha = 0.7f),
                    RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 13.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusLed()

                Text(
                    "SYSTEM ONLINE",
                    color = Cyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )

                StatusLed()
            }

            Spacer(Modifier.height(10.dp))

            if (playingRom != null) {
                ClassicGameScreen(
                    romData = playingRom,
                    gameName = playingGameName,
                    onExit = onExitGame,
                    onEmulatorReady = onEmulatorReady
                )
            } else if (activeMode == null) {
                Text(
                    "FiiFiiTron",
                    color = Green,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    "PLAY • LINK • DREAM",
                    color = Cyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(15.dp))

                ModeButton(
                    "CLASSIQUE",
                    "UNE CONSOLE • UN JOUEUR",
                    Green,
                    selectedMenu == 0,
                    onValidate
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "LINK SOLO",
                    "DEUX CONSOLES • UN TÉLÉPHONE",
                    Cyan,
                    selectedMenu == 1,
                    onValidate
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "GAME LINK",
                    "DEUX TÉLÉPHONES • RÉSEAU",
                    Cyan,
                    selectedMenu == 2,
                    onValidate
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "GAME BOY  •  GAME BOY COLOR",
                    color = Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            } else {
                CartridgeLibrary(
                    games = games,
                    selectedIndex = selectedCartridge,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onAddGame = onImport,
                    onPlay = onPlay,
                    onBack = onBack
                )
            }
        }
    }
}
