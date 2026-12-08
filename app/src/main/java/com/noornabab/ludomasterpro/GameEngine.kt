
package com.noornabab.ludomasterpro

import kotlin.random.Random

object GameEngine {

    private val safeCells = setOf(
        0, 8, 13, 21, 26, 34, 39, 47
    )

    fun rollDice(
        state: LudoGameState,
        random: Random = Random.Default
    ): LudoGameState {

        if (state.isFinished) return state
        if (state.currentDice != null) return state

        val dice = random.nextInt(1, 7)

        val updatedPlayers = state.players.toMutableList()
        val player = updatedPlayers[state.currentPlayerIndex]

        updatedPlayers[state.currentPlayerIndex] =
            player.copy(lastDice = dice)

        val updated = state.copy(
            players = updatedPlayers,
            currentDice = dice,
            hasRolled = true,
            isGameStarted = true,
            message = "${player.color.title}: Dice $dice"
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

    fun legalTokens(state: LudoGameState): List<Int> {
        val dice = state.currentDice ?: return emptyList()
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

        if (state.isFinished) return state

        val dice = state.currentDice ?: return state

        if (tokenIndex !in legalTokens(state)) return state

        val playerIndex = state.currentPlayerIndex
        val player = state.players[playerIndex]

        val oldProgress = player.tokens[tokenIndex].progress

        val newProgress = if (oldProgress == -1) {
            0
        } else {
            oldProgress + dice
        }

        val updatedPlayers = state.players.toMutableList()

        val updatedTokens = player.tokens.toMutableList()

        updatedTokens[tokenIndex] = updatedTokens[tokenIndex].copy(
            progress = newProgress
        )

        updatedPlayers[playerIndex] = player.copy(
            tokens = updatedTokens
        )

        var captured = false

        if (newProgress in 0..51) {

            val landingCell = globalPosition(
                player.color,
                newProgress
            )

            if (landingCell !in safeCells) {

                for (opponentIndex in updatedPlayers.indices) {

                    if (opponentIndex == playerIndex) continue

                    val opponent = updatedPlayers[opponentIndex]
                    val opponentTokens = opponent.tokens.toMutableList()

                    for (index in opponentTokens.indices) {

                        val opponentProgress =
                            opponentTokens[index].progress

                        if (opponentProgress in 0..51) {

                            val opponentCell = globalPosition(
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

                    updatedPlayers[opponentIndex] = opponent.copy(
                        tokens = opponentTokens
                    )
                }
            }
        }

        val updatedState = state.copy(
            players = updatedPlayers,
            currentDice = null,
            hasRolled = false
        )

        val winner = updatedPlayers[playerIndex].tokens
            .all { it.progress == 57 }

        if (winner) {
            return updatedState.copy(
                winner = player.color,
                message = "🏆 ${player.color.title} WINNER!"
            )
        }

        return if (dice == 6 || captured) {

            updatedState.copy(
                message = when {
                    captured -> "গুটি কাটা হয়েছে! আবার পালা"
                    else -> "৬ পেয়েছেন! আবার Dice Roll করুন"
                }
            )

        } else {
            nextTurn(updatedState)
        }
    }

    fun nextTurn(state: LudoGameState): LudoGameState {

        if (state.isFinished) return state

        val nextIndex =
            (state.currentPlayerIndex + 1) %
                state.players.size

        val nextPlayer = state.players[nextIndex]

        return state.copy(
            currentPlayerIndex = nextIndex,
            currentDice = null,
            hasRolled = false,
            message = "${nextPlayer.color.title}-এর পালা"
        )
    }

    fun globalPosition(
        color: PlayerColor,
        progress: Int
    ): Int {
        return (color.startIndex + progress) % 52
    }

    fun getWinner(state: LudoGameState): PlayerColor? {
        return state.players.firstOrNull {
            it.tokens.all { token -> token.progress == 57 }
        }?.color
    }

    fun resetGame(): LudoGameState {
        return LudoGameState()
    }

    fun canRoll(state: LudoGameState): Boolean {
        return !state.isFinished &&
            state.currentDice == null
    }
}
