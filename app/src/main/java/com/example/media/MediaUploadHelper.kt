package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val MEDIA_TAG = "LyvelCloudinaryUpload"
private const val CLOUD_NAME = "slja9szp"
private const val UPLOAD_PRESET = "Lyvel_post"

data class CloudinaryMediaResult(val secureUrl: String, val publicId: String)

sealed class UploadProgressState {
    object Idle : UploadProgressState()
    data class Compressing(val progress: Float) : UploadProgressState()
    data class Uploading(val progress: Float) : UploadProgressState()
    object SavingPost : UploadProgressState()
}

object MediaUploadHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun isVideoUri(context: Context, uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val lower = uriString.lowercase()
        if (lower.endsWith(".mp4")) return true
        if (lower.endsWith(".mov")) return true
        if (lower.endsWith(".webm")) return true
        if (lower.endsWith(".mkv")) return true
        if (lower.endsWith(".3gp")) return true
        if (lower.endsWith(".m4v")) return true
        if (lower.contains("/video/")) return true
        val uri = Uri.parse(uriString)
        if (uri.scheme == "content" || uri.scheme == "file") {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null) return mime.startsWith("video/")
        }
        return false
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideoToMp4(context: Context, inputUri: Uri, onProgress: (Float) -> Unit = {}): File {
        val outputFile = File(context.cacheDir, "lyvel_vid_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()
        return try {
            transformVideoWithMedia3(context, inputUri, outputFile, onProgress)
        } catch (e: CancellationException) {
            outputFile.delete()
            throw e
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Media3 fallback: ${e.message}", e)
            outputFile.delete()
            copyUriToCacheFile(context, inputUri, "lyvel_vid_raw_${System.currentTimeMillis()}.mp4").also { onProgress(1f) }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun transformVideoWithMedia3(context: Context, inputUri: Uri, outputFile: File, onProgress: (Float) -> Unit): File = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            val mediaItem = MediaItem.fromUri(inputUri)
            val videoEffects = listOf(Presentation.createForHeight(720))
            val editedMediaItem = EditedMediaItem.Builder(mediaItem).setEffects(Effects(emptyList(), videoEffects)).build()
            var progressRunnable: Runnable? = null
            var transformer: Transformer? = null
            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressRunnable?.let { mainHandler.removeCallbacks(it) }
                    onProgress(1f)
                    if (continuation.isActive) continuation.resume(outputFile)
                }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    progressRunnable?.let { mainHandler.removeCallbacks(it) }
                    if (continuation.isActive) continuation.resumeWithException(exportException)
                }
            }
            transformer = Transformer.Builder(context).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(listener).build()
            transformer.start(editedMediaItem, outputFile.absolutePath)
            val holder = ProgressHolder()
            progressRunnable = object : Runnable {
                override fun run() {
                    val activeTransformer = transformer ?: return
                    val state = activeTransformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED && continuation.isActive) mainHandler.postDelayed(this, 200L)
                }
            }
            mainHandler.post(progressRunnable)
            continuation.invokeOnCancellation {
                progressRunnable?.let { mainHandler.removeCallbacks(it) }
                runCatching { transformer?.cancel() }
                outputFile.delete()
            }
        }
    }

    suspend fun compressImageToJpeg(context: Context, imageUri: Uri, onProgress: (Float) -> Unit = {}): File = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val input = context.contentResolver.openInputStream(imageUri) ?: throw IllegalArgumentException("Cannot open image")
        val bitmap = input.use { BitmapFactory.decodeStream(it) } ?: throw IllegalArgumentException("Cannot decode image")
        onProgress(0.5f)
        val outFile = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out) }
        if (!bitmap.isRecycled) bitmap.recycle()
        onProgress(1f)
        outFile
    }

    fun copyUriToCacheFile(context: Context, uri: Uri, fileName: String): File {
        val outFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        }
        return outFile
    }

    suspend fun uploadVideoToCloudinary(context: Context, localVideoFile: File, folder: String? = null, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadFileToCloudinary(context, localVideoFile, "video", folder, onProgress)
    }

    suspend fun uploadImageToCloudinary(context: Context, localImageFile: File, folder: String? = null, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadFileToCloudinary(context, localImageFile, "image", folder, onProgress)
    }

    private suspend fun uploadFileToCloudinary(context: Context, file: File, resourceType: String, folder: String?, onProgress: (Float) -> Unit): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val mime = if (resourceType == "video") "video/mp4" else "image/jpeg"
        val bodyBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(mime.toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", UPLOAD_PRESET)
        if (!folder.isNullOrBlank()) bodyBuilder.addFormDataPart("folder", folder)
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/$resourceType/upload")
            .post(bodyBuilder.build())
            .build()
        val response = httpClient.newCall(request).execute()
        val responseBody = response.body?.string() ?: ""
        if (!response.isSuccessful) throw IllegalStateException("Cloudinary upload failed: ${response.code} $responseBody")
        onProgress(1f)
        val json = JSONObject(responseBody)
        CloudinaryMediaResult(json.optString("secure_url"), json.optString("public_id"))
    }

    fun optimizeCloudinaryUrl(url: String, maxWidth: Int? = null, width: Int? = null, height: Int? = null, isCropFill: Boolean = false, quality: String = "auto", folder: String? = null): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: width ?: 1080
        val crop = if (isCropFill) "c_fill" else "c_limit"
        val hPart = if (height != null) ",h_$height" else ""
        val transform = "f_auto,q_$quality,w_$w$hPart,$crop"
        return url.replace("/upload/", "/upload/$transform/")
    }

    fun optimizeCloudinaryVideoUrl(url: String, maxWidth: Int? = null, width: Int? = null, height: Int? = null, isCropFill: Boolean = false, quality: String = "auto", folder: String? = null): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: width ?: 720
        val crop = if (isCropFill) "c_fill" else "c_limit"
        val hPart = if (height != null) ",h_$height" else ""
        val transform = "f_auto,q_$quality,w_$w$hPart,$crop"
        return url.replace("/upload/", "/upload/$transform/")
    }
}

fun optimizeCloudinaryUrl(url: String, maxWidth: Int? = null, width: Int? = null, height: Int? = null, isCropFill: Boolean = false, quality: String = "auto", folder: String? = null): String {
    return MediaUploadHelper.optimizeCloudinaryUrl(url, maxWidth, width, height, isCropFill, quality, folder)
}

fun optimizeCloudinaryVideoUrl(url: String, maxWidth: Int? = null, width: Int? = null, height: Int? = null, isCropFill: Boolean = false, quality: String = "auto", folder: String? = null): String {
    return MediaUploadHelper.optimizeCloudinaryVideoUrl(url, maxWidth, width, height, isCropFill, quality, folder)
}

suspend fun compressVideoToMp4(context: Context, inputUri: Uri, onProgress: (Float) -> Unit = {}): File {
    return MediaUploadHelper.compressVideoToMp4(context, inputUri, onProgress)
}

suspend fun compressImageToJpeg(context: Context, imageUri: Uri, onProgress: (Float) -> Unit = {}): File {
    return MediaUploadHelper.compressImageToJpeg(context, imageUri, onProgress)
}

suspend fun uploadVideoToCloudinary(context: Context, localVideoFile: File, folder: String? = null, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
    return MediaUploadHelper.uploadVideoToCloudinary(context, localVideoFile, folder, onProgress)
}

suspend fun uploadImageToCloudinary(context: Context, localImageFile: File, folder: String? = null, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
    return MediaUploadHelper.uploadImageToCloudinary(context, localImageFile, folder, onProgress)
}
