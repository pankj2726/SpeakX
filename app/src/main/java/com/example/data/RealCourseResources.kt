package com.example.data

/**
 * Curated free, open-access English courses and study portals mapped to CEFR A1–C2.
 * All links are verified public HTTPS educational destinations opened in the system browser.
 */
object RealCourseResources {

    val all: List<CourseResource> = listOf(
        // A1 Beginner
        CourseResource(
            id = "res-a1-bc",
            level = "A1",
            provider = "British Council",
            title = "A1 Elementary Reading & Listening",
            topic = "Everyday basics",
            durationLabel = "Self-paced · Free",
            description = "Structured starter lessons covering greetings, family, daily routines, and short audio clips.",
            url = "https://learnenglish.britishcouncil.org/skills/reading/a1-reading"
        ),
        CourseResource(
            id = "res-a1-bbc",
            level = "A1",
            provider = "BBC Learning English",
            title = "English My Way & Easy Grammar",
            topic = "Survival English",
            durationLabel = "5–10 min units",
            description = "Clear audio-led beginner lessons designed for everyday situations and confidence building.",
            url = "https://www.bbc.co.uk/learningenglish/english/easy_course"
        ),
        CourseResource(
            id = "res-a1-voa",
            level = "A1",
            provider = "VOA Learning English",
            title = "Let's Learn English — Level 1",
            topic = "Guided course",
            durationLabel = "52 lessons",
            description = "Complete beginner speaking course with slow clear American English audio and transcripts.",
            url = "https://learningenglish.voanews.com/p/5644.html"
        ),

        // A2 Elementary
        CourseResource(
            id = "res-a2-bc",
            level = "A2",
            provider = "British Council",
            title = "A2 Pre-Intermediate Grammar",
            topic = "Tenses & questions",
            durationLabel = "Self-paced · Free",
            description = "Clear explanations and interactive drills for past simple, comparatives, and everyday phrasing.",
            url = "https://learnenglish.britishcouncil.org/grammar/a1-a2-grammar"
        ),
        CourseResource(
            id = "res-a2-cam",
            level = "A2",
            provider = "Cambridge English",
            title = "Activities for Learners (A1–A2)",
            topic = "Exam & daily skills",
            durationLabel = "Short exercises",
            description = "Official free listening, vocabulary, and grammar activities built by Cambridge Assessment.",
            url = "https://www.cambridgeenglish.org/learning-english/activities-for-learners/?level=basic"
        ),
        CourseResource(
            id = "res-a2-voa",
            level = "A2",
            provider = "VOA Learning English",
            title = "Let's Learn English — Level 2",
            topic = "Conversation",
            durationLabel = "30 lessons",
            description = "Builds longer everyday conversations around travel, work, and expressing opinions.",
            url = "https://learningenglish.voanews.com/p/6765.html"
        ),

        // B1 Intermediate
        CourseResource(
            id = "res-b1-bbc",
            level = "B1",
            provider = "BBC Learning English",
            title = "6 Minute English",
            topic = "Real-world topics",
            durationLabel = "6 min episodes",
            description = "Topical natural discussions with transcript, key vocabulary, and comprehension questions.",
            url = "https://www.bbc.co.uk/learningenglish/english/features/6-minute-english"
        ),
        CourseResource(
            id = "res-b1-bc",
            level = "B1",
            provider = "British Council",
            title = "B1 Intermediate Listening",
            topic = "Work & travel",
            durationLabel = "Self-paced · Free",
            description = "Natural dialogues with preparation tasks, full transcripts, and instant self-checks.",
            url = "https://learnenglish.britishcouncil.org/skills/listening/b1-listening"
        ),
        CourseResource(
            id = "res-b1-yg",
            level = "B1",
            provider = "YouGlish",
            title = "Real Pronunciation in Context",
            topic = "Accent & stress",
            durationLabel = "Search any word",
            description = "Hear any English word spoken naturally inside thousands of real talks and interviews.",
            url = "https://youglish.com/"
        ),

        // B2 Upper Intermediate
        CourseResource(
            id = "res-b2-bc",
            level = "B2",
            provider = "British Council",
            title = "B1–B2 Grammar Reference",
            topic = "Conditionals & passive",
            durationLabel = "Self-paced · Free",
            description = "Deep practice on reported speech, conditionals, modals, and complex sentence connectors.",
            url = "https://learnenglish.britishcouncil.org/grammar/b1-b2-grammar"
        ),
        CourseResource(
            id = "res-b2-cam",
            level = "B2",
            provider = "Cambridge English",
            title = "Write & Improve",
            topic = "Automated feedback",
            durationLabel = "Free essays",
            description = "Submit short answers or workplace emails and receive instant CEFR-level writing feedback.",
            url = "https://writeandimprove.com/"
        ),
        CourseResource(
            id = "res-b2-bbc",
            level = "B2",
            provider = "BBC Learning English",
            title = "The English We Speak",
            topic = "Idioms & phrases",
            durationLabel = "3 min episodes",
            description = "Short audio lessons on current idioms, natural expressions, and workplace slang.",
            url = "https://www.bbc.co.uk/learningenglish/english/features/the-english-we-speak"
        ),

        // C1 Advanced
        CourseResource(
            id = "res-c1-bc",
            level = "C1",
            provider = "British Council",
            title = "C1 Advanced Reading & Grammar",
            topic = "Precision & nuance",
            durationLabel = "Self-paced · Free",
            description = "Long-form analytical reading passages, inversion, hedging, and formal register practice.",
            url = "https://learnenglish.britishcouncil.org/grammar/c1-grammar"
        ),
        CourseResource(
            id = "res-c1-owl",
            level = "C1",
            provider = "Purdue OWL",
            title = "Professional & Academic Writing",
            topic = "Style & clarity",
            durationLabel = "Reference guide",
            description = "University-grade guides on concise prose, persuasive arguments, and formal communication.",
            url = "https://owl.purdue.edu/owl/english_as_a_second_language/index.html"
        ),
        CourseResource(
            id = "res-c1-cam",
            level = "C1",
            provider = "Cambridge English",
            title = "Proficient Learner Activities",
            topic = "Exam-grade drills",
            durationLabel = "C1–C2 exercises",
            description = "High-level nuance, collocation, and listening inference tasks.",
            url = "https://www.cambridgeenglish.org/learning-english/activities-for-learners/?level=proficient"
        ),

        // C2 Mastery
        CourseResource(
            id = "res-c2-guten",
            level = "C2",
            provider = "Project Gutenberg",
            title = "Classic English Literature Library",
            topic = "Novels & essays",
            durationLabel = "70,000+ free books",
            description = "Read unabridged public-domain English novels, biographies, and classic short stories.",
            url = "https://www.gutenberg.org/"
        ),
        CourseResource(
            id = "res-c2-bc",
            level = "C2",
            provider = "British Council",
            title = "C1–C2 Business & Rhetoric",
            topic = "Executive fluency",
            durationLabel = "Case studies",
            description = "Negotiation, leadership meetings, presentations, and persuasive speaking in natural English.",
            url = "https://learnenglish.britishcouncil.org/business-english"
        ),
        CourseResource(
            id = "res-c2-ox",
            level = "C2",
            provider = "Oxford Dictionaries",
            title = "Oxford Learner's Word Lists",
            topic = "Oxford 3000 & 5000",
            durationLabel = "Reference · Free",
            description = "Master the highest-value academic and native-level English vocabulary with IPA audio.",
            url = "https://www.oxfordlearnersdictionaries.com/wordlists/oxford3000-5000"
        )
    )

    fun forLevel(level: String): List<CourseResource> =
        all.filter { it.level.equals(level, ignoreCase = true) }
            .ifEmpty { all.filter { it.level == "A1" } }
}
