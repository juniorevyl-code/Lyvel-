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
private const val DEFAULT_CLOUDINARY_CLOUD_NAME = "slja9szp"
private const val DEFAULT_CLOUDINARY_UPLOAD_PRESET = "Lyvel_post"
data class CloudinaryMediaResult(val secureUrl: String, val publicId: String)
sealed class UploadProgressState {
    object Idle : UploadProgressState()
    data class Compressing(val progress: Float) : UploadProgressState()
    data class Uploading(val progress: Float) : UploadProgressState()
    object SavingPost : UploadProgressState()
}
object MediaUploadHelper {
    private val httpClient = OkHttpClient.Builder().connectTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS).build()
    fun isVideoUri(context: Context, uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val uri = Uri.parse(uriString)
        val lower = uriString.lowercase()
        if (lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".mkv") || lower.endsWith(".3gp") || lower.endsWith(".m4v") || lower.contains("video%2f") || lower.contains("/video/")) return true
        if (uri.scheme == "content" || uri.scheme == "file") {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null) return mime.startsWith("video/")
            val retriever = MediaMetadataRetriever()
            return try { retriever.setDataSource(context, uri); retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" } catch (_: Exception) { false } finally { runCatching { retriever.release() } }
        }
        return false
    }
    @OptIn(UnstableApi::class)
    suspend fun compressVideoToMp4(context: Context, inputUri: Uri, onProgress: (Float) -> Unit): File {
        val outputFile = File(context.cacheDir, "lyvel_vid_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()
        return try { transformVideoWithMedia3(context, inputUri, outputFile, onProgress) } catch (e: CancellationException) { outputFile.delete(); throw e } catch (e: Exception) { Log.w(MEDIA_TAG, "Media3 fallback: ${e.message}", e); outputFile.delete(); copyUriToCacheFile(context, inputUri, "lyvel_vid_raw_${System.currentTimeMillis()}.mp4").also { onProgress(1f) } }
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
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { progressRunnable?.let { mainHandler.removeCallbacks(it) }; onProgress(1f); if (continuation.isActive) continuation.resume(outputFile) }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { progressRunnable?.let { mainHandler.removeCallbacks(it) }; if (continuation.isActive) continuation.resumeWithException(exportException) }
            }
            transformer = Transformer.Builder(context).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(listener).build()
            transformer.start(editedMediaItem, outputFile.absolutePath)
            val holder = ProgressHolder()
            progressRunnable = object : Runnable {
                override fun run() { val activeTransformer = transformer ?: return; val state = activeTransformer.getProgress(holder); if (state == Transformer.PROGRESS_STATE_AVAILABLE) onProgress((holder.progress / 100f).coerceIn(0f, 0.99f)); if (state != Transformer.PROGRESS_STATE_NOT_STARTED && continuation.isActive) mainHandler.postDelayed(this, 200L) }
            }
            mainHandler.post(progressRunnable)
            continuation.invokeOnCancellation { progressRunnable.let { mainHandler.removeCallbacks(it) }; runCatching { transformer.cancel() }; outputFile.delete() }
        }
    }
    suspend fun compressImageToJpeg(context: Context, inputUri: Uri): File = withContext(Dispatchers.IO) {
        val outFile = File
