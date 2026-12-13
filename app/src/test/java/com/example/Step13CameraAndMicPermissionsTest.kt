package com.example

import android.Manifest
import android.app.Application
import android.content.pm.FeatureInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.media.MediaUploadHelper
import com.example.ui.components.LyvelMediaPermissions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Step13CameraAndMicPermissionsTest {

    @Test
    fun manifest_declaresCameraMicPermissions_andOptionalHardwareFeatures() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager
        val pkgInfo = pm.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_CONFIGURATIONS
        )

        val requestedPermissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(requestedPermissions.contains(Manifest.permission.CAMERA))
        assertTrue(requestedPermissions.contains(Manifest.permission.RECORD_AUDIO))
        assertTrue(requestedPermissions.contains(Manifest.permission.MODIFY_AUDIO_SETTINGS))

        val reqFeatures = pkgInfo.reqFeatures?.associateBy { it.name }.orEmpty()
        val expectedFeatures = listOf(
            PackageManager.FEATURE_CAMERA,
            PackageManager.FEATURE_CAMERA_ANY,
            PackageManager.FEATURE_CAMERA_AUTOFOCUS,
            PackageManager.FEATURE_MICROPHONE
        )
        expectedFeatures.forEach { featureName ->
            val feature = reqFeatures[featureName]
            assertNotNull("Expected <uses-feature> for $featureName", feature)
            assertEquals(
                "$featureName must have required=false",
                0,
                feature!!.flags and FeatureInfo.FLAG_REQUIRED
            )
        }
    }

    @Test
    fun mediaPermissionsHelper_requiresBothCameraAndMicGranted() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)

        shadowApp.denyPermissions(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        assertFalse(LyvelMediaPermissions.hasCameraPermission(app))
        assertFalse(LyvelMediaPermissions.hasMicPermission(app))
        assertFalse(LyvelMediaPermissions.hasCameraAndMicPermissions(app))

        shadowApp.grantPermissions(Manifest.permission.CAMERA)
        assertTrue(LyvelMediaPermissions.hasCameraPermission(app))
        assertFalse(LyvelMediaPermissions.hasMicPermission(app))
        assertFalse(LyvelMediaPermissions.hasCameraAndMicPermissions(app))

        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)
        assertTrue(LyvelMediaPermissions.hasCameraPermission(app))
        assertTrue(LyvelMediaPermissions.hasMicPermission(app))
        assertTrue(LyvelMediaPermissions.hasCameraAndMicPermissions(app))
    }

    @Test
    fun cameraCaptureFileUris_areCorrectlyClassifiedAsPhotoOrVideo() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(MediaUploadHelper.isVideoUri(app, "file:///data/user/0/com.example/cache/lyvel_cam_video_12345.mp4"))
        assertFalse(MediaUploadHelper.isVideoUri(app, "file:///data/user/0/com.example/cache/lyvel_cam_photo_12345.jpg"))
    }
}
