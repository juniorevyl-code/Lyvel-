package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

class LyvelApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
        com.example.notifications.LyvelNotificationHelper.createNotificationChannel(this)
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
            
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        }.onFailure { e ->
            Log.w("LyvelApp", "Firebase or App Check initialization warning: ${e.message}")
        }
    }
}
