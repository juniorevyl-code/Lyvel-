package com.example.media

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CloudinaryMediaResult(
    val secureUrl: String,
    val publicId: String = "",
    val url: String = secureUrl
)

object MediaUploadHelper {

    private const val TAG = "MediaUploadHelper"
    private const val CLOUD_NAME = "slja9szp"
    private const val UPLOAD_PRESET = "Lyvel_post"
    private val client = OkHttpClient()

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

    fun optimizeCloudinaryUrl(
        url: String,
        maxWidth: Int? = null,
        width: Int? = null,
        height: Int? = null,
        maxResolution: Int? = null,
        isCropFill: Boolean = false,
        quality: String = "auto",
        folder: String? = null
    ): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: width ?: maxResolution ?: 1080
        val crop = if (isCropFill) "c_fill" else "c_limit"
        val hPart = if (height != null) ",h_$height" else ""
        val transform = "f_auto,q_$quality,w_$w$hPart,$crop"
        return url.replace("/upload/", "/upload/$transform/")
    }

    fun optimizeCloudinaryVideoUrl(
        url: String,
        maxWidth: Int? = null,
        width: Int? = null,
        height: Int? = null,
        maxResolution: Int? = null,
        isCropFill: Boolean = false,
        quality: String = "auto",
        folder: String? = null
    ): String {
        if (url.isBlank() || !url.contains("/upload/")) return url
        val w = maxWidth ?: width ?: maxResolution ?: 720
        val crop = if (isCropFill) "c_fill" else "c_limit"
        val hPart = if (height != null) ",h_$height" else ""
        val transform = "f_auto,q_$quality,w_$w$hPart,$crop"
        return url.replace("/upload/", "/upload/$transform/")
    }

    suspend fun compressImageToJpeg(
        context: Context,
        imageUri: Uri,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val input = context.contentResolver.openInputStream(imageUri)
            ?: throw IllegalStateException("Cannot open image")
        val bytes = input.readBytes()
        input.close()
        var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Cannot decode image")
        onProgress(0.4f)
        val maxSide = 1920
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat())
        if (scale < 1f) {
            val w = (bitmap.width * scale).toInt()
            val h = (bitmap.height * scale).toInt()
            bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true)
        }
        val outFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        }
        onProgress(1f)
        outFile
    }

    suspend fun compressVideoToMp4(
        context: Context,
        videoUri: Uri,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        try {
            val outFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.mp4")
            val result = suspendCancellableCoroutine<ExportResult> { cont ->
                val transformer = Transformer.Builder(context).build()
                val mediaItem = EditedMediaItem.Builder(
                    androidx.media3.common.MediaItem.fromUri(videoUri)
                ).build()
                transformer.addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(exportResult)
                    }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                transformer.start(mediaItem, outFile.absolutePath)
                onProgress(0.5f)
            }
            onProgress(1f)
            outFile
        } catch (e: Exception) {
            Log.w(TAG, "Video compress failed, using original", e)
            copyUriToFile(context, videoUri, "original_${System.currentTimeMillis()}.mp4")
        }
    }

    private suspend fun copyUriToFile(context: Context, uri: Uri, name: String): File =
        withContext(Dispatchers.IO) {
            val outFile = File(context.cacheDir, name)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            outFile
        }

    suspend fun uploadImageToCloudinary(
        context: Context,
        localImageFile: File,
        folder: String? = null,
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult {
        return uploadFileToCloudinary(context, localImageFile, "image", folder, onProgress)
    }

    suspend fun uploadVideoToCloudinary(
        context: Context,
        localVideoFile: File,
        folder: String? = null,
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult {
        return uploadFileToCloudinary(context, localVideoFile, "video", folder, onProgress)
    }

    private suspend fun uploadFileToCloudinary(
        context: Context,
        file: File,
        resourceType: String,
        folder: String? = null,
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        onProgress(0.1f)
        val mediaType = if (resourceType == "video") "maxResolution: Int? = null,val w = maxWidth ?: width ?: maxResolution ?: 1080
