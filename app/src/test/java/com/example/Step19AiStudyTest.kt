package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.ai.AiStudyHistoryStore
import com.example.ai.AiStudyMessage
import com.example.ai.AiStudySubject
import com.example.ai.AiStudyTool
import com.example.ai.AiStudyTutorClient
import com.example.ai.AiStudyViewModel
import com.example.ai.stripMarkdownForSpeech
import com.example.data.LyvelSocialRepository
import com.example.ui.screens.AiStudyScreen
import com.example.ui.theme.LyvelTheme
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Step19AiStudyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTutorClient(
        private val gate: CompletableDeferred<Unit>? = null,
        private val shouldFail: Boolean = false
    ) : AiStudyTutorClient {
        var failNext = shouldFail
        var lastSubject: AiStudySubject? = null
        var lastPrompt: String? = null
        var lastHistorySize: Int = 0

        override suspend fun streamReply(
            subject: AiStudySubject,
            history: List<AiStudyMessage>,
            userPrompt: String,
            onChunk: (String) -> Unit
        ): String {
            lastSubject = subject
            lastPrompt = userPrompt
            lastHistorySize = history.size
            gate?.await()
            if (failNext) {
                throw IllegalStateException("Network unavailable")
            }
            val partial = "Step 1: Identify the formula. "
            onChunk(partial)
            val full = partial + "Step 2: Substitute values and simplify."
            onChunk(full)
            return full
        }
    }

    private fun tempHistoryFile(): File =
        File.createTempFile("ai_study_history_", ".json").apply { deleteOnExit() }

    @Test
    fun allTenKcseSubjectsArePresentAndFreeOfForbiddenTestText() {
        val requiredLabels = listOf(
            "Maths", "English", "Kiswahili", "Biology", "Chemistry",
            "Physics", "History", "CRE", "Business", "Geography"
        )
        val actualLabels = AiStudySubject.entries.map { it.label }
        requiredLabels.forEach { label ->
            assertTrue("Missing KCSE subject $label", label in actualLabels)
        }

        AiStudySubject.entries.forEach { subject ->
            val combined = "${subject.label} ${subject.shortDescription} ${subject.samplePrompt}".lowercase()
            assertFalse("Subject copy must not contain 'test': $combined", combined.contains("test"))
        }
    }

    @Test
    fun viewModelStreamsPersistsHistoryRunsToolsAndPropagatesRealErrors() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val file = tempHistoryFile()
            val store = AiStudyHistoryStore(file)
            val gate = CompletableDeferred<Unit>()
            val client = FakeTutorClient(gate = gate)
            val vm = AiStudyViewModel(store, client)

            vm.selectSubject(AiStudySubject.BIOLOGY)
            vm.sendQuestion("What is osmosis?")
            advanceUntilIdle()

            // While waiting on gate, typing indicator must be active
            assertTrue(vm.uiState.value.isTyping)
            assertEquals(1, vm.uiState.value.activeMessages.size)

            gate.complete(Unit)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isTyping)
            assertEquals(2, vm.uiState.value.activeMessages.size)
            assertEquals(AiStudySubject.BIOLOGY, client.lastSubject)

            // Study Tool: Give me a Quiz uses current subject & context
            vm.runStudyTool(AiStudyTool.GIVE_QUIZ, "Active transport")
            advanceUntilIdle()
            assertEquals(4, vm.uiState.value.activeMessages.size)
            assertTrue(client.lastPrompt.orEmpty().contains("quiz", ignoreCase = true))
            assertTrue(client.lastPrompt.orEmpty().contains("Active transport"))
            assertEquals(2, client.lastHistorySize)

            // Toggle voice OFF & verify persisted
            assertTrue(vm.uiState.value.voiceEnabled)
            vm.toggleVoiceEnabled()
            assertFalse(vm.uiState.value.voiceEnabled)

            // Reload from disk into fresh ViewModel -> history + voice setting survive
            val reloadedVm = AiStudyViewModel(AiStudyHistoryStore(file), FakeTutorClient())
            assertEquals(1, reloadedVm.uiState.value.sessions.size)
            assertEquals(4, reloadedVm.uiState.value.activeMessages.size)
            assertFalse(reloadedVm.uiState.value.voiceEnabled)

            // Start new session, then test real error + Retry recovery
            val failClient = FakeTutorClient(shouldFail = true)
            val errVm = AiStudyViewModel(AiStudyHistoryStore(tempHistoryFile()), failClient)
            errVm.sendQuestion("Explain Newton's laws")
            advanceUntilIdle()
            assertFalse(errVm.uiState.value.isTyping)
            assertEquals("Network unavailable", errVm.uiState.value.errorMessage)
            assertNotNull(errVm.uiState.value.lastFailedPrompt)

            failClient.failNext = false
            errVm.retryLastFailed()
            advanceUntilIdle()
            assertNull(errVm.uiState.value.errorMessage)
            assertEquals(2, errVm.uiState.value.activeMessages.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun stripMarkdownForSpeechProducesCleanNaturalText() {
        val raw = "## Osmosis\n**Step 1:** Water moves across a *semi-permeable* membrane.\n- Example: Potato strips"
        val cleaned = stripMarkdownForSpeech(raw)
        assertFalse(cleaned.contains("*"))
        assertFalse(cleaned.contains("#"))
        assertTrue(cleaned.contains("Osmosis"))
        assertTrue(cleaned.contains("Potato strips"))
    }

    @Test
    fun aiStudyScreenDisplaysSubjectChipsStudyToolsVoiceToggleAndChatUi() {
        val vm = AiStudyViewModel(
            historyStore = AiStudyHistoryStore(tempHistoryFile()),
            tutorClient = FakeTutorClient()
        )

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                AiStudyScreen(viewModel = vm, isOnline = true)
            }
        }

        composeRule.onNodeWithTag("ai_study_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_study_voice_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_study_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_study_mic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_tool_explain").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_tool_quiz").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_tool_summarise").assertIsDisplayed()

        // Switch subject to Chemistry and send a question
        composeRule.onNodeWithTag("ai_subject_chemistry").performClick()
        composeRule.onNodeWithTag("ai_study_input").performTextInput("What is a mole in Chemistry?")
        composeRule.onNodeWithTag("ai_study_send_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("What is a mole in Chemistry?").assertIsDisplayed()
        composeRule.onNodeWithText("Step 1: Identify the formula. Step 2: Substitute values and simplify.")
            .assertIsDisplayed()

        // Toggle Voice OFF
        composeRule.onNodeWithTag("ai_study_voice_toggle").performClick()
        composeRule.onNodeWithText("Voice OFF").assertIsDisplayed()

        // Open History Bottom Sheet
        composeRule.onNodeWithTag("ai_study_history_button").performClick()
        composeRule.onNodeWithTag("ai_study_history_sheet").assertIsDisplayed()
    }

    @Test
    fun mainBottomNavigationIncludesAiStudyTabAndOpensAiStudyScreen() {
        val repo = LyvelSocialRepository()
        val viewModel = LyvelViewModel(repo)

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                LyvelAppRoot(
                    isDarkTheme = true,
                    onToggleDarkTheme = {},
                    onLogout = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("nav_item_ai_study").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_study_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_item_messages").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_item_home").assertIsDisplayed()
    }
}
