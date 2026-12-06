package com.example.data

import com.example.model.CefrLevel
import com.example.model.EnglishRegister
import com.example.model.GeneratedLesson
import com.example.model.LanguageSkill
import com.example.model.LessonComparison
import com.example.model.PronunciationDrill

data class RegisterSorterItem(
    val sentence: String,
    val correctCategory: String, // "Casual", "Formal", "Business"
    val hinglishWhy: String
)

data class ScrambleItem(
    val promptContext: String,
    val words: List<String>,
    val targetSentence: String,
    val hinglishHint: String
)

data class SpotMistakeItem(
    val sentence: String,
    val segments: List<String>,
    val wrongIndex: Int,
    val correctedSegment: String,
    val hinglishWhy: String
)

data class HinglishRaceItem(
    val hinglishPrompt: String,
    val targetRegister: EnglishRegister,
    val referenceEnglish: String
)

data class OfficeQuestScenario(
    val id: String,
    val title: String,
    val roleLabel: String,
    val register: EnglishRegister,
    val openingLine: String,
    val objective: String
)

data class VoiceScenario(
    val id: String,
    val title: String,
    val register: EnglishRegister,
    val badge: String,
    val opener: String
)

object CurriculumCatalog {

    val voiceScenarios = listOf(
        VoiceScenario(
            id = "mock_interview",
            title = "HR & Job Interview",
            register = EnglishRegister.INTERVIEW,
            badge = "CAREER",
            opener = "Welcome! Take a comfortable breath. Let us start with a classic question: Tell me about yourself and what excites you about this role."
        ),
        VoiceScenario(
            id = "office_standup",
            title = "Daily Team Standup",
            register = EnglishRegister.BUSINESS,
            badge = "OFFICE",
            opener = "Good morning! We are kicking off our 10-minute standup. What did you wrap up yesterday, and is anything blocking you today?"
        ),
        VoiceScenario(
            id = "indian_to_global",
            title = "Global Client Sync",
            register = EnglishRegister.INDIAN_TO_STANDARD,
            badge = "GLOBAL",
            opener = "Hi! Thanks for hopping on the call from India. Can we move our Friday demo earlier to Thursday afternoon?"
        ),
        VoiceScenario(
            id = "chai_casual",
            title = "Chai Break Free-Talk",
            register = EnglishRegister.CASUAL,
            badge = "CASUAL",
            opener = "Hey! Good to catch up over chai. How has your week been going so far?"
        ),
        VoiceScenario(
            id = "support_call",
            title = "Customer De-escalation",
            register = EnglishRegister.CUSTOMER_SUPPORT,
            badge = "SUPPORT",
            opener = "Hi, my order has been delayed for three days and nobody updated me. What is going on?"
        ),
        VoiceScenario(
            id = "presentation_qa",
            title = "Presentation Q&A",
            register = EnglishRegister.PRESENTATIONS,
            badge = "STAGE",
            opener = "Great slides! Before we wrap up, could you explain why your team chose this timeline?"
        )
    )

