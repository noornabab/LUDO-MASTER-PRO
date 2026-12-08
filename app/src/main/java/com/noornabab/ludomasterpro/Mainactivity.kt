
package com.noornabab.ludomasterpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LudoMasterPro()
        }
    }
}

private data class Player(
    val name: String,
    val color: Color,
    val start: Int,
    val home: List<Pair<Int, Int>>,
    val lane: List<Pair<Int, Int>>
)

private data class GameState(
    val progress: List<List<Int>> = List(4) {
        List(4) { -1 }
    },
    val currentPlayer: Int = 0,
    val dice: Int? = null,
    val message: String = "RED-এর পালা — Dice Roll করুন",
    val winner: Int? = null
)

private val players = listOf(
    Player(
        "RED",
        Color(0xFFE53935),
        0,
        listOf(1 to 1, 4 to 1, 1 to 4, 4 to 4),
        listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5, 7 to 6)
    ),
    Player(
        "GREEN",
        Color(0xFF20A464),
        13,
        listOf(10 to 1, 13 to 1, 10 to 4, 13 to 4),
        listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7, 8 to 7)
    ),
    Player(
        "SKY BLUE",
        Color(0xFF29B6F6),
        26,
        listOf(1 to 10, 4 to 10, 1 to 13, 4 to 13),
        listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7, 6 to 7)
    ),
    Player(
        "YELLOW",
        Color(0xFFFFC928),
        39,
        listOf(10 to 10, 13 to 10, 10 to 13, 13 to 13),
        listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9, 7 to 8)
    )
)

private val track = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
    0 to 7, 0 to 8,
    1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
    6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14,
    8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
    9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6,
    13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
    8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
    7 to 0
)

private val safeCells = setOf(
    0, 8, 13, 21, 26, 34, 39, 47
)

