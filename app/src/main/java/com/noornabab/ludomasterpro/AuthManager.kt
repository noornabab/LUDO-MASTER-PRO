
package com.noornabab.ludomasterpro

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class AuthUser(
    val id: String,
    val username: String,
    val displayName: String,
    val token: String,
    val isGuest: Boolean = false
)

data class AuthResult(
    val success: Boolean,
    val user: AuthUser? = null,
    val message: String = ""
)

class AuthManager(
    private val baseUrl: String
) {

    private val executor = Executors.newSingleThreadExecutor()

    private val apiBase: String
        get() = baseUrl.trimEnd('/')

    fun guestLogin(
        callback: (AuthResult) -> Unit
    ) {
        callback(
            AuthResult(
                success = true,
                user = AuthUser(
                    id = "guest-${System.currentTimeMillis()}",
                    username = "guest",
                    displayName = "Guest Player",
                    token = "",
                    isGuest = true
                ),
                message = "Guest Login successful"
            )
        )
    }

    fun register(
        username: String,
        displayName: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        if (username.isBlank() ||
            displayName.isBlank() ||
            password.length < 8
        ) {
            callback(
                AuthResult(
                    success = false,
                    message = "Username, display name এবং কমপক্ষে ৮ অক্ষরের password দিন"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("username", username.trim())
            put("displayName", displayName.trim())
            put("password", password)
        }

        post("/api/auth/register", body, callback)
    }

    fun login(
        username: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        if (username.isBlank() || password.isBlank()) {
            callback(
                AuthResult(
                    success = false,
                    message = "Username এবং password দিন"
                )
            )
            return
        }

        val body = JSONObject().apply {
            put("username", username.trim())
            put("password", password)
        }

        post("/api/auth/login", body, callback)
    }

    private fun post(
        path: String,
        body: JSONObject,
        callback: (AuthResult) -> Unit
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

                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=utf-8"
                )

                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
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
                    AuthResult(
                        success = false,
                        message = json.optString(
                            "message",
                            "Login request failed"
                        )
                    )
                } else {
                    val userJson = json.optJSONObject("user")

                    if (userJson == null) {
                        AuthResult(
                            success = false,
                            message = "Invalid server response"
                        )
                    } else {
                        AuthResult(
                            success = true,
                            user = AuthUser(
                                id = userJson.optString("id"),
                                username = userJson.optString("username"),
                                displayName = userJson.optString("displayName"),
                                token = json.optString("token")
                            ),
                            message = json.optString(
                                "message",
                                "Successful"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                AuthResult(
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
