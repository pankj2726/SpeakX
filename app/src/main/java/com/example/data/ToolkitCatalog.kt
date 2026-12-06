package com.example.data

import com.example.model.IdiomEntry
import com.example.model.SlangEntry
import com.example.model.TenseAspect
import com.example.model.TenseGuide
import com.example.model.TenseTimeFrame

data class TenseQuizRound(
    val prompt: String,
    val timeLabel: String,
    val options: List<String>,
    val correctIndex: Int,
    val hinglishRule: String
)

data class IdiomSlangRound(
    val scenario: String,
    val tag: String, // "Idiom" or "Slang"
    val options: List<String>,
    val correctIndex: Int,
    val hinglishWhy: String,
    val spokenExample: String
)

object ToolkitCatalog {

    val all12Tenses: List<TenseGuide> = listOf(
        // PRESENT
        TenseGuide(
            id = "present_simple",
            name = "Present Simple",
            timeFrame = TenseTimeFrame.PRESENT,
            aspect = TenseAspect.SIMPLE,
            formula = "Subject + V1 (s/es for he/she/it)",
            hinglishCue = "Roz ki aadat, fact, ya routine ('Main roz padhta hoon').",
            hindiCue = "दैनिक आदत, तथ्य या दिनचर्या ('मैं रोज़ पढ़ता हूँ')।",
            whenToUse = "Daily habits, permanent facts, schedules, and stative verbs (know, own, like).",
            timelinePosition = 0.50f,
            isSpan = false,
            examples = listOf(
                "I practice speaking English for fifteen minutes every morning.",
                "She leads the design team in Bengaluru.",
                "The Rajdhani Express departs at 5 PM sharp."
            ),
            commonMistake = "He don't know the schedule.",
            correctedForm = "He doesn't know the schedule.",
            miniQuizPrompt = "Choose the crisp Present Simple form: 'My manager ___ every Monday morning.'",
            miniQuizOptions = listOf("review metrics", "reviews metrics", "is reviewing metrics"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "present_continuous",
            name = "Present Continuous",
            timeFrame = TenseTimeFrame.PRESENT,
            aspect = TenseAspect.CONTINUOUS,
            formula = "Subject + am / is / are + V-ing",
            hinglishCue = "Jo kaam ABHI chal raha hai ('Main abhi call par baat kar raha hoon').",
            hindiCue = "जो कार्य अभी इसी समय चल रहा है ('मैं अभी बात कर रहा हूँ')।",
            whenToUse = "Actions happening right at this moment or temporary projects this week/month.",
            timelinePosition = 0.52f,
            isSpan = true,
            examples = listOf(
                "I'm preparing for my product interview this week.",
                "They are finalizing the client proposal right now.",
                "You're sounding much more confident today!"
            ),
            commonMistake = "I am having a doubt about this.",
            correctedForm = "I have a quick question about this.",
            miniQuizPrompt = "Pick the right Present Continuous: 'Right now, our team ___ the new release.'",
            miniQuizOptions = listOf("tests", "is testing", "tested"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "present_perfect",
            name = "Present Perfect",
            timeFrame = TenseTimeFrame.PRESENT,
            aspect = TenseAspect.PERFECT,
            formula = "Subject + have / has + V3",
            hinglishCue = "Kaam ho chuka hai aur uska asar ABHI hai ('Maine email bhej diya hai').",
            hindiCue = "कार्य पूरा हो चुका है और उसका प्रभाव वर्तमान में है।",
            whenToUse = "Completed actions without a specific past date, life experiences, and recent news.",
            timelinePosition = 0.42f,
            isSpan = true,
            examples = listOf(
                "I have already shared the updated deck with the team.",
                "She has worked with global clients across three continents.",
                "Have you ever visited Ladakh?"
            ),
            commonMistake = "I have met him yesterday.",
            correctedForm = "I met him yesterday.",
            miniQuizPrompt = "Complete cleanly: 'We ___ three mock interviews so far this week.'",
            miniQuizOptions = listOf("did", "have completed", "are completing"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "present_perfect_continuous",
            name = "Present Perfect Continuous",
            timeFrame = TenseTimeFrame.PRESENT,
            aspect = TenseAspect.PERFECT_CONTINUOUS,
            formula = "Subject + have / has + been + V-ing",
            hinglishCue = "Purane time se shuru hua aur ABHI BHI chal raha hai ('since/for' ke saath).",
            hindiCue = "भूतकाल से शुरू होकर अभी तक लगातार चल रहा कार्य ('since/for')।",
            whenToUse = "Emphasis on duration of an ongoing activity from the past up to right now.",
            timelinePosition = 0.36f,
            isSpan = true,
            examples = listOf(
                "I have been working at this company since 2022.",
                "She has been practicing pronunciation for twenty minutes.",
                "We've been waiting for the client's approval all afternoon."
            ),
            commonMistake = "I am living in Pune since five years.",
            correctedForm = "I have been living in Pune for five years.",
            miniQuizPrompt = "Pick the accurate form: 'He ___ for this exam since January.'",
            miniQuizOptions = listOf("is preparing", "has been preparing", "prepared"),
            correctOptionIndex = 1
        ),

        // PAST
        TenseGuide(
            id = "past_simple",
            name = "Past Simple",
            timeFrame = TenseTimeFrame.PAST,
            aspect = TenseAspect.SIMPLE,
            formula = "Subject + V2 (or did/didn't + V1)",
            hinglishCue = "Beeta hua khatam kaam ('Kal maine call attend kiya').",
            hindiCue = "भूतकाल में पूरा हो चुका कार्य ('कल मैंने कॉल अटेंड किया')।",
            whenToUse = "Finished actions at a clear past time (yesterday, last week, in 2021).",
            timelinePosition = 0.22f,
            isSpan = false,
            examples = listOf(
                "I graduated from college in 2023.",
                "We launched the redesigned app last Friday.",
                "She didn't miss a single deadline all quarter."
            ),
            commonMistake = "I didn't knew about the change.",
            correctedForm = "I didn't know about the change.",
            miniQuizPrompt = "Fix the past verb: 'Yesterday, I ___ my first English presentation.'",
            miniQuizOptions = listOf("deliver", "delivered", "have delivered"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "past_continuous",
            name = "Past Continuous",
            timeFrame = TenseTimeFrame.PAST,
            aspect = TenseAspect.CONTINUOUS,
            formula = "Subject + was / were + V-ing",
            hinglishCue = "Past mein kisi khaas waqt par chal raha tha ('Jab tumne call kiya, main drive kar raha tha').",
            hindiCue = "भूतकाल के किसी विशेष क्षण में चल रहा कार्य।",
            whenToUse = "Background action in progress in the past, often interrupted by a Past Simple event.",
            timelinePosition = 0.26f,
            isSpan = true,
            examples = listOf(
                "I was reviewing the slides when the power went out.",
                "At 9 PM last night, we were wrapping up dinner.",
                "They were discussing the budget while I joined the call."
            ),
            commonMistake = "When I entered, everyone talked loudly.",
            correctedForm = "When I entered, everyone was talking loudly.",
            miniQuizPrompt = "Choose the natural flow: 'I ___ to the airport when the client called.'",
            miniQuizOptions = listOf("drove", "was driving", "am driving"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "past_perfect",
            name = "Past Perfect",
            timeFrame = TenseTimeFrame.PAST,
            aspect = TenseAspect.PERFECT,
            formula = "Subject + had + V3",
            hinglishCue = "Past ke bhi pehle khatam hua kaam ('Mere pahunchne se pehle train nikal chuki thi').",
            hindiCue = "भूतकाल की किसी घटना से भी पहले पूरा हो चुका कार्य।",
            whenToUse = "Clarifying which of two past actions happened first.",
            timelinePosition = 0.12f,
            isSpan = false,
            examples = listOf(
                "By the time I reached the station, the train had already left.",
                "She had prepared five stories before the HR round began.",
                "We realized we had sent the wrong attachment."
            ),
            commonMistake = "Before I joined, I already worked there.",
            correctedForm = "Before I joined full-time, I had already interned there.",
            miniQuizPrompt = "Pick the earlier past event: 'The meeting ___ before I logged in.'",
            miniQuizOptions = listOf("has started", "had started", "was starting"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "past_perfect_continuous",
            name = "Past Perfect Continuous",
            timeFrame = TenseTimeFrame.PAST,
            aspect = TenseAspect.PERFECT_CONTINUOUS,
            formula = "Subject + had + been + V-ing",
            hinglishCue = "Past mein kisi point tak lagatar chal raha tha ('Woh 2 ghante se wait kar rahi thi').",
            hindiCue = "भूतकाल की किसी घटना से पहले तक लगातार चल रहा कार्य।",
            whenToUse = "Showing duration of an activity leading up to a past milestone or cause.",
            timelinePosition = 0.16f,
            isSpan = true,
            examples = listOf(
                "I had been debugging that issue for three hours before I spotted the typo.",
                "They had been negotiating for weeks before signing the deal.",
                "She was tired because she had been presenting all day."
            ),
            commonMistake = "He was working for two hours when I arrived.",
            correctedForm = "He had been working for two hours when I arrived.",
            miniQuizPrompt = "Complete accurately: 'We ___ for 40 minutes before the cab finally arrived.'",
            miniQuizOptions = listOf("waited", "had been waiting", "have been waiting"),
            correctOptionIndex = 1
        ),

        // FUTURE
        TenseGuide(
            id = "future_simple",
            name = "Future Simple",
            timeFrame = TenseTimeFrame.FUTURE,
            aspect = TenseAspect.SIMPLE,
            formula = "Subject + will + V1 (or going to + V1)",
            hinglishCue = "Aane wale kal ka waada, decision, ya plan ('Main kal send kar dunga').",
            hindiCue = "भविष्य का निर्णय, वादा या योजना।",
            whenToUse = "Instant promises ('I'll handle it'), predictions, and decided plans ('going to').",
            timelinePosition = 0.78f,
            isSpan = false,
            examples = listOf(
                "I'll send you the calendar invite right after this call.",
                "We're going to launch the beta in July.",
                "You'll feel much more natural after two weeks of daily speaking."
            ),
            commonMistake = "I will to call you tomorrow.",
            correctedForm = "I will call you tomorrow.",
            miniQuizPrompt = "Choose the crisp promise: 'Don't worry—I ___ the client right now.'",
            miniQuizOptions = listOf("call", "will call", "am called"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "future_continuous",
            name = "Future Continuous",
            timeFrame = TenseTimeFrame.FUTURE,
            aspect = TenseAspect.CONTINUOUS,
            formula = "Subject + will + be + V-ing",
            hinglishCue = "Future ke kisi exact time par chal raha hoga ('Kal 3 baje main flight mein hunga').",
            hindiCue = "भविष्य के किसी निश्चित समय पर चल रहा होगा।",
            whenToUse = "Actions in progress at a specific future moment, or polite checks on someone's plans.",
            timelinePosition = 0.82f,
            isSpan = true,
            examples = listOf(
                "This time tomorrow, I'll be presenting to our leadership team.",
                "Will you be joining the Mumbai meetup on Saturday?",
                "Don't call at 4 PM—I'll be interviewing a candidate."
            ),
            commonMistake = "At 8 PM tomorrow I will watching the match.",
            correctedForm = "At 8 PM tomorrow I will be watching the match.",
            miniQuizPrompt = "Pick the smooth form: 'At 11 AM tomorrow, we ___ the quarterly demo.'",
            miniQuizOptions = listOf("will host", "will be hosting", "hosted"),
            correctOptionIndex = 1
        ),
        TenseGuide(
            id = "future_perfect",
            name = "Future Perfect",
            timeFrame = TenseTimeFrame.FUTURE,
            aspect = TenseAspect.PERFECT,
            formula = "Subject + will + have + V3",
            hinglishCue = "Future ki deadline tak khatam ho chuka hoga ('Friday tak maine finish kar liya hoga').",
            hindiCue = "भविष्य की किसी समय-सीमा तक पूरा हो चुका होगा।",
            whenToUse = "Committing to milestones completed BEFORE a future deadline ('by Friday', 'by 2027').",
            timelinePosition = 0.90f,
            isSpan = false,
            examples = listOf(
                "By Friday evening, I will have completed all six SpeakX chapters.",
                "She will have saved enough for her master's degree by December.",
                "By the time you land, we'll have booked the hotel."
            ),
            commonMistake = "By next week I will finish all tasks.",
            correctedForm = "By next week I will have finished all tasks.",
            miniQuizPrompt = "Lock the deadline commitment: 'By 6 PM, we ___ the final build.'",
            miniQuizOptions = listOf("will have shipped", "ship", "have shipped"),
            correctOptionIndex = 0
        ),
        TenseGuide(
            id = "future_perfect_continuous",
            name = "Future Perfect Continuous",
            timeFrame = TenseTimeFrame.FUTURE,
            aspect = TenseAspect.PERFECT_CONTINUOUS,
            formula = "Subject + will + have + been + V-ing",
            hinglishCue = "Future ke ek milestone tak kitna lamba waqt ho chuka hoga ('Next month mujhe yahan 3 saal ho jayenge').",
            hindiCue = "भविष्य के किसी बिंदु तक किसी कार्य को चलते हुए कितना समय हो चुका होगा।",
            whenToUse = "Highlighting total ongoing duration reached at a future anniversary or date.",
            timelinePosition = 0.88f,
            isSpan = true,
            examples = listOf(
                "Next month, I will have been leading this team for three years.",
                "By 8 PM, she will have been coding for ten hours straight.",
                "By December, you'll have been speaking English daily for six months."
            ),
            commonMistake = "Next year I will working here for five years.",
            correctedForm = "Next year I will have been working here for five years.",
            miniQuizPrompt = "Choose the milestone duration: 'By July, I ___ in Hyderabad for four years.'",
            miniQuizOptions = listOf("will live", "will have been living", "am living"),
            correctOptionIndex = 1
        )
    )

    val idiomsBank: List<IdiomEntry> = listOf(
        IdiomEntry(
            id = "idiom_same_page",
            phrase = "On the same page",
            category = "Workplace",
            literalTrap = "Reading the same physical page of a book",
            realMeaning = "Sharing the exact same understanding or agreement before acting.",
            hinglishNote = "Jab poori team ek hi plan aur samajh par agree ho.",
            hindiNote = "जब सभी लोग एक ही समझ और सहमति पर हों।",
            exampleSentence = "Let's do a quick five-minute sync so everyone is on the same page."
        ),
        IdiomEntry(
            id = "idiom_break_ice",
            phrase = "Break the ice",
            category = "Confidence",
            literalTrap = "Smashing frozen water",
            realMeaning = "Say or do something warm to remove initial awkwardness in a new group.",
            hinglishNote = "Naye logon ke saath shuruwati jhijhak khatam karke baat shuru karna.",
            hindiNote = "नए लोगों के साथ शुरुआती झिझक दूर कर बातचीत शुरू करना।",
            exampleSentence = "He cracked a light joke about Mumbai traffic to break the ice before the workshop."
        ),
        IdiomEntry(
            id = "idiom_ballpark",
            phrase = "Ballpark figure",
            category = "Workplace",
            literalTrap = "A statue in a stadium",
            realMeaning = "A rough, reasonable estimate of a number, cost, or timeline.",
            hinglishNote = "Lagbhag ya mota-mota andaza (exact number nahi, approx range).",
            hindiNote = "लगभग या अनुमानित संख्या/बजट।",
            exampleSentence = "Could you give me a ballpark figure for the event budget by tomorrow?"
        ),
        IdiomEntry(
            id = "idiom_hit_ground",
            phrase = "Hit the ground running",
            category = "Workplace",
            literalTrap = "Falling onto the floor and jogging",
            realMeaning = "Start a new job or project immediately with high energy and effectiveness.",
            hinglishNote = "Pehle hi din se bina time waste kiye full speed par kaam shuru kar dena.",
            hindiNote = "पहले ही दिन से पूरी ऊर्जा और दक्षता के साथ शुरुआत करना।",
            exampleSentence = "Because she prepared thoroughly, she hit the ground running in her new role."
        ),
        IdiomEntry(
            id = "idiom_silver_lining",
            phrase = "Every cloud has a silver lining",
            category = "Everyday",
            literalTrap = "Clouds containing metal",
            realMeaning = "Even difficult or disappointing situations have a hidden positive outcome.",
            hinglishNote = "Har buri situation ke peeche kuch na kuch accha zaroor chhupa hota hai.",
            hindiNote = "हर कठिन परिस्थिति में आशा की एक सकारात्मक किरण होती है।",
            exampleSentence = "Missing that flight was stressful, but the silver lining was meeting a future mentor in the lounge."
        ),
        IdiomEntry(
            id = "idiom_bite_bullet",
            phrase = "Bite the bullet",
            category = "Confidence",
            literalTrap = "Chewing actual metal",
            realMeaning = "Face a tough, uncomfortable task bravely and get it over with.",
            hinglishNote = "Himmat karke woh mushkil kaam kar hi daalna jise aap taal rahe the.",
            hindiNote = "हिम्मत जुटाकर कठिन लेकिन ज़रूरी कार्य को पूरा करना।",
            exampleSentence = "I decided to bite the bullet and volunteer to host Friday's all-hands demo."
        ),
        IdiomEntry(
            id = "idiom_piece_of_cake",
            phrase = "A piece of cake",
            category = "Everyday",
            literalTrap = "Eating dessert",
            realMeaning = "Something super easy to accomplish once you know how.",
            hinglishNote = "Bilkul aasaan kaam ('baayein haath ka khel').",
            hindiNote = "अत्यंत आसान कार्य।",
            exampleSentence = "After practicing five mock rounds, the actual HR interview felt like a piece of cake."
        ),
        IdiomEntry(
            id = "idiom_burn_midnight",
            phrase = "Burn the midnight oil",
            category = "Storytelling",
            literalTrap = "Lighting a lamp at 12 AM",
            realMeaning = "Stay up working or studying hard late into the night.",
            hinglishNote = "Raat bhar jaag kar khoob mehnat ya padhai karna.",
            hindiNote = "देर रात तक जागकर कड़ी मेहनत या अध्ययन करना।",
            exampleSentence = "Our engineering team burned the midnight oil to ship the Diwali campaign on time."
        ),
        IdiomEntry(
            id = "idiom_ball_in_court",
            phrase = "The ball is in your court",
            category = "Workplace",
            literalTrap = "Playing tennis",
            realMeaning = "It is now your turn to make a decision or take the next step.",
            hinglishNote = "Ab agla faisla ya kadam aapke haath mein hai.",
            hindiNote = "अब अगला निर्णय या कदम आपकी ज़िम्मेदारी है।",
            exampleSentence = "I've sent over the revised proposal, so the ball is in their court now."
        ),
        IdiomEntry(
            id = "idiom_once_blue_moon",
            phrase = "Once in a blue moon",
            category = "Everyday",
            literalTrap = "A moon turning blue",
            realMeaning = "Something that happens very rarely.",
            hinglishNote = "Kabhi-kabhaar, bahut hi kam ('Eid ka chaand').",
            hindiNote = "बहुत ही कम या दुर्लभ अवसर पर।",
            exampleSentence = "We both get so busy that we only catch up in person once in a blue moon."
        ),
        IdiomEntry(
            id = "idiom_speak_mind",
            phrase = "Speak your mind",
            category = "Confidence",
            literalTrap = "Talking to your brain",
            realMeaning = "Express your honest opinion clearly and respectfully.",
            hinglishNote = "Bina dare apni asli aur imaandar raay saamne rakhna.",
            hindiNote = "निडर होकर अपना ईमानदार विचार व्यक्त करना।",
            exampleSentence = "Our manager encourages everyone to speak their mind during retrospectives."
        ),
        IdiomEntry(
            id = "idiom_turning_point",
            phrase = "A blessing in disguise",
            category = "Storytelling",
            literalTrap = "A hidden costume",
            realMeaning = "Something that looked like bad luck at first, but led to something wonderful.",
            hinglishNote = "Shuru mein bura laga, par baad mein pata chala ki wahi sabse accha hua.",
            hindiNote = "जो शुरुआत में बुरा लगे, पर बाद में वरदान साबित हो।",
            exampleSentence = "Not getting that first job was a blessing in disguise—it led me to a much better team."
        )
    )

    val slangsBank: List<SlangEntry> = listOf(
        SlangEntry(
            id = "slang_no_brainer",
            term = "No-brainer",
            category = "Global Workplace",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "An obvious, easy decision that requires almost no debate.",
            hinglishNote = "Itna clear aur aasaan faisla ki zyada sochna hi na pade.",
            exampleSentence = "Upgrading our checkout speed was a total no-brainer.",
            formalAlternative = "A straightforward, high-value decision"
        ),
        SlangEntry(
            id = "slang_heads_up",
            term = "Heads-up",
            category = "Global Workplace",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "A friendly advance notice or quick warning before something happens.",
            hinglishNote = "Pehle se chhota sa alert ya jaankari de dena.",
            exampleSentence = "Quick heads-up: our standup is moving to 10:30 AM tomorrow.",
            formalAlternative = "Advance notice"
        ),
        SlangEntry(
            id = "slang_game_changer",
            term = "Game-changer",
            category = "Global Workplace",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "An idea, tool, or habit that completely transforms results for the better.",
            hinglishNote = "Koi aisi cheez jo poora game aur result badal de.",
            exampleSentence = "Practicing live voice calls every morning was a game-changer for my fluency.",
            formalAlternative = "A transformative improvement"
        ),
        SlangEntry(
            id = "slang_bandwidth",
            term = "Low on bandwidth",
            category = "Global Workplace",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "Currently at full capacity with no extra time or mental energy to take on more.",
            hinglishNote = "Abhi kaam itna zyada hai ki naya task lene ka time nahi hai.",
            exampleSentence = "I'm a bit low on bandwidth this week—can I pick this up on Monday?",
            formalAlternative = "At full capacity this week"
        ),
        SlangEntry(
            id = "slang_low_key",
            term = "Low-key",
            category = "Casual & Friends",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "Quietly, subtly, or secretly feeling something without making a big show.",
            hinglishNote = "Chupke se ya thoda sa quietly—bina zyada shor machaye.",
            exampleSentence = "I'm low-key nervous about tomorrow's demo, even though I practiced.",
            formalAlternative = "Slightly / quietly"
        ),
        SlangEntry(
            id = "slang_nailed_it",
            term = "Nailed it!",
            category = "Casual & Friends",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "Did something brilliantly and with total accuracy.",
            hinglishNote = "Kamaal kar diya! Bilkul spot-on performance!",
            exampleSentence = "Your opening story in the presentation—you completely nailed it!",
            formalAlternative = "Executed that exceptionally well"
        ),
        SlangEntry(
            id = "slang_vibe",
            term = "Good vibes / Vibe check",
            category = "Social Media",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "The emotional energy, mood, or atmosphere of a person or place.",
            hinglishNote = "Kisi jagah ya insaan ka overall mood aur positive energy.",
            exampleSentence = "That new cafe in Indiranagar has such chill weekend vibes.",
            formalAlternative = "Welcoming atmosphere"
        ),
        SlangEntry(
            id = "slang_ghosted",
            term = "Ghosted",
            category = "Casual & Friends",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "Suddenly stopping all replies or disappearing without explanation.",
            hinglishNote = "Achanak bina bataye messages/calls ka reply karna band kar dena.",
            exampleSentence = "The recruiter sounded super excited and then completely ghosted me for two weeks.",
            formalAlternative = "Stopped responding to follow-ups"
        ),
        SlangEntry(
            id = "slang_clutch",
            term = "Came in clutch",
            category = "Casual & Friends",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "Saved the day right at the critical, last-minute moment.",
            hinglishNote = "Bilkul aakhiri aur zaroori waqt par kamaal ki madad kar dena.",
            exampleSentence = "My power bank really came in clutch during the delayed flight.",
            formalAlternative = "Proved invaluable at a critical moment"
        ),
        SlangEntry(
            id = "slang_no_cap",
            term = "No cap / For real",
            category = "Social Media",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "Honestly, no exaggeration, 100% telling the truth.",
            hinglishNote = "Kasam se / sach mein, bina kisi jhooth ya exaggeration ke.",
            exampleSentence = "No cap, that street-side filter coffee beat every expensive cafe.",
            formalAlternative = "Genuinely / candidly"
        ),
        SlangEntry(
            id = "slang_deep_dive",
            term = "Deep dive",
            category = "Global Workplace",
            workSafe = true,
            safetyBadge = "Safe at Work",
            meaning = "A thorough, detailed examination of a topic or problem.",
            hinglishNote = "Kisi topic ki gehrai mein jaakar poora analysis karna.",
            exampleSentence = "Let's schedule a deep dive into customer retention next Tuesday.",
            formalAlternative = "Comprehensive analysis"
        ),
        SlangEntry(
            id = "slang_flex",
            term = "Subtle flex",
            category = "Social Media",
            workSafe = false,
            safetyBadge = "Friends Only",
            meaning = "Casually showing off an achievement without bragging loudly.",
            hinglishNote = "Aaram se apni achievement show-off kar dena.",
            exampleSentence = "Mentioning his 90-day English streak so casually was a nice subtle flex!",
            formalAlternative = "Modest highlight of an achievement"
        )
    )

    // --- New High-Engagement Game Banks ---

    val tenseTimeMachineBank: List<TenseQuizRound> = listOf(
        TenseQuizRound(
            prompt = "I ___ in Hyderabad since 2022.",
            timeLabel = "PAST -> NOW (DURATION)",
            options = listOf("am living", "have been living", "lived"),
            correctIndex = 1,
            hinglishRule = "'Since' ya 'for' ke saath ongoing time ke liye hamesha 'have been + ing' aata hai."
        ),
        TenseQuizRound(
            prompt = "She ___ about the rescheduled call yesterday.",
            timeLabel = "FINISHED PAST",
            options = listOf("didn't knew", "doesn't know", "didn't know"),
            correctIndex = 2,
            hinglishRule = "'Didn't' ke baad hamesha verb ka first form ('know') lagta hai."
        ),
        TenseQuizRound(
            prompt = "By Friday at 5 PM, we ___ the entire rollout.",
            timeLabel = "FUTURE DEADLINE",
            options = listOf("will have completed", "have completed", "completed"),
            correctIndex = 0,
            hinglishRule = "'By + future deadline' ke saath Future Perfect ('will have + V3') sabse crisp hai."
        ),
        TenseQuizRound(
            prompt = "I ___ the presentation when the Wi-Fi dropped.",
            timeLabel = "PAST BACKGROUND",
            options = listOf("presented", "was presenting", "am presenting"),
            correctIndex = 1,
            hinglishRule = "Past mein koi kaam chal raha tha jab doosra event hua -> 'was/were + ing'."
        ),
        TenseQuizRound(
            prompt = "Right now, I ___ two years of product experience.",
            timeLabel = "PRESENT FACT (STATIVE)",
            options = listOf("am having", "have", "having"),
            correctIndex = 1,
            hinglishRule = "Experience ya ownership ke liye kabhi 'am having' nahi—seedha 'I have'."
        ),
        TenseQuizRound(
            prompt = "The train ___ before we reached the platform.",
            timeLabel = "EARLIER OF TWO PAST EVENTS",
            options = listOf("had already left", "has already left", "was leaving"),
            correctIndex = 0,
            hinglishRule = "Do past events mein jo pehle hua uske liye Past Perfect ('had + V3')."
        ),
        TenseQuizRound(
            prompt = "This time tomorrow, I ___ on a flight to Goa.",
            timeLabel = "EXACT FUTURE MOMENT",
            options = listOf("will sit", "will be sitting", "am sitting"),
            correctIndex = 1,
            hinglishRule = "Future ke exact time par koi action chal raha hoga -> 'will be + ing'."
        ),
        TenseQuizRound(
            prompt = "___ you ever given a talk to 100 people?",
            timeLabel = "LIFE EXPERIENCE",
            options = listOf("Did", "Have", "Are"),
            correctIndex = 1,
            hinglishRule = "Life experience poochne ke liye 'Have you ever + V3' use hota hai."
        )
    )

    val idiomSlangDecoderBank: List<IdiomSlangRound> = listOf(
        IdiomSlangRound(
            scenario = "Your team is confused before a big launch. You want everyone aligned on the exact same plan.",
            tag = "Workplace Idiom",
            options = listOf("Break the ice", "Get on the same page", "Once in a blue moon"),
            correctIndex = 1,
            hinglishWhy = "'On the same page' ka matlab sab ek hi clear samajh aur agreement par hain.",
            spokenExample = "Let's sync for five minutes so we're all on the same page."
        ),
        IdiomSlangRound(
            scenario = "A client asks for a quick rough cost estimate before the formal quote is ready.",
            tag = "Workplace Idiom",
            options = listOf("A ballpark figure", "A silver lining", "A piece of cake"),
            correctIndex = 0,
            hinglishWhy = "'Ballpark figure' = rough, practical estimate (mota-mota andaza).",
            spokenExample = "I can share a ballpark figure today and the exact quote by Thursday."
        ),
        IdiomSlangRound(
            scenario = "You want to politely warn your manager in advance that Friday's demo might slip by an hour.",
            tag = "Work-Safe Slang",
            options = listOf("Ghosted", "Quick heads-up", "Subtle flex"),
            correctIndex = 1,
            hinglishWhy = "'Quick heads-up' office mein polite advance alert dene ka best tareeka hai.",
            spokenExample = "Quick heads-up: our design review might start at 3 PM instead of 2 PM."
        ),
        IdiomSlangRound(
            scenario = "A teammate asks if you can take on an extra project, and your week is completely packed.",
            tag = "Work-Safe Slang",
            options = listOf("Low on bandwidth", "No cap", "Came in clutch"),
            correctIndex = 0,
            hinglishWhy = "'Low on bandwidth' global offices mein politely 'I'm fully booked' bolne ka smart tareeka hai.",
            spokenExample = "I'm a bit low on bandwidth this week, but I'd love to help next Tuesday."
        ),
        IdiomSlangRound(
            scenario = "You've been putting off practicing spoken English out of fear, and finally decide to jump in bravely.",
            tag = "Confidence Idiom",
            options = listOf("Burn the midnight oil", "Bite the bullet", "Hit the ground running"),
            correctIndex = 1,
            hinglishWhy = "'Bite the bullet' = himmat karke mushkil par zaroori kadam utha lena.",
            spokenExample = "I decided to bite the bullet and start speaking in English every single morning."
        ),
        IdiomSlangRound(
            scenario = "Your friend lent you a spare charger right when your phone hit 1% before an Uber ride.",
            tag = "Casual Slang",
            options = listOf("Came in clutch", "Deep dive", "Ballpark figure"),
            correctIndex = 0,
            hinglishWhy = "'Came in clutch' = bilkul zaroori aakhiri waqt par bacha lena!",
            spokenExample = "Seriously, your spare charger came in clutch today!"
        )
    )
}
