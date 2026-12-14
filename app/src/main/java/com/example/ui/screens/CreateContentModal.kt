package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.media.MediaUploadHelper
import com.example.media.PhotoCropAspect
import com.example.media.PendingUploadKind
import com.example.media.PendingUploadStatus
import com.example.media.UploadProgressState
import com.example.ui.components.CameraCaptureModal
import com.example.ui.components.LyvelVideoPlayer
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LocalLyvelAppearanceController
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContentModal(
    viewModel: LyvelViewModel,
    onDismiss: () -> Unit,
    onStartLive: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    val uploadState = state.uploadState
    val uploadError = state.uploadError
    val isUploading = uploadState !is UploadProgressState.Idle

    var selectedType by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) } // 0: Post, 1: Story, 2: Short Video, 3: Live

    var selectedMediaUrl by remember { mutableStateOf("") }
    var hasPickedMedia by remember { mutableStateOf(false) }
    var isSelectedVideo by remember { mutableStateOf(false) }
    var captionText by remember { mutableStateOf("") }
    var locationText by remember { mutableStateOf("") }
    var hashtagsText by remember { mutableStateOf("") }
    var selectedLearnCategory by remember { mutableStateOf<String?>(null) }
    var isAgeRestricted by remember { mutableStateOf(false) }
    var selectedFontPreset by remember { mutableStateOf(LyvelFontPreset.MODERN) }
    var selectedTextBgPreset by remember { mutableStateOf(TextBackgroundPreset.NONE) }
    var liveTitle by remember { mutableStateOf("Live broadcast ✨ Ask me anything!") }
    var liveDescription by remember { mutableStateOf("") }
    var liveOverlayText by remember { mutableStateOf("") }
    var liveFontPreset by remember { mutableStateOf(LyvelFontPreset.MODERN) }

    var photoRotationDegrees by remember { mutableIntStateOf(0) }
    var selectedCropAspect by remember { mutableStateOf(PhotoCropAspect.ORIGINAL) }
    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var showCameraModal by remember { mutableStateOf(false) }

    // Create Post (selectedType == 0) redesigned editor state
    var postStep by remember { mutableStateOf(CreatePostStep.PICKER) }
    var postClips by remember { mutableStateOf<List<PostClipItem>>(emptyList()) }
    var activeClipIndex by remember { mutableIntStateOf(0) }
    var postOverlayText by remember { mutableStateOf("") }
    var postSticker by remember { mutableStateOf("") }
    var postFilter by remember { mutableStateOf(PostFilterPreset.NORMAL) }
    var postAudioTrack by remember { mutableStateOf("") }
    var postOriginalMuted by remember { mutableStateOf(false) }
    var postPortraitAspect by remember { mutableStateOf(true) }
    var undoStack by remember { mutableStateOf<List<PostEditorSnapshot>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<PostEditorSnapshot>>(emptyList()) }
    var appendClipOnNextPick by remember { mutableStateOf(false) }

    fun currentEditorSnapshot(): PostEditorSnapshot = PostEditorSnapshot(
        clips = postClips,
        activeClipIndex = activeClipIndex,
        overlayText = postOverlayText,
        fontPreset = selectedFontPreset,
        textBgPreset = selectedTextBgPreset,
        selectedSticker = postSticker,
        selectedFilter = postFilter,
        audioTrackName = postAudioTrack,
        isOriginalAudioMuted = postOriginalMuted,
        isPortraitAspect = postPortraitAspect
    )

    fun pushUndoSnapshot(snapshot: PostEditorSnapshot = currentEditorSnapshot()) {
        undoStack = (undoStack + snapshot).takeLast(25)
        redoStack = emptyList()
    }

    fun restoreSnapshot(snapshot: PostEditorSnapshot) {
        postClips = snapshot.clips
        activeClipIndex = snapshot.activeClipIndex.coerceIn(0, (snapshot.clips.size - 1).coerceAtLeast(0))
        postOverlayText = snapshot.overlayText
        selectedFontPreset = snapshot.fontPreset
        selectedTextBgPreset = snapshot.textBgPreset
        postSticker = snapshot.selectedSticker
        postFilter = snapshot.selectedFilter
        postAudioTrack = snapshot.audioTrackName
        postOriginalMuted = snapshot.isOriginalAudioMuted
        postPortraitAspect = snapshot.isPortraitAspect
        val active = postClips.getOrNull(activeClipIndex) ?: postClips.firstOrNull()
        if (active != null) {
            selectedMediaUrl = active.uri
            isSelectedVideo = active.isVideo
            videoDurationMs = active.durationMs
            trimStartMs = active.trimStartMs
            trimEndMs = active.trimEndMs
            photoRotationDegrees = active.rotationDegrees
        }
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.last()
        redoStack = redoStack + currentEditorSnapshot()
        undoStack = undoStack.dropLast(1)
        restoreSnapshot(prev)
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.last()
        undoStack = undoStack + currentEditorSnapshot()
        redoStack = redoStack.dropLast(1)
        restoreSnapshot(next)
    }

    fun onPostMediaReady(uriString: String, isVideo: Boolean) {
        scope.launch {
            val dur = if (isVideo) {
                MediaUploadHelper.getVideoDurationMs(context, uriString).coerceAtLeast(1_000L)
            } else {
                5_000L
            }
            val newClip = PostClipItem(
                uri = uriString,
                isVideo = isVideo,
                durationMs = dur,
                trimStartMs = 0L,
                trimEndMs = dur,
                rotationDegrees = 0
            )
            if (appendClipOnNextPick && postClips.isNotEmpty()) {
                pushUndoSnapshot()
                postClips = postClips + newClip
                activeClipIndex = postClips.lastIndex
            } else {
                postClips = listOf(newClip)
                activeClipIndex = 0
                undoStack = emptyList()
                redoStack = emptyList()
            }
            appendClipOnNextPick = false
            selectedMediaUrl = newClip.uri
            hasPickedMedia = true
            isSelectedVideo = newClip.isVideo
            photoRotationDegrees = 0
            selectedCropAspect = PhotoCropAspect.ORIGINAL
            videoDurationMs = dur
            trimStartMs = 0L
            trimEndMs = dur
            postStep = CreatePostStep.EDITOR
        }
    }

    LaunchedEffect(selectedMediaUrl, isSelectedVideo, hasPickedMedia, selectedType) {
        if (selectedType != 0) {
            if (hasPickedMedia && isSelectedVideo) {
                val dur = MediaUploadHelper.getVideoDurationMs(context, selectedMediaUrl)
                videoDurationMs = dur
                trimStartMs = 0L
                trimEndMs = dur
            } else {
                videoDurationMs = 0L
                trimStartMs = 0L
                trimEndMs = 0L
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearUploadError()
        }
    }

    // Android Photo & Video Picker Launcher
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val uriString = uri.toString()
            val detectedVideo = MediaUploadHelper.isVideoUri(context, uriString)
            viewModel.clearUploadError()
            if (selectedType == 0) {
                onPostMediaReady(uriString, detectedVideo)
            } else {
                selectedMediaUrl = uriString
                hasPickedMedia = true
                isSelectedVideo = detectedVideo
                photoRotationDegrees = 0
                selectedCropAspect = PhotoCropAspect.ORIGINAL
                trimStartMs = 0L
                trimEndMs = 0L
                Toast.makeText(
                    context,
                    if (detectedVideo) "Video selected and ready to preview!" else "Photo selected from gallery!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            appendClipOnNextPick = false
        }
    }

    val isFullPostEditorOrDetails = selectedType == 0 && postStep != CreatePostStep.PICKER

    BackHandler(enabled = isFullPostEditorOrDetails && !isUploading) {
        when (postStep) {
            CreatePostStep.DETAILS -> {
                postStep = if (postClips.isEmpty()) CreatePostStep.PICKER else CreatePostStep.EDITOR
            }
            CreatePostStep.EDITOR -> {
                postStep = CreatePostStep.PICKER
            }
            CreatePostStep.PICKER -> onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isUploading) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = if (isFullPostEditorOrDetails) null else {
            { BottomSheetDefaults.DragHandle() }
        },
        containerColor = if (isFullPostEditorOrDetails) Color(0xFF0A0B10) else MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("create_content_modal")
    ) {
        val publishPostAction: () -> Unit = {
            val activeClip = postClips.getOrNull(activeClipIndex) ?: postClips.firstOrNull()
            val mediaUri = activeClip?.uri ?: selectedMediaUrl
            val isVid = activeClip?.isVideo ?: isSelectedVideo
            val hasMedia = (hasPickedMedia || activeClip != null) && mediaUri.isNotBlank()
            val finalCaption = captionText.ifBlank { postOverlayText }
            val startMs = activeClip?.trimStartMs ?: trimStartMs
            val durMs = activeClip?.durationMs ?: videoDurationMs
            val rawEndMs = activeClip?.trimEndMs ?: trimEndMs
            val trimmedDuration = (rawEndMs - startMs).coerceAtLeast(0L)

            if (!hasMedia && finalCaption.isBlank()) {
                Toast.makeText(context, "Write text or select a photo/video first.", Toast.LENGTH_SHORT).show()
            } else if (hasMedia && isVid && trimmedDuration > 60_000L) {
                Toast.makeText(context, "Video too long, please trim to 60s", Toast.LENGTH_SHORT).show()
            } else {
                val effectiveEndMs = rawEndMs.takeIf {
                    it > startMs && (startMs > 0L || it < durMs)
                }
                val tags = hashtagsText.split(" ").filter { it.isNotBlank() }
                scope.launch {
                    val result = viewModel.publishMediaPost(
                        context = context,
                        mediaUriString = if (hasMedia) mediaUri else "",
                        isVideo = hasMedia && isVid,
                        caption = finalCaption,
                        hashtags = tags,
                        location = locationText.ifBlank { null },
                        alsoAddReel = hasMedia && isVid,
                        learnCategory = selectedLearnCategory,
                        isAgeRestricted = if (state.currentUser.isUnder18) false else isAgeRestricted,
                        photoRotationDegrees = activeClip?.rotationDegrees ?: photoRotationDegrees,
                        photoCropRatio = selectedCropAspect.ratio,
                        videoTrimStartMs = startMs,
                        videoTrimEndMs = effectiveEndMs,
                        fontPreset = selectedFontPreset.name,
                        textBackgroundPreset = selectedTextBgPreset.name
                    )
                    if (result.isSuccess) {
                        Toast.makeText(
                            context,
                            when {
                                hasMedia && isVid -> "Video published to feed!"
                                hasMedia -> "Photo published to feed!"
                                else -> "Text post published to feed!"
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    }
                }
            }
        }

        if (selectedType == 0 && postStep == CreatePostStep.EDITOR) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f)
            ) {
                CreatePostTimelineEditor(
                    clips = postClips,
                    activeClipIndex = activeClipIndex,
                    onSelectClip = { idx ->
                        val target = postClips.getOrNull(idx)
                        if (target != null) {
                            activeClipIndex = idx
                            selectedMediaUrl = target.uri
                            isSelectedVideo = target.isVideo
                            videoDurationMs = target.durationMs
                            trimStartMs = target.trimStartMs
                            trimEndMs = target.trimEndMs
                            photoRotationDegrees = target.rotationDegrees
                        }
                    },
                    onUpdateActiveClipTrim = { newStart, newEnd, commitSnapshot ->
                        if (commitSnapshot) pushUndoSnapshot()
                        val idx = activeClipIndex.coerceIn(0, (postClips.size - 1).coerceAtLeast(0))
                        postClips = postClips.mapIndexed { i, item ->
                            if (i == idx) item.copy(trimStartMs = newStart, trimEndMs = newEnd) else item
                        }
                        trimStartMs = newStart
                        trimEndMs = newEnd
                    },
                    onRotateActivePhoto = {
                        pushUndoSnapshot()
                        val idx = activeClipIndex.coerceIn(0, (postClips.size - 1).coerceAtLeast(0))
                        val newRot = ((postClips.getOrNull(idx)?.rotationDegrees ?: 0) + 90) % 360
                        postClips = postClips.mapIndexed { i, item ->
                            if (i == idx) item.copy(rotationDegrees = newRot) else item
                        }
                        photoRotationDegrees = newRot
                    },
                    onAddClipPickPhoto = {
                        appendClipOnNextPick = true
                        mediaPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAddClipPickVideo = {
                        appendClipOnNextPick = true
                        mediaPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onAddClipCamera = {
                        appendClipOnNextPick = true
                        showCameraModal = true
                    },
                    overlayText = postOverlayText,
                    onOverlayTextChange = { postOverlayText = it },
                    fontPreset = selectedFontPreset,
                    onFontPresetChange = {
                        pushUndoSnapshot()
                        selectedFontPreset = it
                    },
                    textBgPreset = selectedTextBgPreset,
                    onTextBgPresetChange = {
                        pushUndoSnapshot()
                        selectedTextBgPreset = it
                    },
                    selectedSticker = postSticker,
                    onStickerChange = {
                        pushUndoSnapshot()
                        postSticker = it
                    },
                    selectedFilter = postFilter,
                    onFilterChange = {
                        pushUndoSnapshot()
                        postFilter = it
                    },
                    audioTrackName = postAudioTrack,
                    onAudioTrackChange = {
                        pushUndoSnapshot()
                        postAudioTrack = it
                    },
                    isOriginalAudioMuted = postOriginalMuted,
                    onMuteOriginalAudioChange = {
                        pushUndoSnapshot()
                        postOriginalMuted = it
                    },
                    captionText = captionText,
                    onCaptionTextChange = { captionText = it },
                    isPortraitAspect = postPortraitAspect,
                    onToggleAspectRatio = {
                        pushUndoSnapshot()
                        postPortraitAspect = !postPortraitAspect
                    },
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    onUndo = { performUndo() },
                    onRedo = { performRedo() },
                    onCloseEditor = { if (!isUploading) onDismiss() },
                    onNextStep = { postStep = CreatePostStep.DETAILS }
                )
            }
        } else if (selectedType == 0 && postStep == CreatePostStep.DETAILS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f)
            ) {
                CreatePostDetailsView(
                    clips = postClips,
                    activeClipIndex = activeClipIndex,
                    selectedFilter = postFilter,
                    overlayText = postOverlayText,
                    audioTrackName = postAudioTrack,
                    fontPreset = selectedFontPreset,
                    textBgPreset = selectedTextBgPreset,
                    captionText = captionText,
                    onCaptionChange = { captionText = it },
                    locationText = locationText,
                    onLocationChange = { locationText = it },
                    hashtagsText = hashtagsText,
                    onHashtagsChange = { hashtagsText = it },
                    selectedLearnCategory = selectedLearnCategory,
                    onLearnCategoryChange = { selectedLearnCategory = it },
                    isUnder18 = state.currentUser.isUnder18,
                    isAgeRestricted = isAgeRestricted,
                    onAgeRestrictedChange = { isAgeRestricted = it },
                    isUploading = isUploading,
                    uploadBanner = {
                        if (isUploading) {
                            val (statusLabel, fraction) = when (uploadState) {
                                is UploadProgressState.Compressing ->
                                    "Compressing video (${(uploadState.progress * 100).toInt()}%)..." to uploadState.progress
                                is UploadProgressState.Uploading ->
                                    "Uploading media (${(uploadState.progress * 100).toInt()}%)..." to uploadState.progress
                                UploadProgressState.SavingPost ->
                                    "Publishing post..." to 1f
                                UploadProgressState.Idle -> "" to 0f
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_progress_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LinearProgressIndicator(
                                        progress = { fraction.coerceIn(0.05f, 1f) },
                                        color = LyvelSunsetCoral,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                        if (uploadError != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_error_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = uploadError,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    FilledTonalButton(
                                        onClick = publishPostAction,
                                        enabled = !isUploading,
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    },
                    onBack = {
                        postStep = if (postClips.isEmpty()) CreatePostStep.PICKER else CreatePostStep.EDITOR
                    },
                    onPublish = publishPostAction
                )
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Pinned Header & Tab Selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Create New",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { if (!isUploading) onDismiss() }, enabled = !isUploading) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Single-line Pill Tab Selector: Post / Story / Video / Live
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Post", "Story", "Video", "Live").forEachIndexed { index, title ->
                            val isSelected = selectedType == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) LyvelSunsetCoral else Color.Transparent
                                    )
                                    .clickable(enabled = !isUploading) { selectedType = index }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("create_tab_${title.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable Form Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

            // Media Pickers (Photos & Videos via zero-permission Android Photo Picker)
            if (selectedType != 3 && selectedType != 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photo_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_video_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Video", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                FilledTonalButton(
                    onClick = { showCameraModal = true },
                    enabled = !isUploading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("open_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = null,
                        tint = LyvelSunsetCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (selectedType) {
                            2 -> "Record Short Video (Camera & Mic)"
                            1 -> "Open Camera & Mic for Story"
                            else -> "Take Photo or Record Video"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Font & Text Background Style Selector only for non-Post or skipped here
            if (false) {
                val appearance = LocalLyvelAppearance.current
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Font Style",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LyvelFontPreset.entries) { preset ->
                            val selected = selectedFontPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFontPreset = preset },
                                label = {
                                    Text(
                                        text = preset.label,
                                        fontSize = 11.sp,
                                        fontFamily = preset.fontFamily
                                    )
                                },
                                modifier = Modifier.testTag("post_font_chip_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Text Background Color",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextBackgroundPreset.entries) { preset ->
                            val selected = selectedTextBgPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTextBgPreset = preset },
                                label = { Text(preset.label, fontSize = 11.sp) },
                                modifier = Modifier.testTag("post_textbg_chip_${preset.name.lowercase()}")
                            )
                        }
                    }
                    if (captionText.isNotBlank() && hasPickedMedia) {
                        val previewBg = if (selectedTextBgPreset != TextBackgroundPreset.NONE) {
                            selectedTextBgPreset.baseColor.copy(alpha = 0.88f)
                        } else {
                            appearance.resolvedTextBackgroundColor
                        }
                        val previewFg = selectedTextBgPreset.forcedTextColor
                            ?: appearance.resolveTextColor(MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = captionText,
                            fontSize = 13.sp,
                            fontFamily = selectedFontPreset.fontFamily,
                            color = previewFg,
                            modifier = Modifier.lyvelTextBackground(overrideColor = previewBg)
                        )
                    }
                }
            }

            // Upload Progress Banner
            if (isUploading) {
                val (statusLabel, fraction) = when (uploadState) {
                    is UploadProgressState.Compressing ->
                        "Compressing video (${(uploadState.progress * 100).toInt()}%)..." to uploadState.progress
                    is UploadProgressState.Uploading ->
                        "Uploading media (${(uploadState.progress * 100).toInt()}%)..." to uploadState.progress
                    UploadProgressState.SavingPost ->
                        "Publishing post..." to 1f
                    UploadProgressState.Idle -> "" to 0f
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_progress_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0.05f, 1f) },
                            color = LyvelSunsetCoral,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Friendly Upload Error & Auto-Retry Queue Card
            if (uploadError != null) {
                val targetKind = if (selectedType == 1) PendingUploadKind.STORY else PendingUploadKind.POST
                val matchingQueued = state.pendingUploads.lastOrNull { it.kind == targetKind }
                val isRetryingQueued = matchingQueued?.status == PendingUploadStatus.UPLOADING
                val isNetworkMsg = uploadError == MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE ||
                    uploadError.contains("No internet", ignoreCase = true)

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_error_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isNetworkMsg) Icons.Default.WifiOff else Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uploadError,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (isNetworkMsg) {
                                    Text(
                                        text = "Saved & queued — will auto-upload when internet returns.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (matchingQueued != null) {
                                TextButton(onClick = onDismiss) {
                                    Text("Keep in Queue")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        if (matchingQueued != null) {
                                            val res = viewModel.retryPendingUpload(context, matchingQueued.id)
                                            if (res.isSuccess) {
                                                Toast.makeText(context, "Uploaded & published!", Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            }
                                        } else {
                                            val effectiveTrimEnd = trimEndMs.takeIf { it > trimStartMs && it < videoDurationMs }
                                            when (selectedType) {
                                                0 -> {
                                                    val tags = hashtagsText.split(" ").filter { it.isNotBlank() }
                                                    val res = viewModel.publishMediaPost(
                                                        context = context,
                                                        mediaUriString = selectedMediaUrl,
                                                        isVideo = isSelectedVideo,
                                                        caption = captionText,
                                                        hashtags = tags,
                                                        location = locationText.ifBlank { null },
                                                        alsoAddReel = isSelectedVideo,
                                                        learnCategory = selectedLearnCategory,
                                                        isAgeRestricted = if (state.currentUser.isUnder18) false else isAgeRestricted,
                                                        photoRotationDegrees = photoRotationDegrees,
                                                        photoCropRatio = selectedCropAspect.ratio,
                                                        videoTrimStartMs = trimStartMs,
                                                        videoTrimEndMs = effectiveTrimEnd,
                                                        fontPreset = selectedFontPreset.name,
                                                        textBackgroundPreset = selectedTextBgPreset.name
                                                    )
                                                    if (res.isSuccess) {
                                                        Toast.makeText(context, "Published to feed!", Toast.LENGTH_SHORT).show()
                                                        onDismiss()
                                                    }
                                                }
                                                1 -> {
                                                    val res = viewModel.publishStory(
                                                        context = context,
                                                        mediaUriString = selectedMediaUrl,
                                                        isVideo = isSelectedVideo,
                                                        caption = captionText.ifBlank { "Daily vibes on Lyvel ✨" },
                                                        stickers = listOf("✨ 24h Story", "🔥 Lyvel Vibe"),
                                                        musicTrack = "Golden Hour Sound",
                                                        photoRotationDegrees = photoRotationDegrees,
                                                        photoCropRatio = selectedCropAspect.ratio,
                                                        videoTrimStartMs = trimStartMs,
                                                        videoTrimEndMs = effectiveTrimEnd
                                                    )
                                                    if (res.isSuccess) {
                                                        Toast.makeText(context, "Story published!", Toast.LENGTH_SHORT).show()
                                                        onDismiss()
                                                    }
                                                }
                                                2 -> if (isSelectedVideo) {
                                                    val res = viewModel.publishMediaPost(
                                                        context = context,
                                                        mediaUriString = selectedMediaUrl,
                                                        isVideo = true,
                                                        caption = captionText.ifBlank { "Fresh short video clip! Feel the energy ⚡" },
                                                        hashtags = listOf("#lyvelshorts", "#trending", "#explore"),
                                                        location = null,
                                                        alsoAddReel = true,
                                                        learnCategory = selectedLearnCategory,
                                                        isAgeRestricted = if (state.currentUser.isUnder18) false else isAgeRestricted,
                                                        videoTrimStartMs = trimStartMs,
                                                        videoTrimEndMs = effectiveTrimEnd
                                                    )
                                                    if (res.isSuccess) {
                                                        Toast.makeText(context, "Short video published!", Toast.LENGTH_SHORT).show()
                                                        onDismiss()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !isUploading && !isRetryingQueued,
                                modifier = Modifier.testTag("retry_upload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRetryingQueued) "Retrying..." else "Retry")
                            }
                        }
                    }
                }
            }

            when (selectedType) {
                0 -> {
                    CreatePostPickerView(
                        isUploading = isUploading,
                        onPickPhoto = {
                            appendClipOnNextPick = false
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVideo = {
                            appendClipOnNextPick = false
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onOpenCamera = {
                            appendClipOnNextPick = false
                            showCameraModal = true
                        },
                        onWriteTextPost = {
                            postClips = emptyList()
                            hasPickedMedia = false
                            selectedMediaUrl = ""
                            postStep = CreatePostStep.DETAILS
                        }
                    )
                }
                1 -> {
                    // New Story View (Photo or Video, disappears in 24 hours)
                    MediaPreviewBox(
                        mediaUrl = selectedMediaUrl,
                        isVideo = isSelectedVideo,
                        photoRotationDegrees = photoRotationDegrees,
                        cropAspect = selectedCropAspect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    if (hasPickedMedia) {
                        MediaTransformControls(
                            isVideo = isSelectedVideo,
                            isEnabled = !isUploading,
                            rotationDegrees = photoRotationDegrees,
                            onRotateClick = { photoRotationDegrees = (photoRotationDegrees + 90) % 360 },
                            selectedCropAspect = selectedCropAspect,
                            onSelectCropAspect = { selectedCropAspect = it },
                            videoDurationMs = videoDurationMs,
                            trimStartMs = trimStartMs,
                            trimEndMs = trimEndMs,
                            onTrimChange = { start, end ->
                                trimStartMs = start
                                trimEndMs = end
                            }
                        )
                    }

                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        enabled = !isUploading,
                        label = { Text("Add text or caption to 24h story...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_caption_input")
                    )

                }
                2 -> {
                    // New Short Video View
                    if (!hasPickedMedia || !isSelectedVideo) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = LyvelSunsetCoral)
                                Text(
                                    text = "Tap 'Pick Video' above to preview, compress, and upload a video clip.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    MediaPreviewBox(
                        mediaUrl = selectedMediaUrl,
                        isVideo = isSelectedVideo,
                        photoRotationDegrees = photoRotationDegrees,
                        cropAspect = selectedCropAspect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    if (hasPickedMedia && isSelectedVideo) {
                        MediaTransformControls(
                            isVideo = true,
                            isEnabled = !isUploading,
                            rotationDegrees = photoRotationDegrees,
                            onRotateClick = {},
                            selectedCropAspect = selectedCropAspect,
                            onSelectCropAspect = {},
                            videoDurationMs = videoDurationMs,
                            trimStartMs = trimStartMs,
                            trimEndMs = trimEndMs,
                            onTrimChange = { start, end ->
                                trimStartMs = start
                                trimEndMs = end
                            }
                        )
                    }

                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        enabled = !isUploading,
                        label = { Text("Short video caption & description...") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "LYVEL School Topic (Optional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val learnOptions = listOf(
                            null to "Entertainment",
                            "kcse" to "KCSE",
                            "kiswahili" to "Kiswahili",
                            "maths" to "Maths",
                            "school" to "School",
                            "business" to "Business",
                            "farming" to "Farming",
                            "tech" to "Tech"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(learnOptions) { (key, label) ->
                                FilterChip(
                                    selected = selectedLearnCategory == key,
                                    onClick = { selectedLearnCategory = key },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
                3 -> {
                    // Go Live View
                    Text("Start Live Broadcast", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Describe what you are live streaming so viewers know what to expect.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = liveTitle,
                        onValueChange = { liveTitle = it },
                        label = { Text("Stream Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_live_title_input")
                    )

                    OutlinedTextField(
                        value = liveDescription,
                        onValueChange = { liveDescription = it },
                        label = { Text("What are you live streaming? (Required)") },
                        placeholder = { Text("e.g. Live Q&A, cooking tutorial, acoustic session...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_live_description_input")
                    )

                    OutlinedTextField(
                        value = liveOverlayText,
                        onValueChange = { liveOverlayText = it },
                        label = { Text("On-screen text banner (Optional)") },
                        placeholder = { Text("Shown over your live video") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = liveFontPreset.fontFamily),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_live_overlay_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Live Text Font Style",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LyvelFontPreset.entries) { preset ->
                                FilterChip(
                                    selected = liveFontPreset == preset,
                                    onClick = { liveFontPreset = preset },
                                    label = {
                                        Text(
                                            text = preset.label,
                                            fontSize = 11.sp,
                                            fontFamily = preset.fontFamily
                                        )
                                    },
                                    modifier = Modifier.testTag("live_font_chip_${preset.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
            }

            // Pinned Bottom Action Button (only for Story, Video, Live — Post Picker has its 3 buttons)
            if (selectedType != 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        when (selectedType) {
                            1 -> Button(
                                onClick = {
                                    if (!hasPickedMedia || selectedMediaUrl.isBlank()) {
                                        Toast.makeText(context, "Please select a photo or video for your story.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    scope.launch {
                                        val result = viewModel.publishStory(
                                            context = context,
                                            mediaUriString = selectedMediaUrl,
                                            isVideo = isSelectedVideo,
                                            caption = captionText.ifBlank { "Daily vibes on Lyvel ✨" },
                                            stickers = listOf("✨ 24h Story", "🔥 Lyvel Vibe"),
                                            musicTrack = "Golden Hour Sound",
                                            photoRotationDegrees = photoRotationDegrees,
                                            photoCropRatio = selectedCropAspect.ratio,
                                            videoTrimStartMs = trimStartMs,
                                            videoTrimEndMs = trimEndMs.takeIf { it > trimStartMs && it < videoDurationMs }
                                        )
                                        if (result.isSuccess) {
                                            Toast.makeText(
                                                context,
                                                "Story published! Disappears in 24 hours.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onDismiss()
                                        }
                                    }
                                },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("publish_story_button")
                            ) {
                                Text(
                                    text = if (isUploading) "Publishing Story..." else "Publish Story (24h)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            2 -> Button(
                                onClick = {
                                    if (!hasPickedMedia || !isSelectedVideo || selectedMediaUrl.isBlank()) {
                                        Toast.makeText(context, "Please tap 'Pick Video' first to select a video.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    scope.launch {
                                        val result = viewModel.publishMediaPost(
                                            context = context,
                                            mediaUriString = selectedMediaUrl,
                                            isVideo = true,
                                            caption = captionText.ifBlank { "Fresh short video clip! Feel the energy ⚡" },
                                            hashtags = listOf("#lyvelshorts", "#trending", "#explore"),
                                            location = null,
                                            alsoAddReel = true,
                                            learnCategory = selectedLearnCategory,
                                            isAgeRestricted = if (state.currentUser.isUnder18) false else isAgeRestricted,
                                            videoTrimStartMs = trimStartMs,
                                            videoTrimEndMs = trimEndMs.takeIf { it > trimStartMs && it < videoDurationMs }
                                        )
                                        if (result.isSuccess) {
                                            Toast.makeText(context, "Short video published!", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        }
                                    }
                                },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("publish_short_video_button")
                            ) {
                                Text(
                                    text = if (isUploading) "Publishing Video..." else "Publish Short Video",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            else -> Button(
                                onClick = {
                                    if (liveDescription.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            "Please describe what you are live streaming.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@Button
                                    }
                                    viewModel.startBroadcast(
                                        title = liveTitle,
                                        description = liveDescription.trim(),
                                        overlayText = liveOverlayText.trim(),
                                        fontPreset = liveFontPreset.name
                                    )
                                    onDismiss()
                                    onStartLive()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("go_live_now_button")
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Go Live Now", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showCameraModal) {
        CameraCaptureModal(
            featureName = when (selectedType) {
                1 -> "Stories"
                2 -> "Short Videos"
                else -> "Create Post"
            },
            initialVideoMode = selectedType == 2,
            allowPhoto = selectedType != 2,
            allowVideo = true,
            onMediaCaptured = { uriString, capturedVideo ->
                viewModel.clearUploadError()
                showCameraModal = false
                if (selectedType == 0) {
                    onPostMediaReady(uriString, capturedVideo)
                } else {
                    selectedMediaUrl = uriString
                    hasPickedMedia = true
                    isSelectedVideo = capturedVideo
                    photoRotationDegrees = 0
                    selectedCropAspect = PhotoCropAspect.ORIGINAL
                    trimStartMs = 0L
                    trimEndMs = 0L
                    Toast.makeText(
                        context,
                        if (capturedVideo) "Video recorded and ready!" else "Photo captured and ready!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onClose = {
                appendClipOnNextPick = false
                showCameraModal = false
            }
        )
    }
}

@Composable
private fun MediaTransformControls(
    isVideo: Boolean,
    isEnabled: Boolean,
    rotationDegrees: Int,
    onRotateClick: () -> Unit,
    selectedCropAspect: PhotoCropAspect,
    onSelectCropAspect: (PhotoCropAspect) -> Unit,
    videoDurationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    onTrimChange: (Long, Long) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!isVideo) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crop & Rotate",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onRotateClick,
                        enabled = isEnabled,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("rotate_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RotateRight,
                            contentDescription = "Rotate 90 degrees",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (rotationDegrees == 0) "Rotate 90°" else "${rotationDegrees}°",
                            fontSize = 12.sp
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PhotoCropAspect.entries) { aspect ->
                        FilterChip(
                            selected = selectedCropAspect == aspect,
                            onClick = { if (isEnabled) onSelectCropAspect(aspect) },
                            label = { Text(aspect.label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("crop_aspect_${aspect.name.lowercase()}")
                        )
                    }
                }
            }
        } else if (videoDurationMs > 1000L) {
            val totalSec = (videoDurationMs / 1000f).coerceAtLeast(1f)
            val startSec = (trimStartMs / 1000f).coerceIn(0f, totalSec)
            val endSec = (if (trimEndMs > 0L) trimEndMs / 1000f else totalSec).coerceIn(startSec, totalSec)
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trim Video",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatTrimTime(trimStartMs)} – ${formatTrimTime(trimEndMs.takeIf { it > 0L } ?: videoDurationMs)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = LyvelSunsetCoral
                    )
                }
                RangeSlider(
                    value = startSec..endSec,
                    onValueChange = { range ->
                        val minGapSec = 1f.coerceAtMost(totalSec)
                        val newStart = range.start.coerceIn(0f, (range.endInclusive - minGapSec).coerceAtLeast(0f))
                        val newEnd = range.endInclusive.coerceIn((newStart + minGapSec).coerceAtMost(totalSec), totalSec)
                        onTrimChange((newStart * 1000f).toLong(), (newEnd * 1000f).toLong())
                    },
                    valueRange = 0f..totalSec,
                    enabled = isEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_trim_slider")
                )
            }
        }
    }
}

private fun formatTrimTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@Composable
private fun MediaPreviewBox(
    mediaUrl: String,
    isVideo: Boolean,
    photoRotationDegrees: Int = 0,
    cropAspect: PhotoCropAspect = PhotoCropAspect.ORIGINAL,
    captionPreviewText: String = "",
    fontPreset: LyvelFontPreset = LyvelFontPreset.MODERN,
    textBgPreset: TextBackgroundPreset = TextBackgroundPreset.NONE,
    modifier: Modifier = Modifier
) {
    val showTextPreview = mediaUrl.isBlank() && captionPreviewText.isNotBlank()
    val previewBrush = remember(textBgPreset) {
        if (textBgPreset != TextBackgroundPreset.NONE) {
            Brush.linearGradient(listOf(textBgPreset.baseColor, textBgPreset.baseColor.copy(alpha = 0.85f)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFE94057), Color(0xFF9D4EDD)))
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                when {
                    showTextPreview -> Modifier.background(previewBrush)
                    mediaUrl.isBlank() -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    else -> Modifier.background(Color.Black)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showTextPreview) {
            Text(
                text = captionPreviewText,
                color = textBgPreset.forcedTextColor ?: Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontPreset.fontFamily,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp,
                modifier = Modifier
                    .padding(20.dp)
                    .testTag("text_post_preview_text")
            )
        } else if (mediaUrl.isBlank()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = "No media selected",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Select a photo/video or type text below",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else if (isVideo) {
            LyvelVideoPlayer(
                videoUrl = mediaUrl,
                autoPlay = true,
                initiallyMuted = false,
                showNativeController = false,
                showCompactFeedControls = true,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Text("VIDEO PREVIEW", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val cropModifier = if (cropAspect.ratio != null) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(cropAspect.ratio)
                    .clip(RoundedCornerShape(4.dp))
            } else {
                Modifier.fillMaxSize()
            }
            AsyncImage(
                model = mediaUrl,
                contentDescription = "Photo Preview",
                contentScale = ContentScale.Crop,
                modifier = cropModifier.graphicsLayer {
                    rotationZ = photoRotationDegrees.toFloat()
                }
            )
        }
    }
}
