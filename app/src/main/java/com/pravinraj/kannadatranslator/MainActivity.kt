package com.pravinraj.kannadatranslator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF0B1020)
private val Panel = Color(0xFF151D31)
private val Teal = Color(0xFF45D6C5)
private val Violet = Color(0xFF9B8CFF)
private val Muted = Color(0xFF9AA7BD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Teal,
                    secondary = Violet,
                    background = Night,
                    surface = Panel,
                    onPrimary = Night,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                TranslatorHome()
            }
        }
    }
}

@Composable
private fun TranslatorHome() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Night
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17233A), Night, Color(0xFF101528))
                    )
                )
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TALK WITHOUT BARRIERS",
                color = Teal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Tamil  ↔  Kannada",
                color = Color.White,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "உங்கள் உரையாடல் உதவியாளர்",
                color = Muted,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(28.dp))

            LanguageCard(
                title = "தமிழ் பேசுங்கள்",
                subtitle = "Speak Tamil",
                direction = "TAMIL  →  KANNADA",
                accent = Teal,
                buttonText = "🎙  தமிழ் பேச"
            )
            Spacer(Modifier.height(16.dp))
            LanguageCard(
                title = "ಕನ್ನಡ ಮಾತನಾಡಿ",
                subtitle = "Speak Kannada",
                direction = "KANNADA  →  TAMIL",
                accent = Violet,
                buttonText = "🎙  ಕನ್ನಡ ಮಾತನಾಡಿ"
            )

            Spacer(Modifier.height(22.dp))
            Text(
                text = "YOUR TRANSLATION",
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
            Spacer(Modifier.height(9.dp))
            Surface(
                color = Panel.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("Original text will appear here", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("மொழிபெயர்ப்பு இங்கே தோன்றும்", color = Color.White, fontSize = 17.sp)
                }
            }

            Spacer(Modifier.weight(1f))
            Text(
                text = "PUSH TO TALK  •  VERSION 1",
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "Translation engine: to be selected after online/offline testing",
                color = Muted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun LanguageCard(
    title: String,
    subtitle: String,
    direction: String,
    accent: Color,
    buttonText: String
) {
    Surface(
        color = Panel.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = direction,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Night
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(buttonText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
