package com.example.data

import com.example.model.Post
import com.example.model.QuizQuestion
import com.example.model.SchoolLesson
import com.example.model.SchoolLessonSection
import com.example.model.SchoolQuiz
import com.example.model.StudyGroup
import com.example.model.StudyGroupMessage

object LyvelSchoolData {

    val subjectTagOptions: List<Pair<String?, String>> = listOf(
        null to "None (Regular Post)",
        "kcse" to "KCSE",
        "kiswahili" to "Kiswahili",
        "maths" to "Maths",
        "school" to "School",
        "business" to "Business",
        "farming" to "Farming",
        "tech" to "Tech"
    )

    fun subjectLabelForKey(key: String?): String = when (key?.trim()?.lowercase()) {
        "kcse" -> "KCSE"
        "kiswahili" -> "Kiswahili"
        "maths" -> "Maths"
        "school" -> "School"
        "business" -> "Business"
        "farming" -> "Farming"
        "tech" -> "Tech"
        else -> "General"
    }

    val lessons: List<SchoolLesson> = listOf(
        SchoolLesson(
            id = "lesson_kcse_strategy",
            subjectKey = "kcse",
            subjectLabel = "KCSE",
            title = "KCSE Exam Command Words & Past Paper Strategy",
            level = "Form 3 & Form 4 • KNEC Prep",
            durationMinutes = 6,
            summary = "Master how KNEC examiners award marks in Paper 1 and Paper 2 across Sciences, Humanities, and Languages.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. Decode KNEC Command Words",
                    body = "• 'State' or 'Name': Give a short, direct fact with zero extra fluff.\n• 'Describe': Write step-by-step observations or features in logical order.\n• 'Explain': Always connect cause and effect ('because...', 'resulting in...').",
                    examTip = "In Biology & Chemistry, 2-mark 'Explain' questions award 1 mark for the point and 1 mark for the mechanism."
                ),
                SchoolLessonSection(
                    heading = "2. The 60-30-10 Time Split",
                    body = "Spend 10 minutes reading and tagging easy questions first, 60% of the exam solving high-confidence sections, and the final 30% tackling multi-step problems and verifying units.",
                    examTip = "Never leave calculation steps blank—method marks (M1) are awarded even if your final rounding slips."
                ),
                SchoolLessonSection(
                    heading = "3. Smart Past-Paper Loop",
                    body = "Solve one past paper under timed conditions, mark it strictly using the official marking scheme, and record every missed concept in a revision notebook.",
                    examTip = "Review missed topics within 48 hours and again after 7 days to lock them in before November exams."
                )
            ),
            relatedQuizId = "quiz_kcse_core"
        ),
        SchoolLesson(
            id = "lesson_kcse_biology",
            subjectKey = "kcse",
            subjectLabel = "KCSE",
            title = "KCSE Biology: Diffusion, Osmosis & Active Transport",
            level = "Form 1–4 • Biology Paper 1 & 2",
            durationMinutes = 8,
            summary = "Clear breakdown of physiological transport processes in plants and animals, plus practical visking tubing setups.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. Diffusion vs Osmosis",
                    body = "Diffusion moves particles (solids, liquids, gases) from high to low concentration down a gradient. Osmosis is strictly the movement of water molecules from a dilute (hypotonic) solution to a concentrated (hypertonic) solution across a semi-permeable membrane.",
                    examTip = "Always mention 'semi-permeable membrane' and 'water molecules' when defining osmosis in KCSE."
                ),
                SchoolLessonSection(
                    heading = "2. Plant Cells in Hypertonic Solutions",
                    body = "When placed in concentrated sugar or salt solution, a plant cell loses water by osmosis, the vacuole shrinks, and the cell membrane pulls away from the cell wall—a state called plasmolysis.",
                    examTip = "Animal cells lack a cell wall, so in pure water they swell and burst (haemolysis in red blood cells)."
                ),
                SchoolLessonSection(
                    heading = "3. Active Transport & Energy",
                    body = "Active transport moves ions against a concentration gradient using energy (ATP) from cellular respiration and carrier proteins—for example, mineral ion uptake by root hair cells.",
                    examTip = "Oxygen deficiency or respiratory poisons (like cyanide) stop active transport because ATP production halts."
                )
            ),
            relatedQuizId = "quiz_kcse_core"
        ),
        SchoolLesson(
            id = "lesson_kiswahili_ngeli",
            subjectKey = "kiswahili",
            subjectLabel = "Kiswahili",
            title = "Kiswahili: Ngeli za Nomino na Upatanisho wa Kisarufi",
            level = "Kidato cha 1–4 • Karatasi ya 2",
            durationMinutes = 7,
            summary = "Elewa ngeli kuu za Kiswahili (A-WA, KI-VI, M-MI, LI-YA, I-ZI) na jinsi ya kuepuka makosa ya kawaida katika sentensi.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. Ngeli ya A-WA (Viumbe Hai)",
                    body = "Hutumiwa kwa binadamu, wanyama, ndege, wadudu na samaki hata kama nomino huanza kwa kiambishi tofauti:\n• Mtoto mzuri anasoma -> Watoto wazuri wanasoma.\n• Kifaranga mdogo anakula -> Vifaranga wadogo wanakula.",
                    examTip = "Maneno kama 'kipepeo', 'chura', na 'ng'ombe' huingia katika ngeli ya A-WA kwa sababu ni viumbe hai!"
                ),
                SchoolLessonSection(
                    heading = "2. Ngeli ya KI-VI na M-MI",
                    body = "• KI-VI (vitu visivyo na uhai): Kitabu kimepotea -> Vitabu vimepotea.\n• M-MI (miti na mimea): Mti mrefu umeanguka -> Miti mirefu imeanguka.",
                    examTip = "Angalia maneno yanayoanza na 'ch-' na 'vy-' kama 'chakula / vyakula' na 'chombo / vyombo'—yamo katika KI-VI."
                ),
                SchoolLessonSection(
                    heading = "3. Mbinu za Insha Bora (Karatasi ya 1)",
                    body = "Kila insha ya kiwango cha juu ina kichwa chenye herufi kubwa, utangulizi wenye mvuto, aya zenye hoja moja kuu kila moja, matumizi sahihi ya methali/tamathali za usemi, na hitimisho thabiti.",
                    examTip = "Usirudie hoja ileile katika aya tofauti; tumia viunganishi kama 'Aidha', 'Hali kadhalika', na 'Kwa muhtasari'."
                )
            ),
            relatedQuizId = "quiz_kiswahili_sarufi"
        ),
        SchoolLesson(
            id = "lesson_kiswahili_fasihi",
            subjectKey = "kiswahili",
            subjectLabel = "Kiswahili",
            title = "Fasihi Simulizi: Tanzu, Methali na Ushairi",
            level = "KCSE Kiswahili • Karatasi ya 3",
            durationMinutes = 6,
            summary = "Muhtasari wa tanzu za fasihi simulizi, sifa za mashairi ya arudhi (mizani, vina, mishororo), na methali muhimu.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. Aina za Mashairi ya Arudhi",
                    body = "• Tathlitha: Ubeti wenye mishororo mitatu.\n• Tarbia: Ubeti wenye mishororo minne (maarufu zaidi katika KCSE).\n• Mizani: Idadi ya silabi katika kila mshororo (k.m. 8 + 8 = 16).",
                    examTip = "Unapochambua bahari ya shairi, taja idadi ya mishororo, vipande (ukwapi na utao), na mpangilio wa vina."
                ),
                SchoolLessonSection(
                    heading = "2. Sifa za Msimulizi Bora",
                    body = "Msimulizi hodari hutumia ishara za uso, mabadiliko ya sauti (kiimbo), uigizaji, na kuwashirikisha wasikilizaji kwa nyimbo au maswali ya balagha.",
                    examTip = "Eleza umuhimu wa kila sifa kwa hadhira ili kupata alama kamili katika maswali ya fasihi simulizi."
                )
            ),
            relatedQuizId = "quiz_kiswahili_sarufi"
        ),
        SchoolLesson(
            id = "lesson_maths_quadratics",
            subjectKey = "maths",
            subjectLabel = "Maths",
            title = "KCSE Maths: Quadratic Equations & Completing the Square",
            level = "Form 2–4 • Maths Paper 1 & 2",
            durationMinutes = 8,
            summary = "Solve quadratic equations quickly using factorization, completing the square, and the quadratic formula.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. Factorizing ax² + bx + c = 0",
                    body = "Find two numbers whose product is a×c and whose sum is b.\nExample: Solve 2x² + 5x + 2 = 0\nProduct = 4, Sum = 5 -> numbers are 4 and 1.\n2x² + 4x + x + 2 = 0 -> (2x + 1)(x + 2) = 0 -> x = -1/2 or x = -2.",
                    examTip = "Always check your two roots by substituting one back into the original equation."
                ),
                SchoolLessonSection(
                    heading = "2. Completing the Square",
                    body = "To rewrite x² + bx + c:\nHalve the coefficient of x, square it, add and subtract it.\nFor x² - 6x + 5 = 0 -> (x - 3)² - 9 + 5 = 0 -> (x - 3)² = 4 -> x = 5 or x = 1.",
                    examTip = "If the question says 'without using the formula or calculator, solve by completing the square', show the (x + p)² = q step clearly!"
                ),
                SchoolLessonSection(
                    heading = "3. The Quadratic Formula",
                    body = "x = (-b ± √(b² - 4ac)) / (2a). The discriminant Δ = b² - 4ac tells you the nature of roots: Δ > 0 (two real distinct roots), Δ = 0 (equal roots), Δ < 0 (no real roots).",
                    examTip = "Write down a, b, and c with their signs before substituting into the formula."
                )
            ),
            relatedQuizId = "quiz_maths_kcse"
        ),
        SchoolLesson(
            id = "lesson_maths_trig",
            subjectKey = "maths",
            subjectLabel = "Maths",
            title = "KCSE Maths: Trigonometry (SOH CAH TOA) & Bearings",
            level = "Form 2–4 • Geometry & Navigation",
            durationMinutes = 7,
            summary = "Master right-angled triangle ratios, angles of elevation/depression, and three-figure bearings.",
            sections = listOf(
                SchoolLessonSection(
                    heading = "1. SOH CAH TOA Ratios",
                    body = "• sin θ = Opposite / Hypotenuse\n• cos θ = Adjacent / Hypotenuse\n• tan θ = Opposite / Adjacent\nRemember the Kenyan 3-4-5 and 5-12-13 Pythagorean triples to save time!",
                    examTip = "Label the Opposite side relative to the angle θ—not always the vertical side."
                ),
                SchoolLessonSection(
                    heading = "2. Three-Figure Bearings",
                    body = "Bearings are always measured clockwise from North and written with 3 digits (e.g., 045° or 215°). Draw a North line at every point before calculating interior angles.",
                    examTip = "If the bearing of B from A is 070°, the bearing of A from B is 070° + 180° = 250°."
                )
            ),
            relatedQuizId = "quiz_maths_kcse"
        )
    )

    val quizzes: List<SchoolQuiz> = listOf(
        SchoolQuiz(
            id = "quiz_kcse_core",
            subjectKey = "kcse",
            subjectLabel = "KCSE",
            title = "KCSE Core Science & Exam Strategy Quiz",
            level = "5 Questions • Instant Marking",
            questions = listOf(
                QuizQuestion(
                    id = "q_kcse_1",
                    prompt = "Which physiological process moves water molecules across a semi-permeable membrane from a dilute to a concentrated solution?",
                    options = listOf("Diffusion", "Osmosis", "Active transport", "Transpiration"),
                    correctIndex = 1,
                    explanation = "Osmosis specifically involves water molecules crossing a semi-permeable membrane down a water potential gradient."
                ),
                QuizQuestion(
                    id = "q_kcse_2",
                    prompt = "What happens to an animal red blood cell placed in distilled (pure) water?",
                    options = listOf(
                        "It shrinks (crenation)",
                        "It becomes plasmolysed",
                        "It swells and bursts (haemolysis)",
                        "Nothing changes"
                    ),
                    correctIndex = 2,
                    explanation = "Animal cells lack a rigid cell wall, so continuous inward osmosis causes them to swell and burst (haemolysis)."
                ),
                QuizQuestion(
                    id = "q_kcse_3",
                    prompt = "Why do respiratory poisons like cyanide stop active transport in root hair cells?",
                    options = listOf(
                        "They dissolve the cell wall",
                        "They block ATP energy production needed for carrier proteins",
                        "They reverse osmosis",
                        "They evaporate soil water"
                    ),
                    correctIndex = 1,
                    explanation = "Active transport requires metabolic energy (ATP) generated during cellular respiration."
                ),
                QuizQuestion(
                    id = "q_kcse_4",
                    prompt = "In a KNEC exam question starting with 'Explain...', what earns full marks?",
                    options = listOf(
                        "Writing a single one-word label",
                        "Copying the question back",
                        "Stating the observation AND giving the scientific reason",
                        "Listing unrelated formulas"
                    ),
                    correctIndex = 2,
                    explanation = "'Explain' questions award marks for both the point/observation and the cause-and-effect mechanism."
                ),
                QuizQuestion(
                    id = "q_kcse_5",
                    prompt = "When a plant cell loses water in a concentrated salt solution and the cell membrane pulls away from the cell wall, it is called:",
                    options = listOf("Turgidity", "Plasmolysis", "Guttation", "Flaccidity"),
                    correctIndex = 1,
                    explanation = "Plasmolysis occurs when protoplasm shrinks away from the plant cell wall in a hypertonic solution."
                )
            )
        ),
        SchoolQuiz(
            id = "quiz_kiswahili_sarufi",
            subjectKey = "kiswahili",
            subjectLabel = "Kiswahili",
            title = "Kiswahili: Ngeli, Methali na Ushairi",
            level = "Maswali 5 • Sahihisha Papo Hapo",
            questions = listOf(
                QuizQuestion(
                    id = "q_kis_1",
                    prompt = "Nomino 'kipepeo' huingia katika ngeli ipi?",
                    options = listOf("KI-VI", "A-WA", "I-ZI", "LI-YA"),
                    correctIndex = 1,
                    explanation = "'Kipepeo' ni kiumbe hai (mdudu), hivyo hufuata upatanisho wa ngeli ya A-WA (Kipepeo mzuri anaruka / Vipepeo wazuri wanaruka)."
                ),
                QuizQuestion(
                    id = "q_kis_2",
                    prompt = "Kamilisha sentensi kwa wingi: 'Chakula kitamu kimepikwa.'",
                    options = listOf(
                        "Vyakula vitamu vimepikwa.",
                        "Machakula matamu yamepikwa.",
                        "Chakula vitamu vimepikwa.",
                        "Vyakula vitamu zimepikwa."
                    ),
                    correctIndex = 0,
                    explanation = "'Chakula' kipo katika ngeli ya KI-VI; wingi wake ni 'vyakula' na upatanisho wake ni 'vi-'."
                ),
                QuizQuestion(
                    id = "q_kis_3",
                    prompt = "Shairi lenye mishororo minne katika kila ubeti huitwa:",
                    options = listOf("Tathnia", "Tathlitha", "Tarbia", "Takhmisa"),
                    correctIndex = 2,
                    explanation = "Tarbia ni bahari ya shairi yenye mishororo minne kwa kila ubeti."
                ),
                QuizQuestion(
                    id = "q_kis_4",
                    prompt = "Maana ya methali 'Haraka haraka haina baraka' ni ipi?",
                    options = listOf(
                        "Kimbia kila unapotembea",
                        "Kufanya jambo kwa pupa husababisha makosa au hasara",
                        "Subira haifai maishani",
                        "Kazi zote lazima zifanywe usiku"
                    ),
                    correctIndex = 1,
                    explanation = "Methali hii inahimiza uangalifu na utulivu badala ya papara kazini."
                ),
                QuizQuestion(
                    id = "q_kis_5",
                    prompt = "Katika mshororo wa shairi la arudhi, kipande cha kwanza kabla ya kituo cha kati huitwa:",
                    options = listOf("Utao", "Ukwapi", "Mkarara", "Kibwagizo"),
                    correctIndex = 1,
                    explanation = "Mshororo wa vipande viwili huwa na Ukwapi (kipande cha kwanza) na Utao (kipande cha pili)."
                )
            )
        ),
        SchoolQuiz(
            id = "quiz_maths_kcse",
            subjectKey = "maths",
            subjectLabel = "Maths",
            title = "KCSE Maths: Quadratics, Trig & Bearings",
            level = "5 Questions • Step-by-Step Solutions",
            questions = listOf(
                QuizQuestion(
                    id = "q_math_1",
                    prompt = "What are the roots of x² - 5x + 6 = 0?",
                    options = listOf("x = 2 or x = 3", "x = -2 or x = -3", "x = 1 or x = 6", "x = -1 or x = 6"),
                    correctIndex = 0,
                    explanation = "Factorizing gives (x - 2)(x - 3) = 0, so x = 2 or x = 3."
                ),
                QuizQuestion(
                    id = "q_math_2",
                    prompt = "In a right-angled triangle, if Opposite = 6 cm and Hypotenuse = 10 cm, what is sin θ?",
                    options = listOf("0.8", "0.6", "0.75", "1.67"),
                    correctIndex = 1,
                    explanation = "sin θ = Opposite / Hypotenuse = 6 / 10 = 0.6."
                ),
                QuizQuestion(
                    id = "q_math_3",
                    prompt = "If the bearing of Town B from Town A is 065°, what is the bearing of Town A from Town B?",
                    options = listOf("115°", "245°", "295°", "180°"),
                    correctIndex = 1,
                    explanation = "Back bearing = 065° + 180° = 245°."
                ),
                QuizQuestion(
                    id = "q_math_4",
                    prompt = "When completing the square for x² + 8x + 3, what constant is added inside (x + p)²?",
                    options = listOf("p = 8", "p = 4", "p = 16", "p = 2"),
                    correctIndex = 1,
                    explanation = "Halve the coefficient of x: 8 / 2 = 4, giving (x + 4)² - 16 + 3 = (x + 4)² - 13."
                ),
                QuizQuestion(
                    id = "q_math_5",
                    prompt = "A ladder 5 m long leans against a vertical wall with its foot 3 m from the wall. How high up the wall does it reach?",
                    options = listOf("2 m", "4 m", "5 m", "8 m"),
                    correctIndex = 1,
                    explanation = "By Pythagoras: √(5² - 3²) = √(25 - 9) = √16 = 4 m (a classic 3-4-5 triangle)."
                )
            )
        )
    )

    val initialStudyGroups: List<StudyGroup> = listOf(
        StudyGroup(
            id = "sg_kcse_national",
            name = "KCSE 2026 National Revision Hub",
            schoolName = "All Kenyan High Schools",
            subjectKey = "kcse",
            subjectLabel = "KCSE",
            level = "Form 4 • National Prep",
            description = "Daily KNEC past paper discussions, marking scheme breakdowns, and exam tips across Kenya.",
            memberIds = listOf("lyvel_official", "juniorevyl", "aleckamani"),
            membersCount = 148,
            lastMessage = "Welcome! Drop today's Paper 1 or Paper 2 question for group help.",
            lastTimestamp = System.currentTimeMillis() - 900_000L,
            isJoined = false
        ),
        StudyGroup(
            id = "sg_alliance_maths",
            name = "Alliance High • KCSE Maths Circle",
            schoolName = "Alliance High School",
            subjectKey = "maths",
            subjectLabel = "Maths",
            level = "Form 3 & 4 • Paper 1 & 2",
            description = "Quadratic equations, vectors, calculus, trigonometry, and daily timed 10-minute challenges.",
            memberIds = listOf("juniorevyl", "lyveloficialdeveloper"),
            membersCount = 86,
            lastMessage = "Remember: draw a North line at every point before calculating bearings!",
            lastTimestamp = System.currentTimeMillis() - 2_400_000L,
            isJoined = false
        ),
        StudyGroup(
            id = "sg_kenya_high_kiswahili",
            name = "Kenya High • Kiswahili na Insha Lab",
            schoolName = "The Kenya High School",
            subjectKey = "kiswahili",
            subjectLabel = "Kiswahili",
            level = "Kidato cha 1–4 • Karatasi 1, 2 & 3",
            description = "Mazoezi ya ngeli, ufahamu, insha bora za KCSE, na uchambuzi wa fasihi.",
            memberIds = listOf("lyvel_official", "aleckamani"),
            membersCount = 74,
            lastMessage = "Tupe methali moja bora ya kutumia katika insha ya maadili!",
            lastTimestamp = System.currentTimeMillis() - 4_500_000L,
            isJoined = false
        ),
        StudyGroup(
            id = "sg_mombasa_bio",
            name = "Mombasa Coastal Scholars • Bio & Chem",
            schoolName = "Mombasa & Coast Schools",
            subjectKey = "kcse",
            subjectLabel = "KCSE",
            level = "Form 2–4 • Practicals & Theory",
            description = "Osmosis, organic chemistry, titration calculations, and coastal study meetups.",
            memberIds = listOf("aleckamani", "lyvel_official"),
            membersCount = 63,
            lastMessage = "Just posted osmosis practical notes on LYVEL School — check them out!",
            lastTimestamp = System.currentTimeMillis() - 7_200_000L,
            isJoined = false
        ),
        StudyGroup(
            id = "sg_nakuru_stem",
            name = "Nakuru & Rift Valley • STEM & Tech",
            schoolName = "Nakuru High & Partner Schools",
            subjectKey = "tech",
            subjectLabel = "Tech",
            level = "CBC & High School • Coding & Science",
            description = "Computer studies, Python basics, robotics, and school science fair projects.",
            memberIds = listOf("lyveloficialdeveloper", "juniorevyl"),
            membersCount = 52,
            lastMessage = "Anyone prepping a Computer Studies Form 4 project this term?",
            lastTimestamp = System.currentTimeMillis() - 10_800_000L,
            isJoined = false
        )
    )

    val initialMessagesByGroup: Map<String, List<StudyGroupMessage>> = mapOf(
        "sg_kcse_national" to listOf(
            StudyGroupMessage(
                id = "sgm_1",
                groupId = "sg_kcse_national",
                senderId = "juniorevyl",
                senderName = "juniorevyl",
                senderAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
                text = "Welcome to KCSE 2026 National Revision Hub! Share past paper questions or study goals here.",
                timestamp = System.currentTimeMillis() - 3_600_000L
            ),
            StudyGroupMessage(
                id = "sgm_2",
                groupId = "sg_kcse_national",
                senderId = "aleckamani",
                senderName = "aleckamani",
                senderAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
                text = "Tip from Mombasa: review KNEC command words (State vs Explain) before attempting Paper 2.",
                timestamp = System.currentTimeMillis() - 900_000L
            )
        ),
        "sg_alliance_maths" to listOf(
            StudyGroupMessage(
                id = "sgm_3",
                groupId = "sg_alliance_maths",
                senderId = "juniorevyl",
                senderName = "juniorevyl",
                senderAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
                text = "Remember: draw a North line at every point before calculating bearings!",
                timestamp = System.currentTimeMillis() - 2_400_000L
            )
        ),
        "sg_kenya_high_kiswahili" to listOf(
            StudyGroupMessage(
                id = "sgm_4",
                groupId = "sg_kenya_high_kiswahili",
                senderId = "lyvel_official",
                senderName = "lyvel_official",
                senderAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
                text = "Karibuni kwenye darasa la Kiswahili! Tupe methali moja bora ya kutumia katika insha ya maadili.",
                timestamp = System.currentTimeMillis() - 4_500_000L
            )
        ),
        "sg_mombasa_bio" to listOf(
            StudyGroupMessage(
                id = "sgm_5",
                groupId = "sg_mombasa_bio",
                senderId = "aleckamani",
                senderName = "aleckamani",
                senderAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
                text = "Just posted osmosis practical notes on LYVEL School — check them out!",
                timestamp = System.currentTimeMillis() - 7_200_000L
            )
        ),
        "sg_nakuru_stem" to listOf(
            StudyGroupMessage(
                id = "sgm_6",
                groupId = "sg_nakuru_stem",
                senderId = "lyveloficialdeveloper",
                senderName = "lyveloficialdeveloper",
                senderAvatar = LyvelDemoSeeder.LYVEL_LOGO_URI,
                text = "Anyone prepping a Computer Studies Form 4 project this term?",
                timestamp = System.currentTimeMillis() - 10_800_000L
            )
        )
    )

    val schoolPosts: List<Post> = listOf(
        Post(
            id = "school_post_kcse_1",
            authorId = "juniorevyl",
            authorName = "Junior Evyl",
            authorAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?w=1080&auto=format&fit=crop&q=80",
            caption = "KCSE 2026 Revision Tip: Solve one timed past paper every weekend and mark it strictly with the KNEC marking scheme. Check the full free lesson inside Learn -> Lessons!",
            hashtags = listOf("#kcse", "#lyvelschool", "#kenya", "#revision"),
            location = "Nairobi, Kenya",
            learnCategory = "kcse",
            likesCount = 184,
            commentsCount = 16,
            viewsCount = 920L,
            createdAt = System.currentTimeMillis() - 10_800_000L
        ),
        Post(
            id = "school_post_kiswahili_1",
            authorId = "aleckamani",
            authorName = "Alex Amani",
            authorAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = false,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1503676260728-1c00da094a0b?w=1080&auto=format&fit=crop&q=80",
            caption = "Kiswahili Insha Golden Rule: Kumbuka ngeli ya viumbe hai ni A-WA (k.m. 'Kipepeo mzuri anaruka'), si KI-VI! Jaribu maswali 5 ya Kiswahili kwenye kichupo cha Learn.",
            hashtags = listOf("#kiswahili", "#insha", "#kcse", "#kenya"),
            location = "Mombasa, Kenya",
            learnCategory = "kiswahili",
            likesCount = 142,
            commentsCount = 12,
            viewsCount = 740L,
            createdAt = System.currentTimeMillis() - 16_200_000L
        ),
        Post(
            id = "school_post_maths_1",
            authorId = "juniorevyl",
            authorName = "Junior Evyl",
            authorAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1635070041078-e363dbe005cb?w=1080&auto=format&fit=crop&q=80",
            caption = "KCSE Maths Paper 1 & 2 quick check: Always label Opposite, Adjacent, and Hypotenuse relative to the given angle θ before applying SOH CAH TOA!",
            hashtags = listOf("#maths", "#trigonometry", "#kcse", "#lyvelschool"),
            location = "Nairobi, Kenya",
            learnCategory = "maths",
            likesCount = 215,
            commentsCount = 21,
            viewsCount = 1080L,
            createdAt = System.currentTimeMillis() - 21_600_000L
        )
    )
}
