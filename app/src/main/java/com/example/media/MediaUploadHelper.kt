package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
internal const val DEFAULT_CLOUDINARY_CLOUD_NAME = "slja9szp"
internal const val DEFAULT_CLOUDINARY_UPLOAD_PRESET = "Lyvel_post"

class CloudinaryNetworkException(
    message: String = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE,
    cause: Throwable? = null
) : java.io.IOException(message, cause)

data class CloudinaryMediaResult(
    val secureUrl: String,
    val publicId: String
)

enum class PhotoCropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 0.8f),
    LANDSCAPE("16:9", 16f / 9f)
}

object MediaUploadHelper {
    const val FRIENDLY_NO_INTERNET_MESSAGE = "No internet, check connection and retry"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun hasActiveInternet(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? android.net.ConnectivityManager ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    fun isNetworkError(error: Throwable?): Boolean {
        var cur: Throwable? = error
        while (cur != null) {
            val msg = cur.message.orEmpty().lowercase()
            if (cur is CloudinaryNetworkException ||
                cur is java.net.UnknownHostException ||
                cur is java.net.ConnectException ||
                cur is java.net.SocketTimeoutException ||
                cur is java.net.UnknownServiceException ||
                cur is javax.net.ssl.SSLException ||
                msg.contains("unable to resolve host") ||
                msg.contains("failed to connect") ||
                msg.contains("network is unreachable") ||
                msg.contains("no address associated with hostname") ||
                msg.contains("connection reset") ||
                msg.contains("software caused connection abort") ||
                msg.contains("timeout") ||
                msg.contains("no internet")
            ) {
                return true
            }
            cur = cur.cause
        }
        return false
    }

    fun friendlyUploadErrorMessage(error: Throwable?): String {
        if (isNetworkError(error)) return FRIENDLY_NO_INTERNET_MESSAGE
        val raw = error?.localizedMessage?.trim().orEmpty()
        return if (raw.isBlank()) "Upload failed. Please check your connection and try again." else raw
    }

    fun isVideoUri(context: Context, uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val uri = Uri.parse(uriString)
        val lower = uriString.lowercase()
        if (lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") ||
            lower.endsWith(".mkv") || lower.endsWith(".3gp") || lower.endsWith(".m4v") ||
            lower.contains("video%2f") || lower.contains("/video/")
        ) {
            return true
        }
        if (uri.scheme == "content" || uri.scheme == "file") {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null) {
                return mime.startsWith("video/")
            }
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            } catch (_: Exception) {
                false
            } finally {
                runCatching { retriever.release() }
            }
        }
        return false
    }

    fun isAudioUri(context: Context, uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val lower = uriString.lowercase()
        if (lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".mp3") ||
            lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".opus") ||
            lower.contains("audio%2f") || lower.contains("/audio/")
        ) {
            return true
        }
        val uri = Uri.parse(uriString)
        if (uri.scheme == "content" || uri.scheme == "file") {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null) return mime.startsWith("audio/")
        }
        return false
    }

    suspend fun getVideoDurationMs(context: Context, uriString: String): Long = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext 0L
        val retriever = MediaMetadataRetriever()
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content" || uri.scheme == "file") {
                retriever.setDataSource(context, uri)
            } else {
                retriever.setDataSource(uriString, emptyMap())
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideoToMp4(
        context: Context,
        inputUri: Uri,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null,
        onProgress: (Float) -> Unit
    ): File {
        val outputFile = File(context.cacheDir, "lyvel_vid_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        return try {
            transformVideoWithMedia3(context, inputUri, outputFile, trimStartMs, trimEndMs, onProgress)
        } catch (e: CancellationException) {
            outputFile.delete()
            throw e
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Media3 Transformer fallback to raw stream copy: ${e.message}", e)
            outputFile.delete()
            copyUriToCacheFile(context, inputUri, "lyvel_vid_raw_${System.currentTimeMillis()}.mp4")
                .also { onProgress(1f) }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun transformVideoWithMedia3(
        context: Context,
        inputUri: Uri,
        outputFile: File,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            val mediaItemBuilder = MediaItem.Builder().setUri(inputUri)
            val safeStart = trimStartMs.coerceAtLeast(0L)
            val hasTrim = safeStart > 0L || (trimEndMs != null && trimEndMs > safeStart)
            if (hasTrim) {
                val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(safeStart)
                if (trimEndMs != null && trimEndMs > safeStart) {
                    clipBuilder.setEndPositionMs(trimEndMs)
                }
                mediaItemBuilder.setClippingConfiguration(clipBuilder.build())
            }
            val mediaItem = mediaItemBuilder.build()
            val videoEffects = listOf(Presentation.createForHeight(720))
            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            var progressRunnable: Runnable? = null
            var transformer: Transformer? = null

            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressRunnable?.let { mainHandler.removeCallbacks(it) }
                    onProgress(1f)
                    if (continuation.isActive) {
                        continuation.resume(outputFile)
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    progressRunnable?.let { mainHandler.removeCallbacks(it) }
                    if (continuation.isActive) {
                        continuation.resumeWithException(exportException)
                    }
                }
            }

            transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(listener)
                .build()

            transformer.start(editedMediaItem, outputFile.absolutePath)

            val holder = ProgressHolder()
            progressRunnable = object : Runnable {
                override fun run() {
                    val activeTransformer = transformer ?: return
                    val state = activeTransformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED && continuation.isActive) {
                        mainHandler.postDelayed(this, 200L)
                    }
                }
            }
            mainHandler.post(progressRunnable)

            continuation.invokeOnCancellation {
                progressRunnable.let { mainHandler.removeCallbacks(it) }
                runCatching { transformer.cancel() }
                outputFile.delete()
            }
        }
    }

    suspend fun compressImageToJpeg(
        context: Context,
        inputUri: Uri,
        rotationDegrees: Int = 0,
        cropAspectRatio: Float? = null
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
        try {
            val exifRotation = runCatching {
                context.contentResolver.openInputStream(inputUri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270
                        else -> 0
                    }
                } ?: 0
            }.getOrDefault(0)

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(inputUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(inputUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
            if (decoded != null) {
                val totalRotation = ((exifRotation + rotationDegrees) % 360 + 360) % 360
                val rotated = if (totalRotation != 0) {
                    val matrix = Matrix().apply { postRotate(totalRotation.toFloat()) }
                    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val cropped = if (cropAspectRatio != null && cropAspectRatio > 0f && rotated.width > 1 && rotated.height > 1) {
                    val srcW = rotated.width
                    val srcH = rotated.height
                    val srcRatio = srcW.toFloat() / srcH.toFloat()
                    val (cropX, cropY, cropW, cropH) = if (srcRatio > cropAspectRatio) {
                        val w = (srcH * cropAspectRatio).toInt().coerceIn(1, srcW)
                        listOf((srcW - w) / 2, 0, w, srcH)
                    } else {
                        val h = (srcW / cropAspectRatio).toInt().coerceIn(1, srcH)
                        listOf(0, (srcH - h) / 2, srcW, h)
                    }
                    Bitmap.createBitmap(rotated, cropX, cropY, cropW, cropH).also {
                        if (it != rotated) rotated.recycle()
                    }
                } else {
                    rotated
                }

                FileOutputStream(outFile).use { fos ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
                cropped.recycle()
                return@withContext outFile
            }
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Image compression fallback to raw copy: ${e.message}")
        }
        copyUriToCacheFile(context, inputUri, outFile.name)
    }

    private suspend fun copyUriToCacheFile(
        context: Context,
        uri: Uri,
        fileName: String
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected media file.")
        outFile
    }

    suspend fun uploadImageToCloudinary(
        context: Context,
        localImageFile: File,
        folder: String = "lyvel_posts",
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        if (!hasActiveInternet(context)) {
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE)
        }
        onProgress(0.1f)
        val cloud = DEFAULT_CLOUDINARY_CLOUD_NAME
        val preset = DEFAULT_CLOUDINARY_UPLOAD_PRESET
        val url = "https://api.cloudinary.com/v1_1/$cloud/image/upload"
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", preset)
            .addFormDataPart("folder", folder)
            .addFormDataPart(
                "file",
                localImageFile.name,
                localImageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            .build()

        onProgress(0.4f)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        onProgress(0.7f)
        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string()
                    ?: throw IllegalStateException("Empty response from Cloudinary image upload.")
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cloudinary image upload failed (${response.code}): $bodyString")
                }
                val json = JSONObject(bodyString)
                val secureUrl = json.getString("secure_url")
                val publicId = json.optString("public_id", "")
                onProgress(1f)
                CloudinaryMediaResult(secureUrl, publicId)
            }
        } catch (e: java.io.IOException) {
            Log.w(MEDIA_TAG, "Cloudinary image upload network error: ${e.message}")
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE, e)
        }
    }

    suspend fun uploadVideoToCloudinary(
        context: Context,
        localVideoFile: File,
        folder: String = "lyvel_videos",
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        if (!hasActiveInternet(context)) {
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE)
        }
        onProgress(0.1f)
        val cloud = DEFAULT_CLOUDINARY_CLOUD_NAME
        val preset = DEFAULT_CLOUDINARY_UPLOAD_PRESET
        val url = "https://api.cloudinary.com/v1_1/$cloud/video/upload"
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", preset)
            .addFormDataPart("folder", folder)
            .addFormDataPart(
                "file",
                localVideoFile.name,
                localVideoFile.asRequestBody("video/mp4".toMediaTypeOrNull())
            )
            .build()

        onProgress(0.4f)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        onProgress(0.7f)
        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string()
                    ?: throw IllegalStateException("Empty response from Cloudinary video upload.")
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cloudinary video upload failed (${response.code}): $bodyString")
                }
                val json = JSONObject(bodyString)
                val secureUrl = json.getString("secure_url")
                val publicId = json.optString("public_id", "")
                onProgress(1f)
                CloudinaryMediaResult(secureUrl, publicId)
            }
        } catch (e: java.io.IOException) {
            Log.w(MEDIA_TAG, "Cloudinary video upload network error: ${e.message}")
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE, e)
        }
    }

    suspend fun uploadAudioToCloudinary(
        context: Context,
        localAudioFile: File,
        folder: String = "lyvel_chats",
        onProgress: (Float) -> Unit = {}
    ): CloudinaryMediaResult = withContext(Dispatchers.IO) {
        if (!hasActiveInternet(context)) {
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE)
        }
        onProgress(0.1f)
        val cloud = DEFAULT_CLOUDINARY_CLOUD_NAME
        val preset = DEFAULT_CLOUDINARY_UPLOAD_PRESET
        val url = "https://api.cloudinary.com/v1_1/$cloud/video/upload"
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", preset)
            .addFormDataPart("folder", folder)
            .addFormDataPart(
                "file",
                localAudioFile.name,
                localAudioFile.asRequestBody("audio/mp4".toMediaTypeOrNull())
            )
            .build()

        onProgress(0.4f)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        onProgress(0.7f)
        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string()
                    ?: throw IllegalStateException("Empty response from Cloudinary audio upload.")
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cloudinary audio upload failed (${response.code}): $bodyString")
                }
                val json = JSONObject(bodyString)
                val secureUrl = json.getString("secure_url")
                val publicId = json.optString("public_id", "")
                onProgress(1f)
                CloudinaryMediaResult(secureUrl, publicId)
            }
        } catch (e: java.io.IOException) {
            Log.w(MEDIA_TAG, "Cloudinary audio upload network error: ${e.message}")
            throw CloudinaryNetworkException(FRIENDLY_NO_INTERNET_MESSAGE, e)
        }
    }

    /**
     * Generates a real JPEG frame thumbnail for Cloudinary video URLs (so AsyncImage can render them).
     */
    fun cloudinaryVideoThumbnailUrl(
        url: String?,
        maxWidth: Int = 500,
        height: Int? = 500,
        isCropFill: Boolean = true
    ): String {
        if (url.isNullOrBlank()) return ""
        if (!url.contains("cloudinary.com") || !url.contains("/video/upload/")) {
            return url
        }
        val uploadMarker = "/video/upload/"
        val uploadIdx = url.indexOf(uploadMarker)
        if (uploadIdx == -1) return url

        val transform = buildString {
            append("so_0,f_jpg,q_auto")
            if (maxWidth > 0) append(",w_$maxWidth")
            if (height != null && height > 0) append(",h_$height")
            append(if (isCropFill) ",c_fill" else ",c_limit")
        }
        val prefix = url.substring(0, uploadIdx + uploadMarker.length)
        var rest = url.substring(uploadIdx + uploadMarker.length)
        if (rest.startsWith("f_auto") || rest.startsWith("q_auto") || rest.startsWith("so_")) {
            val slashIdx = rest.indexOf('/')
            if (slashIdx != -1) {
                rest = rest.substring(slashIdx + 1)
            }
        }
        val replacedExt = rest.replace(
            Regex("\\.(mp4|mov|webm|mkv|m4v|3gp)(\\?.*)?$", RegexOption.IGNORE_CASE),
            ".jpg$2"
        )
        return "$prefix$transform/$replacedExt"
    }

    /**
     * Injects Cloudinary optimization transformations (f_auto, q_auto, dimension limits).
     * For Cloudinary video URLs used in image grids/thumbnails, automatically converts to a JPEG frame thumbnail.
     * Preserves legacy Firebase Storage links and other URLs completely intact.
     */
    fun optimizeCloudinaryUrl(
        url: String?,
        maxWidth: Int = 1080,
        isCropFill: Boolean = false,
        height: Int? = null
    ): String {
        if (url.isNullOrBlank()) return ""
        if (url.contains("cloudinary.com") && url.contains("/video/upload/")) {
            return cloudinaryVideoThumbnailUrl(
                url = url,
                maxWidth = maxWidth,
                height = height,
                isCropFill = isCropFill
            )
        }
        // Keep Firebase Storage or already transformed URLs intact
        if (!url.contains("cloudinary.com") || url.contains("/f_auto,q_auto") || url.contains("/f_auto/")) {
            return url
        }
        val uploadMarker = "/upload/"
        val uploadIdx = url.indexOf(uploadMarker)
        if (uploadIdx == -1) return url

        val transform = buildString {
            append("f_auto,q_auto")
            if (maxWidth > 0) {
                append(",w_$maxWidth")
            }
            if (height != null && height > 0) {
                append(",h_$height")
            }
            if (isCropFill) {
                append(",c_fill")
            } else {
                append(",c_limit")
            }
        }
        val prefix = url.substring(0, uploadIdx + uploadMarker.length)
        val rest = url.substring(uploadIdx + uploadMarker.length)
        return "$prefix$transform/$rest"
    }

    /**
     * Injects Cloudinary video optimizations (auto bitrate & quality).
     */
    fun optimizeCloudinaryVideoUrl(url: String?, maxResolution: Int = 720): String {
        if (url.isNullOrBlank()) return ""
        if (!url.contains("cloudinary.com") ||
            url.contains("res.cloudinary.com/demo/") ||
            url.contains("/q_auto,vc_auto") ||
            url.contains("/vc_auto/")
        ) {
            return url
        }
        val uploadMarker = "/upload/"
        val uploadIdx = url.indexOf(uploadMarker)
        if (uploadIdx == -1) return url

        val transform = "q_auto,vc_auto,w_$maxResolution,c_limit"
        val prefix = url.substring(0, uploadIdx + uploadMarker.length)
        val rest = url.substring(uploadIdx + uploadMarker.length)
        return "$prefix$transform/$rest"
    }
}
