package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private const val CAMERA_TAG = "LyvelCameraMic"

object LyvelMediaPermissions {
    val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO
    )

    fun hasCameraPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasMicPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCameraAndMicPermissions(context: Context): Boolean {
        return hasCameraPermission(context) && hasMicPermission(context)
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

class CameraMicPermissionState(
    cameraGranted: Boolean,
    micGranted: Boolean,
    hasRequestedOnce: Boolean,
    private val launchRequest: () -> Unit,
    private val openSettingsAction: () -> Unit
) {
    var cameraGranted by mutableStateOf(cameraGranted)
        internal set
    var micGranted by mutableStateOf(micGranted)
        internal set
    var hasRequestedOnce by mutableStateOf(hasRequestedOnce)
        internal set

    val allGranted: Boolean
        get() = cameraGranted && micGranted

    fun requestPermissions() {
        launchRequest()
    }

    fun openSettings() {
        openSettingsAction()
    }
}

@Composable
fun rememberCameraAndMicPermissionState(
    autoRequestOnFirstComposition: Boolean = true
): CameraMicPermissionState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    lateinit var stateHolder: CameraMicPermissionState
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        stateHolder.cameraGranted = results[Manifest.permission.CAMERA]
            ?: LyvelMediaPermissions.hasCameraPermission(context)
        stateHolder.micGranted = results[Manifest.permission.RECORD_AUDIO]
            ?: LyvelMediaPermissions.hasMicPermission(context)
        stateHolder.hasRequestedOnce = true
    }

    stateHolder = remember(context) {
        CameraMicPermissionState(
            cameraGranted = LyvelMediaPermissions.hasCameraPermission(context),
            micGranted = LyvelMediaPermissions.hasMicPermission(context),
            hasRequestedOnce = false,
            launchRequest = {
                launcher.launch(LyvelMediaPermissions.REQUIRED_PERMISSIONS)
            },
            openSettingsAction = {
                LyvelMediaPermissions.openAppSettings(context)
            }
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                stateHolder.cameraGranted = LyvelMediaPermissions.hasCameraPermission(context)
                stateHolder.micGranted = LyvelMediaPermissions.hasMicPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(autoRequestOnFirstComposition) {
        if (autoRequestOnFirstComposition && !stateHolder.allGranted) {
            stateHolder.requestPermissions()
        }
    }

    return stateHolder
}

@Composable
fun CameraMicPermissionDeniedOverlay(
    permissionState: CameraMicPermissionState,
    featureName: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val missingItems = buildList {
        if (!permissionState.cameraGranted) add("Camera")
        if (!permissionState.micGranted) add("Microphone")
    }.joinToString(" & ").ifBlank { "Camera & Microphone" }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1018))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("camera_mic_permission_denied_overlay")
    ) {
        if (onDismiss != null) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LyvelSunsetCoral.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (!permissionState.cameraGranted) Icons.Default.PhotoCamera else Icons.Default.Mic,
                    contentDescription = null,
                    tint = LyvelSunsetCoral,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "$missingItems Permission Required",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Lyvel needs $missingItems access so your preview, audio, and recording work for $featureName. If you denied permission, tap Open Settings to enable it.",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Button(
                onClick = { permissionState.requestPermissions() },
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("grant_camera_mic_button")
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Allow Camera & Mic", color = Color.White, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { permissionState.openSettings() },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_app_settings_button")
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open App Settings", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Live CameraX preview + optional real-time microphone audio monitor for Live broadcasting.
 */
