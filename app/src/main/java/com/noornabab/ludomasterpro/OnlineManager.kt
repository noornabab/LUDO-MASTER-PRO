
package com.noornabab.ludomasterpro

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class OnlineRoom(
    val roomCode: String,
    val roomName: String,
    val hostId: String,
    val playerCount: Int,
    val maxPlayers: Int,
    val isPrivate: Boolean,
    val status: String
)

data class OnlineResult(
    val success: Boolean,
    val room: OnlineRoom? = null,
    val data: JSONObject? = null,
    val message: String = ""
)

class OnlineManager(
    private val baseUrl: String
) {

    private val executor = Executors.newSingleThreadExecutor()

    private val apiBase: String
        get() = baseUrl.trimEnd('/')

    private var currentRoomCode: String? = null

    private var authToken: String = ""

    fun setAuthToken(token: String) {
        authToken = token
    }

    fun getCurrentRoomCode(): String? {
        return currentRoomCode
    }

    fun createPrivateRoom(
        roomName: String,
        maxPlayers: Int = 4,
        callback: (OnlineResult) -> Unit
    ) {
        if (roomName.isBlank()) {
            callback(
                OnlineResult(
                    success = false,
                    message = "Room Name লিখুন"
                )
            )
            return
        }

        if (maxPlayers !in 2..4) {
            callback(
                OnlineResult(
                    success = false,
                    message = "Player limit 2 থেকে 4 হতে হবে"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("roomName", roomName.trim())
            put("maxPlayers", maxPlayers)
            put("isPrivate", true)
        }

        request(
            method = "POST",
            path = "/api/rooms/create",
            body = body,
            callback = callback
        )
    }

    fun joinRoom(
        roomCode: String,
        callback: (OnlineResult) -> Unit
    ) {
        if (roomCode.isBlank()) {
            callback(
                OnlineResult(
                    success = false,
                    message = "Room Code লিখুন"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("roomCode", roomCode.trim().uppercase())
        }

        request(
            method = "POST",
            path = "/api/rooms/join",
            body = body,
            callback = callback
        )
    }

    fun getRoom(
        roomCode: String,
        callback: (OnlineResult) -> Unit
    ) {
        request(
            method = "GET",
            path = "/api/rooms/${roomCode.trim().uppercase()}",
            body = null,
            callback = callback
        )
    }

    fun sendGameState(
        state: LudoGameState,
        callback: (OnlineResult) -> Unit
    ) {
        val roomCode = currentRoomCode

        if (roomCode.isNullOrBlank()) {
            callback(
                OnlineResult(
                    success = false,
                    message = "কোনো Room-এ Join করা হয়নি"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("roomCode", roomCode)
            put("gameState", serializeGameState(state))
        }

        request(
            method = "POST",
            path = "/api/rooms/state",
            body = body,
            callback = callback
        )
    }

    fun getGameState(
        callback: (OnlineResult) -> Unit
    ) {
        val roomCode = currentRoomCode

        if (roomCode.isNullOrBlank()) {
            callback(
                OnlineResult(
                    success = false,
                    message = "কোনো Room-এ Join করা হয়নি"
                )
            )
            return
        }

        request(
            method = "GET",
            path = "/api/rooms/$roomCode/state",
            body = null,
            callback = callback
        )
    }

    fun leaveRoom(
        callback: (OnlineResult) -> Unit
    ) {
        val roomCode = currentRoomCode

        if (roomCode.isNullOrBlank()) {
            callback(
                OnlineResult(
                    success = true,
                    message = "Room-এ ছিলেন না"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("roomCode", roomCode)
        }

        request(
            method = "POST",
            path = "/api/rooms/leave",
            body = body
        ) { result ->
            if (result.success) {
                currentRoomCode = null
            }
            callback(result)
        }
    }

    private fun serializeGameState(
        state: LudoGameState
    ): JSONObject {

        val playersArray = org.json.JSONArray()

        state.players.forEach { player ->

            val tokensArray = org.json.JSONArray()

            player.tokens.forEach { token ->
                tokensArray.put(
                    JSONObject().apply {
                        put("id", token.id)
                        put("progress", token.progress)
                    }
                )
            }

            playersArray.put(
                JSONObject().apply {
                    put("color", player.color.name)
                    put("lastDice", player.lastDice ?: JSONObject.NULL)
                    put("tokens", tokensArray)
                }
            )
        }

        return JSONObject().apply {
            put("players", playersArray)
            put("currentPlayerIndex", state.currentPlayerIndex)
            put("currentDice", state.currentDice ?: JSONObject.NULL)
            put("hasRolled", state.hasRolled)
            put("winner", state.winner?.name ?: JSONObject.NULL)
            put("message", state.message)
        }
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        callback: (OnlineResult) -> Unit
    ) {
        executor.execute {

            var connection: HttpURLConnection? = null

            val result = try {

                if (apiBase.isBlank() ||
                    apiBase.contains("YOUR_WORKER_URL")
                ) {
                    throw IllegalStateException(
                        "Cloudflare Worker URL configure করা হয়নি"
                    )
                }

                connection = URL("$apiBase$path")
                    .openConnection() as HttpURLConnection

                connection.requestMethod = method
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=utf-8"
                )

                if (authToken.isNotBlank()) {
                    connection.setRequestProperty(
                        "Authorization",
                        "Bearer $authToken"
                    )
                }

                if (body != null) {
                    connection.doOutput = true

                    connection.outputStream.use {
                        it.write(
                            body.toString().toByteArray(Charsets.UTF_8)
                        )
                    }
                }

                val status = connection.responseCode

                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream?.bufferedReader()?.use {
                    it.readText()
                }.orEmpty()

                val json = JSONObject(response)

                if (status !in 200..299 ||
                    !json.optBoolean("success", false)
                ) {
                    OnlineResult(
                        success = false,
                        data = json,
                        message = json.optString(
                            "message",
                            "Online request failed"
                        )
                    )
                } else {

                    val roomJson = json.optJSONObject("room")

                    val room = roomJson?.let {
                        OnlineRoom(
                            roomCode = it.optString("roomCode"),
                            roomName = it.optString("roomName"),
                            hostId = it.optString("hostId"),
                            playerCount = it.optInt("playerCount"),
                            maxPlayers = it.optInt("maxPlayers", 4),
                            isPrivate = it.optBoolean("isPrivate", true),
                            status = it.optString("status")
                        )
                    }

                    if (room != null) {
                        currentRoomCode = room.roomCode
                    }

                    OnlineResult(
                        success = true,
                        room = room,
                        data = json,
                        message = json.optString(
                            "message",
                            "Successful"
                        )
                    )
                }

            } catch (e: Exception) {

                OnlineResult(
                    success = false,
                    message = e.message ?: "Network error"
                )

            } finally {
                connection?.disconnect()
            }

            callback(result)
        }
    }

    fun shutdown() {
        executor.shutdown()
    }
}