    val pronunciationDrills = listOf(
        PronunciationDrill(
            id = "vw_clarity",
            focusArea = "V vs W Clarity",
            targetPhrase = "We visited very vibrant villages in West Bengal.",
            phoneticGuide = "W = rounded lips (we, west) | V = top teeth gently on bottom lip (visited, very)",
            intelligibilityTipEnglish = "Keep your Indian rhythm! Just touch upper teeth lightly to lower lip on 'V' so listeners never confuse 'vest' and 'west'.",
            intelligibilityTipHinglish = "Apna natural Indian tone rakhein! Bas 'V' bolte waqt upar ke daant halke se neeche ke honth par lagayein, aur 'W' mein honth gol karein.",
            intelligibilityTipHindi = "अपना स्वाभाविक भारतीय लहजा रखें! बस 'V' बोलते समय ऊपर के दाँत हल्के से नीचे के होंठ पर लगाएँ और 'W' में होंठ गोल करें।"
        ),
        PronunciationDrill(
            id = "th_clarity",
            focusArea = "TH Smooth Release",
            targetPhrase = "Think through these three thoughtful themes together.",
            phoneticGuide = "Place tongue tip softly near upper teeth for crisp 'th' clarity",
            intelligibilityTipEnglish = "Aim for gentle airflow between tongue and teeth so 'three' sounds clearly distinct from 'tree'.",
            intelligibilityTipHinglish = "'Three' aur 'tree' mein farq clear rakhne ke liye jeebh ki nok ko upar ke daant ke paas laakar hawa nikaalein.",
            intelligibilityTipHindi = "'Three' और 'tree' में अंतर स्पष्ट रखने के लिए जीभ की नोक को ऊपर के दाँत के पास लाकर हवा निकालें।"
        ),
        PronunciationDrill(
            id = "word_stress_office",
            focusArea = "Word Stress (Office)",
            targetPhrase = "Let us develop a clear strategy to manage the project.",
            phoneticGuide = "de-VEL-op | STRAT-e-gy | MAN-age | PROJ-ect",
            intelligibilityTipEnglish = "Stressing the highlighted syllable makes any English accent instantly easy to follow on international calls.",
            intelligibilityTipHinglish = "CAPS wale syllable par halka zor dein (de-VEL-op, STRAT-e-gy)—isse global calls par har word crisp lagta hai.",
            intelligibilityTipHindi = "बड़े अक्षरों वाले हिस्से पर हल्का ज़ोर दें (de-VEL-op, STRAT-e-gy)—इससे अंतर्राष्ट्रीय कॉल पर हर शब्द स्पष्ट सुनाई देता है।"
        ),
        PronunciationDrill(
            id = "sh_s_clarity",
            focusArea = "S vs SH Distinction",
            targetPhrase = "She shared a short summary of the sales sheet.",
            phoneticGuide = "SH = softer, wider airflow | S = crisp narrow hiss",
            intelligibilityTipEnglish = "Slow down slightly on 'shared' and 'sheet' to keep 's' and 'sh' crisp and unmistakable.",
            intelligibilityTipHinglish = "'Shared' aur 'sheet' par thoda ruk kar clear 'sh' bolein, aur 'summary'/'sales' mein crisp 's'.",
            intelligibilityTipHindi = "'Shared' और 'sheet' पर थोड़ा ठहरकर स्पष्ट 'श' बोलें, और 'summary'/'sales' में साफ 'स'।"
        ),
        PronunciationDrill(
            id = "interview_cadence",
            focusArea = "Pacing & Pausing",
            targetPhrase = "In my previous role, I streamlined reporting, which saved five hours every week.",
            phoneticGuide = "Pause briefly at each comma (/) for confident executive pacing",
            intelligibilityTipEnglish = "Clear pausing matters far more than accent. Pause half a second at every comma.",
            intelligibilityTipHinglish = "Accent se zyada zaroori hai sahi pause! Har comma par aadha second rukein—confidence turant badhega.",
            intelligibilityTipHindi = "लहजे से ज़्यादा ज़रूरी सही विराम है! हर अल्पविराम पर आधा सेकंड रुकें—आत्मविश्वास तुरंत दिखेगा।"
        )
    )

    val registerSorterBank = listOf(
        RegisterSorterItem("Hey bro, wanna grab momos after work?", "Casual", "'Bro' aur 'wanna' doston ke saath casual baat-cheet hai."),
        RegisterSorterItem("Could we align on the Q4 roadmap before Thursday?", "Business", "'Align on roadmap' classic corporate/office business English hai."),
        RegisterSorterItem("I am writing to formally request an extension on the application deadline.", "Formal", "'Formally request' official/formal register hai."),
        RegisterSorterItem("Ping me once you push the update to staging.", "Business", "Workplace team collaboration ke liye crisp business English."),
        RegisterSorterItem("Kindly find enclosed the signed verification documents.", "Formal", "'Kindly find enclosed' official/formal documentation tone hai."),
        RegisterSorterItem("No worries at all, catch you this weekend!", "Casual", "Friendly, relaxed daily conversation register hai."),
        RegisterSorterItem("Let us circle back after reviewing the client metrics.", "Business", "Stakeholder & meeting language business register mein aati hai."),
        RegisterSorterItem("We regret to inform you that the office will remain closed tomorrow.", "Formal", "'We regret to inform you' standard formal notice hai."),
        RegisterSorterItem("That movie was crazy good, seriously!", "Casual", "'Crazy good' informal friends talk hai.")
    )

