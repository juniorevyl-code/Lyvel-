package com.example.ai

enum class AiStudyCountry(
    val displayName: String,
    val flag: String,
    val recommendedCurriculum: AiStudyCurriculum
) {
    KENYA("Kenya", "🇰🇪", AiStudyCurriculum.KCSE),
    NIGERIA("Nigeria", "🇳🇬", AiStudyCurriculum.WAEC),
    GHANA("Ghana", "🇬🇭", AiStudyCurriculum.WAEC),
    SOUTH_AFRICA("South Africa", "🇿🇦", AiStudyCurriculum.CAPS),
    UK("UK", "🇬🇧", AiStudyCurriculum.GCSE_IGCSE),
    USA("USA", "🇺🇸", AiStudyCurriculum.SAT),
    INDIA("India", "🇮🇳", AiStudyCurriculum.CBSE),
    PAKISTAN("Pakistan", "🇵🇰", AiStudyCurriculum.GCSE_IGCSE),
    UGANDA("Uganda", "🇺🇬", AiStudyCurriculum.GENERAL_SCHOOL),
    TANZANIA("Tanzania", "🇹🇿", AiStudyCurriculum.GENERAL_SCHOOL),
    OTHER("Other", "🌍", AiStudyCurriculum.GENERAL_SCHOOL);

    companion object {
        fun fromNameOrNull(raw: String?): AiStudyCountry? =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            }
    }
}

enum class AiStudyCurriculum(
    val displayName: String,
    val shortLabel: String,
    val defaultClass: String
) {
    KCSE("KCSE", "KCSE", "Form 3"),
    WAEC("WAEC", "WAEC", "SSS 2"),
    GCSE_IGCSE("GCSE / IGCSE", "GCSE", "Year 10"),
    SAT("SAT / USA", "SAT", "Grade 11"),
    CBSE("CBSE", "CBSE", "Class 10"),
    CAPS("CAPS", "CAPS", "Grade 11"),
    GENERAL_SCHOOL("General School", "General", "Grade 10");

    fun getSubjects(): List<AiStudySubjectItem> = when (this) {
        KCSE -> listOf(
            AiStudySubjectItem("maths", "Maths", "Mathematics calculations and problem solving", "How do I solve quadratic equations step-by-step?"),
            AiStudySubjectItem("english", "English", "Grammar, comprehension and writing", "Explain direct and indirect speech with simple examples."),
            AiStudySubjectItem("kiswahili", "Kiswahili", "Sarufi, insha na msamiati", "Eleza ngeli za Kiswahili kwa mifano rahisi."),
            AiStudySubjectItem("biology", "Biology", "Cells, organisms and life processes", "Explain diffusion and osmosis in simple terms."),
            AiStudySubjectItem("chemistry", "Chemistry", "Elements, compounds and chemical reactions", "How do I calculate moles and molar mass?"),
            AiStudySubjectItem("physics", "Physics", "Forces, energy, electricity and waves", "Explain electrical resistance and current in a circuit."),
            AiStudySubjectItem("history", "History", "Historical events and societies", "Explain the main developments of modern governance."),
            AiStudySubjectItem("cre", "CRE", "Religious studies and ethics", "Explain moral principles on honesty and community values."),
            AiStudySubjectItem("business", "Business", "Trade, accounting and commerce", "Explain the difference between revenue and profit."),
            AiStudySubjectItem("geography", "Geography", "Landforms, climate and mapping", "Explain how mountains and valleys are formed.")
        )
        WAEC -> listOf(
            AiStudySubjectItem("maths", "Maths", "Mathematics calculations and algebra", "How do I solve simultaneous equations step-by-step?"),
            AiStudySubjectItem("english", "English", "Grammar, essays and comprehension", "Explain how to write an effective formal letter."),
            AiStudySubjectItem("biology", "Biology", "Plant and animal biology", "Explain the stages of plant photosynthesis simply."),
            AiStudySubjectItem("chemistry", "Chemistry", "Reactions, equations and bonding", "Explain factors that change reaction rates."),
            AiStudySubjectItem("physics", "Physics", "Mechanics, heat, light and electricity", "Explain laws of motion with everyday examples."),
            AiStudySubjectItem("economics", "Economics", "Markets, supply and demand", "Explain the concept of supply and demand curves."),
            AiStudySubjectItem("government", "Government", "Civics and systems of governance", "Explain the difference between federal and unitary systems."),
            AiStudySubjectItem("literature", "Literature", "Prose, poetry and literary devices", "Explain the difference between metaphor and simile.")
        )
        GCSE_IGCSE -> listOf(
            AiStudySubjectItem("maths", "Maths", "Core math, algebra and geometry", "How do I calculate percentage increase and interest?"),
            AiStudySubjectItem("english", "English", "Language skills and text analysis", "How do I structure an analytical essay paragraph?"),
            AiStudySubjectItem("science", "Science", "Combined science topics", "Explain the difference between renewable and non-renewable energy."),
            AiStudySubjectItem("biology", "Biology", "Living systems and organisms", "Explain how human digestion works step-by-step."),
            AiStudySubjectItem("chemistry", "Chemistry", "Atomic structure and chemical reactions", "Explain the difference between ionic and covalent bonds."),
            AiStudySubjectItem("physics", "Physics", "Energy stores, forces and waves", "How do I calculate speed, distance and time?"),
            AiStudySubjectItem("history", "History", "Key eras, diplomacy and people", "Explain the causes of major international agreements."),
            AiStudySubjectItem("geography", "Geography", "Natural environments and human geography", "Explain how river features change from source to mouth.")
        )
        SAT -> listOf(
            AiStudySubjectItem("math", "Math", "Algebra and quantitative reasoning", "How do I solve linear equations with fractions?"),
            AiStudySubjectItem("english", "English", "Reading passages and writing conventions", "Explain subject-verb agreement rules with examples."),
            AiStudySubjectItem("science", "Science", "Scientific reasoning and data interpretation", "How do I read charts and identify experimental variables?"),
            AiStudySubjectItem("history", "History", "Civics and historical contexts", "Explain the balance of power between government branches.")
        )
        CBSE -> listOf(
            AiStudySubjectItem("maths", "Maths", "Algebra, geometry and arithmetic", "How do I solve pairs of linear equations?"),
            AiStudySubjectItem("english", "English", "Grammar, letter writing and reading", "How do I write an analytical paragraph?"),
            AiStudySubjectItem("science", "Science", "Physics, chemistry and biology basics", "Explain the human circulatory system step-by-step."),
            AiStudySubjectItem("social_science", "Social Science", "History, civics and economic development", "Explain the role of local government in communities.")
        )
        CAPS -> listOf(
            AiStudySubjectItem("maths", "Maths", "Functions, calculus and mathematics", "How do I calculate gradient and slope of a line?"),
            AiStudySubjectItem("english", "English", "Language comprehension and writing", "Explain common figures of speech with simple examples."),
            AiStudySubjectItem("physical_sciences", "Physical Sciences", "Physics and chemistry principles", "How do I calculate acceleration from force and mass?"),
            AiStudySubjectItem("life_sciences", "Life Sciences", "Cell biology and genetics", "Explain DNA structure and cell division simply."),
            AiStudySubjectItem("history", "History", "Social movements and world history", "Explain the historical significance of human rights charters."),
            AiStudySubjectItem("geography", "Geography", "Weather, climate and settlements", "Explain how rainfall forms in different climates."),
            AiStudySubjectItem("business_studies", "Business Studies", "Business functions and enterprise", "Explain the key steps in starting a small business."),
            AiStudySubjectItem("accounting", "Accounting", "Financial statements and bookkeeping", "Explain debit and credit rules for beginners.")
        )
        GENERAL_SCHOOL -> listOf(
            AiStudySubjectItem("maths", "Maths", "Core math and problem solving", "How do I calculate percentages and fractions easily?"),
            AiStudySubjectItem("english", "English", "Grammar and essay writing", "How do I write a good conclusion for an essay?"),
            AiStudySubjectItem("science", "Science", "General natural sciences", "Explain the water cycle step-by-step."),
            AiStudySubjectItem("history", "History", "World civilizations and milestones", "Explain how agriculture changed human societies."),
            AiStudySubjectItem("geography", "Geography", "Continents, oceans and climates", "Explain why different seasons occur throughout the year.")
        )
    }

    companion object {
        fun fromNameOrNull(raw: String?): AiStudyCurriculum? =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true) ||
                    it.shortLabel.equals(raw, ignoreCase = true)
            }
    }
}

