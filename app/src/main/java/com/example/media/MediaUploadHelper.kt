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

    fun optimizeCloudinaryUrl(url: String, maxWidth: Int? = null, maxHeight: Int? = null, quality: String = "auto"): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: 1080
        val t = "f_auto,q_$quality,w_$w,c_limit"
        return url.replace("/upload/", "/upload/$t/")
    }

    fun optimizeCloudinaryVideoUrl(url: String, maxWidth: Int? = null, quality: String = "auto"): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: 720
        val t = "f_auto,q_$quality,w_$w,c_limit"
        return url.replace("/upload/", "/upload/$t/")
    }

    suspend fun compressImageToJpeg(context: Context, imageUri: Uri, onProgress: (Float) -> Unit = {}): File {
        return withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(imageUri) ?: throw IllegalStateException("Cannot open image")
            val bmp = BitmapFactory.decodeStream(input)
            input.close()
            val out = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
            FileOutputStream(out).use { fos -> bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos) }
            onProgress(1f)
            out
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideoToMp4(context: Context, inputUri: Uri, onProgress: (Float) -> Unit = {}): File {
        val out = File(context.cacheDir, "lyvel_vid_${System.currentTimeMillis()}.mp4")
        return try {
            transformVideo(context, inputUri, out, onProgress)
        } catch (e: CancellationException) {
            out.delete()
            throw e
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Media3 fallback: ${e.message}", e)
            out.delete()
            copyUriToCache(context, inputUri, "lyvel_vid_raw_${System.currentTimeMillis()}.mp4").also { onProgress(1f) }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun transformVideo(context: Context, inputUri: Uri, out: File, onProgress: (Float) -> Unit): File = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val handler = Handler(Looper.getMainLooper())
            val item = MediaItem.fromUri(inputUri)
            val effects = Effects(emptyList(), listOf(Presentation.createForHeight(720)))
            val edited = EditedMediaItem.Builder(item).setEffects(effects).build()
            var runnable: Runnable? = null
            var transformer: Transformer? = null
            val listener = object : Transformer.Listener {
                override fun onCompleted(c: Composition, r: ExportResult) {
                    runnable?.let { handler.removeCallbacks(it) }
                    onProgress(1f)
                    if (cont.isActive) cont.resume(out)
                }
                override fun onError(c: Composition, r: ExportResult, e: ExportException) {
                    runnable?.let { handler.removeCallbacks(it) }
                    if (cont.isActive) cont.resumeWithException(e)
                }
            }
            transformer = Transformer.Builder(context).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(listener).build()
            transformer.start(edited, out.absolutePath)
            val holder = ProgressHolder()
            runnable = object : Runnable {
                override fun run() {
                    val t = transformer ?: return
                    val s = t.getProgress(holder)
                    if (s == Transformer.PROGRESS_STATE_AVAILABLE) onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                    if (cont.isActive) handler.postDelayed(this, 200L)
                }
            }
            handler.post(runnable)
            cont.invokeOnCancellation {
                runnable?.let { handler.removeCallbacks(it) }
                runCatching { transformer?.cancel() }
                out.delete()
            }
        }
    }

    private fun copyUriToCache(context: Context, uri: Uri, name: String): File {
        val out = File(context.cacheDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { output -> input.copyTo(output) }
        }
        return out
    }

    suspend fun uploadImageToCloudinary(context: Context, localImageFile: File, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadFileToCloudinary(localImageFile, "image", onProgress)
    }

    suspend fun uploadVideoToCloudinary(context: Context, localVideoFile: File, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadFileToCloudinary(localVideoFile, "video", onProgress)
    }

    private suspend fun uploadFileToCloudinary(file: File, resourceType: String, onProgress: (Float) -> Unit): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        val mime = if (resourceType == "video") "video/mp4" else "image/jpeg"
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(mime.toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", UPLOAD_PRESET)
            .build()
        val req = Request.Builder().url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/$resourceType/upload").post(body).build()
        httpClient.newCall(req).execute().use { resp ->
            val text = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IllegalStateException("Cloudinary upload failed: $text")
            val json = JSONObject(text)
            onProgress(1f)
            CloudinaryMediaResult(json.optString("secure_url"), json.optString("public_id"))
        }
    }
}

fun optimizeCloudinaryUrl(url: String, maxWidth: Int? = null, maxHeight: Int? = null, quality: String = "
