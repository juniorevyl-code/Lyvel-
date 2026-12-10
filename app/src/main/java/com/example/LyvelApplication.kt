package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth

class LyvelApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
        signInAnonymously()
    }

    private fun initFirebaseSafely() {
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val fromResource = FirebaseOptions.fromResource(this)
                if (fromResource != null) {
                    FirebaseApp.initializeApp(this, fromResource)
                } else {
                    val options = FirebaseOptions.Builder()
                        .setApplicationId("1:381026126013:android:ac4deed9780c00bb894fd4")
                        .setApiKey("AIzaSyBcM_-Kijmfvai2_MOrFrtAVAaNtlWoa3I")
                        .setProjectId("gen-lang-client-0684453614")
                        .setStorageBucket("gen-lang-client-0684453614.firebasestorage.app")
                        .build()
                    FirebaseApp.initializeApp(this, options)
                }
                Log.i("LyvelApp", "Firebase successfully initialized in LyvelApplication")
            }
        }.onFailure { e ->
            Log.w("LyvelApp", "Firebase initialization fallback warning: ${e.message}")
        }
    }

    private fun signInAnonymously() {
        runCatching {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser == null) {
                auth.signInAnonymously()
                    .addOnSuccessListener {
                        Log.i("LyvelApp", "Signed in anonymously")
                    }
                    .addOnFailureListener { e ->
                        Log.w("LyvelApp", "Anonymous sign-in failed: ${e.message}")
                    }
            }
        }.onFailure { e ->
            Log.w("LyvelApp", "Anonymous sign-in error: ${e.message}")
        }
    }
}
