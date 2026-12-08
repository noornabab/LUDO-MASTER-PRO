
package com.noornabab.ludomasterpro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    voiceEnabled: Boolean,
    soundEnabled: Boolean,
    volume: Float,
    onVoiceChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101827))
            .padding(20.dp)
    ) {

        Text(
            "GAME SETTINGS",
            color = Color(0xFFFFD54F),
            fontSize = 25.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(24.dp))

        SettingCard {
            Text(
                "VOICE SETTINGS",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            SettingSwitch(
                title = "Bengali Female Voice",
                checked = voiceEnabled,
                onCheckedChange = onVoiceChange
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "Voice Volume",
                color = Color.White
            )

            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                enabled = voiceEnabled
            )

            Text(
                "${(volume * 100).toInt()}%",
                color = Color(0xFFFFD54F),
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "SOUND SETTINGS",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            SettingSwitch(
                title = "Dice & Game Sound",
                checked = soundEnabled,
                onCheckedChange = onSoundChange
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "GAME INFORMATION",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            InfoLine("Players", "2 - 4")
            InfoLine("Total Tokens", "16")
            InfoLine("Dice", "4 Separate Dice")
            InfoLine("Game Mode", "Offline / Online")
            InfoLine("Platform", "Android")
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFB300)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "SAVE & BACK",
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color(0xFF1E293B),
                RoundedCornerShape(14.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            color = Color.White,
            fontSize = 14.sp
        )

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun InfoLine(
    title: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.LightGray)
        Text(
            value,
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold
        )
    }
}
