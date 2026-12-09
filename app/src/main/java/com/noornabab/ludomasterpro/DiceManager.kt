
package com.noornabab.ludomasterpro

import kotlin.random.Random

object DiceManager {

    // Dice roll
    fun roll(
        state: LudoGameState,
        random: Random = Random.Default
    ): LudoGameState {
        if (!isActiveTurn(state)) return state
        return GameEngine.rollDice(state, random)
    }

    // Check active player
    fun isActiveTurn(
        state: LudoGameState
    ): Boolean {
        return !state.isFinished &&
                state.currentDice == null
    }

    // Check individual player's dice
    fun isActive(
        state: LudoGameState,
        playerIndex: Int
    ): Boolean {
        return !state.isFinished &&
                state.currentPlayerIndex == playerIndex &&
                state.currentDice == null
    }

    // Last dice result
    fun getLastResult(
        state: LudoGameState,
        playerIndex: Int
    ): Int? {
        return state.players.getOrNull(playerIndex)?.lastDice
    }

    // Current dice result
    fun getCurrentResult(
        state: LudoGameState
    ): Int? {
        return state.currentDice
    }

    // Dice display
    fun getDiceFace(value: Int?): String {
        return when (value) {
            1 -> "⚀"
            2 -> "⚁"
            3 -> "⚂"
            4 -> "⚃"
            5 -> "⚄"
            6 -> "⚅"
            else -> "🎲"
        }
    }

    // Dice label for each player
    fun getDiceLabel(
        state: LudoGameState,
        playerIndex: Int
    ): String {
        return getLastResult(state, playerIndex)?.toString() ?: "🎲"
    }

    // Legal token list
    fun getMovableTokens(
        state: LudoGameState
    ): List<Int> {
        return GameEngine.legalTokens(state)
    }

    // Automatically move when only one token is legal
    fun shouldAutoMove(
        state: LudoGameState
    ): Boolean {
        return GameEngine.legalTokens(state).size == 1
    }

    // Get the only movable token
    fun getAutoMoveTokenIndex(
        state: LudoGameState
    ): Int? {
        val tokens = GameEngine.legalTokens(state)

        return if (tokens.size == 1) {
            tokens.first()
        } else {
            null
        }
    }

    // Check whether player must select a token
    fun needsTokenSelection(
        state: LudoGameState
    ): Boolean {
        return GameEngine.legalTokens(state).size > 1
    }
}
