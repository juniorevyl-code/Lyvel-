package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleSignInHelper {
    private const val TAG = "LyvelGoogleSignIn"

    fun performGoogleSignIn(
        context: Context,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        val activity = context.findActivity() ?: run {
            onError("Unable to launch Google Sign-In without an Activity context.")
            return
        }

        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()

        scope.launch {
            try {
                if (clientId.isNotEmpty()) {
                    val credentialManager = CredentialManager.create(context)
                    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

                    val result = credentialManager.getCredential(activity, request)
                    val credential = result.credential
                    if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val idToken = googleIdTokenCredential.idToken
                        val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                        Firebase.auth.signInWithCredential(authCredential).await()
                        onSuccess()
                    } else {
                        onError("Unexpected credential format received.")
                    }
                } else {
                    val provider = OAuthProvider.newBuilder("google.com").build()
                    Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
                    onSuccess()
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In was cancelled by user: ${e.message}")
                onCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val msg = when {
                    e.message?.contains("network", true) == true -> "Network error during Google Sign-In."
                    e.message?.contains("canceled", true) == true -> "Google Sign-In cancelled."
                    else -> e.localizedMessage ?: "Google Sign-In failed. Please try again."
                }
                onError(msg)
            }
        }
    }
}
