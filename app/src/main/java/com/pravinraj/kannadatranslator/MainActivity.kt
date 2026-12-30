package com.pravinraj.kannadatranslator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pravinraj.kannadatranslator.history.ConversationDatabase
import com.pravinraj.kannadatranslator.history.ConversationRecord

private val Night = Color(0xFF0B1020)
private val Panel = Color(0xFF151D31)
private val Teal = Color(0xFF45D6C5)
private val Violet = Color(0xFF9B8CFF)
private val Muted = Color(0xFF9AA7BD)

private enum class AppTab { CONVERSATION, HISTORY, SETTINGS }
private enum class TalkLanguage(val tag: String, val display: String, val locale: Locale) {
    TAMIL("ta", "Tamil", Locale("ta", "IN")),
    KANNADA("kn", "Kannada", Locale("kn", "IN"));

    fun other(): TalkLanguage = if (this == TAMIL) KANNADA else TAMIL
}
private data class ConversationLine(
    val sourceLanguage: TalkLanguage,
    val original: String,
    val translated: String
)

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
    Surface(modifier = Modifier.fillMaxSize(), color = Night) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF17233A), Night, Color(0xFF101528))))
        ) {
            Box(Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.CONVERSATION -> LiveConversationScreen()
                    AppTab.HISTORY -> HistoryScreen()
                    AppTab.SETTINGS -> SettingsScreen()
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
private fun LiveConversationScreen() {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }
    val database = remember { ConversationDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    val preferences = remember { context.getSharedPreferences("translator_settings", android.content.Context.MODE_PRIVATE) }
    var active by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var expected by remember { mutableStateOf(TalkLanguage.TAMIL) }
    var status by remember { mutableStateOf("Ready") }
    var statusDetail by remember { mutableStateOf("Tap Start Conversation, then speak naturally.") }
    var partialText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsError by remember { mutableStateOf("") }
    val transcript = remember { mutableStateListOf<ConversationLine>() }
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    val translatorRef = remember { mutableStateOf<Translator?>(null) }
    val startListeningRef = remember { mutableStateOf<(() -> Unit)?>(null) }
    val processSpeechRef = remember { mutableStateOf<((String) -> Unit)?>(null) }
    val currentExpectedRef = remember { mutableStateOf(TalkLanguage.TAMIL) }
    val detectedLanguageRef = remember { mutableStateOf<TalkLanguage?>(null) }
    val activeRef = remember { mutableStateOf(false) }
    val pausedRef = remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (result != TextToSpeech.SUCCESS) ttsError = "Text-to-speech initialization failed."
        }
    }

    LaunchedEffect(expected) { currentExpectedRef.value = expected }
    LaunchedEffect(active) { activeRef.value = active }
    LaunchedEffect(paused) { pausedRef.value = paused }

    fun beginListening() {
        val engine = recognizer
        if (!activeRef.value || pausedRef.value) return
        val listeningLanguage = currentExpectedRef.value
        if (engine == null) {
            status = "Error"
            errorText = "No speech recognition service is available on this phone."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // Android 14+ speech services can detect either supported language per utterance.
            // Do not pin recognition to the previous speaker; that caused Tamil to be
            // transcribed as Kannada (and vice versa) when the conversation turn changed.
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                    arrayListOf("ta-IN", "kn-IN")
                )
                putExtra(
                    RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,
                    RecognizerIntent.LANGUAGE_SWITCH_BALANCED
                )
            } else {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, listeningLanguage.locale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, listeningLanguage.locale.toLanguageTag())
            }
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        partialText = ""
        errorText = ""
        detectedLanguageRef.value = null
        status = if (android.os.Build.VERSION.SDK_INT >= 34) "Listening for Tamil or Kannada" else "Listening to ${listeningLanguage.display}"
        statusDetail = if (android.os.Build.VERSION.SDK_INT >= 34) {
            "Speak naturally in Tamil or Kannada. The speech service will identify the language."
        } else if (listeningLanguage == TalkLanguage.TAMIL) {
            "Speak in Tamil now. Automatic language detection needs Android 14+ and a compatible speech service."
        } else {
            "Speak in Kannada now. Automatic language detection needs Android 14+ and a compatible speech service."
        }
        try {
            engine.startListening(intent)
        } catch (e: Exception) {
            status = "Error"
            errorText = e.message ?: "Could not start speech recognition."
        }
    }
    startListeningRef.value = { beginListening() }

    processSpeechRef.value = { spoken ->
        if (spoken.isNotBlank() && activeRef.value && !pausedRef.value) {
            partialText = ""
            val source = detectedLanguageRef.value ?: currentExpectedRef.value
            val target = source.other()
            status = "Translating to ${target.display}"
            statusDetail = "Detected ${source.display}. Checking the on-device translation model."
            expected = target
            currentExpectedRef.value = target
            translatorRef.value?.close()
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source.tag)
                .setTargetLanguage(target.tag)
                .build()
            val translator = Translation.getClient(options)
            translatorRef.value = translator
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    translator.translate(spoken)
                        .addOnSuccessListener { translated ->
                            if (!activeRef.value || pausedRef.value) return@addOnSuccessListener
                            transcript.add(ConversationLine(source, spoken, translated))
                            scope.launch(Dispatchers.IO) {
                                database.conversationDao().insert(
                                    ConversationRecord(
                                        sourceLanguage = source.name,
                                        originalText = spoken,
                                        translatedText = translated
                                    )
                                )
                            }
                            status = "Speaking ${target.display}"
                            statusDetail = "Listen to the translated voice. The microphone will resume after playback."
                            tts.setSpeechRate(preferences.getFloat("speech_rate", 1.0f))
                            val voiceKey = if (target == TalkLanguage.TAMIL) "tamil_voice" else "kannada_voice"
                            preferences.getString(voiceKey, null)?.let { selectedName ->
                                tts.voices?.firstOrNull { it.name == selectedName }?.let { tts.voice = it }
                            }
                            val languageResult = tts.setLanguage(target.locale)
                            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                                languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                                status = "Error"
                                errorText = "The ${target.display} voice is not installed or supported. Install its voice data in Android Text-to-Speech settings."
                                return@addOnSuccessListener
                            }
                            val utteranceId = "turn-${System.currentTimeMillis()}"
                            val speakResult = tts.speak(translated, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                            if (speakResult == TextToSpeech.ERROR) {
                                status = "Error"
                                errorText = "Could not play the translated voice."
                            }
                        }
                        .addOnFailureListener { e ->
                            status = "Error"
                            errorText = "Translation failed: ${e.localizedMessage ?: "unknown error"}"
                        }
                }
                .addOnFailureListener { e ->
                    status = "Error"
                    errorText = "Could not download the Tamil/Kannada translation model. Check internet and retry. ${e.localizedMessage ?: ""}"
                }
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                status = if (android.os.Build.VERSION.SDK_INT >= 34) {
                    "Listening for Tamil or Kannada"
                } else {
                    "Listening to ${currentExpectedRef.value.display}"
                }
            }
            override fun onBeginningOfSpeech() { statusDetail = "Speech detected…" }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { statusDetail = "Processing your sentence…" }
            override fun onError(error: Int) {
                if (!activeRef.value || pausedRef.value) return
                if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                    status = "Listening to ${currentExpectedRef.value.display}"
                    statusDetail = "Didn't catch that. Please speak again."
                    handler.postDelayed({ startListeningRef.value?.invoke() }, 900)
                } else {
                    status = "Error"
                    errorText = when (error) {
                        SpeechRecognizer.ERROR_NETWORK -> "Speech service network error. Check your connection."
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service timed out. Retry when the connection is stable."
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check microphone access."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "${currentExpectedRef.value.display} speech recognition is not supported by the installed service."
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "${currentExpectedRef.value.display} speech model is unavailable. Check your speech service language downloads."
                        else -> "Speech recognition failed (code $error). Tap Retry."
                    }
                }
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) processSpeechRef.value?.invoke(spoken)
                else if (activeRef.value && !pausedRef.value) handler.postDelayed({ startListeningRef.value?.invoke() }, 500)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialText = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onLanguageDetection(results: Bundle) {
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    val tag = results.getString(SpeechRecognizer.DETECTED_LANGUAGE).orEmpty()
                    val detected = when {
                        tag.startsWith("ta", ignoreCase = true) -> TalkLanguage.TAMIL
                        tag.startsWith("kn", ignoreCase = true) -> TalkLanguage.KANNADA
                        else -> null
                    }
                    if (detected != null) {
                        detectedLanguageRef.value = detected
                        status = "Listening to ${detected.display}"
                        statusDetail = "Detected language: ${detected.display}"
                    }
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
            translatorRef.value?.close()
            tts.stop()
            tts.shutdown()
        }
    }

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.post {
                    if (activeRef.value && !pausedRef.value) {
                        // processSpeech sets the next-speaker hint from the language
                        // actually detected, rather than blindly toggling the old turn.
                        startListeningRef.value?.invoke()
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handler.post {
                    status = "Error"
                    errorText = "Voice playback failed. Check installed Tamil/Kannada TTS voices."
                }
            }
            override fun onError(utteranceId: String?, errorCode: Int) = onError(utteranceId)
        })
        onDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            active = true
            paused = false
            activeRef.value = true
            pausedRef.value = false
            expected = TalkLanguage.TAMIL
            currentExpectedRef.value = TalkLanguage.TAMIL
            beginListening()
        } else {
            status = "Error"
            errorText = "Microphone permission was denied. Allow it in Android app settings to start."
        }
    }

    fun startSession() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            active = true
            paused = false
            activeRef.value = true
            pausedRef.value = false
            expected = TalkLanguage.TAMIL
            currentExpectedRef.value = TalkLanguage.TAMIL
            if (!ttsReady) {
                status = "Checking voice service"
                statusDetail = if (ttsError.isNotBlank()) ttsError else "Waiting for Android text-to-speech."
            }
            beginListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun endSession() {
        active = false
        paused = false
        activeRef.value = false
        pausedRef.value = false
        recognizer?.cancel()
        tts.stop()
        status = "Ready"
        statusDetail = "Conversation ended. Your text remains visible until you leave this screen."
        partialText = ""
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("LIVE VOICE INTERPRETER", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(6.dp))
        Text("Tamil  ↔  Kannada", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("ஒரே tap-ல் பேசத் தொடங்குங்கள்", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Surface(color = Panel, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(58.dp).background(if (active && !paused) Teal.copy(alpha = 0.15f) else Violet.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(if (active && !paused) "●" else "⇄", color = if (active && !paused) Teal else Violet, fontSize = 23.sp) }
                Spacer(Modifier.height(9.dp))
                Text(status, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(statusDetail, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 17.sp)
                if (partialText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(partialText, color = Teal, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
                if (errorText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorText, color = Color(0xFFFF9AA5), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { if (active) endSession() else startSession() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (active) Color(0xFFFF6B78) else Teal, contentColor = Night),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(if (active) "End Conversation" else "▶  Start Conversation", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                if (active) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (paused) {
                                    paused = false
                                    pausedRef.value = false
                                    status = "Resuming"
                                    handler.postDelayed({ beginListening() }, 350)
                                } else {
                                    paused = true
                                    pausedRef.value = true
                                    recognizer?.cancel()
                                    tts.stop()
                                    status = "Paused"
                                    statusDetail = "Tap Resume when you're ready."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (paused) "Resume" else "Pause") }
                        OutlinedButton(
                            onClick = {
                                recognizer?.cancel()
                                expected = currentExpectedRef.value.other()
                                currentExpectedRef.value = expected
                                status = "Listening to ${expected.display}"
                                handler.postDelayed({ beginListening() }, 350)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Switch turn") }
                    }
                    if (status == "Error") {
                        OutlinedButton(onClick = { errorText = ""; beginListening() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NEXT SPEAKER", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(expected.display, color = if (expected == TalkLanguage.TAMIL) Teal else Violet, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("CONVERSATION", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("${transcript.size} turns", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(7.dp))
        if (transcript.isEmpty()) {
            Surface(color = Panel.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Your Tamil and Kannada sentences will appear here in order.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transcript) { line ->
                    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(13.dp)) {
                            Text("${line.sourceLanguage.display} • Original", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(line.original, color = Color.White, fontSize = 15.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("${line.sourceLanguage.other().display} • Translation", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(line.translated, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Translation: on-device ML Kit • Speech: Android speech service • No audio recordings saved", color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HistoryScreen() {
    val context = LocalContext.current
    val database = remember { ConversationDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<ConversationRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        records = withContext(Dispatchers.IO) { database.conversationDao().getAll() }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("LOCAL HISTORY", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Your conversations", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Stored only on this phone • No audio recordings", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        if (records.isNotEmpty()) {
            OutlinedButton(onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) { database.conversationDao().deleteAll() }
                    records = emptyList()
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Clear conversation history")
            }
        }
        when {
            loading -> Text("Loading history…", color = Muted, modifier = Modifier.padding(24.dp))
            records.isEmpty() -> Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Text("No saved conversations yet. Start a live translation and your text turns will appear here.", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(20.dp))
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(records, key = { it.id }) { record ->
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(record.sourceLanguage + " • Original", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(record.originalText, color = Color.White, fontSize = 15.sp)
                            Spacer(Modifier.height(6.dp))
                            Text((if (record.sourceLanguage == "TAMIL") "KANNADA" else "TAMIL") + " • Translation", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(record.translatedText, color = Color.White, fontSize = 15.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(record.createdAt)), color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val db = remember { ConversationDatabase.getInstance(context) }
    val prefs = remember { context.getSharedPreferences("translator_settings", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var rate by remember { mutableStateOf(prefs.getFloat("speech_rate", 1.0f)) }
    var voiceNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var tamilVoice by remember { mutableStateOf(prefs.getString("tamil_voice", "").orEmpty()) }
    var kannadaVoice by remember { mutableStateOf(prefs.getString("kannada_voice", "").orEmpty()) }
    var tamilMenu by remember { mutableStateOf(false) }
    var kannadaMenu by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var models by remember { mutableStateOf<Set<String>>(emptySet()) }
    var modelMessage by remember { mutableStateOf("Checking downloaded models…") }
    var confirmClear by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            ready = result == TextToSpeech.SUCCESS
            if (result == TextToSpeech.SUCCESS) {
                voiceNames = ttsEngine?.voices?.filter { it.locale.language == "ta" || it.locale.language == "kn" }?.map { it.locale.language + "|" + it.name } ?: emptyList()
            }
        }
        ttsEngine = engine
        onDispose { try { engine.stop(); engine.shutdown() } catch (_: Exception) {} }
    }
    LaunchedEffect(Unit) {
        RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel::class.java)
            .addOnSuccessListener { result -> models = result.map { it.language }.toSet(); modelMessage = "Model status checked" }
            .addOnFailureListener { modelMessage = "Could not check model status" }
    }
    fun replay() {
        scope.launch {
            val item = withContext(Dispatchers.IO) { db.conversationDao().getAll().firstOrNull() }
            if (item == null) { status = "No saved translation yet."; return@launch }
            val engine = ttsEngine
            if (engine == null || !ready) { status = "Text-to-speech is not ready."; return@launch }
            val isTamilSource = item.sourceLanguage == "TAMIL"
            val lang = if (isTamilSource) Locale("kn", "IN") else Locale("ta", "IN")
            val voiceKey = if (isTamilSource) "kannada_voice" else "tamil_voice"
            val check = engine.setLanguage(lang)
            if (check == TextToSpeech.LANG_MISSING_DATA || check == TextToSpeech.LANG_NOT_SUPPORTED) {
                status = "Required voice is unavailable in Android settings."; return@launch
            }
            engine.setSpeechRate(rate)
            prefs.getString(voiceKey, null)?.let { name -> engine.voices?.firstOrNull { it.name == name }?.let { engine.voice = it } }
            engine.speak(item.translatedText, TextToSpeech.QUEUE_FLUSH, null, "repeat-last")
            status = "Playing the latest translation."
        }
    }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("SETTINGS", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Voice & translation", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Preferences are stored on this phone.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Speech speed: " + String.format("%.2f", rate) + "×", color = Color.White, fontWeight = FontWeight.SemiBold)
                Slider(value = rate, onValueChange = { rate = it; prefs.edit().putFloat("speech_rate", it).apply() }, valueRange = 0.75f..1.25f)
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Tamil voice", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(if (tamilVoice.isBlank()) "System default" else tamilVoice, color = Muted, fontSize = 11.sp)
                Box {
                    OutlinedButton(onClick = { tamilMenu = true }, enabled = voiceNames.any { it.startsWith("ta|") }) { Text("Choose Tamil voice") }
                    DropdownMenu(expanded = tamilMenu, onDismissRequest = { tamilMenu = false }) {
                        DropdownMenuItem(text = { Text("System default") }, onClick = { tamilVoice = ""; prefs.edit().remove("tamil_voice").apply(); tamilMenu = false })
                        voiceNames.filter { it.startsWith("ta|") }.forEach { v ->
                            DropdownMenuItem(text = { Text(v.substringAfter("|")) }, onClick = { tamilVoice = v.substringAfter("|"); prefs.edit().putString("tamil_voice", tamilVoice).apply(); tamilMenu = false })
                        }
                    }
                }
                Text("Kannada voice", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(if (kannadaVoice.isBlank()) "System default" else kannadaVoice, color = Muted, fontSize = 11.sp)
                Box {
                    OutlinedButton(onClick = { kannadaMenu = true }, enabled = voiceNames.any { it.startsWith("kn|") }) { Text("Choose Kannada voice") }
                    DropdownMenu(expanded = kannadaMenu, onDismissRequest = { kannadaMenu = false }) {
                        DropdownMenuItem(text = { Text("System default") }, onClick = { kannadaVoice = ""; prefs.edit().remove("kannada_voice").apply(); kannadaMenu = false })
                        voiceNames.filter { it.startsWith("kn|") }.forEach { v ->
                            DropdownMenuItem(text = { Text(v.substringAfter("|")) }, onClick = { kannadaVoice = v.substringAfter("|"); prefs.edit().putString("kannada_voice", kannadaVoice).apply(); kannadaMenu = false })
                        }
                    }
                }
                if (!ready) Text("Loading Android voices…", color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Offline translation models", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(modelMessage, color = Muted, fontSize = 11.sp)
                Text("Tamil: " + if ("ta" in models) "Downloaded" else "Not downloaded", color = if ("ta" in models) Teal else Muted, fontSize = 13.sp)
                Text("Kannada: " + if ("kn" in models) "Downloaded" else "Not downloaded", color = if ("kn" in models) Teal else Muted, fontSize = 13.sp)
                Text("Speech recognition may still need internet or a separate speech pack.", color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Quick actions", color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { replay() }, modifier = Modifier.fillMaxWidth()) { Text("▶ Repeat last translation") }
                if (status.isNotBlank()) Text(status, color = Muted, fontSize = 11.sp)
                OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) { Text("Clear conversation history") }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear all history?") },
            text = { Text("All saved conversation text on this phone will be deleted. Audio recordings are not stored.") },
            confirmButton = { TextButton(onClick = { scope.launch { withContext(Dispatchers.IO) { db.conversationDao().deleteAll() }; confirmClear = false; status = "History cleared." } }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String, note: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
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