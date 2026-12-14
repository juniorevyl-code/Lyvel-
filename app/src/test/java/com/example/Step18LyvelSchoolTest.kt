package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.LyvelSchoolData
import com.example.data.LyvelSocialRepository
import com.example.model.HomeFeedMode
import com.example.model.LearnSubTab
import com.example.model.LearnTopic
import com.example.ui.screens.CreatePostDetailsView
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PostClipItem
import com.example.ui.screens.PostFilterPreset
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelTheme
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.viewmodel.LyvelViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class Step18LyvelSchoolTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun kenyanSchoolTopicsResolveExplicitAndHashtagsAndSupportPostEdit() {
        val repo = LyvelSocialRepository()

        val kcsePost = repo.createPost(
            caption = "KNEC Paper 2 revision",
            mediaUrl = "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?w=800",
            learnCategory = "kcse"
        )
        val kiswahiliPost = repo.createPost(
            caption = "Ngeli za nomino",
            mediaUrl = "",
            hashtags = listOf("#kiswahili", "#insha"),
            type = "text"
        )
        val mathsPost = repo.createPost(
            caption = "SOH CAH TOA",
            mediaUrl = "",
            hashtags = listOf("#trigonometry", "#maths"),
            type = "text"
        )

        assertEquals("kcse", kcsePost.resolvedLearnCategory())
        assertEquals("kiswahili", kiswahiliPost.resolvedLearnCategory())
        assertEquals("maths", mathsPost.resolvedLearnCategory())

        repo.editPost(
            postId = kcsePost.id,
            caption = "Updated KCSE Maths notes",
            hashtags = listOf("#maths"),
            location = "Nairobi",
            learnCategory = "maths",
            updateLearnCategory = true
        )
        val updated = repo.state.value.posts.first { it.id == kcsePost.id }
        assertEquals("maths", updated.learnCategory)
        assertEquals("maths", updated.resolvedLearnCategory())
    }

    @Test
    fun lessonsQuizzesAndStudyGroupsWorkEndToEndInRepository() {
        val repo = LyvelSocialRepository()
        val firstLesson = repo.state.value.schoolLessons.first()

        repo.toggleLessonCompleted(firstLesson.id)
        assertTrue(repo.state.value.completedLessonIds.contains(firstLesson.id))
        repo.toggleLessonCompleted(firstLesson.id)
        assertFalse(repo.state.value.completedLessonIds.contains(firstLesson.id))

        repo.recordQuizScore("quiz_kcse_core", 4, 5)
        assertEquals(4 to 5, repo.state.value.quizBestScores["quiz_kcse_core"])
        // Lower score should not overwrite best score
        repo.recordQuizScore("quiz_kcse_core", 3, 5)
        assertEquals(4 to 5, repo.state.value.quizBestScores["quiz_kcse_core"])

        val nationalGroupId = "sg_kcse_national"
        assertFalse(repo.state.value.studyGroups.first { it.id == nationalGroupId }.isJoined)
        repo.toggleJoinStudyGroup(nationalGroupId)
        assertTrue(repo.state.value.studyGroups.first { it.id == nationalGroupId }.isJoined)

        val createdGroup = repo.createStudyGroup(
            name = "Mombasa KCSE Chemistry",
            schoolName = "Shimo La Tewa High School",
            subjectKey = "kcse",
            level = "Form 4",
            description = "Titration & mole concept practice"
        )
        assertNotNull(createdGroup)
        assertTrue(createdGroup!!.isJoined)

        repo.sendStudyGroupMessage(createdGroup.id, "Let's solve Paper 3 mole questions tonight!")
        val messages = repo.state.value.studyGroupMessagesByGroupId[createdGroup.id].orEmpty()
        assertTrue(messages.any { it.text.contains("mole questions") })
    }

    @Test
    fun seededSchoolContentContainsZeroForbiddenPlaceholderWords() {
        val allText = buildString {
            LyvelSchoolData.lessons.forEach { l ->
                append(l.title).append(' ').append(l.summary).append(' ')
                l.sections.forEach { s -> append(s.heading).append(' ').append(s.body).append(' ').append(s.examTip.orEmpty()).append(' ') }
            }
            LyvelSchoolData.quizzes.forEach { q ->
                append(q.title).append(' ')
                q.questions.forEach { qu -> append(qu.prompt).append(' ').append(qu.options.joinToString(" ")).append(' ').append(qu.explanation).append(' ') }
            }
            LyvelSchoolData.initialStudyGroups.forEach { g ->
                append(g.name).append(' ').append(g.schoolName).append(' ').append(g.description).append(' ').append(g.lastMessage).append(' ')
            }
            LyvelSchoolData.schoolPosts.forEach { p ->
                append(p.authorName).append(' ').append(p.caption).append(' ').append(p.hashtags.joinToString(" ")).append(' ')
            }
        }.lowercase()

        assertFalse("Seeded school data must not contain 'test'", allText.contains("test"))
        assertFalse("Seeded school data must not contain 'unknown'", allText.contains("unknown"))
        assertFalse("Seeded school data must not contain 'lorem'", allText.contains("lorem"))
    }

    @Test
    fun homeLearnTabDisplaysKenyanTopicsLessonsQuizzesAndStudyGroupsUi() {
        val repo = LyvelSocialRepository()
        val viewModel = LyvelViewModel(repo)

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToLive = {},
                    onCreatePostClick = {},
                    onNotificationsClick = {},
                    onUserClick = {}
                )
            }
        }

        // Switch to "Learn" tab
        composeRule.onNodeWithTag("home_mode_learn_tab").assertIsDisplayed().performClick()
        assertEquals(HomeFeedMode.LEARN, repo.state.value.homeFeedMode)

        composeRule.onNodeWithTag("learn_topic_kcse").assertIsDisplayed()
        composeRule.onNodeWithTag("learn_topic_kiswahili").assertIsDisplayed()
        composeRule.onNodeWithTag("learn_topic_maths").assertIsDisplayed()

        // Lessons sub-tab active by default
        composeRule.onNodeWithTag("lesson_card_lesson_kcse_strategy").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lesson_reader_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("lesson_complete_button").performClick()
        assertTrue(repo.state.value.completedLessonIds.contains("lesson_kcse_strategy"))

        // Jump straight to Quiz from lesson
        composeRule.onNodeWithTag("lesson_take_quiz_button").performClick()
        composeRule.onNodeWithTag("school_quiz_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_option_1").performClick()
        composeRule.onNodeWithTag("quiz_next_button").assertIsDisplayed()

        // Switch to Study Groups sub-tab
        composeRule.runOnUiThread {
            viewModel.setLearnSubTab(LearnSubTab.STUDY_GROUPS)
            viewModel.setLearnTopic(LearnTopic.ALL)
        }
        composeRule.onNodeWithTag("study_group_card_sg_kcse_national").assertIsDisplayed()
        composeRule.onNodeWithTag("study_group_join_btn_sg_kcse_national").performClick()
        assertTrue(repo.state.value.studyGroups.first { it.id == "sg_kcse_national" }.isJoined)
    }

    @Test
    fun createPostDetailsDropdownListsKenyanSchoolTopics() {
        var selectedTopic: String? = null
        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                CreatePostDetailsView(
                    clips = listOf(PostClipItem(id = "c1", uri = "", isVideo = false)),
                    activeClipIndex = 0,
                    selectedFilter = PostFilterPreset.NORMAL,
                    overlayText = "",
                    audioTrackName = "",
                    fontPreset = LyvelFontPreset.MODERN,
                    textBgPreset = TextBackgroundPreset.NONE,
                    captionText = "",
                    onCaptionChange = {},
                    locationText = "",
                    onLocationChange = {},
                    hashtagsText = "",
                    onHashtagsChange = {},
                    selectedLearnCategory = selectedTopic,
                    onLearnCategoryChange = { selectedTopic = it },
                    isUnder18 = false,
                    isAgeRestricted = false,
                    onAgeRestrictedChange = {},
                    isUploading = false,
                    uploadBanner = {},
                    onBack = {},
                    onPublish = {}
                )
            }
        }

        composeRule.onNodeWithTag("learn_topic_dropdown").performClick()
        composeRule.onNodeWithText("KCSE").assertIsDisplayed()
        composeRule.onNodeWithText("Kiswahili").assertIsDisplayed()
        composeRule.onNodeWithText("Maths").assertIsDisplayed().performClick()
        assertEquals("maths", selectedTopic)
    }
}
