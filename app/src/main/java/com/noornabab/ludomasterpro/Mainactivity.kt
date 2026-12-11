
package com.noornabab.ludomasterpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val AppBackground = Color(0xFF101827)
private val Gold = Color(0xFFFFD54F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LudoMasterProApp()
            }
        }
    }
}

private enum class AppScreen {
    MENU, SETUP, GAME, SETTINGS
}

@Composable
fun LudoMasterProApp() {

    val context = androidx.compose.ui.platform.LocalContext.current

    val voiceManager = remember { VoiceManager(context) }
    val soundManager = remember { GameSoundManager(context) }
    val scope = rememberCoroutineScope()

    var screen by remember { mutableStateOf(AppScreen.MENU) }
    var settingsReturnScreen by remember { mutableStateOf(AppScreen.MENU) }
    var game by remember { mutableStateOf(GameEngine.resetGame()) }
    var volume by remember { mutableFloatStateOf(1f) }
    var isMoving by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.release()
            soundManager.release()
        }
    }

    BackHandler(enabled = screen != AppScreen.MENU) {
        screen = when (screen) {
            AppScreen.GAME -> AppScreen.MENU
            AppScreen.SETUP -> AppScreen.MENU
            AppScreen.SETTINGS -> settingsReturnScreen
            AppScreen.MENU -> AppScreen.MENU
        }
    }

    LaunchedEffect(game.voiceEnabled, game.soundEnabled, volume) {
        voiceManager.setEnabled(game.voiceEnabled)
        voiceManager.setVolume(volume)
        soundManager.setEnabled(game.soundEnabled)
    }

    val performMove: (Int) -> Unit = move@{ tokenIndex ->

        if (isMoving) return@move

        val before = game
        val playerIndex = before.currentPlayerIndex

        if (tokenIndex !in GameEngine.legalTokens(before)) {
            return@move
        }

        val oldProgress =
            before.currentPlayer.tokens[tokenIndex].progress

        val next = GameEngine.moveToken(before, tokenIndex)

        if (next == before) return@move

        val movedToken =
            next.players[playerIndex].tokens[tokenIndex]

        val movementSteps = if (oldProgress == -1) {
            1
        } else {
            (movedToken.progress - oldProgress).coerceAtLeast(1)
        }

        val captured = before.players
            .filterIndexed { index, _ -> index != playerIndex }
            .any { oldPlayer ->

                val newPlayer = next.players.first {
                    it.color == oldPlayer.color
                }

                oldPlayer.tokens.any { oldToken ->

                    oldToken.progress in 0..51 &&
                        newPlayer.tokens.any { newToken ->
                            newToken.id == oldToken.id &&
                                newToken.progress == -1
                        }
                }
            }

        val winner = next.winner
        isMoving = true

        scope.launch {
            game = next

            delay(movementSteps * 140L + 180L)

            if (captured) {
                soundManager.tokenCapture()
                voiceManager.onTokenCapture(
                    before.players[playerIndex].color
                )
            }

            if (winner != null && before.winner == null) {
                soundManager.winner()
                voiceManager.onWinner(winner)
            }

            isMoving = false
        }
    }

    LaunchedEffect(
        game.currentDice,
        game.currentPlayerIndex,
        isMoving
    ) {
        val current = game

        if (current.currentDice != null && !isMoving) {

            val autoToken =
                DiceManager.getAutoMoveTokenIndex(current)

            if (autoToken != null) {
                delay(450)

                if (
                    !isMoving &&
                    game.currentDice == current.currentDice &&
                    game.currentPlayerIndex == current.currentPlayerIndex
                ) {
                    performMove(autoToken)
                }
            }
        }
    }

    when (screen) {

        AppScreen.MENU -> {
            MainMenuScreen(
                onPlay = {
                    screen = AppScreen.SETUP
                },
                onSettings = {
                    settingsReturnScreen = AppScreen.MENU
                    screen = AppScreen.SETTINGS
                }
            )
        }

        AppScreen.SETUP -> {
            PlayerSetupScreen(
                onBack = {
                    screen = AppScreen.MENU
                },
                onStart = { selectedColors ->
                    isMoving = false
                    game = GameEngine.resetGame(selectedColors)
                    screen = AppScreen.GAME
                }
            )
        }

        AppScreen.GAME -> {
            GameScreen(
                game = game,
                isMoving = isMoving,

                onRoll = { playerIndex ->
                    if (
                        !isMoving &&
                        DiceManager.isActive(game, playerIndex)
                    ) {
                        soundManager.diceRoll()
                        game = DiceManager.roll(game)
                    }
                },

                onMove = performMove,

                onTokenStepSound = {
                    soundManager.tokenMove()
                },

                onTokenExitSound = {
                    soundManager.tokenExit()
                    voiceManager.onTokenExit()
                },

                onNewGame = {
                    if (!isMoving) {
                        screen = AppScreen.SETUP
                    }
                },

                onSettings = {
                    settingsReturnScreen = AppScreen.GAME
                    screen = AppScreen.SETTINGS
                }
            )
        }

        AppScreen.SETTINGS -> {
            SettingsScreen(
                voiceEnabled = game.voiceEnabled,
                soundEnabled = game.soundEnabled,
                volume = volume,

                onVoiceChange = {
                    game = game.copy(voiceEnabled = it)
                    voiceManager.setEnabled(it)
                },

                onSoundChange = {
                    game = game.copy(soundEnabled = it)
                    soundManager.setEnabled(it)
                },

                onVolumeChange = {
                    volume = it
                    voiceManager.setVolume(it)
                },

                onBack = {
                    screen = settingsReturnScreen
                }
            )
        }
    }
}

