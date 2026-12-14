package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.media.MediaUploadHelper
import com.example.media.UploadProgressState
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToLong

enum class CreatePostStep {
    PICKER,
    EDITOR,
    DETAILS
}

enum class PostToolTab(val label: String, val icon: ImageVector) {
    AUDIO("Audio", Icons.Default.MusicNote),
    TEXT("Text", Icons.Default.Title),
    VOICE("Voice", Icons.Default.Mic),
    CAPTIONS("Captions", Icons.Default.Subtitles),
    STICKER("Sticker", Icons.Default.EmojiEmotions),
    FILTERS("Filters", Icons.Default.AutoFixHigh)
}

enum class PostFilterPreset(val label: String) {
    NORMAL("Normal"),
    WARM("Warm"),
    COOL("Cool"),
    VIVID("Vivid"),
    BW("B&W"),
    VINTAGE("Vintage"),
    GOLDEN("Golden")
}

fun PostFilterPreset.toColorFilter(): ColorFilter? {
    val matrix = when (this) {
        PostFilterPreset.NORMAL -> return null
        PostFilterPreset.WARM -> ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 12f,
                0f, 1.03f, 0f, 0f, 4f,
                0f, 0f, 0.90f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        PostFilterPreset.COOL -> ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, -6f,
                0f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 1.15f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        PostFilterPreset.VIVID -> ColorMatrix().apply { setToSaturation(1.45f) }
        PostFilterPreset.BW -> ColorMatrix().apply { setToSaturation(0f) }
        PostFilterPreset.VINTAGE -> ColorMatrix(
            floatArrayOf(
                0.95f, 0.15f, 0.05f, 0f, 10f,
                0.05f, 0.90f, 0.05f, 0f, 6f,
                0f, 0.05f, 0.78f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        PostFilterPreset.GOLDEN -> ColorMatrix(
            floatArrayOf(
                1.15f, 0.05f, 0f, 0f, 16f,
                0.03f, 1.08f, 0f, 0f, 10f,
                0f, 0f, 0.82f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    return ColorFilter.colorMatrix(matrix)
}

data class PostClipItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val uri: String,
    val isVideo: Boolean,
    val durationMs: Long = if (isVideo) 15_000L else 5_000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = if (isVideo) 15_000L else 5_000L,
    val rotationDegrees: Int = 0
)

data class PostEditorSnapshot(
    val clips: List<PostClipItem>,
    val activeClipIndex: Int,
    val overlayText: String,
    val fontPreset: LyvelFontPreset,
    val textBgPreset: TextBackgroundPreset,
    val selectedSticker: String,
    val selectedFilter: PostFilterPreset,
    val audioTrackName: String,
    val isOriginalAudioMuted: Boolean,
    val isPortraitAspect: Boolean
)

private const val MAX_VIDEO_DURATION_MS = 60_000L
private const val MIN_CLIP_DURATION_MS = 1_000L

@Composable
fun CreatePostPickerView(
    isUploading: Boolean,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onOpenCamera: () -> Unit,
    onWriteTextPost: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(LyvelSunsetCoral.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = "Select media",
                tint = LyvelSunsetCoral,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = "Share a Photo or Video",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Pick from your gallery or capture directly to open the editor.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPickPhoto,
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("pick_photo_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Photo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onPickVideo,
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("pick_video_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Video", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        FilledTonalButton(
            onClick = onOpenCamera,
            enabled = !isUploading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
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
                text = "Take Photo or Record Video",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        TextButton(
            onClick = onWriteTextPost,
            enabled = !isUploading,
            modifier = Modifier.testTag("create_text_post_button")
        ) {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Create a Text Post Instead",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CreatePostTimelineEditor(
    clips: List<PostClipItem>,
    activeClipIndex: Int,
    onSelectClip: (Int) -> Unit,
    onUpdateActiveClipTrim: (Long, Long, Boolean) -> Unit,
    onRotateActivePhoto: () -> Unit,
    onAddClipPickPhoto: () -> Unit,
    onAddClipPickVideo: () -> Unit,
    onAddClipCamera: () -> Unit,
    overlayText: String,
    onOverlayTextChange: (String) -> Unit,
    fontPreset: LyvelFontPreset,
    onFontPresetChange: (LyvelFontPreset) -> Unit,
    textBgPreset: TextBackgroundPreset,
    onTextBgPresetChange: (TextBackgroundPreset) -> Unit,
    selectedSticker: String,
    onStickerChange: (String) -> Unit,
    selectedFilter: PostFilterPreset,
    onFilterChange: (PostFilterPreset) -> Unit,
    audioTrackName: String,
    onAudioTrackChange: (String) -> Unit,
    isOriginalAudioMuted: Boolean,
    onMuteOriginalAudioChange: (Boolean) -> Unit,
    captionText: String,
    onCaptionTextChange: (String) -> Unit,
    isPortraitAspect: Boolean,
    onToggleAspectRatio: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCloseEditor: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeClip = clips.getOrNull(activeClipIndex) ?: clips.firstOrNull()

    var isPlaying by remember(activeClip?.id) { mutableStateOf(activeClip?.isVideo == true) }
    var playheadMs by remember(activeClip?.id) { mutableLongStateOf(activeClip?.trimStartMs ?: 0L) }
    var seekRequestVersion by remember { mutableIntStateOf(0) }
    var activeToolTab by remember { mutableStateOf<PostToolTab?>(null) }
    var showAddClipMenu by remember { mutableStateOf(false) }

    // Voiceover recording state
    var isRecordingVoice by remember { mutableStateOf(false) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceFile by remember { mutableStateOf<File?>(null) }

    val startVoiceRecording: () -> Unit = {
        runCatching {
            val out = File(context.cacheDir, "lyvel_voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(out.absolutePath)
                prepare()
                start()
            }
            voiceFile = out
            mediaRecorder = recorder
            isRecordingVoice = true
        }.onFailure {
            Toast.makeText(context, "Microphone unavailable on this device", Toast.LENGTH_SHORT).show()
            isRecordingVoice = false
        }
    }

    val stopVoiceRecording: () -> Unit = {
        runCatching {
            mediaRecorder?.stop()
            mediaRecorder?.release()
        }
        mediaRecorder = null
        isRecordingVoice = false
        val recorded = voiceFile
        if (recorded != null && recorded.exists() && recorded.length() > 0L) {
            onAudioTrackChange("Voiceover (${recorded.name.takeLast(8)})")
            Toast.makeText(context, "Voiceover attached!", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaRecorder?.stop()
                mediaRecorder?.release()
            }
            mediaRecorder = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            Toast.makeText(context, "Microphone permission is needed to record voiceover.", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.take(28)?.ifBlank { "Custom Audio" } ?: "Custom Audio"
            onAudioTrackChange(fileName)
            Toast.makeText(context, "Audio added: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    val clipDurationMs = (activeClip?.durationMs ?: 5_000L).coerceAtLeast(1_000L)
    val clipTrimStart = (activeClip?.trimStartMs ?: 0L).coerceIn(0L, clipDurationMs)
    val clipTrimEnd = (activeClip?.trimEndMs?.takeIf { it > clipTrimStart } ?: clipDurationMs)
        .coerceIn((clipTrimStart + MIN_CLIP_DURATION_MS).coerceAtMost(clipDurationMs), clipDurationMs)
    val trimmedLengthMs = (clipTrimEnd - clipTrimStart).coerceAtLeast(0L)
    val isVideoTooLong = activeClip?.isVideo == true && trimmedLengthMs > MAX_VIDEO_DURATION_MS

    // Keep playhead within [clipTrimStart, clipTrimEnd] when trim bounds move
    LaunchedEffect(clipTrimStart, clipTrimEnd) {
        if (playheadMs < clipTrimStart || playheadMs > clipTrimEnd) {
            playheadMs = clipTrimStart
            seekRequestVersion++
        }
    }

    // Advance playhead for photo preview playback
    LaunchedEffect(activeClip?.id, activeClip?.isVideo, isPlaying, clipTrimStart, clipTrimEnd) {
        if (activeClip != null && !activeClip.isVideo && isPlaying) {
            while (isActive) {
                delay(60L)
                val next = playheadMs + 60L
                playheadMs = if (next >= clipTrimEnd) clipTrimStart else next
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10))
            .navigationBarsPadding()
            .testTag("create_post_editor")
    ) {
        // 1. TOP BAR: Left back/down arrow, Center aspect toggle, Right round red Next arrow button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onCloseEditor,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("editor_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Close editor",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Surface(
                color = Color(0xFF1B1D2C),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onToggleAspectRatio() }
                    .testTag("editor_aspect_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AspectRatio,
                        contentDescription = "Toggle aspect ratio",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isPortraitAspect) "9:16" else "16:9",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isVideoTooLong) Color(0xFF6B7280) else LyvelSunsetCoral)
                    .clickable {
                        if (isVideoTooLong) {
                            Toast.makeText(
                                context,
                                "Video too long, please trim to 60s",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            onNextStep()
                        }
                    }
                    .testTag("editor_next_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 2. PREVIEW (Middle)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetAspect = if (isPortraitAspect) 9f / 16f else 16f / 9f
            val availableRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetAspect
            val previewModifier = if (availableRatio > targetAspect) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(targetAspect)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(targetAspect)
            }

            Box(
                modifier = previewModifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .testTag("editor_preview_box"),
                contentAlignment = Alignment.Center
            ) {
                if (activeClip == null) {
                    Text(
                        text = "No media selected",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                } else if (activeClip.isVideo) {
                    CreatePostTimelineVideoPlayer(
                        videoUrl = activeClip.uri,
                        isPlaying = isPlaying,
                        isMuted = isOriginalAudioMuted,
                        trimStartMs = clipTrimStart,
                        trimEndMs = clipTrimEnd,
                        seekToMs = playheadMs,
                        seekVersion = seekRequestVersion,
                        onPositionChanged = { posMs -> playheadMs = posMs },
                        onTogglePlay = { isPlaying = !isPlaying },
                        filterTint = filterTintOverlayColor(selectedFilter),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = activeClip.uri,
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = selectedFilter.toColorFilter(),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = activeClip.rotationDegrees.toFloat()
                            }
                    )
                }

                // Text overlay preview
                if (overlayText.isNotBlank()) {
                    val bgOverride = if (textBgPreset != TextBackgroundPreset.NONE) {
                        textBgPreset.baseColor.copy(alpha = 0.88f)
                    } else {
                        Color.Black.copy(alpha = 0.55f)
                    }
                    Text(
                        text = overlayText,
                        color = textBgPreset.forcedTextColor ?: Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontPreset.fontFamily,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 16.dp)
                            .lyvelTextBackground(overrideColor = bgOverride)
                            .testTag("editor_text_overlay_preview")
                    )
                }

                // Sticker overlay preview
                if (selectedSticker.isNotBlank()) {
                    Text(
                        text = selectedSticker,
                        fontSize = 36.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .testTag("editor_sticker_preview")
                    )
                }

                // Filter / Audio chips inside preview corners
                if (selectedFilter != PostFilterPreset.NORMAL) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = selectedFilter.label,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (audioTrackName.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = LyvelSunsetCoral, modifier = Modifier.size(12.dp))
                            Text(
                                text = audioTrackName,
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Video > 60s Warning Banner
        if (isVideoTooLong) {
            Surface(
                color = Color(0xFFDC2626).copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("video_too_long_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                    Text(
                        text = "Video too long, please trim to 60s",
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Controls below preview: Play/Pause, 00:03 / 00:15, Undo & Redo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("editor_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                val currentRelMs = (playheadMs - clipTrimStart).coerceIn(0L, trimmedLengthMs)
                Text(
                    text = "${formatMmSs(currentRelMs)} / ${formatMmSs(trimmedLengthMs)}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("editor_time_display")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 3. TIMELINE (Ruler + Horizontally Scrollable Clip Frames + Trim Handles + White Playhead + "+" Button)
        EditorTimelineSection(
            clips = clips,
            activeClipIndex = activeClipIndex,
            playheadMs = playheadMs,
            onSelectClip = onSelectClip,
            onSeek = { targetMs ->
                playheadMs = targetMs.coerceIn(clipTrimStart, clipTrimEnd)
                seekRequestVersion++
            },
            onTrimChange = { newStart, newEnd, commitSnapshot ->
                onUpdateActiveClipTrim(newStart, newEnd, commitSnapshot)
            },
            onAddMoreClick = { showAddClipMenu = true }
        )

        // Two Tracks Below Timeline: Track 1 (+ Add audio) & Track 2 (+ Add text)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimelineTrackRow(
                icon = Icons.Default.MusicNote,
                label = if (audioTrackName.isBlank()) "+ Add audio" else audioTrackName,
                hasValue = audioTrackName.isNotBlank(),
                onClick = { activeToolTab = PostToolTab.AUDIO },
                onClear = { onAudioTrackChange("") },
                modifier = Modifier.testTag("track_add_audio")
            )
            TimelineTrackRow(
                icon = Icons.Default.Title,
                label = if (overlayText.isBlank()) "+ Add text" else overlayText,
                hasValue = overlayText.isNotBlank(),
                onClick = { activeToolTab = PostToolTab.TEXT },
                onClear = { onOverlayTextChange("") },
                modifier = Modifier.testTag("track_add_text")
            )
        }

        // Active Tool Inline Panel (Step 2)
        if (activeToolTab != null) {
            EditorToolPanel(
                tab = activeToolTab!!,
                activeClip = activeClip,
                overlayText = overlayText,
                onOverlayTextChange = onOverlayTextChange,
                fontPreset = fontPreset,
                onFontPresetChange = onFontPresetChange,
                textBgPreset = textBgPreset,
                onTextBgPresetChange = onTextBgPresetChange,
                selectedSticker = selectedSticker,
                onStickerChange = onStickerChange,
                selectedFilter = selectedFilter,
                onFilterChange = onFilterChange,
                audioTrackName = audioTrackName,
                onPickAudio = { audioPickerLauncher.launch("audio/*") },
                onClearAudio = { onAudioTrackChange("") },
                isOriginalAudioMuted = isOriginalAudioMuted,
                onToggleMuteOriginal = { onMuteOriginalAudioChange(!isOriginalAudioMuted) },
                isRecordingVoice = isRecordingVoice,
                onToggleVoiceRecord = {
                    if (isRecordingVoice) {
                        stopVoiceRecording()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startVoiceRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                captionText = captionText,
                onCaptionTextChange = onCaptionTextChange,
                onRotatePhoto = onRotateActivePhoto,
                onClosePanel = { activeToolTab = null }
            )
        }

        // 4. BOTTOM TOOL ROW (Audio, Text, Voice, Captions, Sticker, Filters)
        Surface(
            color = Color(0xFF13141F),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_bottom_tool_row")
            ) {
                items(PostToolTab.entries) { tab ->
                    val selected = activeToolTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .widthIn(min = 60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) LyvelSunsetCoral.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable {
                                activeToolTab = if (selected) null else tab
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("tool_tab_${tab.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) LyvelSunsetCoral else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tab.label,
                            color = if (selected) LyvelSunsetCoral else Color(0xFFD1D5DB),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showAddClipMenu) {
        AlertDialog(
            onDismissRequest = { showAddClipMenu = false },
            containerColor = Color(0xFF1B1D2C),
            title = { Text("Add Clip to Timeline", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showAddClipMenu = false
                            onAddClipPickPhoto()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = LyvelSunsetCoral)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Photo from Gallery", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showAddClipMenu = false
                            onAddClipPickVideo()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = LyvelSunsetCoral)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Video from Gallery", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showAddClipMenu = false
                            onAddClipCamera()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = LyvelSunsetCoral)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Capture Photo or Video", color = Color.White)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddClipMenu = false }) {
                    Text("Cancel", color = LyvelSunsetCoral)
                }
            }
        )
    }
}

@Composable
private fun EditorTimelineSection(
    clips: List<PostClipItem>,
    activeClipIndex: Int,
    playheadMs: Long,
    onSelectClip: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onTrimChange: (Long, Long, Boolean) -> Unit,
    onAddMoreClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val pxPerSecond = with(density) { 46.dp.toPx() }
    val dpPerSecond = 46.dp

    val activeClip = clips.getOrNull(activeClipIndex) ?: clips.firstOrNull()
    val durationMs = (activeClip?.durationMs ?: 5_000L).coerceAtLeast(1_000L)
    val totalSeconds = ((durationMs + 999L) / 1000L).toInt().coerceAtLeast(5)
    val clipWidthDp = dpPerSecond * (durationMs / 1000f).coerceAtLeast(2f)

    // Extract frame thumbnails for video clips in background
    val frames by produceState<List<Bitmap>>(initialValue = emptyList(), key1 = activeClip?.uri, key2 = activeClip?.isVideo, key3 = durationMs) {
        if (activeClip != null && activeClip.isVideo) {
            value = extractVideoThumbnails(context, activeClip.uri, durationMs, frameCount = 8)
        } else {
            value = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("editor_timeline")
    ) {
        // Clip selector pills if user added multiple clips
        if (clips.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                items(clips.size) { index ->
                    val c = clips[index]
                    val selected = index == activeClipIndex
                    Surface(
                        color = if (selected) LyvelSunsetCoral else Color(0xFF1B1D2C),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectClip(index) }
                    ) {
                        Text(
                            text = if (c.isVideo) "Clip ${index + 1}" else "Photo ${index + 1}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
            ) {
                Column {
                    // Time Ruler (00:00, 00:01, 00:02...)
                    Row(
                        modifier = Modifier.padding(bottom = 4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        for (sec in 0..totalSeconds) {
                            Box(modifier = Modifier.width(dpPerSecond)) {
                                Text(
                                    text = formatMmSs(sec * 1000L),
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // Clip Frames + Trim Handles + White Vertical Playhead
                    if (activeClip != null) {
                        val trimStart = activeClip.trimStartMs.coerceIn(0L, durationMs)
                        val trimEnd = activeClip.trimEndMs.coerceIn((trimStart + MIN_CLIP_DURATION_MS).coerceAtMost(durationMs), durationMs)
                        val startOffsetDp = dpPerSecond * (trimStart / 1000f)
                        val trimmedWidthDp = (dpPerSecond * ((trimEnd - trimStart) / 1000f)).coerceAtLeast(36.dp)
                        val playheadOffsetDp = dpPerSecond * (playheadMs.coerceIn(0L, durationMs) / 1000f)

                        var currentStartMs by remember(activeClip.id, trimStart) { mutableLongStateOf(trimStart) }
                        var currentEndMs by remember(activeClip.id, trimEnd) { mutableLongStateOf(trimEnd) }

                        Box(
                            modifier = Modifier
                                .width(clipWidthDp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B1D2C))
                                .pointerInput(activeClip.id, durationMs) {
                                    detectTapGestures { offset ->
                                        val tappedMs = ((offset.x / pxPerSecond) * 1000f)
                                            .roundToLong()
                                            .coerceIn(0L, durationMs)
                                        onSeek(tappedMs)
                                    }
                                }
                        ) {
                            // Filmstrip frames or photo thumbnails
                            Row(modifier = Modifier.fillMaxSize()) {
                                val tileCount = if (frames.isNotEmpty()) frames.size else 6
                                for (i in 0 until tileCount) {
                                    if (activeClip.isVideo) {
                                        val bmp = frames.getOrNull(i)
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .background(Color(0xFF24273A))
                                                    .border(0.5.dp, Color(0xFF2C2F45)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Movie,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.25f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        AsyncImage(
                                            model = activeClip.uri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }

                            // Dimmed trimmed-out areas
                            if (startOffsetDp > 0.dp) {
                                Box(
                                    modifier = Modifier
                                        .width(startOffsetDp)
                                        .fillMaxHeight()
                                        .background(Color.Black.copy(alpha = 0.65f))
                                )
                            }
                            val endOffsetDp = startOffsetDp + trimmedWidthDp
                            if (clipWidthDp > endOffsetDp) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = endOffsetDp)
                                        .width(clipWidthDp - endOffsetDp)
                                        .fillMaxHeight()
                                        .background(Color.Black.copy(alpha = 0.65f))
                                )
                            }

                            // Active trimmed border box
                            Box(
                                modifier = Modifier
                                    .offset(x = startOffsetDp)
                                    .width(trimmedWidthDp)
                                    .fillMaxHeight()
                                    .border(2.dp, LyvelSunsetCoral, RoundedCornerShape(6.dp))
                            )

                            // Left trim handle
                            Box(
                                modifier = Modifier
                                    .offset(x = (startOffsetDp - 4.dp).coerceAtLeast(0.dp))
                                    .width(18.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                                    .background(LyvelSunsetCoral)
                                    .pointerInput(activeClip.id, durationMs) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = { onTrimChange(currentStartMs, currentEndMs, true) }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val deltaMs = ((dragAmount / pxPerSecond) * 1000f).roundToLong()
                                            val maxStart = (currentEndMs - MIN_CLIP_DURATION_MS).coerceAtLeast(0L)
                                            currentStartMs = (currentStartMs + deltaMs).coerceIn(0L, maxStart)
                                            onTrimChange(currentStartMs, currentEndMs, false)
                                        }
                                    }
                                    .testTag("trim_handle_left"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }

                            // Right trim handle
                            Box(
                                modifier = Modifier
                                    .offset(x = (endOffsetDp - 14.dp).coerceIn(18.dp, (clipWidthDp - 18.dp).coerceAtLeast(18.dp)))
                                    .width(18.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                    .background(LyvelSunsetCoral)
                                    .pointerInput(activeClip.id, durationMs) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = { onTrimChange(currentStartMs, currentEndMs, true) }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val deltaMs = ((dragAmount / pxPerSecond) * 1000f).roundToLong()
                                            val minEnd = (currentStartMs + MIN_CLIP_DURATION_MS).coerceAtMost(durationMs)
                                            currentEndMs = (currentEndMs + deltaMs).coerceIn(minEnd, durationMs)
                                            onTrimChange(currentStartMs, currentEndMs, false)
                                        }
                                    }
                                    .testTag("trim_handle_right"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }

                            // White vertical playhead line
                            Column(
                                modifier = Modifier
                                    .offset(x = (playheadOffsetDp - 4.dp).coerceAtLeast(0.dp))
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .weight(1f)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // "+" button at end of timeline to add more clips
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .size(44.dp, 54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1B1D2C))
                    .border(1.dp, Color(0xFF2C2F45), RoundedCornerShape(10.dp))
                    .clickable { onAddMoreClick() }
                    .testTag("timeline_add_clip_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add more clips",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    icon: ImageVector,
    label: String,
    hasValue: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF1B1D2C),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (hasValue) LyvelSunsetCoral else Color(0xFF9CA3AF),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    color = if (hasValue) Color.White else Color(0xFFD1D5DB),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasValue) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorToolPanel(
    tab: PostToolTab,
    activeClip: PostClipItem?,
    overlayText: String,
    onOverlayTextChange: (String) -> Unit,
    fontPreset: LyvelFontPreset,
    onFontPresetChange: (LyvelFontPreset) -> Unit,
    textBgPreset: TextBackgroundPreset,
    onTextBgPresetChange: (TextBackgroundPreset) -> Unit,
    selectedSticker: String,
    onStickerChange: (String) -> Unit,
    selectedFilter: PostFilterPreset,
    onFilterChange: (PostFilterPreset) -> Unit,
    audioTrackName: String,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit,
    isOriginalAudioMuted: Boolean,
    onToggleMuteOriginal: () -> Unit,
    isRecordingVoice: Boolean,
    onToggleVoiceRecord: () -> Unit,
    captionText: String,
    onCaptionTextChange: (String) -> Unit,
    onRotatePhoto: () -> Unit,
    onClosePanel: () -> Unit
) {
    Surface(
        color = Color(0xFF1B1D2C),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("editor_tool_panel_${tab.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tab.label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClosePanel, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("Done", color = LyvelSunsetCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            when (tab) {
                PostToolTab.AUDIO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPickAudio,
                            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Audio File", fontSize = 12.sp, color = Color.White)
                        }
                        if (activeClip?.isVideo == true) {
                            OutlinedButton(
                                onClick = onToggleMuteOriginal,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (isOriginalAudioMuted) "Unmute Video" else "Mute Video",
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }
                        if (audioTrackName.isNotBlank()) {
                            IconButton(onClick = onClearAudio) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove audio", tint = Color(0xFFFCA5A5))
                            }
                        }
                    }
                }
                PostToolTab.TEXT -> {
                    OutlinedTextField(
                        value = overlayText,
                        onValueChange = onOverlayTextChange,
                        placeholder = { Text("Type text overlay...", fontSize = 13.sp) },
                        textStyle = LocalTextStyle.current.copy(fontFamily = fontPreset.fontFamily, color = Color.White),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_overlay_text_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LyvelFontPreset.entries) { preset ->
                            FilterChip(
                                selected = fontPreset == preset,
                                onClick = { onFontPresetChange(preset) },
                                label = { Text(preset.label, fontSize = 11.sp, fontFamily = preset.fontFamily) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TextBackgroundPreset.entries) { bg ->
                            FilterChip(
                                selected = textBgPreset == bg,
                                onClick = { onTextBgPresetChange(bg) },
                                label = { Text(bg.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                PostToolTab.VOICE -> {
                    Button(
                        onClick = onToggleVoiceRecord,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecordingVoice) Color(0xFFDC2626) else LyvelSunsetCoral
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRecordingVoice) "Stop Voiceover Recording" else "Record Voiceover",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                PostToolTab.CAPTIONS -> {
                    OutlinedTextField(
                        value = captionText,
                        onValueChange = onCaptionTextChange,
                        placeholder = { Text("Add captions or post text...", fontSize = 13.sp) },
                        maxLines = 2,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                PostToolTab.STICKER -> {
                    val stickers = listOf("", "✨", "🔥", "🇰🇪", "❤️", "🌊", "🎶", "📍", "☀️")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(stickers) { s ->
                            val isSelected = selectedSticker == s
                            Surface(
                                color = if (isSelected) LyvelSunsetCoral.copy(alpha = 0.25f) else Color(0xFF24273A),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onStickerChange(s) }
                            ) {
                                Text(
                                    text = if (s.isEmpty()) "None" else s,
                                    fontSize = if (s.isEmpty()) 12.sp else 20.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                PostToolTab.FILTERS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(PostFilterPreset.entries) { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { onFilterChange(filter) },
                                    label = { Text(filter.label, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                                )
                            }
                        }
                        if (activeClip?.isVideo == false) {
                            IconButton(
                                onClick = onRotatePhoto,
                                modifier = Modifier.testTag("rotate_photo_button")
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90°", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostDetailsView(
    clips: List<PostClipItem>,
    activeClipIndex: Int,
    selectedFilter: PostFilterPreset,
    overlayText: String,
    audioTrackName: String,
    fontPreset: LyvelFontPreset,
    textBgPreset: TextBackgroundPreset,
    captionText: String,
    onCaptionChange: (String) -> Unit,
    locationText: String,
    onLocationChange: (String) -> Unit,
    hashtagsText: String,
    onHashtagsChange: (String) -> Unit,
    selectedLearnCategory: String?,
    onLearnCategoryChange: (String?) -> Unit,
    isUnder18: Boolean,
    isAgeRestricted: Boolean,
    onAgeRestrictedChange: (Boolean) -> Unit,
    isUploading: Boolean,
    uploadBanner: @Composable () -> Unit,
    onBack: () -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeClip = clips.getOrNull(activeClipIndex) ?: clips.firstOrNull()
    val learnOptions = listOf(
        null to "None (Regular Post)",
        "school" to "School",
        "business" to "Business",
        "farming" to "Farming",
        "tech" to "Tech"
    )
    var topicExpanded by remember { mutableStateOf(false) }
    val selectedTopicLabel = learnOptions.firstOrNull { it.first == selectedLearnCategory }?.second ?: "None (Regular Post)"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10))
            .imePadding()
            .navigationBarsPadding()
            .testTag("create_post_details")
    ) {
        // Details Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { if (!isUploading) onBack() },
                enabled = !isUploading,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("details_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to editor",
                    tint = Color.White
                )
            }
            Text(
                text = "New Post",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Small Preview Card on Top
            Surface(
                color = Color(0xFF13141F),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeClip != null && activeClip.uri.isNotBlank()) {
                            AsyncImage(
                                model = activeClip.uri,
                                contentDescription = "Post preview",
                                contentScale = ContentScale.Crop,
                                colorFilter = selectedFilter.toColorFilter(),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (!activeClip.isVideo) rotationZ = activeClip.rotationDegrees.toFloat()
                                    }
                            )
                            if (activeClip.isVideo) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(listOf(LyvelSunsetCoral, Color(0xFF9D4EDD)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.TextFields, contentDescription = null, tint = Color.White)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val trimmedLen = if (activeClip != null) {
                            (activeClip.trimEndMs - activeClip.trimStartMs).coerceAtLeast(1000L)
                        } else 0L
                        Text(
                            text = when {
                                activeClip == null -> "Styled Text Post"
                                activeClip.isVideo -> "Video • ${formatMmSs(trimmedLen)}"
                                else -> "Photo"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (selectedFilter != PostFilterPreset.NORMAL) {
                            Text("Filter: ${selectedFilter.label}", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                        }
                        if (overlayText.isNotBlank()) {
                            Text("Text: $overlayText", color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (audioTrackName.isNotBlank()) {
                            Text("Audio: $audioTrackName", color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            uploadBanner()

            // Caption
            OutlinedTextField(
                value = captionText,
                onValueChange = onCaptionChange,
                enabled = !isUploading,
                label = { Text("Caption") },
                placeholder = { Text("Write a caption...") },
                textStyle = LocalTextStyle.current.copy(fontFamily = fontPreset.fontFamily),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            // Add Location (Optional)
            OutlinedTextField(
                value = locationText,
                onValueChange = onLocationChange,
                enabled = !isUploading,
                label = { Text("Add Location (Optional)") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_location_input")
            )

            // Hashtags (Optional)
            OutlinedTextField(
                value = hashtagsText,
                onValueChange = onHashtagsChange,
                enabled = !isUploading,
                label = { Text("Hashtags (Optional)") },
                placeholder = { Text("e.g. #lyvel #kenya") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_hashtags_input")
            )

            // LYVEL School Topic (Optional Dropdown)
            ExposedDropdownMenuBox(
                expanded = topicExpanded,
                onExpandedChange = { if (!isUploading) topicExpanded = !topicExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedTopicLabel,
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isUploading,
                    label = { Text("LYVEL School Topic (Optional)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = topicExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("learn_topic_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = topicExpanded,
                    onDismissRequest = { topicExpanded = false }
                ) {
                    learnOptions.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                onLearnCategoryChange(key)
                                topicExpanded = false
                            }
                        )
                    }
                }
            }

            if (!isUnder18) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "18+ Age Restricted",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Hide from Under-18 Youth Safe accounts",
                            fontSize = 12.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                    Switch(
                        checked = isAgeRestricted,
                        onCheckedChange = onAgeRestrictedChange,
                        modifier = Modifier.testTag("age_restricted_switch")
                    )
                }
            }
        }

        // Red full-width Publish button at bottom
        Surface(
            color = Color(0xFF13141F),
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onPublish,
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("publish_post_button")
                ) {
                    Text(
                        text = if (isUploading) "Publishing..." else "Publish",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CreatePostTimelineVideoPlayer(
    videoUrl: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    trimStartMs: Long,
    trimEndMs: Long,
    seekToMs: Long,
    seekVersion: Int,
    onPositionChanged: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    filterTint: Color?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val optimizedUrl = remember(videoUrl) {
        MediaUploadHelper.optimizeCloudinaryVideoUrl(videoUrl, maxResolution = 720)
    }

    val exoPlayer = remember(optimizedUrl) {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(optimizedUrl)))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = if (isMuted) 0f else 1f
                playWhenReady = isPlaying
                prepare()
            }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        exoPlayer.playWhenReady = isPlaying
        if (isPlaying) exoPlayer.play() else exoPlayer.pause()
    }

    LaunchedEffect(exoPlayer, seekVersion) {
        if (seekVersion > 0) {
            exoPlayer.seekTo(seekToMs.coerceAtLeast(0L))
        }
    }

    // Track current playhead and loop cleanly inside [trimStartMs, trimEndMs]
    LaunchedEffect(exoPlayer, isPlaying, trimStartMs, trimEndMs) {
        while (isActive) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (isPlaying && trimEndMs > trimStartMs && pos >= trimEndMs) {
                exoPlayer.seekTo(trimStartMs)
                onPositionChanged(trimStartMs)
            } else if (isPlaying) {
                onPositionChanged(pos.coerceIn(trimStartMs, trimEndMs.coerceAtLeast(trimStartMs)))
            }
            delay(80L)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Prevent player crash on corrupt or cancelled stream
            }
        }
        exoPlayer.addListener(listener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .clickable { onTogglePlay() }
    ) {
        AndroidView(
            factory = { ctx ->
                (android.view.LayoutInflater.from(ctx).inflate(R.layout.lyvel_player_view, null) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                    controllerAutoShow = false
                    hideController()
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                view.useController = false
                view.hideController()
            },
            onRelease = { view -> view.player = null },
            modifier = Modifier.fillMaxSize()
        )
        if (filterTint != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(filterTint)
            )
        }
    }
}

private fun filterTintOverlayColor(preset: PostFilterPreset): Color? {
    return when (preset) {
        PostFilterPreset.NORMAL -> null
        PostFilterPreset.WARM -> Color(0x28F59E0B)
        PostFilterPreset.COOL -> Color(0x283B82F6)
        PostFilterPreset.VIVID -> Color(0x1EE94057)
        PostFilterPreset.BW -> Color(0x551F2937)
        PostFilterPreset.VINTAGE -> Color(0x3092400E)
        PostFilterPreset.GOLDEN -> Color(0x2EEAB308)
    }
}

private suspend fun extractVideoThumbnails(
    context: Context,
    uriString: String,
    durationMs: Long,
    frameCount: Int
): List<Bitmap> = withContext(Dispatchers.IO) {
    if (uriString.isBlank() || durationMs <= 0L || frameCount <= 0) return@withContext emptyList()
    val retriever = MediaMetadataRetriever()
    val bitmaps = mutableListOf<Bitmap>()
    try {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "content" || uri.scheme == "file") {
            retriever.setDataSource(context, uri)
        } else {
            retriever.setDataSource(uriString, emptyMap())
        }
        val stepUs = ((durationMs * 1000L) / frameCount).coerceAtLeast(100_000L)
        for (i in 0 until frameCount) {
            val timeUs = (i * stepUs).coerceAtLeast(0L)
            val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (raw != null) {
                val scaled = Bitmap.createScaledBitmap(raw, 96, 128, true)
                if (scaled != raw) raw.recycle()
                bitmaps.add(scaled)
            }
        }
    } catch (_: Exception) {
        // Fallback to icon tiles if codec/URI unavailable
    } finally {
        runCatching { retriever.release() }
    }
    bitmaps
}

fun formatMmSs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
