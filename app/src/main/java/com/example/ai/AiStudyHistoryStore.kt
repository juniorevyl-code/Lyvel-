package com.example.ai

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "AiStudyHistoryStore"
private const val HISTORY_FILE_NAME = "lyvel_ai_study_history.json"
private const val MAX_PERSISTED_SESSIONS = 30
private const val MAX_PERSISTED_MESSAGES_PER_SESSION = 60

data class AiStudyPersistedData(
    val profile: AiStudyProfile = AiStudyProfile(),
    val sessions: List<AiStudySession> = emptyList(),
    val voiceEnabled: Boolean = true,
    val selectedSubjectId: String = "maths"
)

class AiStudyHistoryStore(
    private val historyFile: File
) {
    constructor(context: Context) : this(File(context.filesDir, HISTORY_FILE_NAME))

    fun load(): AiStudyPersistedData {
        if (!historyFile.exists() || historyFile.length() == 0L) {
            return AiStudyPersistedData()
        }
        return try {
            val root = JSONObject(historyFile.readText())
            val country = AiStudyCountry.fromNameOrNull(root.optString("country"))
                ?: AiStudyCountry.KENYA
            val curriculum = AiStudyCurriculum.fromNameOrNull(root.optString("curriculum"))
                ?: country.recommendedCurriculum
            val studentClass = root.optString("studentClass").ifBlank { curriculum.defaultClass }
            val isConfigured = root.optBoolean("isConfigured", false)

            val profile = AiStudyProfile(
                country = country,
                curriculum = curriculum,
                studentClass = studentClass,
                isConfigured = isConfigured
            )

            val voiceEnabled = root.optBoolean("voiceEnabled", true)
            val selectedSubjectId = root.optString("selectedSubjectId").ifBlank { "maths" }
            val sessionsJson = root.optJSONArray("sessions") ?: JSONArray()
            val sessions = buildList {
                for (i in 0 until sessionsJson.length()) {
                    val obj = sessionsJson.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").ifBlank { "Study Session" }
                    val subjectId = obj.optString("subjectId").ifBlank { "maths" }
                    val subjectLabel = obj.optString("subjectLabel").ifBlank { "Maths" }
                    val sessionCurriculum = AiStudyCurriculum.fromNameOrNull(obj.optString("curriculum"))
                        ?: curriculum
                    val updatedAtMs = obj.optLong("updatedAtMs", 0L)
                    val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (j in 0 until msgsArr.length()) {
                            val m = msgsArr.optJSONObject(j) ?: continue
                            val msgId = m.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val text = m.optString("text")
                            if (text.isBlank()) continue
                            add(
                                AiStudyMessage(
                                    id = msgId,
                                    isFromUser = m.optBoolean("isFromUser", true),
                                    text = text,
                                    timestampMs = m.optLong("timestampMs", 0L),
                                    subjectLabel = m.optString("subjectLabel").ifBlank { subjectLabel },
                                    toolTag = m.optString("toolTag").takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    }
                    if (messages.isNotEmpty()) {
                        add(
                            AiStudySession(
                                id = id,
                                title = title,
                                subjectId = subjectId,
                                subjectLabel = subjectLabel,
                                curriculum = sessionCurriculum,
                                messages = messages,
                                updatedAtMs = updatedAtMs
                            )
                        )
                    }
                }
            }
            AiStudyPersistedData(
                profile = profile,
                sessions = sessions.sortedByDescending { it.updatedAtMs },
                voiceEnabled = voiceEnabled,
                selectedSubjectId = selectedSubjectId
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read AI Study history: ${e.message}")
            AiStudyPersistedData()
        }
    }

    fun save(
        profile: AiStudyProfile,
        sessions: List<AiStudySession>,
        voiceEnabled: Boolean,
        selectedSubjectId: String
    ) {
        try {
            historyFile.parentFile?.mkdirs()
            val sessionsArray = JSONArray()
            sessions
                .filter { it.messages.isNotEmpty() }
                .sortedByDescending { it.updatedAtMs }
                .take(MAX_PERSISTED_SESSIONS)
                .forEach { session ->
                    val sessionObj = JSONObject().apply {
                        put("id", session.id)
                        put("title", session.title)
                        put("subjectId", session.subjectId)
                        put("subjectLabel", session.subjectLabel)
                        put("curriculum", session.curriculum.name)
                        put("updatedAtMs", session.updatedAtMs)
                        val msgsArray = JSONArray()
                        session.messages.takeLast(MAX_PERSISTED_MESSAGES_PER_SESSION).forEach { msg ->
                            msgsArray.put(
                                JSONObject().apply {
                                    put("id", msg.id)
                                    put("isFromUser", msg.isFromUser)
                                    put("text", msg.text)
                                    put("timestampMs", msg.timestampMs)
                                    put("subjectLabel", msg.subjectLabel)
                                    if (!msg.toolTag.isNullOrBlank()) {
                                        put("toolTag", msg.toolTag)
                                    }
                                }
                            )
                        }
                        put("messages", msgsArray)
                    }
                    sessionsArray.put(sessionObj)
                }

            val root = JSONObject().apply {
                put("country", profile.country.name)
                put("curriculum", profile.curriculum.name)
                put("studentClass", profile.studentClass)
                put("isConfigured", profile.isConfigured)
                put("voiceEnabled", voiceEnabled)
                put("selectedSubjectId", selectedSubjectId)
                put("sessions", sessionsArray)
            }
            historyFile.writeText(root.toString())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save AI Study history: ${e.message}")
        }
    }
}

fun stripMarkdownForSpeech(rawText: String): String {
    return rawText
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        .replace(Regex("\\*([^*]+)\\*"), "$1")
        .replace(Regex("(?m)^#{1,6}\\s+"), "")
        .replace(Regex("(?m)^[-*]\\s+"), "")
        .replace("`", "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
