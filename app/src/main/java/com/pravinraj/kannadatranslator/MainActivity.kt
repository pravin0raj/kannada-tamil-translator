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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private enum class AppTab { CONVERSATION, HISTORY, SETTINGS }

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
                TranslatorApp()
            }
        }
    }
}

@Composable
private fun TranslatorApp() {
    var selectedTab by remember { mutableStateOf(AppTab.CONVERSATION) }
    var sessionStarted by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = Night) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17233A), Night, Color(0xFF101528))
                    )
                )
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.CONVERSATION -> ConversationScreen(
                        sessionStarted = sessionStarted,
                        onStart = { sessionStarted = true },
                        onEnd = { sessionStarted = false }
                    )
                    AppTab.HISTORY -> PlaceholderScreen(
                        title = "Conversation history",
                        subtitle = "Your translated conversations will be saved on this phone only.",
                        note = "Local history will be enabled in a later build."
                    )
                    AppTab.SETTINGS -> PlaceholderScreen(
                        title = "Settings",
                        subtitle = "Choose speech, translation and conversation preferences.",
                        note = "Online/offline provider comparison and voice settings are still being implemented."
                    )
                }
            }
            NavigationBar(containerColor = Color(0xFF111A2B)) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.CONVERSATION,
                    onClick = { selectedTab = AppTab.CONVERSATION },
                    icon = { Text("◉", fontSize = 19.sp) },
                    label = { Text("Conversation") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.HISTORY,
                    onClick = { selectedTab = AppTab.HISTORY },
                    icon = { Text("◷", fontSize = 19.sp) },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { selectedTab = AppTab.SETTINGS },
                    icon = { Text("⚙", fontSize = 19.sp) },
                    label = { Text("Settings") }
                )
            }
        }
    }
}

@Composable
private fun ConversationScreen(
    sessionStarted: Boolean,
    onStart: () -> Unit,
    onEnd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "LIVE VOICE INTERPRETER",
            color = Teal,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(9.dp))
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
        Spacer(Modifier.height(25.dp))

        Surface(
            color = Panel.copy(alpha = 0.98f),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .background(
                            if (sessionStarted) Teal.copy(alpha = 0.16f) else Violet.copy(alpha = 0.14f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (sessionStarted) "Ⅱ" else "⇄", color = if (sessionStarted) Teal else Violet, fontSize = 34.sp)
                }
                Spacer(Modifier.height(15.dp))
                Text(
                    text = if (sessionStarted) "Conversation session started" else "Ready to talk?",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = if (sessionStarted)
                        "Live speech services are being connected in the next implementation stage."
                    else
                        "Start once. Speak Tamil, let the app speak Kannada, then listen to the Kannada reply in Tamil.",
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = if (sessionStarted) onEnd else onStart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (sessionStarted) Color(0xFFFF6B78) else Teal,
                        contentColor = Night
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Text(
                        text = if (sessionStarted) "End Conversation" else "▶  Start Conversation",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
                if (sessionStarted) {
                    Spacer(Modifier.height(10.dp))
                    Text("Session controls preview only • speech engine not connected yet", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "HOW THE CONVERSATION FLOWS",
            color = Muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.7.sp
        )
        Spacer(Modifier.height(11.dp))
        FlowCard(
            number = "01",
            title = "You speak Tamil",
            detail = "The app recognizes your Tamil sentence.",
            accent = Teal
        )
        FlowArrow()
        FlowCard(
            number = "02",
            title = "Kannada voice reply",
            detail = "Your sentence is translated and spoken in Kannada.",
            accent = Teal
        )
        FlowArrow()
        FlowCard(
            number = "03",
            title = "They reply in Kannada",
            detail = "After playback, the app listens for the other speaker.",
            accent = Violet
        )
        FlowArrow()
        FlowCard(
            number = "04",
            title = "Tamil voice translation",
            detail = "Their Kannada reply is translated and spoken in Tamil.",
            accent = Violet
        )
        Spacer(Modifier.height(15.dp))
        Surface(
            color = Color(0xFF202A40),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Both original and translated sentences will appear here during the live conversation.",
                color = Muted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Speech recognition • Translation • Voice playback",
            color = Muted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FlowCard(number: String, title: String, detail: String, accent: Color) {
    Surface(
        color = Panel.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(number, color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Column(modifier = Modifier.padding(start = 13.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(detail, color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun FlowArrow() {
    Text("↓", color = Muted, fontSize = 18.sp, modifier = Modifier.padding(vertical = 2.dp))
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String, note: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(subtitle, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
        Spacer(Modifier.height(20.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Text(note, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(18.dp))
        }
    }
}