@Composable
private fun MainMenuScreen(
    onPlay: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text("👑", fontSize = 58.sp)

        Text(
            "LUDO MASTER PRO",
            color = Gold,
            fontSize = 29.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "YOUR LIFE. ONE SYSTEM.",
            color = Color.LightGray,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(38.dp))

        MenuButton(
            title = "PLAY GAME",
            color = Color(0xFF20A464),
            onClick = onPlay
        )

        Spacer(Modifier.height(12.dp))

        MenuButton(
            title = "SETTINGS",
            color = Color(0xFF34445E),
            onClick = onSettings
        )

        Spacer(Modifier.height(28.dp))

        Text(
            "2–4 PLAYERS • 16 TOKENS • 4 COLORS",
            color = Color.LightGray,
            fontSize = 11.sp
        )

        Text(
            "Version 1.8.6",
            color = Color.Gray,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun MenuButton(
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color
        )
    ) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

// =====================================================
// PLAYER SETUP
// 2 PLAYERS: RED vs YELLOW OR GREEN vs SKY BLUE
// =====================================================

@Composable
private fun PlayerSetupScreen(
    onBack: () -> Unit,
    onStart: (List<PlayerColor>) -> Unit
) {
    var playerCount by remember {
        mutableIntStateOf(4)
    }

    val colors = remember {
        PlayerColor.entries.toList()
    }

    var selectedColors by remember {
        mutableStateOf(colors)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← BACK", color = Color.White)
            }

            Text(
                "GAME SETUP",
                color = Gold,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.width(48.dp))
        }

        Spacer(Modifier.height(30.dp))

        Text(
            "SELECT PLAYERS",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(2, 3, 4).forEach { count ->

                val selected = playerCount == count

                Button(
                    onClick = {
                        playerCount = count

                        selectedColors = when (count) {
                            2 -> listOf(
                                PlayerColor.RED,
                                PlayerColor.YELLOW
                            )

                            3 -> listOf(
                                PlayerColor.RED,
                                PlayerColor.GREEN,
                                PlayerColor.YELLOW
                            )

                            else -> colors
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(55.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) {
                            Gold
                        } else {
                            Color(0xFF34445E)
                        }
                    )
                ) {
                    Text(
                        "$count PLAYERS",
                        color = if (selected) Color.Black else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            "SELECT PLAYER COLORS",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "নির্বাচিত: ${selectedColors.size} / $playerCount",
            color = Gold,
            fontSize = 13.sp
        )

        if (playerCount == 2) {
            Spacer(Modifier.height(6.dp))
            Text(
                "২ জনের জন্য RED vs YELLOW অথবা GREEN vs SKY BLUE",
                color = Color.LightGray,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        colors.forEach { color ->

            val selected = color in selectedColors
            val colorValue = color.color

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        Color(0xFF29384D)
                    } else {
                        Color(0xFF1B2638)
                    }
                ),
                border = if (selected) {
                    androidx.compose.foundation.BorderStroke(
                        2.dp,
                        colorValue
                    )
                } else {
                    null
                },
                onClick = {

                    if (playerCount == 2) {

                        selectedColors = when (color) {
                            PlayerColor.RED,
                            PlayerColor.YELLOW -> listOf(
                                PlayerColor.RED,
                                PlayerColor.YELLOW
                            )

                            PlayerColor.GREEN,
                            PlayerColor.SKY_BLUE -> listOf(
                                PlayerColor.GREEN,
                                PlayerColor.SKY_BLUE
                            )
                        }

                    } else {

                        if (selected) {
                            if (selectedColors.size > 2) {
                                selectedColors =
                                    selectedColors.filter { it != color }
                            }
                        } else {
                            if (selectedColors.size < playerCount) {
                                selectedColors =
                                    (selectedColors + color).toList()
                            }
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorValue)
                    )

                    Spacer(Modifier.width(15.dp))

                    Text(
                        color.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        if (selected) "✓ SELECTED" else "SELECT",
                        color = if (selected) Gold else Color.LightGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = {
                onStart(selectedColors.toList())
            },
            enabled = selectedColors.size == playerCount,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                disabledContainerColor = Color.Gray
            )
        ) {
            Text(
                "START GAME",
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

// =====================================================
// GAME SCREEN
// FOUR FIXED CORNERS
// =====================================================

@Composable
private fun GameScreen(
    game: LudoGameState,
    isMoving: Boolean,
    onRoll: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onTokenStepSound: () -> Unit,
    onTokenExitSound: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit
) {
    val currentColor = game.currentPlayer.color

    val specialRemaining =
        game.specialDiceRollsRemaining[currentColor] ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "LUDO MASTER PRO",
                color = Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )

            TextButton(onClick = onSettings) {
                Text("⚙ SETTINGS", color = Color.White)
            }
        }

        Text(
            game.message,
            color = currentColor.color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )

        if (game.consecutiveSixes > 0) {
            Text(
                if (game.consecutiveSixes >= 2) {
                    "পরপর ৬: 2/2 • পরের Roll-এ ১–৫ আসবে"
                } else {
                    "পরপর ৬: 1/2"
                },
                color = Gold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (
            (currentColor == PlayerColor.RED ||
                currentColor == PlayerColor.YELLOW) &&
            specialRemaining > 0
        ) {
            Text(
                "SPECIAL DICE: $specialRemaining ROLL বাকি • ৪, ৫, ৬",
                color = Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        if (isMoving) {
            Text(
                "গুটি চলছে...",
                color = Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Board remains square and centered in the available game area.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val boardSize = minOf(maxWidth, maxHeight)
            val diceSize = 48.dp

            Box(
                modifier = Modifier.size(boardSize),
                contentAlignment = Alignment.Center
            ) {
                LudoBoard(
                    state = game,
                    onTokenClick = onMove,
                    onTokenStepSound = onTokenStepSound,
                    onTokenExitSound = onTokenExitSound,
                    modifier = Modifier.fillMaxSize()
                )

                // RED: top-left home area
                val redIndex = game.players.indexOfFirst {
                    it.color == PlayerColor.RED
                }
                if (redIndex >= 0) {
                    PlayerDice(
                        game = game,
                        index = redIndex,
                        isMoving = isMoving,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(
                                x = boardSize * 0.23333334f - diceSize / 2,
                                y = boardSize * 0.23333334f - diceSize / 2
                            )
                            .size(diceSize),
                        onRoll = onRoll
                    )
                }

                // GREEN: top-right home area
                val greenIndex = game.players.indexOfFirst {
                    it.color == PlayerColor.GREEN
                }
                if (greenIndex >= 0) {
                    PlayerDice(
                        game = game,
                        index = greenIndex,
                        isMoving = isMoving,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(
                                x = boardSize * 0.76666665f - diceSize / 2,
                                y = boardSize * 0.23333334f - diceSize / 2
                            )
                            .size(diceSize),
                        onRoll = onRoll
                    )
                }

                // SKY BLUE: bottom-left home area
                val blueIndex = game.players.indexOfFirst {
                    it.color == PlayerColor.SKY_BLUE
                }
                if (blueIndex >= 0) {
                    PlayerDice(
                        game = game,
                        index = blueIndex,
                        isMoving = isMoving,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(
                                x = boardSize * 0.23333334f - diceSize / 2,
                                y = boardSize * 0.76666665f - diceSize / 2
                            )
                            .size(diceSize),
                        onRoll = onRoll
                    )
                }

                // YELLOW: bottom-right home area
                val yellowIndex = game.players.indexOfFirst {
                    it.color == PlayerColor.YELLOW
                }
                if (yellowIndex >= 0) {
                    PlayerDice(
                        game = game,
                        index = yellowIndex,
                        isMoving = isMoving,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(
                                x = boardSize * 0.76666665f - diceSize / 2,
                                y = boardSize * 0.76666665f - diceSize / 2
                            )
                            .size(diceSize),
                        onRoll = onRoll
                    )
                }
            }
        }

        if (game.winner != null) {
            Text(
                "🏆 ${game.winner.title} WINNER! 🏆",
                color = Gold,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSettings,
                modifier = Modifier.weight(1f)
            ) {
                Text("SETTINGS")
            }

            Button(
                onClick = onNewGame,
                enabled = !isMoving,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold
                )
            ) {
                Text(
                    "NEW GAME",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =====================================================
// PLAYER DICE
// FOUR FIXED CORNERS - NO EXTRA LABELS
// =====================================================

@Composable
private fun PlayerDice(
    game: LudoGameState,
    index: Int,
    isMoving: Boolean,
    modifier: Modifier,
    onRoll: (Int) -> Unit
) {
    val player = game.players[index]
    val active = DiceManager.isActive(game, index)
    val scope = rememberCoroutineScope()

    var isRolling by remember {
        mutableStateOf(false)
    }

    var rollingFace by remember {
        mutableIntStateOf(1)
    }

    val diceRotationX = remember {
        Animatable(0f)
    }

    val diceRotationY = remember {
        Animatable(0f)
    }

    val diceScale = remember {
        Animatable(1f)
    }

    val diceValue = if (isRolling) {
        rollingFace
    } else {
        player.lastDice ?: 1
    }

    Button(
        onClick = {
            if (!active || isRolling || isMoving) {
                return@Button
            }

            scope.launch {
                isRolling = true
                onRoll(index)

                diceScale.animateTo(
                    targetValue = 0.82f,
                    animationSpec = tween(45)
                )

                // Fast dice animation: 8 frames, about 240 ms.
                repeat(8) {
                    rollingFace = Random.nextInt(1, 7)

                    coroutineScope {
                        launch {
                            diceRotationX.animateTo(
                                targetValue = diceRotationX.value + 90f,
                                animationSpec = tween(
                                    durationMillis = 30,
                                    easing = LinearEasing
                                )
                            )
                        }

                        launch {
                            diceRotationY.animateTo(
                                targetValue = diceRotationY.value + 90f,
                                animationSpec = tween(
                                    durationMillis = 30,
                                    easing = LinearEasing
                                )
                            )
                        }
                    }
                }

                isRolling = false

                diceScale.animateTo(
                    targetValue = 1.08f,
                    animationSpec = tween(
                        durationMillis = 55,
                        easing = FastOutSlowInEasing
                    )
                )

                diceScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 65,
                        easing = FastOutSlowInEasing
                    )
                )

                diceRotationX.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(90)
                )

                diceRotationY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(90)
                )
            }
        },
        enabled = active && !isRolling && !isMoving,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(3.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = player.color.color,
            disabledContainerColor = player.color.color.copy(alpha = 0.45f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = diceRotationX.value
                    rotationY = diceRotationY.value
                    scaleX = diceScale.value
                    scaleY = diceScale.value
                    cameraDistance = 8f * density
                    shadowElevation = 8.dp.toPx()
                    shape = RoundedCornerShape(8.dp)
                    clip = true
                },
            contentAlignment = Alignment.Center
        ) {
            DiceFace(
                value = diceValue,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// =====================================================
// DICE FACE
// =====================================================

@Composable
private fun DiceFace(
    value: Int,
    modifier: Modifier = Modifier
) {
    val dotPositions = when (value.coerceIn(1, 6)) {

        1 -> listOf(
            0.5f to 0.5f
        )

        2 -> listOf(
            0.25f to 0.25f,
            0.75f to 0.75f
        )

        3 -> listOf(
            0.25f to 0.25f,
            0.5f to 0.5f,
            0.75f to 0.75f
        )

        4 -> listOf(
            0.25f to 0.25f,
            0.75f to 0.25f,
            0.25f to 0.75f,
            0.75f to 0.75f
        )

        5 -> listOf(
            0.25f to 0.25f,
            0.75f to 0.25f,
            0.5f to 0.5f,
            0.25f to 0.75f,
            0.75f to 0.75f
        )

        else -> listOf(
            0.25f to 0.2f,
            0.75f to 0.2f,
            0.25f to 0.5f,
            0.75f to 0.5f,
            0.25f to 0.8f,
            0.75f to 0.8f
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White,
                        Color(0xFFF2F3F7),
                        Color(0xFFDDE2EB)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFFB7BFCC),
                shape = RoundedCornerShape(9.dp)
            )
            .padding(3.dp)
    ) {

        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {

            val radius = size.minDimension * 0.095f

            dotPositions.forEach { (x, y) ->

                val center = Offset(
                    size.width * x,
                    size.height * y
                )

                drawCircle(
                    color = Color.Black.copy(alpha = 0.20f),
                    radius = radius * 1.15f,
                    center = Offset(
                        center.x + 1f,
                        center.y + 1f
                    )
                )

                drawCircle(
                    color = Color(0xFF151515),
                    radius = radius,
                    center = center
                )
            }
        }
    }
}
