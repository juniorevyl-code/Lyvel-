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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val MEDIA_TAG = "LyvelMediaUpload"

sealed class UploadProgressState {
    object Idle : UploadProgressState()
    data class Compressing(val progress: Float) : UploadProgressState()
    data class Uploading(val progress: Float) : UploadProgressState()
    object SavingPost : UploadProgressState()
}

object MediaUploadHelper {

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

    @OptIn(UnstableApi::class)
    suspend fun compressVideoToMp4(
        context: Context,
        inputUri: Uri,
        onProgress: (Float) -> Unit
    ): File {
        val outputFile = File(context.cacheDir, "lyvel_vid_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        return try {
            transformVideoWithMedia3(context, inputUri, outputFile, onProgress)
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
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            val mediaItem = MediaItem.fromUri(inputUri)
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
        inputUri: Uri
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "lyvel_img_${System.currentTimeMillis()}.jpg")
        try {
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
            val bitmap = context.contentResolver.openInputStream(inputUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
            if (bitmap != null) {
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
                bitmap.recycle()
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

    suspend fun uploadVideoToFirebaseStorage(
        context: Context,
        localVideoFile: File,
        postId: String,
        onProgress: (Float) -> Unit
    ): String {
        val uid = Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before uploading videos.")
        val storageRef = Firebase.storage.reference.child("posts/$uid/$postId.mp4")
        val metadata = StorageMetadata.Builder()
            .setContentType("video/mp4")
            .build()

        val uploadTask = storageRef.putFile(Uri.fromFile(localVideoFile), metadata)
        uploadTask.addOnProgressListener { snapshot ->
            if (snapshot.totalByteCount > 0) {
                val pct = snapshot.bytesTransferred.toFloat() / snapshot.totalByteCount.toFloat()
                onProgress(pct.coerceIn(0f, 1f))
            }
        }
        uploadTask.await()
        return storageRef.downloadUrl.await().toString()
    }

    suspend fun uploadImageToFirebaseStorage(
        context: Context,
        localImageFile: File,
        postId: String,
        onProgress: (Float) -> Unit
    ): String {
        val uid = Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before uploading photos.")
        val storageRef = Firebase.storage.reference.child("posts/$uid/$postId.jpg")
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()

        val uploadTask = storageRef.putFile(Uri.fromFile(localImageFile), metadata)
        uploadTask.addOnProgressListener { snapshot ->
            if (snapshot.totalByteCount > 0) {
                val pct = snapshot.bytesTransferred.toFloat() / snapshot.totalByteCount.toFloat()
                onProgress(pct.coerceIn(0f, 1f))
            }
        }
        uploadTask.await()
        return storageRef.downloadUrl.await().toString()
    }
}
