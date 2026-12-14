package com.example.ai

enum class AiStudySubject(
    val label: String,
    val shortDescription: String,
    val samplePrompt: String
) {
    ALL_KCSE(
        label = "All KCSE",
        shortDescription = "Form 1–4 revision across all subjects",
        samplePrompt = "How do I balance chemical equations step-by-step?"
    ),
    MATHS(
        label = "Maths",
        shortDescription = "Algebra, trigonometry, calculus & vectors",
        samplePrompt = "Solve 2x^2 - 5x - 3 = 0 step-by-step."
    ),
    ENGLISH(
        label = "English",
        shortDescription = "Grammar, functional writing & set books",
        samplePrompt = "Explain direct vs indirect speech with KCSE examples."
    ),
    KISWAHILI(
        label = "Kiswahili",
        shortDescription = "Insha, fasihi, ngeli na sarufi",
        samplePrompt = "Eleza ngeli ya A-WA kwa mifano rahisi."
    ),
    BIOLOGY(
        label = "Biology",
        shortDescription = "Cells, genetics, ecology & human body",
        samplePrompt = "Explain osmosis and diffusion with simple examples."
    ),
    CHEMISTRY(
        label = "Chemistry",
        shortDescription = "Mole concept, acids, salts & organic",
        samplePrompt = "How do I calculate moles from mass and molar mass?"
    ),
    PHYSICS(
        label = "Physics",
        shortDescription = "Mechanics, waves, electricity & optics",
        samplePrompt = "Explain Ohm's Law and solve one circuit example."
    ),
    HISTORY(
        label = "History",
        shortDescription = "Kenyan, African & world history",
        samplePrompt = "What were the main causes of the Mau Mau uprising?"
    ),
    CRE(
        label = "CRE",
        shortDescription = "Christian Religious Education & ethics",
        samplePrompt = "Explain African traditional understanding of community."
    ),
    BUSINESS(
        label = "Business",
        shortDescription = "Trade, accounting & entrepreneurship",
        samplePrompt = "Explain the difference between a balance sheet and trial balance."
    ),
    GEOGRAPHY(
        label = "Geography",
        shortDescription = "Physical, mapwork & human geography",
        samplePrompt = "How are rift valleys formed? Give Kenyan examples."
    );

    companion object {
        fun fromNameOrNull(raw: String?): AiStudySubject? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class AiStudyTool(
    val label: String,
    val badgeText: String
) {
    EXPLAIN_TOPIC("Explain this topic", "Explain"),
    GIVE_QUIZ("Give me a Quiz", "Quiz"),
    SUMMARISE("Summarise", "Summary")
}

data class AiStudyMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMs: Long,
    val subjectLabel: String = AiStudySubject.ALL_KCSE.label,
    val toolTag: String? = null
)

data class AiStudySession(
    val id: String,
    val title: String,
    val subject: AiStudySubject,
    val messages: List<AiStudyMessage>,
    val updatedAtMs: Long
)

data class AiStudyUiState(
    val sessions: List<AiStudySession> = emptyList(),
    val activeSessionId: String? = null,
    val selectedSubject: AiStudySubject = AiStudySubject.MATHS,
    val isTyping: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val lastFailedSubject: AiStudySubject? = null,
    val voiceEnabled: Boolean = true,
    val speakingMessageId: String? = null
) {
    val activeSession: AiStudySession?
        get() = sessions.firstOrNull { it.id == activeSessionId }

    val activeMessages: List<AiStudyMessage>
        get() = activeSession?.messages.orEmpty()
}