data class AiStudySubjectItem(
    val id: String,
    val label: String,
    val shortDescription: String,
    val samplePrompt: String
)

data class AiStudyProfile(
    val country: AiStudyCountry = AiStudyCountry.KENYA,
    val curriculum: AiStudyCurriculum = AiStudyCurriculum.GENERAL_SCHOOL,
    val studentClass: String = "Grade 10",
    val isConfigured: Boolean = false
)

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
    val subjectLabel: String = "General",
    val toolTag: String? = null
)

data class AiStudySession(
    val id: String,
    val title: String,
    val subjectId: String,
    val subjectLabel: String,
    val curriculum: AiStudyCurriculum,
    val messages: List<AiStudyMessage>,
    val updatedAtMs: Long
)

data class AiStudyUiState(
    val profile: AiStudyProfile = AiStudyProfile(),
    val showSetupDialog: Boolean = false,
    val sessions: List<AiStudySession> = emptyList(),
    val activeSessionId: String? = null,
    val selectedSubjectId: String = "maths",
    val isTyping: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val lastFailedSubjectId: String? = null,
    val voiceEnabled: Boolean = true,
    val speakingMessageId: String? = null
) {
    val activeSession: AiStudySession?
        get() = sessions.firstOrNull { it.id == activeSessionId }

    val activeMessages: List<AiStudyMessage>
        get() = activeSession?.messages.orEmpty()

    val currentSubjects: List<AiStudySubjectItem>
        get() = profile.curriculum.getSubjects()

    val selectedSubject: AiStudySubjectItem
        get() = currentSubjects.firstOrNull { it.id == selectedSubjectId }
            ?: currentSubjects.firstOrNull()
            ?: AiStudySubjectItem("general", "General", "General studies", "Ask any question...")
}
