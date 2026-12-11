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
    suspend fun compressImageToJpeg(context: Context, inputUri: Uri): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(inputUri)?.use { stream -> BitmapFactory.decodeStream(stream, null, boundsOpts) }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1600) { sampleSize *= 2 }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(inputUri)?.use { stream -> BitmapFactory.decodeStream(stream, null, decodeOpts) }
            if (bitmap != null) {
                FileOutputStream(outFile).use { fos -> bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos) }
                bitmap.recycle()
                return@withContext outFile
            }
        } catch (e: Exception) { Log.w(MEDIA_TAG, "Image fallback: ${e.message}") }
        copyUriToCacheFile(context, inputUri, outFile.name)
    }

    private suspend fun copyUriToCacheFile(context: Context, uri: Uri, fileName: String): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(outFile).use { output -> input.copyTo(output) } } ?: throw IllegalStateException("Unable to read file.")
        outFile
    }

    suspend fun uploadImageToCloudinary(context: Context, localImageFile: File, folder: String = "lyvel_posts", onProgress: (Float) -> Unit = {}): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val url = "https://api.cloudinary.com/v1_1/$DEFAULT_CLOUDINARY_CLOUD_NAME/image/upload"
        val requestBody = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", DEFAULT_CLOUDINARY_UPLOAD_PRESET)
            .addFormDataPart("folder", folder)
            .addFormDataPart("file", localImageFile.name, localImageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())).build()
        onProgress(0.4f)
        val request = Request.Builder().url(url).post(requestBody).build()
        onProgress(0.7f)
        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string() ?: throw IllegalStateException("Empty response")
            if (!response.isSuccessful) throw IllegalStateException("Image upload failed (${response.code}): $bodyString")
            val json = JSONObject(bodyString)
            onProgress(1f)
            CloudinaryMediaResult(json.getString("secure_url"), json.optString("public_id", ""))
        }
    }

    suspend fun uploadVideoToCloudinary(context: Context, localVideoFile: File, folder: String = "lyvel_videos", onProgress: (Float) -> Unit = {}): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val url = "https://api.cloudinary.com/v1_1/$DEFAULT_CLOUDINARY_CLOUD_NAME/video/upload"
        val requestBody = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", DEFAULT_CLOUDINARY_UPLOAD_PRESET)
            .addFormDataPart("folder", folder)
            .addFormDataPart("file", localVideoFile.name, localVideoFile.asRequestBody("video/mp4".toMediaTypeOrNull())).build()
        onProgress(0.4f)
        val request = Request.Builder().url(url).post(requestBody).build()
        onProgress(0.7f)
        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string() ?: throw IllegalStateException("Empty response")
            if (!response.isSuccessful) throw IllegalStateException("Video upload failed (${response.code}): $bodyString")
            val json = JSONObject(bodyString)
            onProgress(1f)
            CloudinaryMediaResult(json.getString("secure_url"), json.optString("public_id", ""))
        }
    }

    fun optimizeCloudinaryUrl(url: String?, maxWidth: Int = 1080, isCropFill: Boolean = false, height: Int? = null): String {
        if (url.isNullOrBlank()) return ""
        if (!url.contains("cloudinary.com") || url.contains("/f_auto,q_auto") || url.contains("/f_auto/")) return url
        val uploadMarker = "/upload/"
        val uploadIdx = url.indexOf(uploadMarker)
        if (uploadIdx == -1) return url
        val transform = buildString {
            append("f_auto,q_auto")
            if (maxWidth > 0) append(",w_$maxWidth")
            if (height != null && height > 0) append(",h_$height")
            if (isCropFill) append(",c_fill") else append(",c_limit")
        }
        val prefix = url.substring(0, uploadIdx + uploadMarker.length)
        val rest = url.substring(uploadIdx + uploadMarker.length)
        return "$prefix$transform/$rest"
    }

    fun optimizeCloudinaryVideoUrl(url: String?, maxResolution: Int = 720): String {
        if (url.isNullOrBlank()) return ""
        if (!url.contains("cloudinary.com") || url.contains("/q_auto,vc_auto") || url.contains("/vc_auto/")) return url
        val uploadMarker = "/upload/"
        val uploadIdx = url.indexOf(uploadMarker)
        if (uploadIdx == -1) return url
        val transform = "q_auto,vc_auto,w_$maxResolution,c_limit"
        val prefix = url.substring(0, uploadIdx + uploadMarker.length)
        val rest = url.substring(uploadIdx + uploadMarker.length)
        return "$prefix$transform/$rest"
    }
    }
    suspend fun compressImageToJpeg(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("Cannot decode image")
        var quality = 85
        var bytes: ByteArray
        do {
            val stream = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            bytes = stream.toByteArray()
            quality -= 15
        } while (bytes.size > 1_500_000 && quality > 30)
        FileOutputStream(outFile).use { it.write(bytes) }
        if (!bitmap.isRecycled) bitmap.recycle()
        outFile
    }

    private fun copyUriToCacheFile(context: Context, uri: Uri, name: String): File {
        val outFile = File(context.cacheDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Cannot read uri")
        return outFile
    }

    private suspend fun uploadToCloudinary(file: File, resourceType: String, onProgress: (Float) -> Unit): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("application/octet-stream".toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", DEFAULT_CLOUDINARY_UPLOAD_PRESET)
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$DEFAULT_CLOUDINARY_CLOUD_NAME/$resourceType/upload")
            .post(body).build()
        onProgress(0.1f)
        httpClient.newCall(request).execute().use { response ->
            val text = response.body?.string() ?: ""
            if (!response.isSuccessful) throw IllegalStateException("Cloudinary failed: ${response.code} $text")
            val json = JSONObject(text)
            onProgress(1f)
            CloudinaryMediaResult(json.getString("secure_url"), json.optString("public_id", ""))
        }
    }

    suspend fun uploadImageToCloudinary(context: Context, uri: Uri, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        val file = compressImageToJpeg(context, uri)
        return try { uploadToCloudinary(file, "image", onProgress) } finally { file.delete() }
    }

    suspend fun uploadImageToCloudinary(context: Context, file: File, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadToCloudinary(file, "image", onProgress)
    }

    suspend fun uploadVideoToCloudinary(context: Context, uri: Uri, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        val file = compressVideoToMp4(context, uri, onProgress)
        return try { uploadToCloudinary(file, "video", onProgress) } finally { file.delete() }
    }

    suspend fun uploadVideoToCloudinary(context: Context, file: File, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
        return uploadToCloudinary(file, "video", onProgress)
    }

    fun optimizeCloudinaryUrl(url: String): String {
        if (!url.contains("/upload/")) return url
        return url.replace("/upload/", "/upload/f_auto,q_auto,w_1200/")
    }

    fun optimizeCloudinaryVideoUrl(url: String): String {
        if (!url.contains("/upload/")) return url
        return url.replace("/upload/", "/upload/f_auto,q_auto,w_720/")
    }
}

fun optimizeCloudinaryUrl(url: String): String {
    return MediaUploadHelper.optimizeCloudinaryUrl(url)
}

fun optimizeCloudinaryVideoUrl(url: String): String {
    return MediaUploadHelper.optimizeCloudinaryVideoUrl(url)
}

suspend fun uploadVideoToCloudinary(context: Context, uri: Uri, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
    return MediaUploadHelper.uploadVideoToCloudinary(context, uri, onProgress)
}

suspend fun uploadImageToCloudinary(context: Context, uri: Uri, onProgress: (Float) -> Unit = {}): CloudinaryMediaResult {
    return MediaUploadHelper.uploadImageToCloudinary(context, uri, onProgress)
}
