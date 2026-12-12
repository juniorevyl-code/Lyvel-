package com.example

import com.example.data.LyvelSocialRepository
import com.example.media.CloudinaryNetworkException
import com.example.media.DEFAULT_CLOUDINARY_CLOUD_NAME
import com.example.media.DEFAULT_CLOUDINARY_UPLOAD_PRESET
import com.example.media.MediaUploadHelper
import com.example.media.PendingMediaUpload
import com.example.media.PendingUploadKind
import com.example.media.PendingUploadQueueStore
import com.example.media.PendingUploadStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class Step11CloudinaryRetryQueueTest {

    @Test
    fun networkErrorDetection_mapsDnsAndSocketFailuresToFriendlyMessage() {
        val dnsError = UnknownHostException(
            "Unable to resolve host \"api.cloudinary.com\": No address associated with hostname"
        )
        assertTrue(MediaUploadHelper.isNetworkError(dnsError))
        assertEquals(
            "No internet, check connection and retry",
            MediaUploadHelper.friendlyUploadErrorMessage(dnsError)
        )

        val wrappedError = IllegalStateException("Upload crashed", ConnectException("Failed to connect"))
        assertTrue(MediaUploadHelper.isNetworkError(wrappedError))
        assertEquals(
            "No internet, check connection and retry",
            MediaUploadHelper.friendlyUploadErrorMessage(wrappedError)
        )

        val timeoutError = SocketTimeoutException("timeout")
        assertTrue(MediaUploadHelper.isNetworkError(timeoutError))
        assertEquals(
            "No internet, check connection and retry",
            MediaUploadHelper.friendlyUploadErrorMessage(timeoutError)
        )

        val cloudinaryNetwork = CloudinaryNetworkException()
        assertTrue(MediaUploadHelper.isNetworkError(cloudinaryNetwork))
        assertEquals(
            "No internet, check connection and retry",
            MediaUploadHelper.friendlyUploadErrorMessage(cloudinaryNetwork)
        )

        val validationError = IllegalArgumentException("Unsupported preset format")
        assertFalse(MediaUploadHelper.isNetworkError(validationError))
        assertEquals(
            "Unsupported preset format",
            MediaUploadHelper.friendlyUploadErrorMessage(validationError)
        )
    }

    @Test
    fun pendingMediaUpload_defaultsToConfiguredCloudinaryPresetAndFriendlyMessage() {
        val tempFile = File.createTempFile("lyvel_pending_test", ".jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }
        val item = PendingMediaUpload(
            id = "post_retry_01",
            kind = PendingUploadKind.POST,
            localFilePath = tempFile.absolutePath,
            isVideo = false,
            cloudinaryFolder = "lyvel_posts",
            caption = "Offline sunset shot"
        )

        assertEquals("slja9szp", item.cloudName)
        assertEquals("Lyvel_post", item.uploadPreset)
        assertEquals(DEFAULT_CLOUDINARY_CLOUD_NAME, item.cloudName)
        assertEquals(DEFAULT_CLOUDINARY_UPLOAD_PRESET, item.uploadPreset)
        assertEquals(PendingUploadStatus.QUEUED, item.status)
        assertEquals("No internet, check connection and retry", item.errorMessage)

        assertTrue(tempFile.exists())
        PendingUploadQueueStore.deleteDurableFile(tempFile.absolutePath)
        assertFalse(tempFile.exists())
    }

    @Test
    fun repository_initialPendingUploadsIsEmpty_andConnectivityStateUpdatesCleanly() {
        val repo = LyvelSocialRepository()
        assertTrue(repo.state.value.pendingUploads.isEmpty())

        repo.updateDeviceOnlineState(false)
        assertFalse(repo.state.value.connectionStatus.isDeviceOnline)
        assertEquals("No internet connection", repo.state.value.connectionStatus.syncError)

        repo.updateDeviceOnlineState(true)
        assertTrue(repo.state.value.connectionStatus.isDeviceOnline)
        assertTrue(repo.state.value.connectionStatus.isServerSynced)
        assertEquals(null, repo.state.value.connectionStatus.syncError)
    }
}
