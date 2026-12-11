package com.example.media

sealed class UploadProgressState {
    object Idle : UploadProgressState()
    data class Compressing(val progress: Float) : UploadProgressState()
    data class Uploading(val progress: Float) : UploadProgressState()
    object SavingPost : UploadProgressState()
}
