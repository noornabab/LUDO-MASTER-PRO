
package com.noornabab.ludomasterpro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val BoardBackground = Color(0xFFFFFDF5)
private val BoardLine = Color(0xFF303030)

private val boardTrack = listOf(
    1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
    6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1,
    6 to 0, 7 to 0, 8 to 0,
    8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
    9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6,
    14 to 6, 14 to 7, 14 to 8,
    13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
    8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13,
    8 to 14, 7 to 14, 6 to 14,
    6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
    5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8,
    0 to 8, 0 to 7
)

private val safeCells = setOf(
    0, 8, 13, 21, 26, 34, 39, 47
)

private val homePositions = listOf(
    // RED
    listOf(
        2 to 2, 4 to 2,
        2 to 4, 4 to 4
    ),

    // GREEN
    listOf(
        10 to 2, 12 to 2,
        10 to 4, 12 to 4
    ),

    // SKY BLUE
    listOf(
        2 to 10, 4 to 10,
        2 to 12, 4 to 12
    ),

    // YELLOW
    listOf(
        10 to 10, 12 to 10,
        10 to 12, 12 to 12
    )
)

private fun tokenPosition(
    player: PlayerColor,
    tokenId: Int,
    progress: Int
): Pair<Int, Int> {

    return when {

        progress == -1 ->
            homePositions[player.ordinal][tokenId]

        progress <= 51 ->
            boardTrack[
                GameEngine.globalPosition(
                    player,
                    progress
                )
            ]

        else -> {

            val step = (progress - 52).coerceIn(0, 5)

            when (player) {

                PlayerColor.RED ->
                    1 + step to 7

                PlayerColor.GREEN ->
                    7 to 1 + step

                PlayerColor.SKY_BLUE ->
                    7 to 13 - step

                PlayerColor.YELLOW ->
                    13 - step to 7
            }
        }
    }
}