    val sentenceScrambleBank = listOf(
        ScrambleItem(
            promptContext = "Rescheduling a meeting politely (Standard Global English)",
            words = listOf("move", "Could", "earlier?", "we", "meeting", "the"),
            targetSentence = "Could we move the meeting earlier?",
            hinglishHint = "'Prepone' ki jagah 'move earlier' use karein."
        ),
        ScrambleItem(
            promptContext = "Introducing yourself in an interview",
            words = listOf("three", "years", "I", "have", "of", "experience."),
            targetSentence = "I have three years of experience.",
            hinglishHint = "Simple aur direct start karein: 'I have...'"
        ),
        ScrambleItem(
            promptContext = "Polite email follow-up",
            words = listOf("following", "I", "am", "up", "on", "my", "email."),
            targetSentence = "I am following up on my email.",
            hinglishHint = "'Revert back' ki jagah polite follow-up use karein."
        ),
        ScrambleItem(
            promptContext = "Asking for clarification on a call",
            words = listOf("you", "repeat", "Could", "last", "point?", "that"),
            targetSentence = "Could you repeat that last point?",
            hinglishHint = "Polite question hamesha 'Could you...' se start hota hai."
        ),
        ScrambleItem(
            promptContext = "Sharing a blocker at standup",
            words = listOf("waiting", "am", "I", "for", "client", "approval."),
            targetSentence = "I am waiting for client approval.",
            hinglishHint = "Subject + am + waiting for + object."
        )
    )

    val spotMistakeBank = listOf(
        SpotMistakeItem(
            sentence = "Myself Rohit and I work in Pune.",
            segments = listOf("Myself Rohit", "and I work", "in Pune."),
            wrongIndex = 0,
            correctedSegment = "I am Rohit",
            hinglishWhy = "Sentence ki shuruwat mein 'Myself' nahi bolte—'I am Rohit' ya 'My name is Rohit' bilkul sahi hai."
        ),
        SpotMistakeItem(
            sentence = "Please revert back to my email by evening.",
            segments = listOf("Please", "revert back", "to my email by evening."),
            wrongIndex = 1,
            correctedSegment = "reply",
            hinglishWhy = "'Revert' ka matlab wapas purani state mein jaana hota hai aur 'back' extra hai. Seedha 'reply' ya 'get back to me' use karein."
        ),
        SpotMistakeItem(
            sentence = "Can we prepone the client call to 3 PM?",
            segments = listOf("Can we", "prepone", "the client call to 3 PM?"),
            wrongIndex = 1,
            correctedSegment = "move up / move earlier",
            hinglishWhy = "'Prepone' Indian English mein chalta hai, par global calls par 'move up' ya 'move earlier' sabko turant samajh aata hai."
        ),
        SpotMistakeItem(
            sentence = "I didn't knew that the deadline changed.",
            segments = listOf("I", "didn't knew", "that the deadline changed."),
            wrongIndex = 1,
            correctedSegment = "didn't know",
            hinglishWhy = "'Did' ya 'didn't' ke saath hamesha verb ka first form (know) lagta hai, past form (knew) nahi."
        ),
        SpotMistakeItem(
            sentence = "She is having a meeting right now.",
            segments = listOf("She", "is having", "a meeting right now."),
            wrongIndex = 1,
            correctedSegment = "is in",
            hinglishWhy = "Currently meeting mein hone ke liye 'She is in a meeting' zyada natural aur crisp lagta hai."
        )
    )

