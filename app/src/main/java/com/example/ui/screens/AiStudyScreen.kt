package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AiStudyCountry
import com.example.ai.AiStudyCurriculum
import com.example.ai.AiStudyMessage
import com.example.ai.AiStudySession
import com.example.ai.AiStudySubjectItem
import com.example.ai.AiStudyTool
import com.example.ai.AiStudyViewModel
import com.example.ai.stripMarkdownForSpeech
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelPink
import com.example.ui.theme.LyvelStoryGradient
import com.example.ui.theme.LyvelSunsetCoral
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudyScreen(
    viewModel: AiStudyViewModel,
    isOnline: Boolean = true,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var lastAutoSpokenId by remember {
        mutableStateOf(state.activeMessages.lastOrNull { !it.isFromUser }?.id)
    }

    val currentViewModel by rememberUpdatedState(viewModel)
    val currentVoiceEnabled by rememberUpdatedState(state.voiceEnabled)

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        runCatching {
            instance = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = instance ?: return@TextToSpeech
                    val defaultLocale = Locale.getDefault()
                    val langResult = engine.setLanguage(defaultLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        val ukResult = engine.setLanguage(Locale.UK)
                        if (ukResult == TextToSpeech.LANG_MISSING_DATA ||
                            ukResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            engine.setLanguage(Locale.US)
                        }
                    }
                    engine.setSpeechRate(0.96f)
                    engine.setPitch(1.0f)
                    ttsReady = true
                }
            }
            instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (!utteranceId.isNullOrBlank()) {
                        currentViewModel.setSpeakingMessageId(utteranceId)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    currentViewModel.setSpeakingMessageId(null)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    currentViewModel.setSpeakingMessageId(null)
                }
            })
        }
        instance
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        viewModel.setSpeakingMessageId(null)
    }

    fun speakMessage(message: AiStudyMessage) {
        val cleanText = stripMarkdownForSpeech(message.text)
        if (cleanText.isBlank()) return
        if (tts == null || !ttsReady) {
            Toast.makeText(context, "Voice playback is unavailable on this device", Toast.LENGTH_SHORT).show()
            return
        }
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, message.id)
        }
        runCatching {
            tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, message.id)
            viewModel.setSpeakingMessageId(message.id)
        }
    }

    LaunchedEffect(state.voiceEnabled) {
        if (!state.voiceEnabled) {
            stopSpeaking()
        }
    }

    val latestAiMessage = state.activeMessages.lastOrNull { !it.isFromUser }
    LaunchedEffect(latestAiMessage?.id, state.isTyping) {
        val msg = latestAiMessage ?: return@LaunchedEffect
        if (!state.isTyping && msg.id != lastAutoSpokenId) {
            lastAutoSpokenId = msg.id
            if (currentVoiceEnabled && ttsReady) {
                speakMessage(msg)
            }
        }
    }

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    DisposableEffect(speechRecognizer, tts) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
            runCatching { tts?.stop(); tts?.shutdown() }
        }
    }

    fun startVoiceListening() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            Toast.makeText(
                context,
                "Speech recognition service is unavailable on this device",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        stopSpeaking()
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
                if (error != SpeechRecognizer.ERROR_CLIENT &&
                    error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                ) {
                    Toast.makeText(
                        context,
                        "Didn't catch that clearly. Tap Mic and try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                if (spokenText.isNotEmpty()) {
                    inputText = ""
                    currentViewModel.sendQuestion(spokenText)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    inputText = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask your question...")
        }
        isListening = true
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            isListening = false
            Toast.makeText(context, "Unable to start microphone", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            Toast.makeText(
                context,
                "Microphone permission is needed to ask questions by voice",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun onMicClicked() {
        if (isListening) {
            isListening = false
            runCatching { speechRecognizer?.stopListening() }
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val messages = state.activeMessages
    val listState = rememberLazyListState()
    val subjectListState = rememberLazyListState()
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val totalChatListItems = messages.size + (if (state.isTyping) 1 else 0) + 1 // +1 for bottom anchor

    LaunchedEffect(
        messages.size,
        state.isTyping,
        state.streamingText.length,
        state.activeSessionId,
        imeBottomPx
    ) {
        if (messages.isNotEmpty() || state.isTyping) {
            val targetIndex = (totalChatListItems - 1).coerceAtLeast(0)
            runCatching {
                if (imeBottomPx > 0 || state.streamingText.isNotEmpty()) {
                    listState.scrollToItem(targetIndex)
                } else {
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }
    }

    LaunchedEffect(state.selectedSubjectId, state.currentSubjects) {
        val selectedIndex = state.currentSubjects.indexOfFirst { it.id == state.selectedSubjectId }
        if (selectedIndex >= 0) {
            runCatching { subjectListState.animateScrollToItem(selectedIndex) }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Final)
                    }
                }
            }
            .testTag("ai_study_screen"),
        topBar = {
            // Pinned Header Bar directly below status bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Row 1: Back, Bot Avatar, Title + Status, Voice ON/OFF, History, New Chat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = {
                                    stopSpeaking()
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ai_study_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Learn",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LyvelStoryGradient)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = "lyvel AI Tutor",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "lyvel AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("ai_study_title")
                                )
                                if (!isOnline) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.WifiOff,
                                        contentDescription = "Offline",
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (state.isTyping) "AI is typing..." else "Personal Study Tutor",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.isTyping) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Voice ON / OFF Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (state.voiceEnabled) {
                                LyvelSunsetCoral.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (state.voiceEnabled) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { viewModel.toggleVoiceEnabled() }
                                .testTag("ai_study_voice_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.voiceEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = if (state.voiceEnabled) "Voice ON" else "Voice OFF",
                                    tint = if (state.voiceEnabled) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.voiceEnabled) "Voice ON" else "Voice OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (state.voiceEnabled) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_study_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Past AI Chats",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                stopSpeaking()
                                inputText = ""
                                viewModel.startNewSession()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_study_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddComment,
                                contentDescription = "New Chat",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Row 2: Full-width Curriculum / Class / Country Badge (never truncates "General")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LyvelSunsetCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LyvelSunsetCoral.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.openSetupDialog() }
                                .testTag("ai_study_profile_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${state.profile.country.flag} ${state.profile.curriculum.shortLabel} • ${state.profile.studentClass} • ${state.profile.country.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LyvelSunsetCoral,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Change curriculum",
                                    tint = LyvelSunsetCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LyvelSunsetCoral,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Row 3: Horizontally Scrollable Subject Tabs
                    LazyRow(
                        state = subjectListState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_subject_tabs_row")
                    ) {
                        items(state.currentSubjects, key = { it.id }) { subject ->
                            val selected = state.selectedSubjectId == subject.id
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewModel.selectSubject(subject.id) }
                                    .testTag("ai_subject_${subject.id}")
                            ) {
                                Text(
                                    text = subject.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                ) {
                    // Error Banner (genuine failure visibility with Retry)
                    AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFF2D151B),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("ai_study_error_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFEE2E2),
                                    modifier = Modifier.weight(1f)
                                )
                                if (!state.lastFailedPrompt.isNullOrBlank()) {
                                    TextButton(
                                        onClick = { viewModel.retryLastFailed() },
                                        modifier = Modifier.testTag("ai_study_retry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Retry",
                                            tint = LyvelSunsetCoral,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Retry",
                                            color = LyvelSunsetCoral,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.clearError() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss error",
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Listening Indicator Banner
                    AnimatedVisibility(visible = isListening) {
                        Surface(
                            color = LyvelSunsetCoral.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Listening",
                                    tint = LyvelSunsetCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Listening... Speak your ${state.selectedSubject.label} question",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    isListening = false
                                    runCatching { speechRecognizer?.cancel() }
                                }) {
                                    Text("Cancel", color = LyvelSunsetCoral)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    // Study Tools Row ("Explain this topic", "Give me a Quiz", "Summarise")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("ai_study_tools_row")
                    ) {
                        StudyToolActionChip(
                            icon = Icons.Default.AutoAwesome,
                            label = AiStudyTool.EXPLAIN_TOPIC.label,
                            enabled = !state.isTyping,
                            onClick = {
                                val draft = inputText
                                inputText = ""
                                viewModel.runStudyTool(AiStudyTool.EXPLAIN_TOPIC, draft)
                            },
                            modifier = Modifier.testTag("ai_tool_explain")
                        )
                        StudyToolActionChip(
                            icon = Icons.Default.Quiz,
                            label = AiStudyTool.GIVE_QUIZ.label,
                            enabled = !state.isTyping,
                            onClick = {
                                val draft = inputText
                                inputText = ""
                                viewModel.runStudyTool(AiStudyTool.GIVE_QUIZ, draft)
                            },
                            modifier = Modifier.testTag("ai_tool_quiz")
                        )
                        StudyToolActionChip(
                            icon = Icons.Default.Summarize,
                            label = AiStudyTool.SUMMARISE.label,
                            enabled = !state.isTyping,
                            onClick = {
                                val draft = inputText
                                inputText = ""
                                viewModel.runStudyTool(AiStudyTool.SUMMARISE, draft)
                            },
                            modifier = Modifier.testTag("ai_tool_summarise")
                        )
                    }

                    // WhatsApp-style Composer Bar (Mic + TextField + Send)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    ) {
                        IconButton(
                            onClick = { onMicClicked() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isListening) LyvelSunsetCoral
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    1.dp,
                                    if (isListening) LyvelPink else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .testTag("ai_study_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isListening) "Stop listening" else "Speak question",
                                tint = if (isListening) Color.White else LyvelSunsetCoral
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = "Ask ${state.selectedSubject.label} question...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = LyvelSunsetCoral,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_study_input")
                        )

                        val canSend = inputText.isNotBlank() && !state.isTyping
                        IconButton(
                            onClick = {
                                val textToSend = inputText.trim()
                                if (textToSend.isNotEmpty() && !state.isTyping) {
                                    inputText = ""
                                    stopSpeaking()
                                    viewModel.sendQuestion(textToSend)
                                }
                            },
                            enabled = canSend,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = if (canSend) {
                                            listOf(LyvelSunsetCoral, LyvelPink)
                                        } else {
                                            listOf(
                                                MaterialTheme.colorScheme.surfaceVariant,
                                                MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        }
                                    )
                                )
                                .testTag("ai_study_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send question",
                                tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Full-height Chat Message Area filling all space between topBar and bottomBar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (messages.isEmpty() && !state.isTyping) {
                AiStudyWelcomeEmptyState(
                    selectedSubject = state.selectedSubject,
                    curriculum = state.profile.curriculum,
                    onSampleQuestionClick = { prompt ->
                        viewModel.sendQuestion(prompt)
                    },
                    onToolClick = { tool ->
                        viewModel.runStudyTool(tool, inputText)
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ai_study_message_list")
                ) {
                    items(messages, key = { it.id }) { msg ->
                        AiStudyChatBubble(
                            message = msg,
                            isSpeaking = state.speakingMessageId == msg.id,
                            onSpeakToggle = {
                                if (state.speakingMessageId == msg.id) {
                                    stopSpeaking()
                                } else {
                                    speakMessage(msg)
                                }
                            }
                        )
                    }

                    if (state.isTyping) {
                        item(key = "ai_typing_item") {
                            AiTypingOrStreamingBubble(
                                streamingText = state.streamingText,
                                subjectLabel = state.selectedSubject.label
                            )
                        }
                    }

                    item(key = "ai_chat_bottom_anchor") {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }

    if (state.showSetupDialog) {
        AiStudySetupModal(
            currentProfile = state.profile,
            onSave = { country, curriculum, studentClass ->
                viewModel.updateProfile(country, curriculum, studentClass)
            },
            onDismiss = {
                if (state.profile.isConfigured) {
                    viewModel.closeSetupDialog()
                }
            }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AiStudyHistorySheetContent(
                sessions = state.sessions,
                activeSessionId = state.activeSessionId,
                onSelectSession = { sessionId ->
                    stopSpeaking()
                    viewModel.selectSession(sessionId)
                    showHistorySheet = false
                },
                onDeleteSession = { sessionId ->
                    viewModel.deleteSession(sessionId)
                },
                onNewChat = {
                    stopSpeaking()
                    viewModel.startNewSession()
                    showHistorySheet = false
                }
            )
        }
    }
}

@Composable
private fun AiStudySetupModal(
    currentProfile: com.example.ai.AiStudyProfile,
    onSave: (AiStudyCountry, AiStudyCurriculum, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCountry by remember { mutableStateOf(currentProfile.country) }
    var selectedCurriculum by remember { mutableStateOf(currentProfile.curriculum) }
    var selectedClass by remember { mutableStateOf(currentProfile.studentClass) }
    var classCategoryIndex by remember { mutableStateOf(0) }

    val formClasses = remember { listOf("Form 1", "Form 2", "Form 3", "Form 4") }
    val gradeClasses = remember {
        listOf("Grade 7", "Grade 8", "Grade 9", "Grade 10", "Grade 11", "Grade 12")
    }
    val yearClasses = remember {
        listOf("Year 7", "Year 8", "Year 9", "Year 10", "Year 11", "Year 12", "Year 13")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = LyvelSunsetCoral,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Set Up lyvel AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("ai_study_setup_dialog")
            ) {
                Text(
                    text = "Personalize your AI tutor for your country, curriculum, and class level.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 1. Choose Country
                Text(
                    text = "1. Choose Your Country",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LyvelSunsetCoral
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_country_picker")
                ) {
                    items(AiStudyCountry.entries) { country ->
                        val isSelected = selectedCountry == country
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedCountry = country
                                    selectedCurriculum = country.recommendedCurriculum
                                    selectedClass = country.recommendedCurriculum.defaultClass
                                }
                                .testTag("country_option_${country.name.lowercase()}")
                        ) {
                            Text(
                                text = "${country.flag} ${country.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Choose Curriculum
                Text(
                    text = "2. Choose Your Curriculum",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LyvelSunsetCoral
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_curriculum_picker")
                ) {
                    items(AiStudyCurriculum.entries) { curriculum ->
                        val isSelected = selectedCurriculum == curriculum
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedCurriculum = curriculum
                                    selectedClass = curriculum.defaultClass
                                }
                                .testTag("curriculum_option_${curriculum.name.lowercase()}")
                        ) {
                            Text(
                                text = curriculum.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Choose Class
                Text(
                    text = "3. Choose Your Class",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LyvelSunsetCoral
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Form 1-4", "Grade 7-12", "Year 7-13").forEachIndexed { index, label ->
                        val isTabSelected = classCategoryIndex == index
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isTabSelected) {
                                LyvelSunsetCoral.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isTabSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { classCategoryIndex = index }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTabSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val activeClassOptions = when (classCategoryIndex) {
                    0 -> formClasses
                    1 -> gradeClasses
                    else -> yearClasses
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_class_picker")
                ) {
                    items(activeClassOptions) { cls ->
                        val isSelected = selectedClass == cls
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedClass = cls }
                                .testTag("class_option_${cls.lowercase().replace(" ", "_")}")
                        ) {
                            Text(
                                text = cls,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCountry, selectedCurriculum, selectedClass) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LyvelSunsetCoral,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_setup_save_button")
            ) {
                Text(
                    text = "Start Studying",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = if (currentProfile.isConfigured) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else null
    )
}

@Composable
private fun StudyToolActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LyvelSunsetCoral.copy(alpha = if (enabled) 0.14f else 0.06f),
        border = BorderStroke(1.dp, LyvelSunsetCoral.copy(alpha = if (enabled) 0.55f else 0.25f)),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = LyvelSunsetCoral,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AiStudyWelcomeEmptyState(
    selectedSubject: AiStudySubjectItem,
    curriculum: AiStudyCurriculum,
    onSampleQuestionClick: (String) -> Unit,
    onToolClick: (AiStudyTool) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(LyvelStoryGradient)
        ) {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = "lyvel AI",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Hello! Ready to study ${selectedSubject.label}?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Type or tap the Mic to ask any question. I explain step-by-step in simple English, give examples, and quiz you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Try asking (${selectedSubject.label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = LyvelSunsetCoral,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSampleQuestionClick(selectedSubject.samplePrompt) }
                ) {
                    Text(
                        text = "\"${selectedSubject.samplePrompt}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Quick Study Tools",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onToolClick(AiStudyTool.EXPLAIN_TOPIC) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LyvelSunsetCoral,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Explain",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = { onToolClick(AiStudyTool.GIVE_QUIZ) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Quiz Me",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStudyChatBubble(
    message: AiStudyMessage,
    isSpeaking: Boolean,
    onSpeakToggle: () -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeLabel = remember(message.timestampMs) {
        if (message.timestampMs > 0L) timeFormat.format(Date(message.timestampMs)) else ""
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start
    ) {
        if (message.isFromUser) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                color = LyvelSunsetCoral,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("ai_user_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (!message.toolTag.isNullOrBlank()) {
                        Text(
                            text = "${message.toolTag} • ${message.subjectLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .padding(end = 24.dp)
                    .widthIn(max = 560.dp)
                    .testTag("ai_model_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = LyvelSunsetCoral,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "lyvel AI • ${message.subjectLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LyvelSunsetCoral,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onSpeakToggle,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSpeaking) LyvelSunsetCoral.copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .testTag("ai_msg_speak_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop reading" else "Read answer aloud",
                                tint = if (isSpeaking) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    AiFormattedAnswerText(
                        rawText = message.text,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp)
                        ) {
                            if (isSpeaking) {
                                Text(
                                    text = "Speaking...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LyvelGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTypingOrStreamingBubble(
    streamingText: String,
    subjectLabel: String
) {
    val transition = rememberInfiniteTransition(label = "ai_typing")
    val dot1Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, delayMillis = 150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, delayMillis = 300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, LyvelSunsetCoral.copy(alpha = 0.45f)),
            modifier = Modifier
                .padding(end = 24.dp)
                .widthIn(max = 560.dp)
                .testTag("ai_typing_indicator")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = LyvelSunsetCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI is typing...",
                        style = MaterialTheme.typography.labelSmall,
                        color = LyvelSunsetCoral,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(dot1Alpha, dot2Alpha, dot3Alpha).forEach { alphaVal ->
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .alpha(alphaVal)
                                    .clip(CircleShape)
                                    .background(LyvelSunsetCoral)
                            )
                        }
                    }
                }
                if (streamingText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AiFormattedAnswerText(rawText = streamingText)
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Preparing step-by-step $subjectLabel guide",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AiStudyHistorySheetContent(
    sessions: List<AiStudySession>,
    activeSessionId: String?,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNewChat: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("ai_study_history_sheet")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Past AI Chats",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onNewChat,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LyvelSunsetCoral,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddComment,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Chat", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (sessions.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp)
            ) {
                Text(
                    text = "Your saved lyvel AI chats will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isActive = session.id == activeSessionId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isActive) {
                            LyvelSunsetCoral.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isActive) LyvelSunsetCoral else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSession(session.id) }
                            .testTag("ai_history_item_${session.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${session.subjectLabel} • ${session.messages.size} msgs • ${dateFormatter.format(Date(session.updatedAtMs))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete chat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiFormattedAnswerText(
    rawText: String,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val accentColor = LyvelSunsetCoral
    val codeBgColor = MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
    val formatted = remember(rawText, textColor, accentColor, codeBgColor) {
        buildAiTutorAnnotatedString(
            rawText = rawText,
            baseColor = textColor,
            accentColor = accentColor,
            codeBgColor = codeBgColor
        )
    }
    Text(
        text = formatted,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
        color = textColor,
        modifier = modifier
    )
}

private val LATEX_SYMBOL_MAP = mapOf(
    "times" to "×",
    "div" to "÷",
    "cdot" to "·",
    "pm" to "±",
    "mp" to "∓",
    "neq" to "≠",
    "ne" to "≠",
    "leq" to "≤",
    "le" to "≤",
    "geq" to "≥",
    "ge" to "≥",
    "approx" to "≈",
    "equiv" to "≡",
    "propto" to "∝",
    "sim" to "∼",
    "infty" to "∞",
    "rightarrow" to "→",
    "to" to "→",
    "leftarrow" to "←",
    "leftrightarrow" to "↔",
    "Rightarrow" to "⇒",
    "Leftarrow" to "⇐",
    "Leftrightarrow" to "⇔",
    "therefore" to "∴",
    "because" to "∵",
    "degree" to "°",
    "circ" to "°",
    "angle" to "∠",
    "triangle" to "△",
    "perp" to "⊥",
    "parallel" to "∥",
    "in" to "∈",
    "notin" to "∉",
    "subset" to "⊂",
    "subseteq" to "⊆",
    "supset" to "⊃",
    "supseteq" to "⊇",
    "cup" to "∪",
    "cap" to "∩",
    "emptyset" to "∅",
    "forall" to "∀",
    "exists" to "∃",
    "sum" to "∑",
    "prod" to "∏",
    "int" to "∫",
    "partial" to "∂",
    "nabla" to "∇",
    "ldots" to "…",
    "cdots" to "…",
    "dots" to "…",
    "percent" to "%",
    "alpha" to "α",
    "beta" to "β",
    "gamma" to "γ",
    "delta" to "δ",
    "Delta" to "Δ",
    "epsilon" to "ε",
    "theta" to "θ",
    "Theta" to "Θ",
    "lambda" to "λ",
    "mu" to "μ",
    "pi" to "π",
    "Pi" to "Π",
    "rho" to "ρ",
    "sigma" to "σ",
    "Sigma" to "Σ",
    "phi" to "φ",
    "Phi" to "Φ",
    "psi" to "ψ",
    "omega" to "ω",
    "Omega" to "Ω",
    "quad" to " ",
    "qquad" to "  "
)

private val LATEX_FUNCTION_NAMES = setOf(
    "sin", "cos", "tan", "csc", "sec", "cot",
    "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh",
    "log", "ln", "lg", "exp", "lim", "max", "min", "mod", "gcd", "lcm"
)

private val LATEX_UNWRAP_COMMANDS = setOf(
    "text", "textrm", "textup", "textsf", "texttt",
    "mathrm", "mathbf", "textbf", "textit", "mathit", "mathsf", "mathtt",
    "operatorname", "overline", "underline", "boxed"
)

private val SUPERSCRIPT_MAP = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
    'n' to 'ⁿ', 'i' to 'ⁱ'
)

private val SUBSCRIPT_MAP = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
    '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎'
)

private fun extractBraceGroup(text: String, startIndex: Int): Pair<String, Int>? {
    if (startIndex >= text.length || text[startIndex] != '{') return null
    var depth = 0
    var i = startIndex
    while (i < text.length) {
        val ch = text[i]
        if (ch == '\\' && i + 1 < text.length) {
            i += 2
            continue
        }
        if (ch == '{') {
            depth++
        } else if (ch == '}') {
            depth--
            if (depth == 0) {
                return text.substring(startIndex + 1, i) to (i + 1)
            }
        }
        i++
    }
    return text.substring(startIndex + 1) to text.length
}

private fun toUnicodeScriptOrClean(raw: String, map: Map<Char, Char>, fallbackPrefix: String): String {
    val converted = renderLatexMath(raw).trim()
    if (converted.isEmpty()) return ""
    if (converted.all { it in map }) {
        return converted.map { map.getValue(it) }.joinToString("")
    }
    return if (converted.length == 1) "$fallbackPrefix$converted" else "$fallbackPrefix($converted)"
}

internal fun renderLatexMath(rawExpr: String): String {
    val expr = rawExpr.trim()
    if (expr.isEmpty()) return ""
    val out = StringBuilder(expr.length)
    var i = 0
    while (i < expr.length) {
        val ch = expr[i]
        when {
            ch == '\\' -> {
                if (i + 1 >= expr.length) {
                    i++
                    continue
                }
                val next = expr[i + 1]
                if (!next.isLetter()) {
                    when (next) {
                        '{', '}', '%', '&', '$', '#', '_' -> out.append(next)
                        ',', ';', ':' -> out.append(' ')
                        '!' -> Unit
                        '\\' -> out.append('\n')
                        else -> out.append(next)
                    }
                    i += 2
                    continue
                }
                var cmdEnd = i + 1
                while (cmdEnd < expr.length && expr[cmdEnd].isLetter()) {
                    cmdEnd++
                }
                val cmd = expr.substring(i + 1, cmdEnd)
                var cursor = cmdEnd
                while (cursor < expr.length && expr[cursor] == ' ') {
                    // Only skip whitespace when checking for brace arguments of structural commands
                    if (cmd == "frac" || cmd == "dfrac" || cmd == "tfrac" || cmd == "sqrt" || cmd in LATEX_UNWRAP_COMMANDS) {
                        cursor++
                    } else {
                        break
                    }
                }
                when (cmd) {
                    "frac", "dfrac", "tfrac" -> {
                        val numPair = extractBraceGroup(expr, cursor)
                        if (numPair != null) {
                            var afterNum = numPair.second
                            while (afterNum < expr.length && expr[afterNum] == ' ') afterNum++
                            val denPair = extractBraceGroup(expr, afterNum)
                            if (denPair != null) {
                                val num = renderLatexMath(numPair.first)
                                val den = renderLatexMath(denPair.first)
                                val numFmt = if (num.any { it == '+' || it == '-' || it == ' ' } && !(num.startsWith("(") && num.endsWith(")"))) "($num)" else num
                                val denFmt = if (den.any { it == '+' || it == '-' || it == ' ' || it == '×' || it == '·' } && !(den.startsWith("(") && den.endsWith(")"))) "($den)" else den
                                out.append("$numFmt/$denFmt")
                                i = denPair.second
                                continue
                            }
                        }
                        out.append('/')
                        i = cmdEnd
                    }
                    "sqrt" -> {
                        var rootIndexPrefix = ""
                        var bodyStart = cursor
                        if (bodyStart < expr.length && expr[bodyStart] == '[') {
                            val closeBracket = expr.indexOf(']', bodyStart + 1)
                            if (closeBracket > bodyStart) {
                                val rootIdx = expr.substring(bodyStart + 1, closeBracket)
                                rootIndexPrefix = toUnicodeScriptOrClean(rootIdx, SUPERSCRIPT_MAP, "")
                                bodyStart = closeBracket + 1
                                while (bodyStart < expr.length && expr[bodyStart] == ' ') bodyStart++
                            }
                        }
                        val radPair = extractBraceGroup(expr, bodyStart)
                        if (radPair != null) {
                            val rad = renderLatexMath(radPair.first)
                            val radFmt = if (rad.length <= 3 && !rad.contains(' ') && !rad.contains('+') && !rad.contains('-')) rad else "($rad)"
                            out.append("${rootIndexPrefix}√$radFmt")
                            i = radPair.second
                        } else {
                            out.append("${rootIndexPrefix}√")
                            i = cmdEnd
                        }
                    }
                    "left", "right" -> {
                        i = cmdEnd
                    }
                    "begin", "end" -> {
                        val envPair = extractBraceGroup(expr, cursor)
                        i = envPair?.second ?: cmdEnd
                    }
                    in LATEX_UNWRAP_COMMANDS -> {
                        val innerPair = extractBraceGroup(expr, cursor)
                        if (innerPair != null) {
                            out.append(renderLatexMath(innerPair.first))
                            i = innerPair.second
                        } else {
                            i = cmdEnd
                        }
                    }
                    in LATEX_FUNCTION_NAMES -> {
                        out.append(cmd)
                        i = cmdEnd
                    }
                    else -> {
                        val mapped = LATEX_SYMBOL_MAP[cmd]
                        if (mapped != null) {
                            out.append(mapped)
                        } else {
                            out.append(cmd)
                        }
                        i = cmdEnd
                    }
                }
            }
            ch == '^' -> {
                if (i + 1 < expr.length) {
                    val bracePair = extractBraceGroup(expr, i + 1)
                    if (bracePair != null) {
                        val inner = bracePair.first.trim()
                        if (inner == "\\circ" || inner == "°") {
                            out.append('°')
                        } else {
                            out.append(toUnicodeScriptOrClean(inner, SUPERSCRIPT_MAP, "^"))
                        }
                        i = bracePair.second
                    } else {
                        val single = expr[i + 1]
                        out.append(SUPERSCRIPT_MAP[single] ?: "^$single")
                        i += 2
                    }
                } else {
                    i++
                }
            }
            ch == '_' -> {
                if (i + 1 < expr.length) {
                    val bracePair = extractBraceGroup(expr, i + 1)
                    if (bracePair != null) {
                        out.append(toUnicodeScriptOrClean(bracePair.first, SUBSCRIPT_MAP, "_"))
                        i = bracePair.second
                    } else {
                        val single = expr[i + 1]
                        out.append(SUBSCRIPT_MAP[single] ?: "_$single")
                        i += 2
                    }
                } else {
                    i++
                }
            }
            ch == '{' || ch == '}' -> {
                i++
            }
            else -> {
                out.append(ch)
                i++
            }
        }
    }
    return out.toString()
        .replace(Regex("[ \\t]{2,}"), " ")
        .trim()
}

private fun findClosingInlineMathDollar(line: String, openIndex: Int): Int {
    val start = openIndex + 1
    if (start >= line.length || line[start].isWhitespace()) return -1
    var i = start
    while (i < line.length) {
        val ch = line[i]
        if (ch == '\\' && i + 1 < line.length) {
            i += 2
            continue
        }
        if (ch == '$') {
            if (i > start && !line[i - 1].isWhitespace()) {
                val afterDigit = i + 1 < line.length && line[i + 1].isDigit()
                if (!afterDigit) {
                    val inner = line.substring(start, i)
                    val looksLikeCurrencySentence = inner.first().isDigit() &&
                        inner.contains(' ') &&
                        inner.none { it in setOf('=', '+', '-', '*', '/', '^', '_', '\\', '<', '>', '(', ')') }
                    if (!looksLikeCurrencySentence) {
                        return i
                    }
                }
            }
            return -1
        }
        i++
    }
    return -1
}

private fun appendInlineMarkdownAndMath(
    builder: AnnotatedString.Builder,
    text: String,
    baseColor: Color,
    accentColor: Color,
    codeBgColor: Color
) {
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        // 1. Escaped symbols & bare LaTeX commands in regular text (e.g., 5 \times 8 = 40)
        if (ch == '\\' && i + 1 < text.length) {
            val next = text[i + 1]
            when (next) {
                '(' -> {
                    val endIdx = text.indexOf("\\)", i + 2)
                    if (endIdx != -1) {
                        val math = renderLatexMath(text.substring(i + 2, endIdx))
                        builder.withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = baseColor)) {
                            append(math)
                        }
                        i = endIdx + 2
                        continue
                    }
                }
                '[' -> {
                    val endIdx = text.indexOf("\\]", i + 2)
                    if (endIdx != -1) {
                        val math = renderLatexMath(text.substring(i + 2, endIdx))
                        builder.withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = baseColor)) {
                            append(math)
                        }
                        i = endIdx + 2
                        continue
                    }
                }
                '*', '_', '`', '$', '#', '[', ']', '{', '}' -> {
                    builder.append(next)
                    i += 2
                    continue
                }
            }
            if (next.isLetter()) {
                var cmdEnd = i + 1
                while (cmdEnd < text.length && text[cmdEnd].isLetter()) cmdEnd++
                val cmd = text.substring(i + 1, cmdEnd)
                if (cmd in LATEX_SYMBOL_MAP || cmd == "frac" || cmd == "dfrac" || cmd == "tfrac" || cmd == "sqrt" || cmd in LATEX_UNWRAP_COMMANDS) {
                    var exprEnd = cmdEnd
                    if (cmd == "frac" || cmd == "dfrac" || cmd == "tfrac") {
                        while (exprEnd < text.length && text[exprEnd] == ' ') exprEnd++
                        val p1 = extractBraceGroup(text, exprEnd)
                        if (p1 != null) {
                            var after1 = p1.second
                            while (after1 < text.length && text[after1] == ' ') after1++
                            val p2 = extractBraceGroup(text, after1)
                            if (p2 != null) exprEnd = p2.second
                        }
                    } else if (cmd == "sqrt") {
                        while (exprEnd < text.length && text[exprEnd] == ' ') exprEnd++
                        if (exprEnd < text.length && text[exprEnd] == '[') {
                            val cb = text.indexOf(']', exprEnd + 1)
                            if (cb > exprEnd) exprEnd = cb + 1
                            while (exprEnd < text.length && text[exprEnd] == ' ') exprEnd++
                        }
                        val p1 = extractBraceGroup(text, exprEnd)
                        if (p1 != null) exprEnd = p1.second
                    } else if (cmd in LATEX_UNWRAP_COMMANDS) {
                        while (exprEnd < text.length && text[exprEnd] == ' ') exprEnd++
                        val p1 = extractBraceGroup(text, exprEnd)
                        if (p1 != null) exprEnd = p1.second
                    }
                    builder.append(renderLatexMath(text.substring(i, exprEnd)))
                    i = exprEnd
                    continue
                }
            }
        }

        // 2. Display / inline dollar math ($$...$$ or $...$)
        if (ch == '$') {
            if (i + 1 < text.length && text[i + 1] == '$') {
                val closeIdx = text.indexOf("$$", i + 2)
                if (closeIdx != -1) {
                    val math = renderLatexMath(text.substring(i + 2, closeIdx))
                    builder.withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = baseColor)) {
                        append(math)
                    }
                    i = closeIdx + 2
                    continue
                }
            } else {
                val closeIdx = findClosingInlineMathDollar(text, i)
                if (closeIdx != -1) {
                    val math = renderLatexMath(text.substring(i + 1, closeIdx))
                    builder.withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = baseColor)) {
                        append(math)
                    }
                    i = closeIdx + 1
                    continue
                }
            }
        }

        // 3. Inline code `...`
        if (ch == '`') {
            val closeIdx = text.indexOf('`', i + 1)
            if (closeIdx != -1) {
                builder.withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = baseColor
                    )
                ) {
                    append(text.substring(i + 1, closeIdx))
                }
                i = closeIdx + 1
                continue
            }
        }

        // 4. Bold + Italic ***...***
        if (text.startsWith("***", i)) {
            val closeIdx = text.indexOf("***", i + 3)
            if (closeIdx > i + 3) {
                builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    appendInlineMarkdownAndMath(
                        builder = builder,
                        text = text.substring(i + 3, closeIdx),
                        baseColor = baseColor,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor
                    )
                }
                i = closeIdx + 3
                continue
            }
        }

        // 5. Bold **...** or __...__
        if (text.startsWith("**", i)) {
            val closeIdx = text.indexOf("**", i + 2)
            if (closeIdx > i + 2) {
                builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendInlineMarkdownAndMath(
                        builder = builder,
                        text = text.substring(i + 2, closeIdx),
                        baseColor = baseColor,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor
                    )
                }
                i = closeIdx + 2
                continue
            }
        }
        if (text.startsWith("__", i)) {
            val closeIdx = text.indexOf("__", i + 2)
            if (closeIdx > i + 2) {
                builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendInlineMarkdownAndMath(
                        builder = builder,
                        text = text.substring(i + 2, closeIdx),
                        baseColor = baseColor,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor
                    )
                }
                i = closeIdx + 2
                continue
            }
        }

        // 6. Italic *...*
        if (ch == '*' && i + 1 < text.length && !text[i + 1].isWhitespace()) {
            val closeIdx = text.indexOf('*', i + 1)
            if (closeIdx > i + 1 && !text[closeIdx - 1].isWhitespace()) {
                builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInlineMarkdownAndMath(
                        builder = builder,
                        text = text.substring(i + 1, closeIdx),
                        baseColor = baseColor,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor
                    )
                }
                i = closeIdx + 1
                continue
            }
        }

        // 7. Italic _..._ at word boundary (skip snake_case)
        if (ch == '_' && i + 1 < text.length && !text[i + 1].isWhitespace() &&
            (i == 0 || !text[i - 1].isLetterOrDigit())
        ) {
            val closeIdx = text.indexOf('_', i + 1)
            if (closeIdx > i + 1 && !text[closeIdx - 1].isWhitespace() &&
                (closeIdx + 1 == text.length || !text[closeIdx + 1].isLetterOrDigit())
            ) {
                builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInlineMarkdownAndMath(
                        builder = builder,
                        text = text.substring(i + 1, closeIdx),
                        baseColor = baseColor,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor
                    )
                }
                i = closeIdx + 1
                continue
            }
        }

        builder.append(ch)
        i++
    }
}

private val NUMBERED_LIST_REGEX = Regex("^(\\s*)(\\d+)([.)])\\s+(.*)$")
private val BULLET_LIST_REGEX = Regex("^(\\s*)[-*+]\\s+(.*)$")
private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")

internal fun buildAiTutorAnnotatedString(
    rawText: String,
    baseColor: Color = Color.Unspecified,
    accentColor: Color = Color.Unspecified,
    codeBgColor: Color = Color.Unspecified
): AnnotatedString {
    val normalized = rawText.replace("\r\n", "\n")
    val lines = normalized.split('\n')
    return buildAnnotatedString {
        var inCodeBlock = false
        var inDisplayMathBlock = false
        val mathBlockBuffer = StringBuilder()
        var displayMathDelimiter = "$$"

        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()

            // Multi-line display math blocks $$...$$ or \[...\]
            if (inDisplayMathBlock) {
                val closeTokenIdx = rawLine.indexOf(displayMathDelimiter)
                if (closeTokenIdx != -1) {
                    mathBlockBuffer.append(' ').append(rawLine.substring(0, closeTokenIdx))
                    val rendered = renderLatexMath(mathBlockBuffer.toString())
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = baseColor)) {
                        append(rendered)
                    }
                    inDisplayMathBlock = false
                    mathBlockBuffer.clear()
                    val trailing = rawLine.substring(closeTokenIdx + displayMathDelimiter.length).trim()
                    if (trailing.isNotEmpty()) {
                        append(' ')
                        appendInlineMarkdownAndMath(this, trailing, baseColor, accentColor, codeBgColor)
                    }
                    if (index < lines.lastIndex) append('\n')
                } else {
                    mathBlockBuffer.append(' ').append(rawLine)
                }
                return@forEachIndexed
            }

            // Code block fences ```
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
                return@forEachIndexed
            }

            if (inCodeBlock) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = baseColor
                    )
                ) {
                    append(rawLine)
                }
                if (index < lines.lastIndex) append('\n')
                return@forEachIndexed
            }

            // Start of multi-line display math block
            if ((trimmed.startsWith("$$") && trimmed.indexOf("$$", 2) == -1) ||
                (trimmed.startsWith("\\[") && !trimmed.contains("\\]"))
            ) {
                displayMathDelimiter = if (trimmed.startsWith("$$")) "$$" else "\\]"
                val startContent = trimmed.drop(2)
                mathBlockBuffer.clear()
                mathBlockBuffer.append(startContent)
                inDisplayMathBlock = true
                return@forEachIndexed
            }

            // Single-line display math $$...$$ or \[...\]
            if ((trimmed.startsWith("$$") && trimmed.endsWith("$$") && trimmed.length > 4) ||
                (trimmed.startsWith("\\[") && trimmed.endsWith("\\]") && trimmed.length > 4)
            ) {
                val inner = trimmed.substring(2, trimmed.length - 2)
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = baseColor)) {
                    append(renderLatexMath(inner))
                }
                if (index < lines.lastIndex) append('\n')
                return@forEachIndexed
            }

            // Horizontal divider lines (---, ***, ___)
            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                if (index < lines.lastIndex) append('\n')
                return@forEachIndexed
            }

            val headingMatch = HEADING_REGEX.matchEntire(trimmed)
            val bulletMatch = BULLET_LIST_REGEX.matchEntire(rawLine)
            val numberedMatch = NUMBERED_LIST_REGEX.matchEntire(rawLine)

            when {
                headingMatch != null -> {
                    val level = headingMatch.groupValues[1].length
                    val headingText = headingMatch.groupValues[2]
                    val size = when (level) {
                        1 -> 17.sp
                        2 -> 16.sp
                        else -> 15.sp
                    }
                    withStyle(
                        SpanStyle(
                            fontSize = size,
                            fontWeight = FontWeight.Bold,
                            color = if (level <= 2 && accentColor != Color.Unspecified) accentColor else baseColor
                        )
                    ) {
                        appendInlineMarkdownAndMath(this, headingText, baseColor, accentColor, codeBgColor)
                    }
                }
                bulletMatch != null -> {
                    val indent = bulletMatch.groupValues[1]
                    val itemContent = bulletMatch.groupValues[2]
                    val visualIndent = if (indent.length >= 2) "  " else ""
                    val bulletGlyph = if (indent.length >= 2) "◦ " else "• "
                    append(visualIndent)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                        append(bulletGlyph)
                    }
                    appendInlineMarkdownAndMath(this, itemContent, baseColor, accentColor, codeBgColor)
                }
                numberedMatch != null -> {
                    val indent = numberedMatch.groupValues[1]
                    val num = numberedMatch.groupValues[2]
                    val punct = numberedMatch.groupValues[3]
                    val itemContent = numberedMatch.groupValues[4]
                    append(if (indent.length >= 2) "  " else "")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                        append("$num$punct ")
                    }
                    appendInlineMarkdownAndMath(this, itemContent, baseColor, accentColor, codeBgColor)
                }
                trimmed.startsWith(">") -> {
                    val quoteBody = trimmed.removePrefix(">").trimStart()
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                        append("▎ ")
                    }
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendInlineMarkdownAndMath(this, quoteBody, baseColor, accentColor, codeBgColor)
                    }
                }
                else -> {
                    appendInlineMarkdownAndMath(this, rawLine, baseColor, accentColor, codeBgColor)
                }
            }

            if (index < lines.lastIndex) {
                append('\n')
            }
        }

        // Flush unclosed display math block gracefully while streaming
        if (inDisplayMathBlock && mathBlockBuffer.isNotEmpty()) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = baseColor)) {
                append(renderLatexMath(mathBlockBuffer.toString()))
            }
        }
    }
}