@Composable
fun LudoBoard(
    state: LudoGameState,
    onTokenClick: (Int) -> Unit,
    onTokenStepSound: () -> Unit,
    onTokenExitSound: () -> Unit,
    modifier: Modifier = Modifier
) {

    // Fixed 16 animation slots, but initialize only the players
    // that are actually participating. This prevents 2/3-player crashes.
    // The key also resets animation slots when a new player selection starts.
    val animations = remember(state.players.map { it.color }) {
        List(16) { index ->

            val playerIndex = index / 4
            val tokenIndex = index % 4

            val initialProgress =
                if (playerIndex < state.players.size) {
                    state.players[playerIndex]
                        .tokens[tokenIndex]
                        .progress.toFloat()
                } else {
                    -1f
                }

            Animatable(initialProgress)
        }
    }

    // Capture fade animation.
    val tokenAlpha = remember {
        List(16) { Animatable(1f) }
    }

    // Capture shrink animation.
    val tokenScale = remember {
        List(16) { Animatable(1f) }
    }

    // Finish pulse animation.
    val finishPulses = remember {
        List(16) { Animatable(0f) }
    }

    val latestStepSound by rememberUpdatedState(onTokenStepSound)
    val latestExitSound by rememberUpdatedState(onTokenExitSound)

    val targetProgress = state.players.flatMap { player ->
        player.tokens.map { it.progress }
    }

    // Token movement, capture and finish animations.
    LaunchedEffect(targetProgress) {

        targetProgress.forEachIndexed { index, target ->

            val animation = animations[index]
            val alpha = tokenAlpha[index]
            val scale = tokenScale[index]
            val finishPulse = finishPulses[index]

            val current = animation.value.toInt()

            when {

                // Captured token returns to its home.
                target == -1 && current >= 0 -> {

                    coroutineScope {

                        launch {
                            alpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = 220
                                )
                            )
                        }

                        launch {
                            scale.animateTo(
                                targetValue = 0.30f,
                                animationSpec = tween(
                                    durationMillis = 220
                                )
                            )
                        }
                    }

                    animation.snapTo(-1f)

                    // Restore token appearance at home.
                    alpha.snapTo(1f)
                    scale.snapTo(1f)
                }

                // Token is already at home.
                target == -1 -> {
                    animation.snapTo(-1f)
                }

                // Token exits from home.
                current == -1 -> {

                    animation.snapTo(0f)

                    alpha.snapTo(1f)
                    scale.snapTo(1f)

                    latestExitSound()
                }

                // Move one square at a time.
                target > current -> {

                    for (step in (current + 1)..target) {

                        animation.animateTo(
                            targetValue = step.toFloat(),
                            animationSpec = tween(
                                durationMillis = 140,
                                easing = LinearEasing
                            )
                        )

                        latestStepSound()
                    }

                    // Token reaches its finish position.
                    if (target == 57 && current < 57) {

                        finishPulse.snapTo(0f)

                        finishPulse.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 250
                            )
                        )

                        finishPulse.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = 350
                            )
                        )
                    }
                }

                // Fallback for backward movement.
                target < current -> {
                    animation.snapTo(target.toFloat())
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .background(
                BoardBackground,
                RoundedCornerShape(10.dp)
            )
            .padding(4.dp)
            .pointerInput(state) {

                detectTapGestures { tap ->

                    val cell = size.width / 15f

                    if (state.currentDice == null) {
                        return@detectTapGestures
                    }

                    val legalTokens =
                        GameEngine.legalTokens(state)

                    val playerIndex =
                        state.currentPlayerIndex

                    val player = state.currentPlayer

                    var selectedToken: Int? = null
                    var nearestDistance = Float.MAX_VALUE

                    player.tokens.forEachIndexed { index, token ->

                        if (index !in legalTokens) {
                            return@forEachIndexed
                        }

                        val animationIndex =
                            playerIndex * 4 + index

                        val progress =
                            animations[animationIndex]
                                .value.toInt()

                        val position = tokenPosition(
                            player.color,
                            index,
                            progress
                        )

                        val centerX =
                            (position.first + 0.5f) * cell

                        val centerY =
                            (position.second + 0.5f) * cell

                        val dx = tap.x - centerX
                        val dy = tap.y - centerY

                        val distance = dx * dx + dy * dy

                        if (
                            distance < nearestDistance &&
                            distance <= cell * cell * 0.65f
                        ) {
                            nearestDistance = distance
                            selectedToken = index
                        }
                    }

                    selectedToken?.let(onTokenClick)
                }
            }
    ) {

        val cell = size.width / 15f

        fun drawCell(
            x: Int,
            y: Int,
            color: Color,
            border: Boolean = true
        ) {

            val topLeft = Offset(
                x * cell,
                y * cell
            )

            drawRect(
                color = color,
                topLeft = topLeft,
                size = Size(cell, cell)
            )

            if (border) {
                drawRect(
                    color = BoardLine,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(1f)
                )
            }
        }

        // Four colored home areas.
        val homeAreas = listOf(
            Triple(0, 0, PlayerColor.RED.color),
            Triple(9, 0, PlayerColor.GREEN.color),
            Triple(0, 9, PlayerColor.SKY_BLUE.color),
            Triple(9, 9, PlayerColor.YELLOW.color)
        )

        homeAreas.forEach { (startX, startY, color) ->

            for (x in startX until startX + 6) {
                for (y in startY until startY + 6) {
                    drawCell(
                        x,
                        y,
                        color.copy(alpha = 0.85f)
                    )
                }
            }

            drawRect(
                color = Color.White,
                topLeft = Offset(
                    (startX + 1) * cell,
                    (startY + 1) * cell
                ),
                size = Size(
                    4 * cell,
                    4 * cell
                )
            )

            drawRect(
                color = BoardLine,
                topLeft = Offset(
                    (startX + 1) * cell,
                    (startY + 1) * cell
                ),
                size = Size(
                    4 * cell,
                    4 * cell
                ),
                style = Stroke(2f)
            )
        }

        // Outer track.
        boardTrack.forEachIndexed { index, point ->

            val color = when (index) {

                0 -> PlayerColor.RED.color

                13 -> PlayerColor.GREEN.color

                26 -> PlayerColor.YELLOW.color

                39 -> PlayerColor.SKY_BLUE.color

                else -> if (index in safeCells) {
                    Color(0xFFFFE082)
                } else {
                    Color.White
                }
            }

            drawCell(
                point.first,
                point.second,
                color
            )
        }

        // Four home lanes.
        for (step in 0..5) {

            // RED - left
            drawCell(
                1 + step,
                7,
                PlayerColor.RED.color
            )

            // GREEN - top
            drawCell(
                7,
                1 + step,
                PlayerColor.GREEN.color
            )

            // SKY BLUE - bottom
            drawCell(
                7,
                13 - step,
                PlayerColor.SKY_BLUE.color
            )

            // YELLOW - right
            drawCell(
                13 - step,
                7,
                PlayerColor.YELLOW.color
            )
        }

        // Center triangles.
        val center = Offset(
            7.5f * cell,
            7.5f * cell
        )

        val centerColors = listOf(
            PlayerColor.GREEN.color,
            PlayerColor.YELLOW.color,
            PlayerColor.SKY_BLUE.color,
            PlayerColor.RED.color
        )

        val triangles = listOf(

            // Top
            listOf(
                Offset(6 * cell, 6 * cell),
                Offset(9 * cell, 6 * cell),
                center
            ),

            // Right
            listOf(
                Offset(9 * cell, 6 * cell),
                Offset(9 * cell, 9 * cell),
                center
            ),

            // Bottom
            listOf(
                Offset(9 * cell, 9 * cell),
                Offset(6 * cell, 9 * cell),
                center
            ),

            // Left
            listOf(
                Offset(6 * cell, 9 * cell),
                Offset(6 * cell, 6 * cell),
                center
            )
        )

        triangles.forEachIndexed { index, points ->

            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                lineTo(points[1].x, points[1].y)
                lineTo(points[2].x, points[2].y)
                close()
            }

            drawPath(
                path,
                centerColors[index]
            )
        }

        // Highlight movable tokens.
        val legalTokens =
            GameEngine.legalTokens(state)

        if (state.currentDice != null) {

            state.currentPlayer.tokens.forEachIndexed { index, token ->

                if (index in legalTokens) {

                    val animationIndex =
                        state.currentPlayerIndex * 4 + index

                    val progress =
                        animations[animationIndex]
                            .value.toInt()

                    val position = tokenPosition(
                        state.currentPlayer.color,
                        index,
                        progress
                    )

                    val centerPosition = Offset(
                        (position.first + 0.5f) * cell,
                        (position.second + 0.5f) * cell
                    )

                    drawCircle(
                        color = Color(0xFF00C853),
                        radius = cell * 0.47f,
                        center = centerPosition,
                        style = Stroke(3f)
                    )
                }
            }
        }

        // Draw all 16 tokens.
        state.players.forEachIndexed { playerIndex, player ->

            player.tokens.forEach { token ->

                val animationIndex =
                    playerIndex * 4 + token.id

                val progress =
                    animations[animationIndex]
                        .value.toInt()

                val alpha =
                    tokenAlpha[animationIndex].value

                val scale =
                    tokenScale[animationIndex].value

                val finishPulse =
                    finishPulses[animationIndex].value

                val position = tokenPosition(
                    player.color,
                    token.id,
                    progress
                )

                val tokenCenter = Offset(
                    (position.first + 0.5f) * cell,
                    (position.second + 0.5f) * cell
                )

                // Finish glow effect.
                if (progress == 57 && finishPulse > 0f) {

                    drawCircle(
                        color = player.color.color.copy(
                            alpha = finishPulse * 0.45f
                        ),
                        radius = cell * (0.40f + finishPulse * 0.30f),
                        center = tokenCenter,
                        style = Stroke(
                            width = cell * 0.12f
                        )
                    )

                    drawCircle(
                        color = Color.White.copy(
                            alpha = finishPulse * 0.65f
                        ),
                        radius = cell * 0.48f,
                        center = tokenCenter,
                        style = Stroke(
                            width = 2f
                        )
                    )
                }

                // Shadow.
                drawCircle(
                    color = Color.Black.copy(
                        alpha = 0.25f * alpha
                    ),
                    radius = cell * 0.39f * scale,
                    center = Offset(
                        tokenCenter.x,
                        tokenCenter.y + 2f
                    )
                )

                // Main token.
                drawCircle(
                    color = player.color.color.copy(
                        alpha = alpha
                    ),
                    radius = cell * 0.34f * scale,
                    center = tokenCenter
                )

                // White center.
                drawCircle(
                    color = Color.White.copy(
                        alpha = alpha
                    ),
                    radius = cell * 0.13f * scale,
                    center = tokenCenter
                )

                // Border.
                drawCircle(
                    color = BoardLine.copy(
                        alpha = alpha
                    ),
                    radius = cell * 0.34f * scale,
                    center = tokenCenter,
                    style = Stroke(1.5f)
                )
            }
        }
    }
}
