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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
                   ```

### Partie 2/6

```kotlin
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
                        onChooseMode = { mode ->
                            selectedMenu = when (mode) {
                                "CLASSIQUE" -> 0
                                "LINK SOLO" -> 1
                                else -> 2
                            }
                            activeMode = mode
                        },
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
    onChooseMode: (String) -> Unit,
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
                    onChooseMode = onChooseMode,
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

                NeonEngravedTitle()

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
    onChooseMode: (String) -> Unit,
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
                    onClick = {
                        onChooseMode("CLASSIQUE")
                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "LINK SOLO",
                    "DEUX CONSOLES • UN TÉLÉPHONE",
                    Cyan,
                    selectedMenu == 1,
                    onClick = {
                        onChooseMode("LINK SOLO")
                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "GAME LINK",
                    "DEUX TÉLÉPHONES • RÉSEAU",
                    Cyan,
                    selectedMenu == 2,
                    onClick = {
                        onChooseMode("GAME LINK")
                    }
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "GAME BOY  •  GAME BOY COLOR",
                    color = Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            } else if (activeMode == "GAME LINK") {
                GameLinkSetupScreen(
                    onBack = onBack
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

@Composable
private fun ModeButton(
    title: String,
    subtitle: String,
    glow: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "selection")

    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "menuPress"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2f else 0f
            }
            .shadow(
                if (pressed) 5.dp else if (selected) 12.dp else 5.dp,
                RoundedCornerShape(13.dp)
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF17272A),
                        Color(0xFF071115),
                        Color(0xFF101E20)
                    )
                ),
                RoundedCornerShape(13.dp)
            )
            .border(
                if (selected) 2.dp else 1.dp,
                glow.copy(
                    alpha = if (selected) pulse else 0.75f
                ),
                RoundedCornerShape(13.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(9.dp)
                .shadow(
                    if (selected) 10.dp else 3.dp,
                    CircleShape
                )
                .background(
                    if (selected) glow else glow.copy(alpha = 0.7f),
                    CircleShape
                )
        )

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                title,
                color = if (selected) GreenLight else Green,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(3.dp))

            Text(
                subtitle,
                color = Cyan,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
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
                        onChooseMode = { mode ->
                            selectedMenu = when (mode) {
                                "CLASSIQUE" -> 0
                                "LINK SOLO" -> 1
                                else -> 2
                            }
                            activeMode = mode
                        },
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
    onChooseMode: (String) -> Unit,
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
                    onChooseMode = onChooseMode,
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

                NeonEngravedTitle()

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
    onChooseMode: (String) -> Unit,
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
                    onClick = {
                        onChooseMode("CLASSIQUE")
                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "LINK SOLO",
                    "DEUX CONSOLES • UN TÉLÉPHONE",
                    Cyan,
                    selectedMenu == 1,
                    onClick = {
                        onChooseMode("LINK SOLO")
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
    onChooseMode: (String) -> Unit,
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
                    onClick = {
                        onChooseMode("CLASSIQUE")
                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "LINK SOLO",
                    "DEUX CONSOLES • UN TÉLÉPHONE",
                    Cyan,
                    selectedMenu == 1,
                    onClick = {
                        onChooseMode("LINK SOLO")
                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "GAME LINK",
                    "DEUX TÉLÉPHONES • RÉSEAU",
                    Cyan,
                    selectedMenu == 2,
                    onClick = {
                        onChooseMode("GAME LINK")
                    }
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "GAME BOY  •  GAME BOY COLOR",
                    color = Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            } else if (activeMode == "GAME LINK") {
                GameLinkSetupScreen(
                    onBack = onBack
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

@Composable
private fun ModeButton(
    title: String,
    subtitle: String,
    glow: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "selection")

    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "menuPress"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2f else 0f
            }
            .shadow(
                if (pressed) 5.dp else if (selected) 12.dp else 5.dp,
                RoundedCornerShape(13.dp)
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF17272A),
                        Color(0xFF071115),
                        Color(0xFF101E20)
                    )
                ),
                RoundedCornerShape(13.dp)
            )
            .border(
                if (selected) 2.dp else 1.dp,
                glow.copy(
                    alpha = if (selected) pulse else 0.75f
                ),
                RoundedCornerShape(13.dp)
            )                    }
                )

                Spacer(Modifier.height(8.dp))

                ModeButton(
                    "GAME LINK",
                    "DEUX TÉLÉPHONES • RÉSEAU",
                    Cyan,
                    selectedMenu == 2,
                    onClick = {
                        onChooseMode("GAME LINK")
                    }
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "GAME BOY  •  GAME BOY COLOR",
                    color = Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            } else if (activeMode == "GAME LINK") {
                GameLinkSetupScreen(
                    onBack = onBack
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

@Composable
private fun ModeButton(
    title: String,
    subtitle: String,
    glow: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "selection")

    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "menuPress"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2f else 0f
            }
            .shadow(
                if (pressed) 5.dp else if (selected) 12.dp else 5.dp,
                RoundedCornerShape(13.dp)
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF17272A),
                        Color(0xFF071115),
                        Color(0xFF101E20)
                    )
                ),
                RoundedCornerShape(13.dp)
            )
            .border(
                if (selected) 2.dp else 1.dp,
                glow.copy(
                    alpha = if (selected) pulse else 0.75f
                ),
                RoundedCornerShape(13.dp)
            )
                    RoundedCornerShape(13.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(9.dp)
                .shadow(
                    if (selected) 10.dp else 3.dp,
                    CircleShape
                )
                .background(
                    if (selected) glow else glow.copy(alpha = 0.7f),
                    CircleShape
                )
        )

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                title,
                color = if (selected) GreenLight else Green,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(3.dp))

            Text(
                subtitle,
                color = Cyan,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onGameDirection: ((Int, Boolean) -> Unit)? = null
) {
    val upInteraction = remember {
        MutableInteractionSource()
    }

    val downInteraction = remember {
        MutableInteractionSource()
    }

    val upPressed by upInteraction.collectIsPressedAsState()
    val downPressed by downInteraction.collectIsPressedAsState()

    val verticalScale by animateFloatAsState(
        targetValue = if (upPressed || downPressed) 0.91f else 1f,
        animationSpec = tween(85),
        label = "dpadVerticalPress"
    )

    val horizontalScale by animateFloatAsState(
        targetValue = if (upPressed || downPressed) 0.94f else 1f,
        animationSpec = tween(85),
        label = "dpadHorizontalPress"
    )

    val ringGlow by animateFloatAsState(
        targetValue = if (upPressed || downPressed) 1f else 0.72f,
        animationSpec = tween(100),
        label = "dpadRingGlow"
    )

    Box(
        modifier = Modifier
            .size(124.dp)
            .shadow(15.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF42F7FF),
                        Color(0xFF008DAA),
                        Color(0xFF003B54)
                    )
                ),
                CircleShape
            )
            .border(
                3.dp,
                Cyan.copy(alpha = ringGlow),
                CircleShape
            )
            .then(
                if (onGameDirection != null) {
                    Modifier.pointerInput(onGameDirection) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false
                            )
                            val pointerId = down.id
                            val activeDirections = mutableSetOf<Int>()

                            fun updateDirections(
                                position: androidx.compose.ui.geometry.Offset
                            ) {
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val threshold = size.minDimension * 0.18f
                                val dx = position.x - centerX
                                val dy = position.y - centerY

                                val nextDirections = mutableSetOf<Int>()

                                if (dx <= -threshold) nextDirections.add(1)
                                if (dx >= threshold) nextDirections.add(0)
                                if (dy <= -threshold) nextDirections.add(2)
                                if (dy >= threshold) nextDirections.add(3)

                                (activeDirections - nextDirections).forEach {
                                    onGameDirection(it, false)
                                }

                                (nextDirections - activeDirections).forEach {
                                    onGameDirection(it, true)
                                }

                                activeDirections.clear()
                                activeDirections.addAll(nextDirections)
                            }

                            try {
                                updateDirections(down.position)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull {
                                        it.id == pointerId
                                    } ?: break

                                    updateDirections(change.position)
                                    change.consume()

                                    if (!change.pressed) break
                                }
                            } finally {
                                activeDirections.forEach {
                                    onGameDirection(it, false)
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .padding(7.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .width(42.dp)
                .height(110.dp)
                .graphicsLayer {
                    scaleX = horizontalScale
                    scaleY = verticalScale
                    translationY =
                        if (upPressed) -2f
                        else if (downPressed) 2f
                        else 0f
                }
                .shadow(8.dp, RoundedCornerShape(9.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF52676B),
                            Color(0xFF101719),
                            Color(0xFF303E41)
                        )
                    ),
                    RoundedCornerShape(9.dp)
                )
                .border(
                    1.5.dp,
                    Cyan,
                    RoundedCornerShape(9.dp)
                )
        )

        Box(
            Modifier
                .width(110.dp)
                .height(42.dp)
                .graphicsLayer {
                    scaleX = horizontalScale
                    scaleY = verticalScale
                }
                .shadow(8.dp, RoundedCornerShape(9.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF52676B),
                            Color(0xFF101719),
                            Color(0xFF303E41)
                        )
                    ),
                    RoundedCornerShape(9.dp)
                )
                .border(
                    1.5.dp,
                    Cyan,
                    RoundedCornerShape(9.dp)
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(42.dp)
                .height(48.dp)
                .then(
                    if (onGameDirection == null) {
                        Modifier.clickable(
                            interactionSource = upInteraction,
                            indication = null
                        ) { onUp() }
                    } else Modifier
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(42.dp)
                .height(48.dp)
                .then(
                    if (onGameDirection == null) {
                        Modifier.clickable(
                            interactionSource = downInteraction,
                            indication = null
                        ) { onDown() }
                    } else Modifier
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(48.dp)
                .height(42.dp)
                .then(
                    if (onGameDirection == null) {
                        Modifier.clickable { onLeft() }
                    } else Modifier
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(48.dp)
                .height(42.dp)
                .then(
                    if (onGameDirection == null) {
                        Modifier.clickable { onRight() }
                    } else Modifier
                )
        )

        Box(
            Modifier
                .size(28.dp)
                .shadow(5.dp, CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF354449),
                            Color(0xFF070C0E)
                        )
                    ),
                    CircleShape
                )
                .border(
                    1.dp,
                    Color(0xFF8AFFFF),
                    CircleShape
                )
        )
    }
}
@Composable
private fun ActionKey(
    label: String,
    onClick: () -> Unit,
    onGamePress: ((Boolean) -> Unit)? = null
) {
    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = tween(85),
        label = "actionPress"
    )

    Box(
        modifier = Modifier
            .size(69.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 3f else 0f
            }
            .shadow(
                if (pressed) 5.dp else 14.dp,
                CircleShape
            )
            .background(
                Brush.radialGradient(
                    if (pressed) {
                        listOf(
                            Color(0xFF263B40),
                            Color(0xFF10191C),
                            Color(0xFF020506)
                        )
                    } else {
                        listOf(
                            Color(0xFF52676B),
                            Color(0xFF182428),
                            Color(0xFF030809)
                        )
                    }
                ),
                CircleShape
            )
            .border(
                4.dp,
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF9CFFFF),
                        Cyan,
                        CyanDark,
                        Color(0xFF003B4A)
                    )
                ),
                CircleShape
            )
            .padding(5.dp)
            .border(
                1.dp,
                Color(0xFF8AFFFF),
                CircleShape
            )
            .then(
                if (onGamePress != null) {
                    Modifier.pointerInput(onGamePress) {
                        detectTapGestures(
                            onPress = {
                                onGamePress(true)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    onGamePress(false)
                                }
                            }
                        )
                    }
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onClick() }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Cyan,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SmallKey(
    label: String,
    onClick: () -> Unit,
    onGamePress: ((Boolean) -> Unit)? = null
) {
    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = tween(85),
        label = "smallKeyPress"
    )

    Box(
        modifier = Modifier
            .width(72.dp)
            .height(29.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2f else 0f
            }
            .shadow(
                if (pressed) 3.dp else 8.dp,
                RoundedCornerShape(20.dp)
            )
            .background(
                Brush.verticalGradient(
                    if (pressed) {
                        listOf(
                            Color(0xFF202C30),
                            Color(0xFF080D0F),
                            Color(0xFF030506)
                        )
                    } else {
                        listOf(
                            Color(0xFF506064),
                            Color(0xFF10191C),
                            Color(0xFF05090A)
                        )
                    }
                ),
                RoundedCornerShape(20.dp)
            )
            .border(
                2.dp,
                Cyan,
                RoundedCornerShape(20.dp)
            )
            .then(
                if (onGamePress != null) {
                    Modifier.pointerInput(onGamePress) {
                        detectTapGestures(
                            onPress = {
                                onGamePress(true)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    onGamePress(false)
                                }
                            }
                        )
                    }
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onClick() }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Cyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun HomeKey(onClick: () -> Unit) {
    val interactionSource = remember {
        MutableInteractionSource()
    }

    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(85),
        label = "homePress"
    )

    Box(
        modifier = Modifier
            .size(52.dp)
            .graphicsLayer {
                    scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 3f else 0f
            }
            .shadow(
                if (pressed) 4.dp else 13.dp,
                CircleShape
            )
            .background(
                Brush.radialGradient(
                    if (pressed) {
                        listOf(
                            Color(0xFF17292D),
                            Color(0xFF080F11),
                            Color(0xFF020506)
                        )
                    } else {
                        listOf(
                            Color(0xFF3A565B),
                            Color(0xFF101A1D),
                            Color(0xFF030708)
                        )
                    }
                ),
                CircleShape
            )
            .border(
                3.dp,
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFB9FFFF),
                        Cyan,
                        CyanDark
                    )
                ),
                CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            "⌂",
            color = Cyan,
            fontSize = 29.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun Speaker() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(3) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(9) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .shadow(2.dp, CircleShape)
                            .background(
                                Color(0xFF263B19),
                                CircleShape
                            )
                            .border(
                                0.5.dp,
                                Color(0xFF799C38),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LightRail() {
    val transition = rememberInfiniteTransition(label = "rail")

    val position by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 4200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "railPosition"
    )

    val brightness by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "railBrightness"
    )

    BoxWithConstraints(
        modifier = Modifier
            .width(125.dp)
            .height(9.dp)
            .shadow(
                12.dp,
                RoundedCornerShape(20.dp)
            )
            .background(
                Color(0xFF07333B),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                Cyan.copy(alpha = 0.8f),
                RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
    ) {
        Box(
            modifier = Modifier
                .offset(x = (maxWidth - 38.dp) * position)
                .width(38.dp)
                .fillMaxHeight()
                .graphicsLayer {
                    alpha = brightness
                }
                .shadow(
                    12.dp,
                    RoundedCornerShape(20.dp)
                )
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Cyan,
                            Color(0xFFDFFFFF),
                            Cyan,
                            Color.Transparent
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
        )
    }
}

@Composable
private fun StatusLed() {
    val transition = rememberInfiniteTransition(label = "status")

    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusAlpha"
    )

    Box(
        Modifier
            .size(9.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = 0.8f + alpha * 0.2f
                scaleY = 0.8f + alpha * 0.2f
            }
            .shadow(9.dp, CircleShape)
            .background(Cyan, CircleShape)
    )
}