    val hinglishRaceBank = listOf(
        HinglishRaceItem("Kya hum kal ki meeting thodi pehle rakh sakte hain?", EnglishRegister.BUSINESS, "Could we move tomorrow's meeting earlier?"),
        HinglishRaceItem("Mujhe is project par kaam karke kaafi seekhne ko mila.", EnglishRegister.INTERVIEW, "I learned a great deal working on this project."),
        HinglishRaceItem("Agar koi doubt ho toh mujhe ping kar dena.", EnglishRegister.EMAIL, "Feel free to reach out if you have any questions."),
        HinglishRaceItem("Aaj traffic bahut zyada tha, isliye thoda late ho gaya.", EnglishRegister.CASUAL, "Traffic was super heavy today, so I am running a bit late."),
        HinglishRaceItem("Aapki inconvenience ke liye maafi chahte hain, hum abhi fix kar rahe hain.", EnglishRegister.CUSTOMER_SUPPORT, "I apologize for the inconvenience—we are resolving this right away.")
    )

    val officeQuests = listOf(
        OfficeQuestScenario(
            id = "quest_interview",
            title = "Final Round Interview",
            roleLabel = "Hiring Manager",
            register = EnglishRegister.INTERVIEW,
            openingLine = "Thanks for joining! Tell me about a time you handled a tight deadline under pressure.",
            objective = "Give a clear, confident 3-step STAR answer without filler words."
        ),
        OfficeQuestScenario(
            id = "quest_client",
            title = "Global Client Escalation",
            roleLabel = "US Product Lead",
            register = EnglishRegister.BUSINESS,
            openingLine = "Hi there—our launch is Friday and the dashboard still shows old numbers. How are we getting back on track?",
            objective = "Acknowledge clearly, give a concrete ETA, and avoid Indianisms like 'do the needful'."
        ),
        OfficeQuestScenario(
            id = "quest_salary",
            title = "Appraisal & Promotion Chat",
            roleLabel = "Engineering Manager",
            register = EnglishRegister.FORMAL,
            openingLine = "Let us review your half-yearly performance. Why do you feel ready for the senior role?",
            objective = "Highlight measurable impact politely and assertively."
        )
    )

