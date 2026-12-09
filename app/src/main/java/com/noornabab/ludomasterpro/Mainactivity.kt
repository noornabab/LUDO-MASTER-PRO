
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
    MENU,
    GAME,
    SETTINGS
}

@Composable
fun LudoMasterProApp() {

    val context = androidx.compose.ui.platform.LocalContext.current

    val voiceManager = remember {
        VoiceManager(context)
    }

    val soundManager = remember {
        GameSoundManager(context)
    }

    val scope = rememberCoroutineScope()

    var screen by remember {
        mutableStateOf(AppScreen.MENU)
    }

    var game by remember {
        mutableStateOf(GameEngine.resetGame())
    }

    var volume by remember {
        mutableFloatStateOf(1f)
    }

    var isMoving by remember {
        mutableStateOf(false)
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.release()
            soundManager.release()
        }
    }

    BackHandler(enabled = screen != AppScreen.MENU) {
        screen = when (screen) {
            AppScreen.GAME -> AppScreen.MENU
            AppScreen.SETTINGS -> AppScreen.GAME
            AppScreen.MENU -> AppScreen.MENU
        }
    }

    LaunchedEffect(game.voiceEnabled, game.soundEnabled, volume) {
        voiceManager.setEnabled(game.voiceEnabled)
        voiceManager.setVolume(volume)
        soundManager.setEnabled(game.soundEnabled)
    }

    // Move token and wait for board animation.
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

        if (next == before) {
            return@move
        }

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

    // Auto move when only one token is movable.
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
                onOfflinePlay = {
                    isMoving = false
                    game = GameEngine.resetGame()
                    screen = AppScreen.GAME
                },
                onSettings = {
                    screen = AppScreen.SETTINGS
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
                        game = GameEngine.resetGame()
                    }
                },

                onSettings = {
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
                    screen = AppScreen.GAME
                }
            )
        }
    }
}

@Composable
private fun MainMenuScreen(
    onOfflinePlay: () -> Unit,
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
            title = "OFFLINE PLAY",
            color = Color(0xFF20A464),
            onClick = onOfflinePlay
        )

        Spacer(Modifier.height(12.dp))

        MenuButton(
            title = "SETTINGS",
            color = Color(0xFF34445E),
            onClick = onSettings
        )

        Spacer(Modifier.height(28.dp))

        Text(
            "4 PLAYERS • 16 TOKENS • 4 DICE",
            color = Color.LightGray,
            fontSize = 11.sp
        )

        Text(
            "Version 1.7.0",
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        if (game.consecutiveSixes > 0) {

            Text(
                if (game.consecutiveSixes >= 2) {
                    "পরপর ৬: 2/2 • পরের Roll-এ ১–৫ আসবে"
                } else {
                    "পরপর ৬: 1/2"
                },
                color = Gold,
                fontSize = 11.sp,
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
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }

        if (isMoving) {
            Text(
                "গুটি চলছে...",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(5.dp))

        DiceRow(
            game = game,
            indices = listOf(0, 1),
            isMoving = isMoving,
            onRoll = onRoll
        )

        Spacer(Modifier.height(5.dp))

        LudoBoard(
            state = game,
            onTokenClick = onMove,
            onTokenStepSound = onTokenStepSound,
            onTokenExitSound = onTokenExitSound,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Spacer(Modifier.height(5.dp))

        DiceRow(
            game = game,
            indices = listOf(2, 3),
            isMoving = isMoving,
            onRoll = onRoll
        )

        Spacer(Modifier.height(6.dp))

        if (game.winner != null) {

            Text(
                "🏆 ${game.winner.title} WINNER! 🏆",
                color = Gold,
                fontSize = 21.sp,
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

@Composable
private fun DiceRow(
    game: LudoGameState,
    indices: List<Int>,
    isMoving: Boolean,
    onRoll: (Int) -> Unit
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        indices.forEach { index ->

            if (index < game.players.size) {

                PlayerDice(
                    game = game,
                    index = index,
                    isMoving = isMoving,
                    modifier = Modifier.weight(1f),
                    onRoll = onRoll
                )
            }
        }
    }
}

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

    // Corrected Animatable names.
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

                diceScale.animateTo(
                    targetValue = 0.88f,
                    animationSpec = tween(100)
                )

                // 3D dice rolling animation.
                repeat(14) { frame ->

                    rollingFace = Random.nextInt(1, 7)

                    val duration =
                        if (frame < 9) 55 else 80

                    coroutineScope {

                        launch {
                            diceRotationX.animateTo(
                                targetValue =
                                    diceRotationX.value + 90f,
                                animationSpec = tween(
                                    durationMillis = duration,
                                    easing = LinearEasing
                                )
                            )
                        }

                        launch {
                            diceRotationY.animateTo(
                                targetValue =
                                    diceRotationY.value + 90f,
                                animationSpec = tween(
                                    durationMillis = duration,
                                    easing = LinearEasing
                                )
                            )
                        }
                    }
                }

                isRolling = false

                if (!isMoving) {

                    // Apply actual game dice result.
                    onRoll(index)

                    // Smooth result reveal.
                    diceScale.animateTo(
                        targetValue = 1.15f,
                        animationSpec = tween(
                            durationMillis = 130,
                            easing = FastOutSlowInEasing
                        )
                    )

                    diceScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 180,
                            easing = FastOutSlowInEasing
                        )
                    )

                    // Settle dice rotation.
                    diceRotationX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(240)
                    )

                    diceRotationY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(240)
                    )

                } else {

                    diceScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(150)
                    )
                }
            }
        },

        enabled = active && !isRolling && !isMoving,

        modifier = modifier.height(80.dp),

        shape = RoundedCornerShape(14.dp),

        contentPadding = PaddingValues(4.dp),

        colors = ButtonDefaults.buttonColors(
            containerColor = player.color.color,
            disabledContainerColor =
                player.color.color.copy(alpha = 0.35f)
        )
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                "${player.color.title} DICE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer {
                            rotationX = diceRotationX.value
                            rotationY = diceRotationY.value

                            scaleX = diceScale.value
                            scaleY = diceScale.value

                            cameraDistance = 8f * density

                            shadowElevation = 12.dp.toPx()
                            shape = RoundedCornerShape(9.dp)
                            clip = true
                        }
                ) {

                    DiceFace(
                        value = diceValue,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.width(6.dp))

                Text(
                    if (isRolling) {
                        "ROLLING"
                    } else {
                        DiceManager.getDiceLabel(game, index)
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Black
                )
            }
        }
    }
}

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

                // Pip shadow.
                drawCircle(
                    color = Color.Black.copy(alpha = 0.20f),
                    radius = radius * 1.15f,
                    center = Offset(
                        center.x + 1f,
                        center.y + 1f
                    )
                )

                // Dice pip.
                drawCircle(
                    color = Color(0xFF151515),
                    radius = radius,
                    center = center
                )
            }
        }
    }
}
