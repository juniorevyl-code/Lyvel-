package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class OfflineSavedItem(
    val id: String,
    val itemType: String, // "REEL" or "POST"
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val isVerified: Boolean = false,
    val caption: String,
    val hashtags: List<String> = emptyList(),
    val remoteMediaUrl: String,
    val remoteVideoUrl: String? = null,
    val localMediaPath: String? = null,
    val localVideoPath: String? = null,
    val musicTitle: String = "Lyvel Original Audio",
    val musicArtist: String = "Lyvel Sound",
    val learnCategory: String? = null,
    val isAgeRestricted: Boolean = false,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val repostsCount: Int = 0,
    val viewsCount: Int = 0,
    val savedAt: Long = System.currentTimeMillis()
) {
    val hasOfflineVideo: Boolean
        get() = !localVideoPath.isNullOrBlank() && File(localVideoPath).exists()

    val hasOfflineMedia: Boolean
        get() = (!localMediaPath.isNullOrBlank() && File(localMediaPath).exists()) || hasOfflineVideo
}

object OfflineMediaStore {
    private const val TAG = "LyvelOfflineStore"
    private const val PREFS_NAME = "lyvel_offline_saves"
    private const val KEY_ITEMS = "saved_items_json"
    private const val DIR_NAME = "lyvel_offline"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun getOfflineDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun loadSavedItems(context: Context): List<OfflineSavedItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val hashtagsList = buildList {
                        val tagsJson = obj.optJSONArray("hashtags")
                        if (tagsJson != null) {
                            for (j in 0 until tagsJson.length()) {
                                add(tagsJson.optString(j))
                            }
                        }
                    }
                    val localMedia = obj.optString("localMediaPath", "").takeIf { it.isNotBlank() && File(it).exists() }
                    val localVideo = obj.optString("localVideoPath", "").takeIf { it.isNotBlank() && File(it).exists() }
                    add(
                        OfflineSavedItem(
                            id = obj.getString("id"),
                            itemType = obj.optString("itemType", "POST"),
                            authorId = obj.optString("authorId", ""),
                            authorName = obj.optString("authorName", ""),
                            authorAvatar = obj.optString("authorAvatar", ""),
                            isVerified = obj.optBoolean("isVerified", false),
                            caption = obj.optString("caption", ""),
                            hashtags = hashtagsList,
                            remoteMediaUrl = obj.optString("remoteMediaUrl", ""),
                            remoteVideoUrl = obj.optString("remoteVideoUrl", "").takeIf { it.isNotBlank() },
                            localMediaPath = localMedia,
                            localVideoPath = localVideo,
                            musicTitle = obj.optString("musicTitle", "Lyvel Original Audio"),
                            musicArtist = obj.optString("musicArtist", "Lyvel Sound"),
                            learnCategory = obj.optString("learnCategory", "").takeIf { it.isNotBlank() },
                            isAgeRestricted = obj.optBoolean("isAgeRestricted", false),
                            likesCount = obj.optInt("likesCount", 0),
                            commentsCount = obj.optInt("commentsCount", 0),
                            sharesCount = obj.optInt("sharesCount", 0),
                            repostsCount = obj.optInt("repostsCount", 0),
                            viewsCount = obj.optInt("viewsCount", 0),
                            savedAt = obj.optLong("savedAt", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.savedAt }
        }.getOrElse { e ->
            Log.w(TAG, "Failed to parse offline saved items: ${e.message}")
            emptyList()
        }
    }

