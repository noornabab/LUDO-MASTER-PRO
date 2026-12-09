
package com.noornabab.ludomasterpro

import androidx.compose.ui.graphics.Color

enum class PlayerColor(
    val title: String,
    val color: Color,
    val startIndex: Int
) {
    RED("RED", Color(0xFFE53935), 0),
    GREEN("GREEN", Color(0xFF20A464), 13),
    SKY_BLUE("SKY BLUE", Color(0xFF29B6F6), 39),
    YELLOW("YELLOW", Color(0xFFFFC928), 26)
}

data class LudoToken(
    val id: Int,
    val progress: Int = -1
) {
    val isHome: Boolean
        get() = progress == -1

    val isFinished: Boolean
        get() = progress == 57
}

data class LudoPlayer(
    val color: PlayerColor,
    val tokens: List<LudoToken> =
        List(4) { LudoToken(it) },
    val lastDice: Int? = null
)

data class LudoGameState(
    val players: List<LudoPlayer> =
        PlayerColor.entries.map { LudoPlayer(it) },

    val currentPlayerIndex: Int = 0,

    val currentDice: Int? = null,

    val hasRolled: Boolean = false,

    val winner: PlayerColor? = null,

    val message: String = "RED-এর পালা",

    val voiceEnabled: Boolean = true,

    val soundEnabled: Boolean = true,

    val isGameStarted: Boolean = false,

    // Consecutive six counter
    val consecutiveSixes: Int = 0,

    // RED and YELLOW special dice counter
    // Each player's own dice rolls are counted separately.
    val specialDiceRollsRemaining:
        Map<PlayerColor, Int> = emptyMap()
) {
    val currentPlayer: LudoPlayer
        get() = players[currentPlayerIndex]

    val isFinished: Boolean
        get() = winner != null
}

data class RoomInfo(
    val roomId: String = "",
    val hostName: String = "",
    val playerCount: Int = 0,
    val isPrivate: Boolean = false
)

enum class GameMode {
    OFFLINE,
    ONLINE,
    PRIVATE_ROOM
}