    fun starterLessonFor(
        register: EnglishRegister,
        skill: LanguageSkill,
        level: CefrLevel
    ): GeneratedLesson {
        val comparisons = when (register) {
            EnglishRegister.INDIAN_TO_STANDARD -> listOf(
                LessonComparison(
                    commonOrIndian = "Can we prepone the call?",
                    naturalTarget = "Could we move the call earlier?",
                    hinglishNote = "'Prepone' global teams ko confusing lag sakta hai; 'move earlier' ya 'bring forward' universally clear hai.",
                    hindiNote = "'Prepone' अंतर्राष्ट्रीय टीमों के लिए अस्पष्ट हो सकता है; 'move earlier' हर जगह आसानी से समझा जाता है।",
                    englishNote = "'Move earlier' or 'bring forward' is understood instantly across every global workplace."
                ),
                LessonComparison(
                    commonOrIndian = "Please do the needful and revert back.",
                    naturalTarget = "Could you please take care of this and let me know?",
                    hinglishNote = "'Do the needful' purana official phrase hai. Specific action bolna zyada professional lagta hai.",
                    hindiNote = "'Do the needful' पुराना वाक्यांश है। स्पष्ट कार्य बताना अधिक प्रोफेशनल लगता है।",
                    englishNote = "Modern business English prefers direct, polite action phrases over archaic expressions."
                ),
                LessonComparison(
                    commonOrIndian = "I passed out of college in 2022.",
                    naturalTarget = "I graduated from college in 2022.",
                    hinglishNote = "Global English mein 'passed out' ka matlab behosh hona hota hai! Degree ke liye hamesha 'graduated' bolein.",
                    hindiNote = "अंतर्राष्ट्रीय अंग्रेजी में 'passed out' का अर्थ बेहोश होना होता है! डिग्री के लिए 'graduated' बोलें।",
                    englishNote = "Outside India, 'passed out' means fainted; always use 'graduated' for completing a degree."
                )
            )
            EnglishRegister.INTERVIEW -> listOf(
                LessonComparison(
                    commonOrIndian = "Myself Priya, I am from Jaipur.",
                    naturalTarget = "Hi, I am Priya, based in Jaipur.",
                    hinglishNote = "Interview intro mein 'Myself' avoid karein—'I am Priya' confident aur natural lagta hai.",
                    hindiNote = "इंटरव्यू परिचय में 'Myself' से बचें—'I am Priya' आत्मविश्वासपूर्ण और स्वाभाविक लगता है।",
                    englishNote = "Start introductions with 'I am...' or 'My name is...' for an immediate polished impression."
                ),
                LessonComparison(
                    commonOrIndian = "My weakness is I work too hard.",
                    naturalTarget = "I used to spend too much time perfecting details, so now I time-box every task.",
                    hinglishNote = "Genuine improvement story batayein—pehle challenge, phir aapne use kaise sudhara.",
                    hindiNote = "असली सुधार की कहानी बताएँ—पहले चुनौती और फिर आपने उसे कैसे बेहतर बनाया।",
                    englishNote = "Frame weaknesses with a concrete habit you built to improve."
                )
            )
            EnglishRegister.EMAIL -> listOf(
                LessonComparison(
                    commonOrIndian = "PFA the report. Revert asap.",
                    naturalTarget = "I have attached the Q3 report. Could you share your feedback by 4 PM?",
                    hinglishNote = "Clear deadline aur warm closing dene se reply jaldi milta hai.",
                    hindiNote = "स्पष्ट समय-सीमा और विनम्र अनुरोध देने से उत्तर जल्दी मिलता है।",
                    englishNote = "Specify what is attached and include a clear, courteous timeline."
                ),
                LessonComparison(
                    commonOrIndian = "Gentle reminder for my approval.",
                    naturalTarget = "Following up on my request from Tuesday—let me know if you need any extra details.",
                    hinglishNote = "'Gentle reminder' kabhi-kabhi pushy lag sakta hai; 'Following up on...' zyada friendly hai.",
                    hindiNote = "'Gentle reminder' कभी-कभी सख्त लग सकता है; 'Following up on...' अधिक सौहार्दपूर्ण है।",
                    englishNote = "'Following up' keeps momentum without sounding impatient."
                )
            )
            else -> listOf(
                LessonComparison(
                    commonOrIndian = "Tell me what is the update.",
                    naturalTarget = "Could you share a quick update on where things stand?",
                    hinglishNote = "Direct order ki jagah 'Could you share...' use karne se tone respectful aur crisp banti hai.",
                    hindiNote = "सीधे आदेश के बजाय 'Could you share...' का उपयोग करने से लहजा विनम्र और स्पष्ट बनता है।",
                    englishNote = "Softening direct questions with 'Could you...' raises professionalism immediately."
                ),
                LessonComparison(
                    commonOrIndian = "I am having one doubt here.",
                    naturalTarget = "I have a quick question about this part.",
                    hinglishNote = "'Doubt' ki jagah 'question' bolna global conversations mein zyada natural hota hai.",
                    hindiNote = "'Doubt' के बजाय 'question' बोलना अंतर्राष्ट्रीय बातचीत में अधिक स्वाभाविक है।",
                    englishNote = "Use 'a quick question' instead of 'a doubt' when asking for clarification."
                )
            )
        }

        return GeneratedLesson(
            title = "${register.title}: ${skill.title} (${level.code})",
            register = register,
            skill = skill,
            level = level,
            overviewEnglish = "Master crisp ${skill.title.lowercase()} patterns for ${register.title.lowercase()} at ${level.code} (${level.label}) level.",
            overviewHinglish = "${register.title} mein apni ${skill.title.lowercase()} ko aur natural aur confident banayein (${level.code} level).",
            overviewHindi = "${register.title} में अपनी ${skill.title.lowercase()} को और अधिक स्पष्ट तथा आत्मविश्वासपूर्ण बनाएँ (${level.code} स्तर)।",
            comparisons = comparisons,
            practicePrompt = "Rewrite or respond naturally for a ${register.title.lowercase()} situation: \"${comparisons.first().commonOrIndian}\"",
            modelAnswer = comparisons.first().naturalTarget
        )
    }
}
