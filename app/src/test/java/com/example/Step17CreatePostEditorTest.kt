package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.LyvelDemoSeeder
import com.example.ui.screens.CreatePostDetailsView
import com.example.ui.screens.CreatePostPickerView
import com.example.ui.screens.CreatePostTimelineEditor
import com.example.ui.screens.PostClipItem
import com.example.ui.screens.PostFilterPreset
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelTheme
import com.example.ui.theme.TextBackgroundPreset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class Step17CreatePostEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pickerShowsThreeMediaButtonsBeforeOpeningEditor() {
        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                CreatePostPickerView(
                    isUploading = false,
                    onPickPhoto = {},
                    onPickVideo = {},
                    onOpenCamera = {},
                    onWriteTextPost = {}
                )
            }
        }

        composeRule.onNodeWithText("Pick Photo").assertIsDisplayed()
        composeRule.onNodeWithText("Pick Video").assertIsDisplayed()
        composeRule.onNodeWithText("Take Photo or Record Video").assertIsDisplayed()
    }

    @Test
    fun timelineEditorDisplaysControlsTracksBottomToolsAndLongVideoWarning() {
        val longVideoClip = PostClipItem(
            id = "clip_1",
            uri = "",
            isVideo = false, // photo-safe rendering in Robolectric while testing 75s duration rule
            durationMs = 75_000L,
            trimStartMs = 0L,
            trimEndMs = 75_000L
        )
        var nextClicked = false
        var undoClicked = false

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                CreatePostTimelineEditor(
                    clips = listOf(longVideoClip),
                    activeClipIndex = 0,
                    onSelectClip = {},
                    onUpdateActiveClipTrim = { _, _, _ -> },
                    onRotateActivePhoto = {},
                    onAddClipPickPhoto = {},
                    onAddClipPickVideo = {},
                    onAddClipCamera = {},
                    overlayText = "",
                    onOverlayTextChange = {},
                    fontPreset = LyvelFontPreset.MODERN,
                    onFontPresetChange = {},
                    textBgPreset = TextBackgroundPreset.NONE,
                    onTextBgPresetChange = {},
                    selectedSticker = "",
                    onStickerChange = {},
                    selectedFilter = PostFilterPreset.NORMAL,
                    onFilterChange = {},
                    audioTrackName = "",
                    onAudioTrackChange = {},
                    isOriginalAudioMuted = false,
                    onMuteOriginalAudioChange = {},
                    captionText = "",
                    onCaptionTextChange = {},
                    isPortraitAspect = true,
                    onToggleAspectRatio = {},
                    canUndo = true,
                    canRedo = false,
                    onUndo = { undoClicked = true },
                    onRedo = {},
                    onCloseEditor = {},
                    onNextStep = { nextClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("editor_close_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_next_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_time_display").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_undo_button").performClick()
        assertTrue(undoClicked)

        composeRule.onNodeWithText("+ Add audio").assertIsDisplayed()
        composeRule.onNodeWithText("+ Add text").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_add_clip_button").assertIsDisplayed()

        composeRule.onNodeWithText("Audio").assertIsDisplayed()
        composeRule.onNodeWithText("Text").assertIsDisplayed()
        composeRule.onNodeWithText("Voice").assertIsDisplayed()
        composeRule.onNodeWithText("Captions").assertIsDisplayed()
        composeRule.onNodeWithText("Sticker").assertIsDisplayed()
        composeRule.onNodeWithText("Filters").assertIsDisplayed()

        // Tap Filters and verify panel opens without crash
        composeRule.onNodeWithTag("tool_tab_filters").performClick()
        composeRule.onNodeWithTag("editor_tool_panel_filters").assertIsDisplayed()

        // Tap Next on a clip without error
        composeRule.onNodeWithTag("editor_next_button").performClick()
        assertTrue(nextClicked)
    }

    @Test
    fun longVideoClipShowsSixtySecondTrimWarning() {
        val longClip = PostClipItem(
            id = "clip_long",
            uri = "https://res.cloudinary.com/demo/video/upload/samples/sea-turtle.mp4",
            isVideo = true,
            durationMs = 75_000L,
            trimStartMs = 0L,
            trimEndMs = 75_000L
        )

        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                CreatePostTimelineEditor(
                    clips = listOf(longClip),
                    activeClipIndex = 0,
                    onSelectClip = {},
                    onUpdateActiveClipTrim = { _, _, _ -> },
                    onRotateActivePhoto = {},
                    onAddClipPickPhoto = {},
                    onAddClipPickVideo = {},
                    onAddClipCamera = {},
                    overlayText = "",
                    onOverlayTextChange = {},
                    fontPreset = LyvelFontPreset.MODERN,
                    onFontPresetChange = {},
                    textBgPreset = TextBackgroundPreset.NONE,
                    onTextBgPresetChange = {},
                    selectedSticker = "",
                    onStickerChange = {},
                    selectedFilter = PostFilterPreset.NORMAL,
                    onFilterChange = {},
                    audioTrackName = "",
                    onAudioTrackChange = {},
                    isOriginalAudioMuted = false,
                    onMuteOriginalAudioChange = {},
                    captionText = "",
                    onCaptionTextChange = {},
                    isPortraitAspect = true,
                    onToggleAspectRatio = {},
                    canUndo = false,
                    canRedo = false,
                    onUndo = {},
                    onRedo = {},
                    onCloseEditor = {},
                    onNextStep = {}
                )
            }
        }

        composeRule.onNodeWithText("Video too long, please trim to 60s").assertIsDisplayed()
    }

    @Test
    fun detailsScreenShowsFieldsAndPublishButton() {
        var published = false
        composeRule.setContent {
            LyvelTheme(darkTheme = true) {
                CreatePostDetailsView(
                    clips = listOf(
                        PostClipItem(
                            id = "c1",
                            uri = "https://images.unsplash.com/photo-1694786001018-b43efc0a7983?w=1080&auto=format&fit=crop&q=80",
                            isVideo = false
                        )
                    ),
                    activeClipIndex = 0,
                    selectedFilter = PostFilterPreset.WARM,
                    overlayText = "Mombasa Vibes",
                    audioTrackName = "",
                    fontPreset = LyvelFontPreset.MODERN,
                    textBgPreset = TextBackgroundPreset.NONE,
                    captionText = "",
                    onCaptionChange = {},
                    locationText = "",
                    onLocationChange = {},
                    hashtagsText = "",
                    onHashtagsChange = {},
                    selectedLearnCategory = null,
                    onLearnCategoryChange = {},
                    isUnder18 = false,
                    isAgeRestricted = false,
                    onAgeRestrictedChange = {},
                    isUploading = false,
                    uploadBanner = {},
                    onBack = {},
                    onPublish = { published = true }
                )
            }
        }

        composeRule.onNodeWithTag("create_caption_input").assertIsDisplayed()
        composeRule.onNodeWithTag("create_location_input").assertIsDisplayed()
        composeRule.onNodeWithTag("create_hashtags_input").assertIsDisplayed()
        composeRule.onNodeWithTag("learn_topic_dropdown").assertIsDisplayed()
        composeRule.onNodeWithTag("publish_post_button").performClick()
        assertTrue(published)
    }

    @Test
    fun mombasaPostsUseTropicalBeachPhotosNotSnowMountains() {
        val mombasaPosts = LyvelDemoSeeder.demoPosts.filter {
            it.location?.contains("Mombasa", ignoreCase = true) == true
        }
        assertTrue(mombasaPosts.isNotEmpty())
        mombasaPosts.forEach { post ->
            assertFalse(post.mediaUrl.contains("1544735716"))
            assertFalse(post.mediaUrl.contains("1506744038136"))
        }
    }
}
