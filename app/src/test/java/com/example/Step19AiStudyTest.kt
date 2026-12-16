package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.ai.AiStudyCountry
import com.example.ai.AiStudyCurriculum
import com.example.ai.AiStudyHistoryStore
import com.example.ai.AiStudyMessage
import com.example.ai.AiStudyProfile
import com.example.ai.AiStudySubjectItem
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
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class Step19AiStudyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTutorClient(
        private val gate: CompletableDeferred<Unit>? = null,
        private val shouldFail: Boolean = false
    ) : AiStudyTutorClient {
        var failNext = shouldFail
        var lastProfile: AiStudyProfile? = null
        var lastSubject: AiStudySubjectItem? = null
        var lastPrompt: String? = null
        var lastHistorySize: Int = 0

        override suspend fun streamReply(
            profile: AiStudyProfile,
            subject: AiStudySubjectItem,
            history: List<AiStudyMessage>,
            userPrompt: String,
            onChunk: (String) -> Unit
        ): String {
            lastProfile = profile
            lastSubject = subject
            lastPrompt = userPrompt
            lastHistorySize = history.size
            gate?.await()
            if (failNext) {
                throw IllegalStateException("Network unavailable")
            }
            val partial = "Step 1: Identify the main formula. "
            onChunk(partial)
            val full = partial + "Step 2: Calculate and check your answer."
            onChunk(full)
            return full
        }
    }

    private fun tempHistoryFile(): File =
        File.createTempFile("ai_study_history_", ".json").apply { deleteOnExit() }

    @Test
    fun allSpecifiedCurriculaHaveExactMatchingSubjects() {
        val kcse = AiStudyCurriculum.KCSE.getSubjects().map { it.label }
        assertEquals(
            listOf("Maths", "English", "Kiswahili", "Biology", "Chemistry", "Physics", "History", "CRE", "Business", "Geography"),
            kcse
        )

        val waec = AiStudyCurriculum.WAEC.getSubjects().map { it.label }
        assertEquals(
            listOf("Maths", "English", "Biology", "Chemistry", "Physics", "Economics", "Government", "Literature"),
            waec
        )

        val gcse = AiStudyCurriculum.GCSE_IGCSE.getSubjects().map { it.label }
        assertEquals(
            listOf("Maths", "English", "Science", "Biology", "Chemistry", "Physics", "History", "Geography"),
            gcse
        )

        val sat = AiStudyCurriculum.SAT.getSubjects().map { it.label }
        assertEquals(
            listOf("Math", "English", "Science", "History"),
            sat
        )

        val cbse = AiStudyCurriculum.CBSE.getSubjects().map { it.label }
        assertEquals(
            listOf("Maths", "English", "Science", "Social Science"),
            cbse
        )

        val general = AiStudyCurriculum.GENERAL_SCHOOL.getSubjects().map { it.label }
        assertEquals(
            listOf("Maths", "English", "Science", "History", "Geography"),
            general
        )

        val caps = AiStudyCurriculum.CAPS.getSubjects().map { it.label }
        assertTrue(caps.contains("Physical Sciences"))
        assertTrue(caps.contains("Life Sciences"))
        assertTrue(caps.contains("Accounting"))
        assertTrue(caps.contains("Business Studies"))

        val countryNames = AiStudyCountry.entries.map { it.displayName }
        listOf(
            "Kenya", "Nigeria", "Ghana", "South Africa", "UK", "USA",
            "India", "Pakistan", "Uganda", "Tanzania", "Other"
        ).forEach { expected ->
            assertTrue("Missing country $expected", countryNames.contains(expected))
        }
    }

    @Test
    fun viewModelAdaptsProfileSubjectsAndStreams() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val file = tempHistoryFile()
            val store = AiStudyHistoryStore(file)
            val gate = CompletableDeferred<Unit>()
            val client = FakeTutorClient(gate = gate)
            val vm = AiStudyViewModel(store, client)

            // First run without saved profile shows setup dialog
            assertTrue(vm.uiState.value.showSetupDialog)

            // Configure profile for Nigeria / WAEC / SSS 2
            vm.updateProfile(
                country = AiStudyCountry.NIGERIA,
                curriculum = AiStudyCurriculum.WAEC,
                studentClass = "SSS 2"
            )
            assertFalse(vm.uiState.value.showSetupDialog)
            assertEquals(AiStudyCurriculum.WAEC, vm.uiState.value.profile.curriculum)
            assertEquals("SSS 2", vm.uiState.value.profile.studentClass)
            assertTrue(vm.uiState.value.currentSubjects.any { it.label == "Economics" })

            // Select Economics and ask a question
            vm.selectSubject("economics")
            vm.sendQuestion("Explain the law of demand")
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isTyping)
            gate.complete(Unit)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isTyping)
            assertEquals(2, vm.uiState.value.activeMessages.size)
            assertEquals("Economics", client.lastSubject?.label)
            assertEquals(AiStudyCurriculum.WAEC, client.lastProfile?.curriculum)
            assertEquals(AiStudyCountry.NIGERIA, client.lastProfile?.country)

            // Quick tool: Give me a Quiz
            vm.runStudyTool(AiStudyTool.GIVE_QUIZ, "Price elasticity")
            advanceUntilIdle()
            assertEquals(4, vm.uiState.value.activeMessages.size)
            assertTrue(client.lastPrompt.orEmpty().contains("WAEC"))
            assertTrue(client.lastPrompt.orEmpty().contains("Price elasticity"))

            // Voice toggle & persistence check
            vm.toggleVoiceEnabled()
            assertFalse(vm.uiState.value.voiceEnabled)

            val reloadedVm = AiStudyViewModel(AiStudyHistoryStore(file), FakeTutorClient())
            assertFalse(reloadedVm.uiState.value.showSetupDialog)
            assertEquals(AiStudyCurriculum.WAEC, reloadedVm.uiState.value.profile.curriculum)
            assertEquals("SSS 2", reloadedVm.uiState.value.profile.studentClass)
            assertFalse(reloadedVm.uiState.value.voiceEnabled)
            assertEquals(4, reloadedVm.uiState.value.activeMessages.size)

            // Error & retry recovery
            val failClient = FakeTutorClient(shouldFail = true)
            val errVm = AiStudyViewModel(AiStudyHistoryStore(tempHistoryFile()), failClient)
            errVm.updateProfile(AiStudyCountry.UK, AiStudyCurriculum.GCSE_IGCSE, "Year 10")
            errVm.sendQuestion("Explain energy stores")
            advanceUntilIdle()
            assertEquals("Network unavailable", errVm.uiState.value.errorMessage)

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
    fun stripMarkdownForSpeechProducesCleanText() {
        val raw = "## Topic\n**Step 1:** Calculate the *net force*.\n- Result: 10N"
        val cleaned = stripMarkdownForSpeech(raw)
        assertFalse(cleaned.contains("*"))
        assertFalse(cleaned.contains("#"))
        assertTrue(cleaned.contains("Calculate the net force"))
    }

    @Test
    fun aiStudyScreenDisplaysSetupDialogAndCurriculumSpecificSubjects() {
        val vm = AiStudyViewModel(
            historyStore = AiStudyHistoryStore(tempHistoryFile()),
            tutorClient = FakeTutorClient()
        )

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                AiStudyScreen(viewModel = vm, isOnline = true)
            }
        }

        // Initially setup dialog is open
        composeRule.onNodeWithTag("ai_study_setup_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("country_option_nigeria").performClick()
        composeRule.onNodeWithTag("curriculum_option_waec").performClick()
        composeRule.onNodeWithTag("ai_setup_save_button").performClick()
        composeRule.waitForIdle()

        // Setup dialog dismissed and WAEC subjects visible
        composeRule.onNodeWithTag("ai_study_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_subject_economics").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_subject_government").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_subject_literature").assertIsDisplayed()

        // Select economics and send prompt
        composeRule.onNodeWithTag("ai_subject_economics").performClick()
        composeRule.onNodeWithTag("ai_study_input").performTextInput("What is inflation?")
        composeRule.onNodeWithTag("ai_study_send_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("What is inflation?").assertIsDisplayed()
        composeRule.onNodeWithText("Step 1: Identify the main formula. Step 2: Calculate and check your answer.")
            .assertIsDisplayed()

        // Verify lyvel AI title
        composeRule.onNodeWithText("lyvel AI").assertIsDisplayed()

        // Tap profile badge to change country/curriculum
        composeRule.onNodeWithTag("ai_study_profile_badge").performClick()
        composeRule.onNodeWithTag("ai_study_setup_dialog").assertIsDisplayed()
    }

    @Test
    fun lyvelAiIsInLearnAndCreatePostIsCenteredInNavBar() {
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

        // AI is NOT in the bottom navigation bar
        composeRule.onNodeWithTag("nav_item_ai_study").assertDoesNotExist()

        // Create Post button is in the middle of the 7-item bottom navigation bar:
        // [Home, Explore, Short Videos] | Create Post | [Live, Chat, Profile]
        val homeLeft = composeRule.onNodeWithTag("nav_item_home").getUnclippedBoundsInRoot().left.value
        val reelsRight = composeRule.onNodeWithTag("nav_item_short_videos").getUnclippedBoundsInRoot().right.value
        val createBounds = composeRule.onNodeWithTag("nav_item_create").getUnclippedBoundsInRoot()
        val liveLeft = composeRule.onNodeWithTag("nav_item_live").getUnclippedBoundsInRoot().left.value
        val profileRight = composeRule.onNodeWithTag("nav_item_profile").getUnclippedBoundsInRoot().right.value

        assertTrue("Create button should be after Short Videos", createBounds.left.value >= reelsRight - 1f)
        assertTrue("Create button should be before Live", createBounds.right.value <= liveLeft + 1f)
        val navMidpoint = (homeLeft + profileRight) / 2f
        val createMidpoint = (createBounds.left.value + createBounds.right.value) / 2f
        assertTrue("Create button should be centered in bottom nav bar", kotlin.math.abs(navMidpoint - createMidpoint) < 12f)

        // Open Learn tab and access lyvel AI from inside Learn
        composeRule.onNodeWithTag("home_mode_learn_tab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("learn_open_lyvel_ai").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ai_study_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_setup_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_study_title").assertIsDisplayed()

        // Back button returns to Learn
        composeRule.onNodeWithTag("ai_study_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("learn_open_lyvel_ai").assertIsDisplayed()
    }

    @Test
    fun markdownAndLatexFormatterRendersCleanMathAndFormatting() {
        val raw = """
            ### Solving Equations
            We solve $3x = 21$ and check 5 \times 8 = 40.
            **3. B (7):**
            - Divide: $\frac{21}{3} = 7$
            - Root: $\sqrt{49} = 7$ and ${'$'}x^2 = 49$
            - Price check: $15 and $20
        """.trimIndent()

        val rendered = com.example.ui.screens.buildAiTutorAnnotatedString(raw).text

        assertFalse("Should strip raw $ math delimiters", rendered.contains("$3x"))
        assertFalse("Should strip raw \\times command", rendered.contains("\\times"))
        assertFalse("Should strip raw ** markers", rendered.contains("**"))
        assertFalse("Should strip raw ### markers", rendered.contains("###"))
        assertFalse("Should strip raw \\frac command", rendered.contains("\\frac"))
        assertFalse("Should strip raw \\sqrt command", rendered.contains("\\sqrt"))

        assertTrue(rendered.contains("Solving Equations"))
        assertTrue(rendered.contains("3x = 21"))
        assertTrue(rendered.contains("5 × 8 = 40"))
        assertTrue(rendered.contains("3. B (7):"))
        assertTrue(rendered.contains("21/3 = 7"))
        assertTrue(rendered.contains("√49 = 7"))
        assertTrue(rendered.contains("x² = 49"))
        assertTrue(rendered.contains("$15 and $20"))
    }

    @Test
    fun headerPinnedAtTopFullGeneralBadgeAndFormattedReplyDisplayed() {
        val mathClient = object : AiStudyTutorClient {
            override suspend fun streamReply(
                profile: AiStudyProfile,
                subject: AiStudySubjectItem,
                history: List<AiStudyMessage>,
                userPrompt: String,
                onChunk: (String) -> Unit
            ): String {
                val answer = "**3. B (7):** Solve $3x = 21$ and check $5 \\times 8 = 40$."
                onChunk(answer)
                return answer
            }
        }
        val vm = AiStudyViewModel(
            historyStore = AiStudyHistoryStore(tempHistoryFile()),
            tutorClient = mathClient
        )
        vm.updateProfile(
            country = AiStudyCountry.OTHER,
            curriculum = AiStudyCurriculum.GENERAL_SCHOOL,
            studentClass = "Grade 10"
        )

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                AiStudyScreen(viewModel = vm, isOnline = true, onBack = {})
            }
        }
        composeRule.waitForIdle()

        // Header must be pinned at the top of the screen, never floating in the middle
        val screenBounds = composeRule.onNodeWithTag("ai_study_screen").getUnclippedBoundsInRoot()
        val titleBounds = composeRule.onNodeWithTag("ai_study_title").getUnclippedBoundsInRoot()
        assertTrue(
            "Header title should be near top of screen (top=${titleBounds.top.value})",
            titleBounds.top.value < 80f
        )

        // Full "General" badge text must be rendered without "Gener..." truncation
        composeRule.onNodeWithText("🌍 General • Grade 10 • Other").assertIsDisplayed()

        // All 3 study tool buttons and input bar must be visible
        composeRule.onNodeWithTag("ai_tool_explain").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_tool_quiz").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_tool_summarise").assertIsDisplayed()
        val inputBounds = composeRule.onNodeWithTag("ai_study_input").getUnclippedBoundsInRoot()
        assertTrue("Input box must stay inside bottom of screen", inputBounds.bottom.value <= screenBounds.bottom.value + 1f)

        // Send a question and verify chat list expands between header & bottom bar and formats math cleanly
        composeRule.onNodeWithTag("ai_study_input").performTextInput("Solve 3x = 21")
        composeRule.onNodeWithTag("ai_study_send_button").performClick()
        composeRule.waitForIdle()

        val listBounds = composeRule.onNodeWithTag("ai_study_message_list").getUnclippedBoundsInRoot()
        assertTrue(
            "Chat list should fill substantial vertical space (height=${listBounds.bottom.value - listBounds.top.value})",
            (listBounds.bottom.value - listBounds.top.value) > 400f
        )
        composeRule.onNodeWithText("3. B (7): Solve 3x = 21 and check 5 × 8 = 40.").assertIsDisplayed()
    }
}
