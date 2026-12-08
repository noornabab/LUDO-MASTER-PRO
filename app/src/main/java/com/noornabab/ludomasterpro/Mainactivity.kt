
package com.noornabab.ludomasterpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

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
    val context = LocalContext.current

    val voiceManager = remember {
        VoiceManager(context)
    }

    var screen by remember {
        mutableStateOf(AppScreen.MENU)
    }

    var game by remember {
        mutableStateOf(GameEngine.resetGame())
    }

    var volume by remember { mutableFloatStateOf(1f) }

    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager.release()
        }
    }

    BackHandler(enabled = screen != AppScreen.MENU) {
        screen = when (screen) {
            AppScreen.GAME -> AppScreen.MENU
            AppScreen.SETTINGS -> AppScreen.GAME
            AppScreen.MENU -> AppScreen.MENU
        }
    }

    LaunchedEffect(game.voiceEnabled, volume) {
        voiceManager.setEnabled(game.voiceEnabled)
        voiceManager.setVolume(volume)
    }

    when (screen) {

        AppScreen.MENU -> {
            MainMenuScreen(
                onOfflinePlay = {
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
                onRoll = { playerIndex ->
                    if (DiceManager.isActive(game, playerIndex)) {
                        val next = DiceManager.roll(game)
                        game = next

                        if (next.players[playerIndex].lastDice == 6) {
                            voiceManager.onSix()
                        }
                    }
                },
                onMove = { tokenIndex ->
                    val before = game
                    val playerIndex = before.currentPlayerIndex
                    val oldProgress =
                        before.currentPlayer.tokens[tokenIndex].progress

                    val next = GameEngine.moveToken(
                        before,
                        tokenIndex
                    )

                    if (next != before) {
                        val movedToken =
                            next.players[playerIndex].tokens[tokenIndex]

                        if (oldProgress == -1 &&
                            movedToken.progress == 0
                        ) {
                            voiceManager.onTokenExit()
                        }

                        val capturedPlayer = before.players
                            .filterIndexed { index, _ ->
                                index != playerIndex
                            }
                            .firstOrNull { oldPlayer ->
                                val newPlayer = next.players.first {
                                    it.color == oldPlayer.color
                                }

                                oldPlayer.tokens.any { oldToken ->
                                    oldToken.progress >= 0 &&
                                        oldToken.progress <= 51 &&
                                        newPlayer.tokens.any { newToken ->
                                            newToken.id == oldToken.id &&
                                                newToken.progress == -1
                                        }
                                }
                            }

                        if (capturedPlayer != null) {
                            voiceManager.onTokenCapture(
                                capturedPlayer.color
                            )
                        }

                        if (next.winner != null) {
                            voiceManager.onWinner(next.winner!!)
                        }

                        game = next
                    }
                },
                onNewGame = {
                    game = GameEngine.resetGame()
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
        Text(
            "👑",
            fontSize = 58.sp
        )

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
            "4 PLAYERS  •  16 TOKENS  •  4 DICE",
            color = Color.LightGray,
            fontSize = 11.sp
        )

        Text(
            "Version 1.0.0",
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
    onRoll: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit
) {
    val currentPlayer = game.currentPlayer
    val legal = GameEngine.legalTokens(game)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                fontSize = 19.sp,
                fontWeight = FontWeight.Black
            )

            TextButton(onClick = onSettings) {
                Text("⚙ SETTINGS", color = Color.White)
            }
        }

        Text(
            game.message,
            color = currentPlayer.color.color,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        DicePanel(
            game = game,
            onRoll = onRoll
        )

        Spacer(Modifier.height(8.dp))

        LudoBoard(
            state = game,
            onTokenClick = onMove,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Spacer(Modifier.height(8.dp))

        if (game.currentDice != null) {
            Text(
                "Dice: ${game.currentDice} — নিজের গুটি নির্বাচন করুন",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                (0..3).forEach { index ->
                    val enabled = index in legal

                    Button(
                        onClick = { onMove(index) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentPlayer.color.color,
                            disabledContainerColor = Color.DarkGray
                        )
                    ) {
                        Text(
                            "গুটি ${index + 1}",
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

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

        if (game.winner != null) {
            Spacer(Modifier.height(8.dp))

            Text(
                "🏆 ${game.winner!!.title} WINNER! 🏆",
                color = Gold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun DicePanel(
    game: LudoGameState,
    onRoll: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (0..1).forEach { index ->
                PlayerDice(
                    game = game,
                    index = index,
                    modifier = Modifier.weight(1f),
                    onRoll = onRoll
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (2..3).forEach { index ->
                PlayerDice(
                    game = game,
                    index = index,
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
    modifier: Modifier,
    onRoll: (Int) -> Unit
) {
    val player = game.players[index]
    val active = DiceManager.isActive(game, index)

    Button(
        onClick = { onRoll(index) },
        enabled = active,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(3.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = player.color.color,
            disabledContainerColor =
                player.color.color.copy(alpha = 0.35f)
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                player.color.title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                "${DiceManager.getDiceFace(player.lastDice)} ${
                    DiceManager.getDiceLabel(game, index)
                }",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