@SuppressLint("MissingPermission")
@Composable
fun LiveCameraPreview(
    useFrontCamera: Boolean,
    micGranted: Boolean,
    isMicMuted: Boolean,
    onMicLevelChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraError by remember { mutableStateOf<String?>(null) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    // Bind CameraX Preview lifecycle-safely
    DisposableEffect(lifecycleOwner, useFrontCamera, previewView) {
        var boundProvider: ProcessCameraProvider? = null
        var cancelled = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                if (cancelled) return@addListener
                try {
                    val provider = providerFuture.get()
                    boundProvider = provider
                    val preferredSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val fallbackSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    val selector = when {
                        provider.hasCamera(preferredSelector) -> preferredSelector
                        provider.hasCamera(fallbackSelector) -> fallbackSelector
                        else -> throw IllegalStateException("No camera hardware found on this device.")
                    }

                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                    cameraError = null
                } catch (e: Exception) {
                    Log.w(CAMERA_TAG, "LiveCameraPreview bind error: ${e.message}", e)
                    cameraError = e.localizedMessage ?: "Unable to start camera preview"
                }
            },
            ContextCompat.getMainExecutor(context)
        )

        onDispose {
            cancelled = true
            runCatching { boundProvider?.unbindAll() }
        }
    }

    // Real hardware AudioRecord monitor so microphone input stays active & measurable during Live
    LaunchedEffect(micGranted, isMicMuted) {
        if (!micGranted || isMicMuted) {
            onMicLevelChanged(0f)
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 16_000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var audioRecord: AudioRecord? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer
                )
                if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord.startRecording()
                    val buffer = ShortArray(minBuffer / 2)
                    while (isActive) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var peak = 0
                            for (i in 0 until read) {
                                val sample = abs(buffer[i].toInt())
                                if (sample > peak) peak = sample
                            }
                            val normalized = (peak / 18_000f).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) {
                                onMicLevelChanged(normalized)
                            }
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.w(CAMERA_TAG, "Microphone permission missing for AudioRecord: ${e.message}")
            } catch (e: Exception) {
                Log.w(CAMERA_TAG, "AudioRecord monitor failed: ${e.message}")
            } finally {
                runCatching { audioRecord?.stop() }
                runCatching { audioRecord?.release() }
                withContext(Dispatchers.Main) {
                    onMicLevelChanged(0f)
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("live_camera_preview")
        )
        if (cameraError != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = cameraError!!,
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

/**
 * Fullscreen CameraX Photo + Video (with Microphone) capture modal for Posts, Stories, Short Videos, and Chat.
 */
@SuppressLint("MissingPermission")
@Composable
fun CameraCaptureModal(
    featureName: String,
    initialVideoMode: Boolean = false,
    allowPhoto: Boolean = true,
    allowVideo: Boolean = true,
    onMediaCaptured: (uriString: String, isVideo: Boolean) -> Unit,
    onClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CameraCaptureModalContent(
            featureName = featureName,
            initialVideoMode = initialVideoMode,
            allowPhoto = allowPhoto,
            allowVideo = allowVideo,
            onMediaCaptured = onMediaCaptured,
            onClose = onClose
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun CameraCaptureModalContent(
    featureName: String,
    initialVideoMode: Boolean,
    allowPhoto: Boolean,
    allowVideo: Boolean,
    onMediaCaptured: (uriString: String, isVideo: Boolean) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionState = rememberCameraAndMicPermissionState(autoRequestOnFirstComposition = true)

    BackHandler {
        onClose()
    }

    if (!permissionState.allGranted) {
        CameraMicPermissionDeniedOverlay(
            permissionState = permissionState,
            featureName = featureName,
            onDismiss = onClose
        )
        return
    }

    var isVideoMode by remember(initialVideoMode, allowPhoto, allowVideo) {
        mutableStateOf(
            when {
                !allowPhoto -> true
                !allowVideo -> false
                else -> initialVideoMode
            }
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var micAmplitude by remember { mutableFloatStateOf(0f) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var discardedOnClose by remember { mutableStateOf(false) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            discardedOnClose = true
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera, previewView) {
        var boundProvider: ProcessCameraProvider? = null
        var cancelled = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                if (cancelled) return@addListener
                try {
                    val provider = providerFuture.get()
                    boundProvider = provider
                    val preferredSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val fallbackSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    val selector = when {
                        provider.hasCamera(preferredSelector) -> preferredSelector
                        provider.hasCamera(fallbackSelector) -> fallbackSelector
                        else -> throw IllegalStateException("No camera hardware available.")
                    }

                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imgCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    val vidCapture = VideoCapture.withOutput(recorder)

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imgCapture,
                        vidCapture
                    )
                    activeCamera = camera
                    imageCapture = imgCapture
                    videoCapture = vidCapture
                    cameraError = null
                } catch (e: Exception) {
                    Log.w(CAMERA_TAG, "CameraCaptureModal bind failed: ${e.message}", e)
                    cameraError = e.localizedMessage ?: "Unable to start camera."
                }
            },
            ContextCompat.getMainExecutor(context)
        )

        onDispose {
            cancelled = true
            runCatching { boundProvider?.unbindAll() }
        }
    }

    LaunchedEffect(activeCamera, flashEnabled) {
        val cam = activeCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(flashEnabled && isVideoMode)
        }
    }

    fun takePhoto() {
        val capture = imageCapture ?: return
        if (isCapturingPhoto || isRecording) return
        isCapturingPhoto = true
        val photoFile = File(context.cacheDir, "lyvel_cam_photo_${System.currentTimeMillis()}.jpg")
        capture.flashMode = if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturingPhoto = false
                    val savedUri = outputFileResults.savedUri ?: Uri.fromFile(photoFile)
                    onMediaCaptured(savedUri.toString(), false)
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturingPhoto = false
                    Toast.makeText(
                        context,
                        exception.localizedMessage ?: "Failed to capture photo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    fun toggleVideoRecording() {
        if (isRecording) {
            runCatching { activeRecording?.stop() }
            return
        }
        val capture = videoCapture ?: return
        val videoFile = File(context.cacheDir, "lyvel_cam_video_${System.currentTimeMillis()}.mp4")
        val fileOutputOptions = FileOutputOptions.Builder(videoFile).build()

        var pendingRecording = capture.output.prepareRecording(context, fileOutputOptions)
        if (LyvelMediaPermissions.hasMicPermission(context)) {
            pendingRecording = pendingRecording.withAudioEnabled()
        }

        recordingSeconds = 0
        micAmplitude = 0f
        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isRecording = true
                }
                is VideoRecordEvent.Status -> {
                    val ns = event.recordingStats.recordedDurationNanos
                    recordingSeconds = (ns / 1_000_000_000L).toInt()
                    val audioStats = event.recordingStats.audioStats
                    if (audioStats.hasAudio()) {
                        micAmplitude = audioStats.audioAmplitude.toFloat().coerceIn(0f, 1f)
                    }
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    micAmplitude = 0f
                    if (discardedOnClose) {
                        videoFile.delete()
                        return@start
                    }
                    if (!event.hasError() || videoFile.length() > 0L) {
                        val savedUri = event.outputResults.outputUri
                            .takeIf { it != Uri.EMPTY } ?: Uri.fromFile(videoFile)
                        onMediaCaptured(savedUri.toString(), true)
                    } else {
                        videoFile.delete()
                        Toast.makeText(
                            context,
                            "Video recording error (${event.error}). Please try again.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("camera_capture_modal")
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("camera_capture_preview")
        )

        if (cameraError != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = cameraError!!,
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    discardedOnClose = true
                    runCatching { activeRecording?.stop() }
                    onClose()
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Camera", tint = Color.White)
            }

            // Recording / Mic Status Pill
            Surface(
                color = if (isRecording) Color.Red.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.55f),
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Microphone active",
                        tint = if (isRecording && micAmplitude > 0.05f) Color.White else LyvelGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isRecording) {
                            val mm = recordingSeconds / 60
                            val ss = recordingSeconds % 60
                            String.format("REC %02d:%02d", mm, ss)
                        } else {
                            featureName
                        },
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = { flashEnabled = !flashEnabled },
                        enabled = !isRecording,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle Flash",
                            tint = if (flashEnabled) Color.Yellow else Color.White
                        )
                    }
                }
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    enabled = !isRecording,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_flip_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Flip Camera",
                        tint = Color.White
                    )
                }
            }
        }

        // Bottom Mode Switcher & Shutter Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (allowPhoto && allowVideo && !isRecording) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !isVideoMode,
                        onClick = { isVideoMode = false },
                        label = { Text("Photo", fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    FilterChip(
                        selected = isVideoMode,
                        onClick = { isVideoMode = true },
                        label = { Text("Video + Mic", fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .clickable(enabled = !isCapturingPhoto) {
                        if (isVideoMode) toggleVideoRecording() else takePhoto()
                    }
                    .testTag("camera_shutter_button")
            ) {
                when {
                    isCapturingPhoto -> {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 3.dp
                        )
                    }
                    isRecording -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Red),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop Recording",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    isVideoMode -> {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.Red)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            Text(
                text = when {
                    isRecording -> "Tap to stop & use video"
                    isVideoMode -> "Tap to record video with microphone"
                    else -> "Tap to take photo"
                },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )
        }
    }
}
