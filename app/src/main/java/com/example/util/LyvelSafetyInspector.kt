package com.example.util

object LyvelSafetyInspector {
    private val forbiddenKeywords = setOf(
        "nude", "nsfw", "porn", "xxx", "naked", "kill", "murder", "blood", "suicide",
        "scam", "hack", "fraud", "free crypto", "casino", "betting", "gambling", "drugs"
    )

    data class SafetyResult(
        val isSafe: Boolean,
        val reason: String? = null
    )

    fun checkContent(caption: String, hashtags: List<String>): SafetyResult {
        val textToCheck = (caption + " " + hashtags.joinToString(" ")).lowercase()
        for (word in forbiddenKeywords) {
            if (textToCheck.contains(word)) {
                return SafetyResult(
                    false,
                    "This post is not safe for LYVEL. Please change it."
                )
            }
        }
        return SafetyResult(true)
    }
}