@Composable
fun LudoMasterPro() {

    var game by remember {
        mutableStateOf(GameState())
    }

    var voiceEnabled by remember {
        mutableStateOf(true)
    }

    var soundEnabled by remember {
        mutableStateOf(true)
    }

    var showSettings by remember {
        mutableStateOf(false)
    }

    fun legalTokens(state: GameState): List<Int> {
        val dice = state.dice ?: return emptyList()

        return (0..3).filter { token ->
            val position =
                state.progress[state.currentPlayer][token]

            if (position == -1) {
                dice == 6
            } else {
                position + dice <= 57
            }
        }
    }

    fun nextTurn(
        state: GameState,
        extraTurn: Boolean,
        message: String
    ): GameState {

        val nextPlayer =
            if (extraTurn) state.currentPlayer
            else (state.currentPlayer + 1) % 4

        return state.copy(
            currentPlayer = nextPlayer,
            dice = null,
            message = message
        )
    }

    fun rollDice() {

        if (game.winner != null || game.dice != null) {
            return
        }

        val value = Random.nextInt(1, 7)

        game = game.copy(
            dice = value,
            message = "${players[game.currentPlayer].name}: Dice $value"
        )

        if (legalTokens(game).isEmpty()) {

            game = nextTurn(
                game,
                value == 6,
                if (value == 6) {
                    "৬ পেয়েছেন! আবার Dice Roll করুন"
                } else {
                    "চাল নেই। পরের খেলোয়াড়ের পালা"
                }
            )
        }
    }

    fun moveToken(token: Int) {

        val dice = game.dice ?: return

        if (token !in legalTokens(game)) return

        val playerIndex = game.currentPlayer

        val oldPosition =
            game.progress[playerIndex][token]

        val newPosition =
            if (oldPosition == -1) 0
            else oldPosition + dice

        val updatedProgress =
            game.progress.map { it.toMutableList() }.toMutableList()

        updatedProgress[playerIndex][token] = newPosition

        var captured = false

        if (newPosition in 0..51) {

            val landingCell =
                (players[playerIndex].start + newPosition) % 52

            if (landingCell !in safeCells) {

                for (opponent in 0..3) {

                    if (opponent == playerIndex) continue

                    for (otherToken in 0..3) {

                        val opponentPosition =
                            updatedProgress[opponent][otherToken]

                        if (
                            opponentPosition in 0..51 &&
                            (players[opponent].start + opponentPosition) % 52 == landingCell
                        ) {
                            updatedProgress[opponent][otherToken] = -1
                            captured = true
                        }
                    }
                }
            }
        }

        val winner =
            updatedProgress[playerIndex].count { it == 57 } == 4

        val updatedState = game.copy(
            progress = updatedProgress.map { it.toList() }
        )

        game = if (winner) {

            updatedState.copy(
                dice = null,
                winner = playerIndex,
                message = "🏆 ${players[playerIndex].name} বিজয়ী!"
            )

        } else {

            nextTurn(
                updatedState,
                dice == 6 || captured,
                when {
                    captured ->
                        "দারুণ! প্রতিপক্ষের গুটি কেটেছেন!"

                    dice == 6 ->
                        "৬ পেয়েছেন! আবার চাল দিন"

                    newPosition == 57 ->
                        "গুটি Home-এ পৌঁছেছে!"

                    else ->
                        "${players[playerIndex].name} চাল দিয়েছেন"
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101827))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "👑 LUDO MASTER PRO",
                color = Color(0xFFFFC928),
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = {
                    showSettings = !showSettings
                }
            ) {
                Text("⚙", color = Color.White, fontSize = 23.sp)
            }
        }

        if (showSettings) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text("Female Voice", color = Color.White)

                Switch(
                    checked = voiceEnabled,
                    onCheckedChange = {
                        voiceEnabled = it
                    }
                )

                Text("Sound", color = Color.White)

                Switch(
                    checked = soundEnabled,
                    onCheckedChange = {
                        soundEnabled = it
                    }
                )
            }

            Text(
                "Audio playback পরবর্তী ধাপে যুক্ত হবে।",
                color = Color.LightGray,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            game.message,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        LudoBoard(
            game = game,
            onTokenTap = { moveToken(it) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {

            players.forEachIndexed { index, player ->

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Box(
                        Modifier
                            .size(13.dp)
                            .background(
                                player.color,
                                RoundedCornerShape(50)
                            )
                    )

                    Text(
                        player.name,
                        color = if (game.currentPlayer == index)
                            Color.White else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Button(
                onClick = { rollDice() },
                enabled = game.dice == null && game.winner == null,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFB300)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {

                Text(
                    if (game.dice == null)
                        "🎲 ROLL DICE"
                    else
                        "🎲 ${game.dice}",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    game = GameState()
                },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("NEW GAME", color = Color.White)
            }
        }

        Text(
            "নিজের গুটিতে Tap করে চাল দিন",
            color = Color.LightGray,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun LudoBoard(
    game: GameState,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color.White, RoundedCornerShape(8.dp))
            .pointerInput(game) {

                detectTapGestures { tap ->

                    val cell = size.width / 15f

                    val validTokens =
                        (0..3).filter { token ->

                            val position =
                                game.progress[game.currentPlayer][token]

                            val dice = game.dice
                                ?: return@filter false

                            if (position == -1) dice == 6
                            else position + dice <= 57
                        }

                    var bestToken = -1
                    var bestDistance = Float.MAX_VALUE

                    validTokens.forEach { token ->

                        val point = tokenPosition(
                            game.currentPlayer,
                            token,
                            game.progress
                        )

                        val center = Offset(
                            (point.first + 0.5f) * cell,
                            (point.second + 0.5f) * cell
                        )

                        val distance = hypot(
                            tap.x - center.x,
                            tap.y - center.y
                        )

                        if (distance < bestDistance) {
                            bestDistance = distance
                            bestToken = token
                        }
                    }

                    if (
                        bestToken >= 0 &&
                        bestDistance < cell * 1.2f
                    ) {
                        onTokenTap(bestToken)
                    }
                }
            }
    ) {

        val cell = size.width / 15f

        fun rect(
            x: Int,
            y: Int,
            width: Int,
            height: Int,
            color: Color
        ) {
            drawRect(
                color,
                Offset(x * cell, y * cell),
                Size(width * cell, height * cell)
            )
        }

        fun square(
            x: Int,
            y: Int,
            color: Color
        ) {

            rect(x, y, 1, 1, color)

            drawRect(
                Color(0xFFB0B0B0),
                Offset(x * cell, y * cell),
                Size(cell, cell),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1f)
            )
        }

        // Four coloured home areas

        rect(0, 0, 6, 6, Color(0xFFFFCDD2))
        rect(9, 0, 6, 6, Color(0xFFC8E6C9))
        rect(0, 9, 6, 6, Color(0xFFB3E5FC))
        rect(9, 9, 6, 6, Color(0xFFFFF0B3))

        val yards = listOf(
            Triple(1, 1, players[0].color),
            Triple(10, 1, players[1].color),
            Triple(1, 10, players[2].color),
            Triple(10, 10, players[3].color)
        )

        yards.forEach { (x, y, color) ->

            drawRoundRect(
                color,
                Offset(x * cell, y * cell),
                Size(4 * cell, 4 * cell),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .25f)
            )

            drawRoundRect(
                Color.White,
                Offset((x + .5f) * cell, (y + .5f) * cell),
                Size(3 * cell, 3 * cell),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .2f)
            )
        }

        // Main path

        track.forEachIndexed { index, point ->

            val color = when {

                index == 0 -> players[0].color
                index == 13 -> players[1].color
                index == 26 -> players[2].color
                index == 39 -> players[3].color

                index in safeCells -> Color(0xFFE0E0E0)

                else -> Color.White
            }

            square(point.first, point.second, color)
        }

        // Home lanes

        players.forEach { player ->

            player.lane.forEach { point ->
                square(
                    point.first,
                    point.second,
                    player.color.copy(alpha = .85f)
                )
            }
        }

        // Center area

        rect(6, 6, 3, 3, Color(0xFF263238))

        drawCircle(
            players[0].color,
            cell * 1.05f,
            Offset(7.5f * cell, 7.5f * cell),
            style = androidx.compose.ui.graphics.drawscope.Stroke(cell * .12f)
        )

        drawCircle(
            players[1].color,
            cell * .72f,
            Offset(7.5f * cell, 7.5f * cell),
            style = androidx.compose.ui.graphics.drawscope.Stroke(cell * .12f)
        )

        drawCircle(
            players[2].color,
            cell * .4f,
            Offset(7.5f * cell, 7.5f * cell),
            style = androidx.compose.ui.graphics.drawscope.Stroke(cell * .12f)
        )

        // All tokens

        players.forEachIndexed { playerIndex, player ->

            for (token in 0..3) {

                val point = tokenPosition(
                    playerIndex,
                    token,
                    game.progress
                )

                val center = Offset(
                    (point.first + .5f) * cell,
                    (point.second + .5f) * cell
                )

                drawCircle(
                    Color.Black.copy(alpha = .25f),
                    cell * .34f,
                    Offset(
                        center.x + cell * .04f,
                        center.y + cell * .05f
                    )
                )

                drawCircle(
                    player.color,
                    cell * .31f,
                    center
                )

                drawCircle(
                    Color.White,
                    cell * .16f,
                    center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(cell * .055f)
                )

                drawCircle(
                    Color.White,
                    cell * .055f,
                    center
                )
            }
        }
    }
}

private fun tokenPosition(
    playerIndex: Int,
    token: Int,
    progress: List<List<Int>>
): Pair<Int, Int> {

    val position = progress[playerIndex][token]

    if (position == -1) {
        return players[playerIndex].home[token]
    }

    if (position >= 52) {
        return players[playerIndex].lane[
            (position - 52).coerceIn(0, 5)
        ]
    }

    return track[
        (players[playerIndex].start + position) % 52
    ]
}
