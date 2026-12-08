
package com.noornabab.ludomasterpro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

private val safeCells = setOf(0, 8, 13, 21, 26, 34, 39, 47)

private val homePositions = listOf(
    listOf(2 to 2, 4 to 2, 2 to 4, 4 to 4),
    listOf(10 to 2, 12 to 2, 10 to 4, 12 to 4),
    listOf(2 to 10, 4 to 10, 2 to 12, 4 to 12),
    listOf(10 to 10, 12 to 10, 10 to 12, 12 to 12)
)

private fun tokenPosition(
    playerIndex: Int,
    tokenId: Int,
    progress: Int
): Pair<Int, Int> {

    val player = PlayerColor.entries[playerIndex]

    return when {
        progress == -1 ->
            homePositions[playerIndex][tokenId]

        progress <= 51 ->
            boardTrack[
                GameEngine.globalPosition(player, progress)
            ]

        else -> {
            val step = progress - 52

            when (player) {
                PlayerColor.RED -> 1 + step to 7
                PlayerColor.GREEN -> 13 - step to 7
                PlayerColor.SKY_BLUE -> 7 to 13 - step
                PlayerColor.YELLOW -> 7 to 1 + step
            }
        }
    }
}

@Composable
fun LudoBoard(
    state: LudoGameState,
    onTokenClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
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

                    val legalTokens =
                        GameEngine.legalTokens(state)

                    if (state.currentDice == null) return@detectTapGestures

                    val playerIndex = state.currentPlayerIndex
                    val player = state.currentPlayer

                    var selectedToken: Int? = null
                    var nearestDistance = Float.MAX_VALUE

                    player.tokens.forEachIndexed { index, token ->

                        if (index !in legalTokens) return@forEachIndexed

                        val position = tokenPosition(
                            playerIndex,
                            index,
                            token.progress
                        )

                        val centerX = (position.first + 0.5f) * cell
                        val centerY = (position.second + 0.5f) * cell

                        val dx = tap.x - centerX
                        val dy = tap.y - centerY

                        val distance = dx * dx + dy * dy

                        if (distance < nearestDistance &&
                            distance <= cell * cell * 0.30f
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
            val topLeft = Offset(x * cell, y * cell)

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

        // Home areas
        val homeAreas = listOf(
            Triple(0, 0, PlayerColor.RED.color),
            Triple(9, 0, PlayerColor.GREEN.color),
            Triple(0, 9, PlayerColor.SKY_BLUE.color),
            Triple(9, 9, PlayerColor.YELLOW.color)
        )

        homeAreas.forEach { (startX, startY, color) ->

            for (x in startX until startX + 6) {
                for (y in startY until startY + 6) {
                    drawCell(x, y, color.copy(alpha = 0.85f))
                }
            }

            drawRect(
                color = Color.White,
                topLeft = Offset(
                    (startX + 1) * cell,
                    (startY + 1) * cell
                ),
                size = Size(4 * cell, 4 * cell)
            )

            drawRect(
                color = BoardLine,
                topLeft = Offset(
                    (startX + 1) * cell,
                    (startY + 1) * cell
                ),
                size = Size(4 * cell, 4 * cell),
                style = Stroke(2f)
            )
        }

        // Main track
        boardTrack.forEachIndexed { index, point ->

            val color = when (index) {
                0 -> PlayerColor.RED.color
                13 -> PlayerColor.GREEN.color
                26 -> PlayerColor.SKY_BLUE.color
                39 -> PlayerColor.YELLOW.color
                else -> if (index in safeCells) {
                    Color(0xFFFFE082)
                } else {
                    Color.White
                }
            }

            drawCell(point.first, point.second, color)
        }

        // Home lanes
        for (step in 0..5) {
            drawCell(1 + step, 7, PlayerColor.RED.color)
            drawCell(13 - step, 7, PlayerColor.GREEN.color)
            drawCell(7, 13 - step, PlayerColor.SKY_BLUE.color)
            drawCell(7, 1 + step, PlayerColor.YELLOW.color)
        }

        // Center
        val center = Offset(7.5f * cell, 7.5f * cell)

        val centerColors = listOf(
            PlayerColor.RED.color,
            PlayerColor.GREEN.color,
            PlayerColor.YELLOW.color,
            PlayerColor.SKY_BLUE.color
        )

        val triangles = listOf(
            listOf(
                Offset(6 * cell, 6 * cell),
                Offset(9 * cell, 6 * cell),
                center
            ),
            listOf(
                Offset(9 * cell, 6 * cell),
                Offset(9 * cell, 9 * cell),
                center
            ),
            listOf(
                Offset(9 * cell, 9 * cell),
                Offset(6 * cell, 9 * cell),
                center
            ),
            listOf(
                Offset(6 * cell, 9 * cell),
                Offset(6 * cell, 6 * cell),
                center
            )
        )

        triangles.forEachIndexed { index, points ->

            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(points[0].x, points[0].y)
                lineTo(points[1].x, points[1].y)
                lineTo(points[2].x, points[2].y)
                close()
            }

            drawPath(path, centerColors[index])
        }

        // All player tokens
        state.players.forEachIndexed { playerIndex, player ->

            player.tokens.forEach { token ->

                val position = tokenPosition(
                    playerIndex,
                    token.id,
                    token.progress
                )

                val tokenCenter = Offset(
                    (position.first + 0.5f) * cell,
                    (position.second + 0.5f) * cell
                )

                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = cell * 0.39f,
                    center = Offset(
                        tokenCenter.x,
                        tokenCenter.y + 2f
                    )
                )

                drawCircle(
                    color = player.color.color,
                    radius = cell * 0.34f,
                    center = tokenCenter
                )

                drawCircle(
                    color = Color.White,
                    radius = cell * 0.13f,
                    center = tokenCenter
                )

                drawCircle(
                    color = BoardLine,
                    radius = cell * 0.34f,
                    center = tokenCenter,
                    style = Stroke(1.5f)
                )
            }
        }
    }
}
