
package com.noornabab.ludomasterpro

import kotlin.random.Random

object DiceManager {

    /**
     * Rolls the dice for the current player only.
     * Each player's last result is stored independently
     * in LudoGameState.players[index].lastDice.
     */
    fun roll(
        state: LudoGameState,
        random: Random = Random.Default
    ): LudoGameState {

        if (!GameEngine.canRoll(state)) return state

        return GameEngine.rollDice(state, random)
    }

    fun getLastResult(
        state: LudoGameState,
        playerIndex: Int
    ): Int? {
        return state.players.getOrNull(playerIndex)?.lastDice
    }

    fun isActive(
        state: LudoGameState,
        playerIndex: Int
    ): Boolean {
        return !state.isFinished &&
            state.currentPlayerIndex == playerIndex &&
            state.currentDice == null
    }

    fun getCurrentResult(
        state: LudoGameState
    ): Int? {
        return state.currentDice
    }

    fun getDiceLabel(
        state: LudoGameState,
        playerIndex: Int
    ): String {
        val result = getLastResult(state, playerIndex)
        return result?.toString() ?: "-"
    }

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
}
