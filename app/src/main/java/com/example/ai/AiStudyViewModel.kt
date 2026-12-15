package com.example.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiStudyViewModel"

class AiStudyViewModel(
    private val historyStore: AiStudyHistoryStore,
    private val tutorClient: AiStudyTutorClient = FirebaseAiStudyTutorClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiStudyUiState())
    val uiState: StateFlow<AiStudyUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    init {
        val persisted = historyStore.load()
        val curriculumSubjects = persisted.profile.curriculum.getSubjects()
        val safeSubjectId = if (curriculumSubjects.any { it.id == persisted.selectedSubjectId }) {
            persisted.selectedSubjectId
        } else {
            curriculumSubjects.firstOrNull()?.id ?: "maths"
        }

        _uiState.value = AiStudyUiState(
            profile = persisted.profile,
            showSetupDialog = !persisted.profile.isConfigured,
            sessions = persisted.sessions,
            activeSessionId = persisted.sessions.firstOrNull()?.id,
            selectedSubjectId = safeSubjectId,
            voiceEnabled = persisted.voiceEnabled
        )
    }

    fun updateProfile(
        country: AiStudyCountry,
        curriculum: AiStudyCurriculum,
        studentClass: String
    ) {
        val newProfile = AiStudyProfile(
            country = country,
            curriculum = curriculum,
            studentClass = studentClass.trim().ifBlank { curriculum.defaultClass },
            isConfigured = true
        )
        val validSubjects = curriculum.getSubjects()
        _uiState.update { current ->
            val nextSubjectId = if (validSubjects.any { it.id == current.selectedSubjectId }) {
                current.selectedSubjectId
            } else {
                validSubjects.firstOrNull()?.id ?: "maths"
            }
            current.copy(
                profile = newProfile,
                showSetupDialog = false,
                selectedSubjectId = nextSubjectId,
                errorMessage = null
            )
        }
        persistCurrentState()
    }

    fun openSetupDialog() {
        _uiState.update { it.copy(showSetupDialog = true) }
    }

    fun closeSetupDialog() {
        _uiState.update { it.copy(showSetupDialog = false) }
    }

    fun selectSubject(subjectId: String) {
        _uiState.update { current ->
            val subjectItem = current.currentSubjects.firstOrNull { it.id == subjectId }
                ?: current.selectedSubject
            val updatedSessions = current.activeSessionId?.let { activeId ->
                current.sessions.map { s ->
                    if (s.id == activeId) {
                        s.copy(
                            subjectId = subjectItem.id,
                            subjectLabel = subjectItem.label
                        )
                    } else s
                }
            } ?: current.sessions
            current.copy(
                selectedSubjectId = subjectItem.id,
                sessions = updatedSessions,
                errorMessage = null
            )
        }
        persistCurrentState()
    }

    fun toggleVoiceEnabled() {
        _uiState.update { current ->
            val nextVoice = !current.voiceEnabled
            current.copy(
                voiceEnabled = nextVoice,
                speakingMessageId = if (!nextVoice) null else current.speakingMessageId
            )
        }
        persistCurrentState()
    }

    fun setSpeakingMessageId(messageId: String?) {
        _uiState.update { it.copy(speakingMessageId = messageId) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun startNewSession() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                activeSessionId = null,
                isTyping = false,
                streamingText = "",
                errorMessage = null,
                lastFailedPrompt = null,
                lastFailedSubjectId = null,
                speakingMessageId = null
            )
        }
    }

    fun selectSession(sessionId: String) {
        activeJob?.cancel()
        _uiState.update { current ->
            val target = current.sessions.firstOrNull { it.id == sessionId }
            current.copy(
                activeSessionId = target?.id ?: current.activeSessionId,
                selectedSubjectId = target?.subjectId ?: current.selectedSubjectId,
                isTyping = false,
                streamingText = "",
                errorMessage = null,
                lastFailedPrompt = null,
                lastFailedSubjectId = null,
                speakingMessageId = null
            )
        }
    }

    fun deleteSession(sessionId: String) {
        _uiState.update { current ->
            val remaining = current.sessions.filterNot { it.id == sessionId }
            val nextActive = if (current.activeSessionId == sessionId) {
                remaining.firstOrNull()?.id
            } else {
                current.activeSessionId
            }
            current.copy(
                sessions = remaining,
                activeSessionId = nextActive
            )
        }
        persistCurrentState()
    }

    fun sendQuestion(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty() || _uiState.value.isTyping) return
        submitPrompt(
            displayText = question,
            modelPrompt = question,
            toolTag = null
        )
    }

    fun runStudyTool(tool: AiStudyTool, draftTopic: String) {
        if (_uiState.value.isTyping) return
        val currentState = _uiState.value
        val subject = currentState.selectedSubject
        val profile = currentState.profile
        val cleanedDraft = draftTopic.trim()
        val lastContextTopic = currentState.activeMessages
            .lastOrNull { it.isFromUser }
            ?.text
            ?.take(120)

        val focusTopic = when {
            cleanedDraft.isNotEmpty() -> cleanedDraft
            !lastContextTopic.isNullOrBlank() -> lastContextTopic
            else -> "${subject.label} ${profile.studentClass} core concepts"
        }

        val (displayText, modelPrompt) = when (tool) {
            AiStudyTool.EXPLAIN_TOPIC -> {
                val display = if (cleanedDraft.isNotEmpty()) {
                    "Explain this topic: $cleanedDraft"
                } else {
                    "Explain this ${subject.label} topic simply"
                }
                val prompt = "Explain \"$focusTopic\" for ${profile.curriculum.displayName} (${profile.studentClass}) ${subject.label} in simple, easy English. " +
                    "Break it down step-by-step, give 1 clear worked example, and end with 1 short practice question."
                display to prompt
            }
            AiStudyTool.GIVE_QUIZ -> {
                val display = if (cleanedDraft.isNotEmpty()) {
                    "Give me a Quiz on: $cleanedDraft"
                } else {
                    "Give me a ${subject.label} Quiz"
                }
                val prompt = "Create a short 3-question ${profile.curriculum.displayName} (${profile.studentClass}) revision quiz on \"$focusTopic\" for ${subject.label}. " +
                    "Use multiple-choice options A, B, C, D for each question, then put a clear Answer Key with 1-sentence explanations at the bottom."
                display to prompt
            }
            AiStudyTool.SUMMARISE -> {
                val display = if (cleanedDraft.isNotEmpty()) {
                    "Summarise: $cleanedDraft"
                } else {
                    "Summarise this ${subject.label} topic"
                }
                val prompt = "Summarise \"$focusTopic\" for ${profile.curriculum.displayName} (${profile.studentClass}) ${subject.label} in crisp, easy-to-memorise bullet points, " +
                    "key definitions or formulas, and 2 quick exam tips."
                display to prompt
            }
        }

        submitPrompt(
            displayText = displayText,
            modelPrompt = modelPrompt,
            toolTag = tool.badgeText
        )
    }

    fun retryLastFailed() {
        val state = _uiState.value
        val prompt = state.lastFailedPrompt ?: return
        if (state.isTyping) return
        val subject = state.selectedSubject
        val sessionId = state.activeSessionId
        val historyBeforeRetry = state.activeMessages
            .dropLastWhile { it.isFromUser && it.text == prompt }

        executeAiRequest(
            sessionId = sessionId,
            subject = subject,
            historyForModel = historyBeforeRetry,
            displayText = prompt,
            modelPrompt = prompt,
            toolTag = null
        )
    }

    private fun submitPrompt(
        displayText: String,
        modelPrompt: String,
        toolTag: String?
    ) {
        val state = _uiState.value
        val subject = state.selectedSubject
        val now = System.currentTimeMillis()

        val targetSessionId = state.activeSessionId ?: "ai_session_${UUID.randomUUID().toString().take(8)}"
        val userMsg = AiStudyMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            isFromUser = true,
            text = displayText,
            timestampMs = now,
            subjectLabel = subject.label,
            toolTag = toolTag
        )

        val historyBeforePrompt = state.activeMessages
        val existingSession = state.sessions.firstOrNull { it.id == targetSessionId }
        val updatedSession = if (existingSession != null) {
            existingSession.copy(
                subjectId = subject.id,
                subjectLabel = subject.label,
                curriculum = state.profile.curriculum,
                messages = existingSession.messages + userMsg,
                updatedAtMs = now
            )
        } else {
            val sessionTitle = displayText
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(42)
                .ifBlank { "${subject.label} Study" }
            AiStudySession(
                id = targetSessionId,
                title = sessionTitle,
                subjectId = subject.id,
                subjectLabel = subject.label,
                curriculum = state.profile.curriculum,
                messages = listOf(userMsg),
                updatedAtMs = now
            )
        }

        _uiState.update { current ->
            val otherSessions = current.sessions.filterNot { it.id == targetSessionId }
            current.copy(
                sessions = listOf(updatedSession) + otherSessions,
                activeSessionId = targetSessionId,
                isTyping = true,
                streamingText = "",
                errorMessage = null,
                lastFailedPrompt = null,
                lastFailedSubjectId = null
            )
        }
        persistCurrentState()

        executeAiRequest(
            sessionId = targetSessionId,
            subject = subject,
            historyForModel = historyBeforePrompt,
            displayText = displayText,
            modelPrompt = modelPrompt,
            toolTag = toolTag
        )
    }

    private fun executeAiRequest(
        sessionId: String?,
        subject: AiStudySubjectItem,
        historyForModel: List<AiStudyMessage>,
        displayText: String,
        modelPrompt: String,
        toolTag: String?
    ) {
        val resolvedSessionId = sessionId ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTyping = true,
                    streamingText = "",
                    errorMessage = null
                )
            }
            try {
                val profile = _uiState.value.profile
                val reply = tutorClient.streamReply(
                    profile = profile,
                    subject = subject,
                    history = historyForModel,
                    userPrompt = modelPrompt,
                    onChunk = { partialText ->
                        _uiState.update { current ->
                            if (current.activeSessionId == resolvedSessionId) {
                                current.copy(streamingText = partialText)
                            } else {
                                current
                            }
                        }
                    }
                )

                val now = System.currentTimeMillis()
                val aiMessage = AiStudyMessage(
                    id = "msg_${UUID.randomUUID().toString().take(8)}",
                    isFromUser = false,
                    text = reply,
                    timestampMs = now,
                    subjectLabel = subject.label,
                    toolTag = toolTag
                )

                _uiState.update { current ->
                    val updatedSessions = current.sessions.map { session ->
                        if (session.id == resolvedSessionId) {
                            session.copy(
                                messages = session.messages + aiMessage,
                                updatedAtMs = now
                            )
                        } else {
                            session
                        }
                    }.sortedByDescending { it.updatedAtMs }

                    current.copy(
                        sessions = updatedSessions,
                        isTyping = false,
                        streamingText = "",
                        errorMessage = null,
                        lastFailedPrompt = null,
                        lastFailedSubjectId = null
                    )
                }
                persistCurrentState()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Study request timed out", e)
                _uiState.update {
                    it.copy(
                        isTyping = false,
                        streamingText = "",
                        errorMessage = "Connection timed out on slow internet. Tap Retry when ready.",
                        lastFailedPrompt = displayText,
                        lastFailedSubjectId = subject.id
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Study request failed", e)
                _uiState.update {
                    it.copy(
                        isTyping = false,
                        streamingText = "",
                        errorMessage = e.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                            ?: "Unable to reach lyvel AI right now. Please check your internet and try again.",
                        lastFailedPrompt = displayText,
                        lastFailedSubjectId = subject.id
                    )
                }
            }
        }
    }

    private fun persistCurrentState() {
        val current = _uiState.value
        historyStore.save(
            profile = current.profile,
            sessions = current.sessions,
            voiceEnabled = current.voiceEnabled,
            selectedSubjectId = current.selectedSubjectId
        )
    }

    override fun onCleared() {
        activeJob?.cancel()
        super.onCleared()
    }
}

class AiStudyViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        return AiStudyViewModel(
            historyStore = AiStudyHistoryStore(appContext),
            tutorClient = FirebaseAiStudyTutorClient()
        ) as T
    }
}