    private fun persistSavedItems(context: Context, items: List<OfflineSavedItem>) {
        val array = JSONArray()
        items.forEach { item ->
            val tagsArray = JSONArray()
            item.hashtags.forEach { tagsArray.put(it) }
            val obj = JSONObject().apply {
                put("id", item.id)
                put("itemType", item.itemType)
                put("authorId", item.authorId)
                put("authorName", item.authorName)
                put("authorAvatar", item.authorAvatar)
                put("isVerified", item.isVerified)
                put("caption", item.caption)
                put("hashtags", tagsArray)
                put("remoteMediaUrl", item.remoteMediaUrl)
                put("remoteVideoUrl", item.remoteVideoUrl ?: "")
                put("localMediaPath", item.localMediaPath ?: "")
                put("localVideoPath", item.localVideoPath ?: "")
                put("musicTitle", item.musicTitle)
                put("musicArtist", item.musicArtist)
                put("learnCategory", item.learnCategory ?: "")
                put("isAgeRestricted", item.isAgeRestricted)
                put("likesCount", item.likesCount)
                put("commentsCount", item.commentsCount)
                put("sharesCount", item.sharesCount)
                put("repostsCount", item.repostsCount)
                put("viewsCount", item.viewsCount)
                put("savedAt", item.savedAt)
            }
            array.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, array.toString())
            .apply()
    }

    suspend fun saveItemOffline(context: Context, item: OfflineSavedItem): OfflineSavedItem = withContext(Dispatchers.IO) {
        val safeId = item.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = getOfflineDir(context)

        val localMediaPath = if (item.remoteMediaUrl.isNotBlank() && item.remoteMediaUrl != item.remoteVideoUrl) {
            cacheSourceToFile(
                context = context,
                sourceUrl = item.remoteMediaUrl,
                targetFile = File(dir, "${safeId}_thumb.jpg")
            )
        } else {
            null
        }

        val localVideoPath = if (!item.remoteVideoUrl.isNullOrBlank()) {
            cacheSourceToFile(
                context = context,
                sourceUrl = item.remoteVideoUrl,
                targetFile = File(dir, "${safeId}_video.mp4")
            )
        } else {
            null
        }

        val resolvedItem = item.copy(
            localMediaPath = localMediaPath ?: item.localMediaPath,
            localVideoPath = localVideoPath ?: item.localVideoPath,
            savedAt = System.currentTimeMillis()
        )

        val existing = loadSavedItems(context).filterNot { it.id == resolvedItem.id }
        persistSavedItems(context, listOf(resolvedItem) + existing)
        resolvedItem
    }

    fun removeSavedItem(context: Context, itemId: String): List<OfflineSavedItem> {
        val current = loadSavedItems(context)
        val removed = current.firstOrNull { it.id == itemId }
        removed?.localMediaPath?.let { path -> runCatching { File(path).delete() } }
        removed?.localVideoPath?.let { path -> runCatching { File(path).delete() } }
        val updated = current.filterNot { it.id == itemId }
        persistSavedItems(context, updated)
        return updated
    }

    private fun cacheSourceToFile(context: Context, sourceUrl: String, targetFile: File): String? {
        if (targetFile.exists() && targetFile.length() > 0L) {
            return targetFile.absolutePath
        }
        return runCatching {
            val uri = Uri.parse(sourceUrl)
            when (uri.scheme?.lowercase()) {
                "http", "https" -> {
                    val request = Request.Builder().url(sourceUrl).build()
                    httpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            Log.w(TAG, "Download failed (${response.code}) for $sourceUrl")
                            return@runCatching null
                        }
                        val body = response.body ?: return@runCatching null
                        FileOutputStream(targetFile).use { out ->
                            body.byteStream().use { input ->
                                input.copyTo(out)
                            }
                        }
                    }
                    if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else null
                }
                "content", "file" -> {
                    context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(targetFile).use { out ->
                            input.copyTo(out)
                        }
                    }
                    if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else null
                }
                else -> {
                    val file = File(sourceUrl)
                    if (file.exists()) {
                        file.copyTo(targetFile, overwrite = true)
                        targetFile.absolutePath
                    } else null
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed caching offline media ($sourceUrl): ${e.message}")
            runCatching { targetFile.delete() }
        }.getOrNull()
    }
}
