
package com.noornabab.ludomasterpro

import kotlin.random.Random

object GameEngine {

    private val safeCells =
        setOf(0, 8, 13, 21, 26, 34, 39, 47)

    private fun hasSpecialDiceCondition(
        player: LudoPlayer
    ): Boolean {

        if (
            player.color != PlayerColor.RED &&
            player.color != PlayerColor.YELLOW
        ) return false

        val unfinishedTokens =
            player.tokens.filter { it.progress != 57 }

        if (unfinishedTokens.size != 1) return false

        val progress = unfinishedTokens.first().progress

        if (progress < 0) return false

        return (57 - progress) in 1..3
    }

    fun rollDice(
        state: LudoGameState,
        random: Random = Random.Default
    ): LudoGameState {

        if (state.isFinished || state.currentDice != null) {
            return state
        }

        if (state.players.isEmpty()) return state

        val player = state.currentPlayer
        val color = player.color

        val specialCounts =
            state.specialDiceRollsRemaining.toMutableMap()

        val specialCondition =
            hasSpecialDiceCondition(player)

        if (
            specialCondition &&
            !specialCounts.containsKey(color)
        ) {
            specialCounts[color] = 10
        }

        if (!specialCondition) {
            specialCounts.remove(color)
        }

        val specialRemaining =
            specialCounts[color] ?: 0

        val specialActive = specialRemaining > 0

        val dice = when {

            state.consecutiveSixes >= 2 -> {
                if (specialActive) {
                    listOf(4, 5).random(random)
                } else {
                    random.nextInt(1, 6)
                }
            }

            specialActive -> {
                listOf(4, 5, 6, 6, 6).random(random)
            }

            color == PlayerColor.RED ||
            color == PlayerColor.YELLOW -> {
                listOf(1, 2, 3, 4, 5, 6, 6, 6).random(random)
            }

            else -> {
                random.nextInt(1, 7)
            }
        }

        if (specialActive) {
            specialCounts[color] =
                (specialRemaining - 1).coerceAtLeast(0)
        }

        val sixCount = if (dice == 6) {
            state.consecutiveSixes + 1
        } else {
            0
        }

        val players = state.players.toMutableList()

        players[state.currentPlayerIndex] =
            player.copy(lastDice = dice)

        val updated = state.copy(
            players = players,
            currentDice = dice,
            hasRolled = true,
            isGameStarted = true,
            consecutiveSixes = sixCount,
            specialDiceRollsRemaining = specialCounts,
            message = when {
                specialActive ->
                    "${color.title}: $dice (বিশেষ Dice: ${specialCounts[color]} বাকি)"

                state.consecutiveSixes >= 2 ->
                    "${color.title}: $dice (তৃতীয় চাল)"

                else ->
                    "${color.title}: Dice $dice"
            }
        )

        if (legalTokens(updated).isEmpty()) {

            return if (dice == 6) {
                updated.copy(
                    currentDice = null,
                    hasRolled = false,
                    message = "৬ পেয়েছেন! আবার Dice Roll করুন"
                )
            } else {
                nextTurn(updated)
            }
        }

        return updated
    }

    fun legalTokens(
        state: LudoGameState
    ): List<Int> {

        val dice = state.currentDice ?: return emptyList()

        if (state.players.isEmpty()) return emptyList()

        val player = state.currentPlayer

        return player.tokens.indices.filter { index ->

            val progress = player.tokens[index].progress

            when {
                progress == -1 -> dice == 6
                progress >= 57 -> false
                progress + dice <= 57 -> true
                else -> false
            }
        }
    }

