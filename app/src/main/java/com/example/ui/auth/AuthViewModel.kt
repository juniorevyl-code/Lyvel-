package com.example.ui.auth

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.TimeUnit

class AuthViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val repository = AuthRepository(application)
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var firebasePhoneAuthBlockedInSession = false

    val authState: StateFlow<AuthScreenState> = repository.authState

    val isEmailVerified: Boolean get() = repository.isEmailVerified
    val isPhoneVerified: Boolean get() = repository.isPhoneVerified
    val registeredEmail: String get() = repository.registeredEmail
    val registeredPhone: String get() = repository.registeredPhone
    val currentVerificationCode: String get() = repository.currentVerificationCode
    val verificationAttemptsLeft: Int get() = repository.verificationAttemptsLeft
    val twoFactorEnabled: Boolean get() = repository.twoFactorEnabled

    val activeFullName: String get() = repository.activeFullName
    val activeEmail: String get() = repository.activeEmail
    val activePhone: String get() = repository.activePhone
    val activeAvatarUrl: String get() = repository.activeAvatarUrl
    val activeUserKey: String get() = repository.activeUserKey
    val isDeveloper: Boolean get() = repository.isDeveloper
    val isUnder18: Boolean get() = repository.isUnder18

    private fun isFirebaseAvailable(): Boolean {
        return runCatching { FirebaseApp.getApps(getApplication()).isNotEmpty() }.getOrDefault(false)
    }

    private fun isRunningOnEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()
        val device = Build.DEVICE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val board = Build.BOARD.lowercase()
        val host = Build.HOST.lowercase()
        val tags = Build.TAGS.lowercase()

        val hasEmulatorProp = runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            val qemu = getMethod.invoke(null, "ro.kernel.qemu", "") as? String
            val bootQemu = getMethod.invoke(null, "ro.boot.qemu", "") as? String
            qemu == "1" || bootQemu == "1"
        }.getOrDefault(false)

        return hasEmulatorProp ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("cuttlefish") ||
            fingerprint.contains("vsoc") ||
            fingerprint.contains("aosp") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            hardware.contains("cutf") ||
            hardware.contains("vsoc") ||
            hardware.contains("virt") ||
            hardware.contains("qemu") ||
            board.contains("cutf") ||
            board.contains("vsoc") ||
            board.contains("goldfish") ||
            device.contains("vsoc") ||
            device.contains("cutf") ||
            device.contains("emulator") ||
            device.contains("generic") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("cuttlefish") ||
            model.contains("android sdk built for") ||
            manufacturer.contains("genymotion") ||
            product.contains("sdk") ||
            product.contains("cf_") ||
            product.contains("aosp_cf") ||
            product.contains("cuttlefish") ||
            product.contains("vbox") ||
            product.contains("emulator") ||
            product.contains("simulator") ||
            host.contains("android-build") ||
            tags.contains("test-keys")
    }

    private fun hasPlayStoreIntegritySupport(context: Context): Boolean {
        val pm = context.packageManager
        val vendingInfo = runCatching { pm.getPackageInfo("com.android.vending", 0) }.getOrNull()
            ?: return false
        val vendingEnabled = vendingInfo.applicationInfo?.enabled == true
        if (!vendingEnabled) return false

        // Stub / very old Play Store APKs cannot bind Play Integrity services (-9)
        if (PackageInfoCompat.getLongVersionCode(vendingInfo) < 82_000_000L) return false

        val gmsEnabled = runCatching {
            pm.getApplicationInfo("com.google.android.gms", 0).enabled
        }.getOrDefault(false)
        if (!gmsEnabled) return false

        val standardIntent = Intent("com.google.android.play.core.integrityservice.BIND_INTEGRITY_SERVICE")
            .setPackage("com.android.vending")
        val expressIntent = Intent("com.google.android.play.core.expressintegrityservice.BIND_EXPRESS_INTEGRITY_SERVICE")
            .setPackage("com.android.vending")
        val hasService = runCatching {
            pm.queryIntentServices(standardIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty() ||
                pm.queryIntentServices(expressIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
        }.getOrDefault(false)
        return hasService
    }

    fun canUseLiveFirebaseSms(context: Context?): Boolean {
        if (context == null) return false
        return !firebasePhoneAuthBlockedInSession &&
            isFirebaseAvailable() &&
            !isRunningOnEmulator() &&
            hasPlayStoreIntegritySupport(context)
    }

    fun getAuthenticatedProfile(): AuthenticatedProfile = repository.getAuthenticatedProfile()

    fun navigateTo(screen: AuthScreenState) = repository.navigateTo(screen)

    fun startVerificationFor(target: String, isEmail: Boolean) =
        repository.startVerificationFor(target, isEmail)

    fun login(identifier: String, pass: String, rememberMe: Boolean = true): LoginOutcome {
        return repository.login(identifier, pass, rememberMe)
    }

    fun confirmNewDeviceLogin(wasItYou: Boolean): Result<AuthScreenState> {
        return repository.confirmNewDeviceLogin(wasItYou)
    }

    fun signUp(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        pass: String
    ): Result<AuthScreenState> {
        return repository.signUp(fullName, username, email, phone, pass)
    }

    fun sendPhoneVerificationSms(
        activity: Activity?,
        phoneNumber: String,
        isResend: Boolean = false,
        forceAttempt: Boolean = false,
        onCodeSent: () -> Unit = {},
        onAutoVerified: (AuthScreenState) -> Unit = {},
        onFallbackInfo: (message: String, isWarning: Boolean) -> Unit = { _, _ -> }
    ) {
        if (phoneNumber.isBlank()) {
            onFallbackInfo("Please provide a valid phone number.", true)
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed || !isFirebaseAvailable()) {
            onFallbackInfo("SMS gateway unavailable in this environment. Enter your 6-digit verification code.", true)
            return
        }
        if (!forceAttempt && !canUseLiveFirebaseSms(activity)) {
            onFallbackInfo(
                "Preview device mode: Live carrier SMS requires Google Play Store Integrity on a physical phone. Enter your 6-digit verification code to continue.",
                true
            )
            return
        }

        runCatching {
            val firebaseAuth = Firebase.auth
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    runCatching {
                        firebaseAuth.signInWithCredential(credential)
                            .addOnSuccessListener {
                                val next = repository.markPhoneVerifiedViaFirebase()
                                onAutoVerified(next)
                            }
                            .addOnFailureListener { e ->
                                Log.w("LyvelAuth", "SMS auto-verification failed: ${e.message}")
                                onFallbackInfo("Enter the 6-digit verification code to continue.", true)
                            }
                    }.onFailure { e ->
                        Log.w("LyvelAuth", "Error handling auto-verified credential: ${e.message}")
                        onFallbackInfo("Enter the 6-digit verification code to continue.", true)
                    }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    val raw = e.message.orEmpty()
                    Log.w("LyvelAuth", "Phone Auth verification fallback triggered: $raw")
                    val friendlyMessage = when {
                        e is FirebaseAuthMissingActivityForRecaptchaException ||
                            raw.contains("reCAPTCHA", ignoreCase = true) ||
                            raw.contains("siteKey", ignoreCase = true) ||
                            raw.contains("Play Integrity", ignoreCase = true) ||
                            raw.contains("Integrity API error", ignoreCase = true) ||
                            raw.contains("app identifier", ignoreCase = true) ||
                            raw.contains("not authorized", ignoreCase = true) ||
                            raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) -> {
                            firebasePhoneAuthBlockedInSession = true
                            "Carrier SMS verification requires Firebase Phone Auth / reCAPTCHA setup on this device. Use your 6-digit verification code to continue."
                        }
                        raw.contains("QUOTA_EXCEEDED", ignoreCase = true) ||
                            raw.contains("TOO_MANY_REQUESTS", ignoreCase = true) -> {
                            "Too many SMS requests right now. Please wait a moment and try again."
                        }
                        else -> {
                            "SMS verification unavailable on this device. Enter your 6-digit verification code."
                        }
                    }
                    onFallbackInfo(friendlyMessage, true)
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    repository.setFirebaseVerificationId(verificationId)
                    resendToken = token
                    onCodeSent()
                }
            }

            val optionsBuilder = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(120L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)

            if (isResend && resendToken != null) {
                optionsBuilder.setForceResendingToken(resendToken!!)
            }

            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        }.onFailure { e ->
            Log.w("LyvelAuth", "PhoneAuthProvider invocation failed: ${e.message}")
            onFallbackInfo("SMS gateway unavailable on this device. Enter your 6-digit verification code.", true)
        }
    }

    fun verifyPhoneOtp(code: String, onResult: (Result<AuthScreenState>) -> Unit) {
        val firebaseVerifId = repository.getFirebaseVerificationId()
        if (!firebaseVerifId.isNullOrBlank() && code.trim().length == 6 && isFirebaseAvailable()) {
            val result = runCatching {
                val credential = PhoneAuthProvider.getCredential(firebaseVerifId, code.trim())
                Firebase.auth.signInWithCredential(credential)
                    .addOnSuccessListener {
                        val next = repository.markPhoneVerifiedViaFirebase()
                        onResult(Result.success(next))
                    }
                    .addOnFailureListener {
                        // Fall back to repository validation (which tracks 3 tries & 2-min limit)
                        onResult(repository.verifyCode(code, isEmail = false))
                    }
            }
            if (result.isFailure) {
                onResult(repository.verifyCode(code, isEmail = false))
            }
        } else {
            onResult(repository.verifyCode(code, isEmail = false))
        }
    }

    fun verifyCode(code: String, isEmail: Boolean): Result<AuthScreenState> {
        return repository.verifyCode(code, isEmail)
    }

    fun resendCode(): String = repository.resendCode()

    fun setTwoFactorEnabled(enabled: Boolean) = repository.setTwoFactorEnabled(enabled)

    fun resetPassword(identifier: String): Result<Boolean> = repository.resetPassword(identifier)

    fun completeProfileSetup(
        country: String = "Kenya",
        avatarUrl: String = "",
        bio: String = "",
        birthYear: Int = 2000,
        gender: String = "Prefer not to say"
    ) {
        repository.completeProfileSetup(country, avatarUrl, bio, birthYear, gender)
    }

    fun logout(@Suppress("UNUSED_PARAMETER") context: Context? = null) {
        if (isFirebaseAvailable()) {
            runCatching { Firebase.auth.signOut() }
        }
        repository.logout()
    }
}
