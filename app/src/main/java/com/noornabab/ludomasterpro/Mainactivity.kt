
package com.noornabab.ludomasterpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LudoMasterApp()
        }
    }
}

private val Red = Color(0xFFE53935)
private val Green = Color(0xFF20A464)
private val SkyBlue = Color(0xFF29B6F6)
private val Yellow = Color(0xFFFFC928)
private val Dark = Color(0xFF101827)

@Composable
fun LudoMasterApp() {
    var screen by remember { mutableStateOf("home") }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Dark
        ) {
            when (screen) {
                "home" -> HomeScreen(
                    onGuest = { screen = "menu" },
                    onLogin = { screen = "login" }
                )

                "login" -> LoginScreen(
                    onBack = { screen = "home" },
                    onGuest = { screen = "menu" }
                )

                "menu" -> MenuScreen(
                    onPlay = { screen = "game" },
                    onSettings = { screen = "settings" }
                )

                "settings" -> SettingsScreen(
                    onBack = { screen = "menu" }
                )

                "game" -> GameScreen(
                    onBack = { screen = "menu" }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    onGuest: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("👑", fontSize = 65.sp)

        Text(
            "LUDO MASTER",
            color = Yellow,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "PRO",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(40.dp))

        AppButton("🎮  PLAY AS GUEST", onGuest)

        Spacer(Modifier.height(14.dp))

        AppButton("🔐  LOGIN / REGISTER", onLogin)
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onGuest: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "ACCOUNT LOGIN",
            color = Yellow,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email / Username") },
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true
        )

        Spacer(Modifier.height(20.dp))

        AppButton("CONTINUE AS GUEST", onGuest)

        TextButton(onClick = onBack) {
            Text("Back", color = Color.White)
        }

        Text(
            "Login system will be connected in a later step.",
            color = Color.LightGray,
            fontSize = 12.sp
        )
    }
}

@Composable
fun MenuScreen(
    onPlay: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "LUDO MASTER PRO",
            color = Yellow,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(35.dp))

        AppButton("🎲  OFFLINE PLAY", onPlay)

        Spacer(Modifier.height(14.dp))

        AppButton("🌐  ONLINE MULTIPLAYER") {
        }

        Spacer(Modifier.height(14.dp))

        AppButton("🔑  PRIVATE ROOM") {
        }

        Spacer(Modifier.height(14.dp))

        AppButton("⚙️  SETTINGS", onSettings)
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var voiceEnabled by remember { mutableStateOf(true) }
    var musicEnabled by remember { mutableStateOf(true) }
    var selectedColor by remember { mutableStateOf("RED") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "GAME SETTINGS",
            color = Yellow,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Female Voice", color = Color.White)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = voiceEnabled,
                onCheckedChange = { voiceEnabled = it }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Background Music", color = Color.White)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = musicEnabled,
                onCheckedChange = { musicEnabled = it }
            )
        }

        Spacer(Modifier.height(25.dp))

        Text("SELECT YOUR COLOR", color = Color.White)

        listOf("RED", "GREEN", "SKY BLUE", "YELLOW").forEach {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedColor == it,
                    onClick = { selectedColor = it }
                )
                Text(it, color = Color.White)
            }
        }

        Spacer(Modifier.height(25.dp))

        AppButton("BACK", onBack)
    }
}

@Composable
fun GameScreen(onBack: () -> Unit) {
    var dice by remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "LUDO BOARD",
            color = Yellow,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Row {
                BoardCell("RED", Red)
                BoardCell("GREEN", Green)
            }

            Row {
                BoardCell("SKY BLUE", SkyBlue)
                BoardCell("YELLOW", Yellow)
            }
        }

        Spacer(Modifier.height(25.dp))

        Text("🎲  $dice", color = Color.White, fontSize = 35.sp)

        AppButton("ROLL DICE") {
            dice = (1..6).random()
        }

        Spacer(Modifier.height(15.dp))

        AppButton("BACK TO MENU", onBack)
    }
}

@Composable
fun BoardCell(label: String, color: Color) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(110.dp)
            .padding(5.dp)
            .background(color, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.Black,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFB300),
            contentColor = Color.Black
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