    fun moveToken(
        state: LudoGameState,
        tokenIndex: Int
    ): LudoGameState {

        if (state.isFinished || state.players.isEmpty()) {
            return state
        }

        val dice = state.currentDice ?: return state

        if (tokenIndex !in legalTokens(state)) {
            return state
        }

        val playerIndex = state.currentPlayerIndex
        val player = state.currentPlayer

        val oldProgress =
            player.tokens[tokenIndex].progress

        val newProgress = if (oldProgress == -1) {
            0
        } else {
            oldProgress + dice
        }

        val players = state.players.toMutableList()
        val tokens = player.tokens.toMutableList()

        tokens[tokenIndex] =
            tokens[tokenIndex].copy(progress = newProgress)

        players[playerIndex] =
            player.copy(tokens = tokens)

        var captured = false

        if (newProgress in 0..51) {

            val landingCell =
                globalPosition(player.color, newProgress)

            if (landingCell !in safeCells) {

                for (opponentIndex in players.indices) {

                    if (opponentIndex == playerIndex) continue

                    val opponent = players[opponentIndex]
                    val opponentTokens =
                        opponent.tokens.toMutableList()

                    for (index in opponentTokens.indices) {

                        val opponentProgress =
                            opponentTokens[index].progress

                        if (opponentProgress in 0..51) {

                            val opponentCell =
                                globalPosition(
                                    opponent.color,
                                    opponentProgress
                                )

                            if (opponentCell == landingCell) {

                                opponentTokens[index] =
                                    opponentTokens[index].copy(
                                        progress = -1
                                    )

                                captured = true
                            }
                        }
                    }

                    players[opponentIndex] =
                        opponent.copy(tokens = opponentTokens)
                }
            }
        }

        val updated = state.copy(
            players = players,
            currentDice = null,
            hasRolled = false
        )

        val winner =
            players[playerIndex].tokens.all {
                it.progress == 57
            }

        if (winner) {
            return updated.copy(
                winner = player.color,
                message = "🏆 ${player.color.title} WINNER!"
            )
        }

        return if (dice == 6 || captured) {

            updated.copy(
                message = if (captured) {
                    "গুটি কাটা হয়েছে! আবার পালা"
                } else {
                    "৬ পেয়েছেন! আবার Dice Roll করুন"
                }
            )

        } else {
            nextTurn(updated)
        }
    }

    fun nextTurn(
        state: LudoGameState
    ): LudoGameState {

        if (state.isFinished || state.players.isEmpty()) {
            return state
        }

        // Only selected players participate in the turn cycle.
        val nextIndex =
            (state.currentPlayerIndex + 1) % state.players.size

        val nextPlayer = state.players[nextIndex]

        return state.copy(
            currentPlayerIndex = nextIndex,
            currentDice = null,
            hasRolled = false,
            consecutiveSixes = 0,
            message = "${nextPlayer.color.title}-এর পালা"
        )
    }

    fun globalPosition(
        color: PlayerColor,
        progress: Int
    ): Int {
        return (color.startIndex + progress) % 52
    }

    fun getWinner(
        state: LudoGameState
    ): PlayerColor? {

        return state.players.firstOrNull { player ->
            player.tokens.all { token ->
                token.progress == 57
            }
        }?.color
    }

    // Default four-player game remains available.
    fun resetGame(): LudoGameState {
        return resetGame(PlayerColor.entries)
    }

    // Start a game with selected players.
    fun resetGame(
        selectedColors: List<PlayerColor>
    ): LudoGameState {

        val colors = selectedColors.distinct().take(4)

        val finalColors = if (colors.size in 2..4) {
            colors
        } else {
            PlayerColor.entries
        }

        return LudoGameState(
            players = finalColors.map {
                LudoPlayer(color = it)
            },
            currentPlayerIndex = 0,
            currentDice = null,
            hasRolled = false,
            winner = null,
            message = "${finalColors.first().title}-এর পালা",
            isGameStarted = false,
            consecutiveSixes = 0,
            specialDiceRollsRemaining = emptyMap()
        )
    }

    fun canRoll(
        state: LudoGameState
    ): Boolean {
        return !state.isFinished &&
            state.currentDice == null &&
            state.players.isNotEmpty()
    }
}
