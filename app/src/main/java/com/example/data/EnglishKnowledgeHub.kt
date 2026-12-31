package com.example.data

/**
 * Curated English Knowledge Hub combining:
 * 1. Learning methods, writing tips, AI practice playbooks, and verified open-access HTTPS
 *    resource links adapted from `yvoronoy/awesome-english` (CC0-1.0 Public Domain).
 * 2. Original, copyright-clean SpeakX bilingual (EN + HI + Hinglish) spoken-English study packs
 *    covering core everyday fluency topics: daily-use sentences, V1/V2/V3 verb forms, one-word
 *    substitutions, Greek/Latin root words, interview blueprints, business email/Indianism upgrades,
 *    daily communication habits, and clear pronunciation traps.
 *
 * Pure Kotlin (no Android framework dependencies) so all integrity checks run cleanly on JVM.
 */
object EnglishKnowledgeHub {

    const val AWESOME_ENGLISH_ATTRIBUTION =
        "Learning methods, writing tips, and curated free links adapted from yvoronoy/awesome-english (CC0-1.0)."

    const val ORIGINAL_PACKS_ATTRIBUTION =
        "Original spoken-English phrases, verb tables, vocabulary builders, and career templates authored for SpeakX."

    enum class Tab(val label: String) {
        PHRASES("Daily Phrases"),
        VERBS("Verb Forms"),
        VOCAB("Vocab Builders"),
        CAREER("Career & Email"),
        METHODS("Methods & Habits"),
        RESOURCES("Free Resources")
    }

    data class DailyPhrase(
        val id: String,
        val situation: String,
        val english: String,
        val hindi: String,
        val hinglish: String,
        val tone: String = "Natural"
    )

    data class VerbFormEntry(
        val id: String,
        val v1: String,
        val v2: String,
        val v3: String,
        val hindi: String,
        val example: String,
        val irregular: Boolean = true
    )

    data class OneWordEntry(
        val id: String,
        val word: String,
        val definition: String,
        val hindi: String,
        val example: String
    )

    data class RootWordEntry(
        val id: String,
        val root: String,
        val meaning: String,
        val hindi: String,
        val examples: List<String>
    )

    data class CareerTemplate(
        val id: String,
        val group: String,
        val label: String,
        val avoidOrPrompt: String,
        val naturalEnglish: String,
        val hindiTip: String
    )

    data class LearningMethod(
        val id: String,
        val category: String,
        val title: String,
        val summary: String,
        val howToUseInSpeakX: String,
        val url: String? = null
    )

    data class PronunciationTip(
        val id: String,
        val word: String,
        val stressedGuide: String,
        val tip: String,
        val hindiTip: String
    )

    data class CuratedResource(
        val id: String,
        val category: String,
        val level: String,
        val title: String,
        val description: String,
        val url: String
    )

    // ------------------------------------------------------------------------
    // 1. Original Daily-Use Spoken Sentences (6 real-life situations × 6 = 36)
    // ------------------------------------------------------------------------
    val dailyPhrases: List<DailyPhrase> = listOf(
        // Everyday Home
        DailyPhrase("dp-01", "Home", "Could you turn the fan down a bit?", "क्या आप पंखा थोड़ा धीमा कर सकते हैं?", "Kya aap pankha thoda dheema kar sakte hain?", "Polite"),
        DailyPhrase("dp-02", "Home", "I'll be ready in ten minutes.", "मैं दस मिनट में तैयार हो जाऊँगा।", "Main dus minute mein ready ho jaaunga.", "Natural"),
        DailyPhrase("dp-03", "Home", "Let's wrap this up and have dinner.", "चलिए इसे खत्म करते हैं और खाना खाते हैं।", "Chaliye isse khatam karke dinner karte hain.", "Casual"),
        DailyPhrase("dp-04", "Home", "Did you lock the front door?", "क्या आपने मुख्य दरवाज़ा बंद कर दिया?", "Kya aapne main door lock kar diya?", "Natural"),
        DailyPhrase("dp-05", "Home", "I'm just grabbing a quick cup of tea.", "मैं बस जल्दी से एक कप चाय ले रहा हूँ।", "Main bas jaldi se ek cup chai le raha hoon.", "Casual"),
        DailyPhrase("dp-06", "Home", "Could we leave this for tomorrow morning?", "क्या हम इसे कल सुबह के लिए छोड़ सकते हैं?", "Kya hum isse kal subah ke liye chhod sakte hain?", "Polite"),
        // Office & Work
        DailyPhrase("dp-07", "Office", "Could you walk me through this update?", "क्या आप मुझे यह अपडेट समझा सकते हैं?", "Kya aap mujhe ye update samjha sakte hain?", "Professional"),
        DailyPhrase("dp-08", "Office", "I'll get back to you by 4 PM today.", "मैं आज शाम 4 बजे तक आपको जवाब दूँगा।", "Main aaj shaam 4 baje tak reply kar dunga.", "Professional"),
        DailyPhrase("dp-09", "Office", "Let's double-check the numbers before sending.", "भेजने से पहले आँकड़ों की दोबारा जाँच कर लेते हैं।", "Bhejne se pehle numbers double-check kar lete hain.", "Professional"),
        DailyPhrase("dp-10", "Office", "I'm running a few minutes behind schedule.", "मैं समय से कुछ मिनट पीछे चल रहा हूँ।", "Main kuch minute late chal raha hoon.", "Polite"),
        DailyPhrase("dp-11", "Office", "That makes sense — let's move ahead.", "यह सही लगता है — चलिए आगे बढ़ते हैं।", "Ye sahi lag raha hai — aage badhte hain.", "Natural"),
        DailyPhrase("dp-12", "Office", "Could you clarify what you need by Friday?", "क्या आप स्पष्ट कर सकते हैं कि शुक्रवार तक क्या चाहिए?", "Kya aap clear kar sakte hain Friday tak kya chahiye?", "Professional"),
        // Phone Calls
        DailyPhrase("dp-13", "Phone", "Sorry, your voice is breaking up a little.", "माफ़ कीजिए, आपकी आवाज़ थोड़ी कट रही है।", "Sorry, aapki aawaz thodi cut rahi hai.", "Polite"),
        DailyPhrase("dp-14", "Phone", "Could I call you back in five minutes?", "क्या मैं आपको पाँच मिनट में वापस कॉल कर सकता हूँ?", "Kya main 5 minute mein call back karun?", "Polite"),
        DailyPhrase("dp-15", "Phone", "You're on speaker — is this a good time?", "आप स्पीकर पर हैं — क्या यह सही समय है?", "Aap speaker par hain — abhi baat kar sakte hain?", "Natural"),
        DailyPhrase("dp-16", "Phone", "Let me put you on hold for a moment.", "मुझे एक पल के लिए आपको होल्ड पर रखने दीजिए।", "Ek second ke liye hold par rakhiye.", "Professional"),
        DailyPhrase("dp-17", "Phone", "I didn't quite catch that last name.", "मुझे आखिरी नाम ठीक से सुनाई नहीं दिया।", "Mujhe last name theek se sunai nahi diya.", "Polite"),
        DailyPhrase("dp-18", "Phone", "Thanks for calling — speak soon!", "कॉल करने के लिए धन्यवाद — जल्दी बात होगी!", "Call karne ke liye thanks — jaldi baat hogi!", "Warm"),
        // Travel & Transit
        DailyPhrase("dp-19", "Travel", "Excuse me, which platform does this train leave from?", "माफ़ कीजिए, यह ट्रेन किस प्लेटफॉर्म से छूटती है?", "Excuse me, ye train kis platform se jaayegi?", "Polite"),
        DailyPhrase("dp-20", "Travel", "How long does it usually take to reach the airport?", "एयरपोर्ट पहुँचने में आमतौर पर कितना समय लगता है?", "Airport pahunchne mein usually kitna time lagta hai?", "Natural"),
        DailyPhrase("dp-21", "Travel", "Could you drop me near the metro gate?", "क्या आप मुझे मेट्रो गेट के पास छोड़ सकते हैं?", "Kya aap mujhe metro gate ke paas drop kar denge?", "Polite"),
        DailyPhrase("dp-22", "Travel", "Is this seat taken?", "क्या यह सीट किसी की है?", "Kya ye seat khali hai?", "Natural"),
        DailyPhrase("dp-23", "Travel", "My flight has been delayed by an hour.", "मेरी फ़्लाइट एक घंटे लेट हो गई है।", "Meri flight ek ghanta delay ho gayi hai.", "Natural"),
        DailyPhrase("dp-24", "Travel", "I'd like a window seat, if one is available.", "अगर उपलब्ध हो, तो मुझे खिड़की वाली सीट चाहिए।", "Agar mile toh mujhe window seat chahiye.", "Polite"),
        // Shopping & Cafés
        DailyPhrase("dp-25", "Shopping", "I'm just browsing for now, thanks.", "मैं अभी बस देख रहा हूँ, धन्यवाद।", "Main abhi bas dekh raha hoon, thanks.", "Polite"),
        DailyPhrase("dp-26", "Shopping", "Do you have this in a medium size?", "क्या यह मीडियम साइज़ में उपलब्ध है?", "Kya ismein medium size milega?", "Natural"),
        DailyPhrase("dp-27", "Shopping", "Could I get this with less sugar, please?", "क्या इसमें चीनी थोड़ी कम डाल सकते हैं?", "Ismein cheeni thodi kam rakhna, please.", "Polite"),
        DailyPhrase("dp-28", "Shopping", "Can I pay by UPI or card?", "क्या मैं UPI या कार्ड से भुगतान कर सकता हूँ?", "Kya UPI ya card se pay kar sakte hain?", "Natural"),
        DailyPhrase("dp-29", "Shopping", "Could I see the bill whenever you're ready?", "जब सुविधा हो, क्या आप बिल ला सकते हैं?", "Jab ready ho tab bill de dijiye.", "Polite"),
        DailyPhrase("dp-30", "Shopping", "Is there a return policy on this item?", "क्या इस सामान पर वापसी की नीति है?", "Kya is item par return policy hai?", "Natural"),
        // Polite Social
        DailyPhrase("dp-31", "Social", "It was really lovely catching up with you.", "आपसे मिलकर बहुत अच्छा लगा।", "Aapse milkar bahut achha laga.", "Warm"),
        DailyPhrase("dp-32", "Social", "No worries at all — take your time.", "बिल्कुल चिंता मत कीजिए — आराम से लीजिए।", "Bilkul tension mat lo — aaram se karo.", "Warm"),
        DailyPhrase("dp-33", "Social", "I really appreciate your patience.", "मैं आपके धैर्य की सचमुच सराहना करता हूँ।", "Aapke patience ke liye bahut shukriya.", "Polite"),
        DailyPhrase("dp-34", "Social", "That's a great question — let me think for a second.", "यह बहुत अच्छा सवाल है — मुझे एक पल सोचने दीजिए।", "Achha sawaal hai — ek second sochne do.", "Natural"),
        DailyPhrase("dp-35", "Social", "I'm afraid I can't make it tonight.", "मुझे अफ़सोस है, मैं आज रात नहीं आ पाऊँगा।", "Sorry, main aaj raat nahi aa paaunga.", "Polite"),
        DailyPhrase("dp-36", "Social", "Let's stay in touch!", "संपर्क में रहते हैं!", "Touch mein rehte hain!", "Warm")
    )

    // ------------------------------------------------------------------------
    // 2. Essential Verb Forms (V1 / V2 / V3) — 30 high-frequency verbs
    // ------------------------------------------------------------------------
    val verbForms: List<VerbFormEntry> = listOf(
        VerbFormEntry("vb-01", "arise", "arose", "arisen", "उठना / उत्पन्न होना", "A new question arose during the meeting."),
        VerbFormEntry("vb-02", "begin", "began", "begun", "शुरू करना", "We have already begun the morning session."),
        VerbFormEntry("vb-03", "break", "broke", "broken", "तोड़ना", "The glass broke when it slipped."),
        VerbFormEntry("vb-04", "bring", "brought", "brought", "लाना", "She brought her notes to the interview."),
        VerbFormEntry("vb-05", "build", "built", "built", "बनाना / निर्माण करना", "They built a steady daily study habit."),
        VerbFormEntry("vb-06", "buy", "bought", "bought", "खरीदना", "I bought a notebook for new phrases."),
        VerbFormEntry("vb-07", "choose", "chose", "chosen", "चुनना", "He chose the clearest explanation."),
        VerbFormEntry("vb-08", "come", "came", "come", "आना", "Everyone came prepared with questions."),
        VerbFormEntry("vb-09", "do", "did", "done", "करना", "Have you done your speaking drill today?"),
        VerbFormEntry("vb-10", "draw", "drew", "drawn", "खींचना / चित्र बनाना", "She drew a simple timeline on the board."),
        VerbFormEntry("vb-11", "drive", "drove", "driven", "गाड़ी चलाना", "We drove carefully through the rain."),
        VerbFormEntry("vb-12", "eat", "ate", "eaten", "खाना", "Have you eaten lunch yet?"),
        VerbFormEntry("vb-13", "fall", "fell", "fallen", "गिरना", "The leaves have fallen across the path."),
        VerbFormEntry("vb-14", "find", "found", "found", "ढूँढ़ना / पाना", "I found a useful word in that article."),
        VerbFormEntry("vb-15", "forget", "forgot", "forgotten", "भूलना", "Sorry, I had forgotten to send the file."),
        VerbFormEntry("vb-16", "give", "gave", "given", "देना", "He gave a calm, confident presentation."),
        VerbFormEntry("vb-17", "go", "went", "gone", "जाना", "She went straight to the station."),
        VerbFormEntry("vb-18", "grow", "grew", "grown", "बढ़ना", "My confidence has grown every week."),
        VerbFormEntry("vb-19", "keep", "kept", "kept", "रखना", "Keep practicing even on busy days."),
        VerbFormEntry("vb-20", "know", "knew", "known", "जानना", "I knew the answer once I slowed down."),
        VerbFormEntry("vb-21", "learn", "learnt / learned", "learnt / learned", "सीखना", "I learned three natural phrases today."),
        VerbFormEntry("vb-22", "leave", "left", "left", "छोड़ना / निकलना", "The bus left five minutes early."),
        VerbFormEntry("vb-23", "make", "made", "made", "बनाना", "Mistakes are how progress is made."),
        VerbFormEntry("vb-24", "read", "read", "read", "पढ़ना (past: red)", "I read one short story last night."),
        VerbFormEntry("vb-25", "run", "ran", "run", "दौड़ना / चलाना", "He ran through the slides one last time."),
        VerbFormEntry("vb-26", "see", "saw", "seen", "देखना", "Have you seen the updated schedule?"),
        VerbFormEntry("vb-27", "speak", "spoke", "spoken", "बोलना", "She spoke clearly without rushing."),
        VerbFormEntry("vb-28", "take", "took", "taken", "लेना", "Take a deep breath before you reply."),
        VerbFormEntry("vb-29", "teach", "taught", "taught", "सिखाना", "Experience taught me to listen first."),
        VerbFormEntry("vb-30", "write", "wrote", "written", "लिखना", "I have written a short summary email.")
    )

    // ------------------------------------------------------------------------
    // 3. One-Word Substitutions (20 useful everyday & exam terms)
    // ------------------------------------------------------------------------
    val oneWordSubstitutions: List<OneWordEntry> = listOf(
        OneWordEntry("ow-01", "Bilingual", "Able to speak two languages fluently", "द्विभाषी", "She is bilingual in Hindi and English."),
        OneWordEntry("ow-02", "Optimist", "A person who expects good outcomes", "आशावादी", "An optimist looks for solutions first."),
        OneWordEntry("ow-03", "Pessimist", "A person who tends to expect the worst", "निराशावादी", "Try not to be a pessimist before trying."),
        OneWordEntry("ow-04", "Articulate", "Able to express ideas clearly and smoothly", "स्पष्ट वक्ता", "He gave an articulate answer in the interview."),
        OneWordEntry("ow-05", "Concise", "Giving full meaning in very few words", "संक्षिप्त एवं स्पष्ट", "Keep your email concise and polite."),
        OneWordEntry("ow-06", "Versatile", "Able to adapt to many tasks or skills", "बहुमुखी", "She is a versatile designer and writer."),
        OneWordEntry("ow-07", "Resilient", "Quick to recover from difficulties", "लचीला / हिम्मती", "Learners who stay resilient improve fastest."),
        OneWordEntry("ow-08", "Punctual", "Always arriving or finishing on time", "समय का पाबंद", "Being punctual builds instant trust."),
        OneWordEntry("ow-09", "Diligent", "Showing steady care and hard work", "परिश्रमी", "Diligent daily reading transforms vocabulary."),
        OneWordEntry("ow-10", "Pragmatic", "Dealing with things sensibly and practically", "व्यावहारिक", "Let's take a pragmatic approach today."),
        OneWordEntry("ow-11", "Altruist", "Someone who cares selflessly for others", "परोपकारी", "He volunteered every weekend like a true altruist."),
        OneWordEntry("ow-12", "Polyglot", "Someone who speaks several languages", "बहुभाषी", "Consistent immersion helps every polyglot."),
        OneWordEntry("ow-13", "Anonymous", "Without a known name or identity", "अनाम", "The feedback survey is completely anonymous."),
        OneWordEntry("ow-14", "Colleague", "A person you work with in the same job", "सहकर्मी", "My colleague helped review the report."),
        OneWordEntry("ow-15", "Contemporary", "Belonging to the present time", "समकालीन", "Contemporary English favors shorter sentences."),
        OneWordEntry("ow-16", "Inevitable", "Certain to happen; unavoidable", "अपरिहार्य", "Occasional mistakes are inevitable when speaking."),
        OneWordEntry("ow-17", "Lucid", "Easy to understand; crystal clear", "सुस्पष्ट", "The teacher gave a lucid example."),
        OneWordEntry("ow-18", "Novice", "A person who is new to a skill", "नौसिखिया", "Every fluent speaker started as a novice."),
        OneWordEntry("ow-19", "Veteran", "A person with long experience in a field", "अनुभवी व्यक्ति", "Our veteran mentor shared practical tips."),
        OneWordEntry("ow-20", "Unanimous", "Fully agreed upon by everyone", "सर्वसम्मत", "The team reached a unanimous decision.")
    )

    // ------------------------------------------------------------------------
    // 4. Common Greek & Latin Root Words (16 roots → 48+ words)
    // ------------------------------------------------------------------------
    val rootWords: List<RootWordEntry> = listOf(
        RootWordEntry("rt-01", "dict", "speak / say", "बोलना / कहना", listOf("predict", "dictionary", "contradict")),
        RootWordEntry("rt-02", "scrib / script", "write", "लिखना", listOf("describe", "transcript", "postscript")),
        RootWordEntry("rt-03", "aud", "hear / listen", "सुनना", listOf("audio", "audience", "audible")),
        RootWordEntry("rt-04", "vis / vid", "see", "देखना", listOf("visible", "revise", "evidence")),
        RootWordEntry("rt-05", "bene", "good / well", "अच्छा / भला", listOf("benefit", "beneficial", "benevolent")),
        RootWordEntry("rt-06", "mal", "bad / poor", "बुरा / खराब", listOf("malfunction", "malpractice", "malign")),
        RootWordEntry("rt-07", "chron", "time", "समय", listOf("chronological", "synchronize", "chronic")),
        RootWordEntry("rt-08", "bio", "life", "जीवन", listOf("biography", "biology", "bilingual (bi = two)")),
        RootWordEntry("rt-09", "phon", "sound / voice", "ध्वनि / आवाज़", listOf("phonics", "microphone", "telephone")),
        RootWordEntry("rt-10", "port", "carry", "ले जाना", listOf("transport", "portable", "support")),
        RootWordEntry("rt-11", "struct", "build", "निर्माण करना", listOf("structure", "construct", "instruct")),
        RootWordEntry("rt-12", "log / loqu", "word / speak", "शब्द / बात", listOf("dialogue", "eloquent", "monologue")),
        RootWordEntry("rt-13", "cred", "believe / trust", "विश्वास करना", listOf("credible", "credit", "incredible")),
        RootWordEntry("rt-14", "spec / spect", "look / watch", "देखना / निहारना", listOf("inspect", "perspective", "respect")),
        RootWordEntry("rt-15", "graph", "write / draw", "लिखना / रेखाचित्र", listOf("paragraph", "autograph", "graphic")),
        RootWordEntry("rt-16", "multi", "many", "अनेक / बहुत", listOf("multilingual", "multitask", "multiply"))
    )

    // ------------------------------------------------------------------------
    // 5. Interview Blueprint & Business Email Upgrades (Indianism → Natural)
    // ------------------------------------------------------------------------
    val careerTemplates: List<CareerTemplate> = listOf(
        CareerTemplate(
            "ct-01", "Interview Blueprint", "Tell me about yourself (Present → Past → Future)",
            "Avoid listing school marks from scratch.",
            "I'm currently a [role] focused on [skill]. Previously, I [measurable result]. I'm excited to bring that experience to your team.",
            "पहले अभी का काम, फिर पिछला अनुभव और एक रिज़ल्ट, अंत में इस रोल से जुड़ाव बताइए।"
        ),
        CareerTemplate(
            "ct-02", "Interview Blueprint", "What is your biggest strength?",
            "Avoid saying only 'I am hardworking'.",
            "My strength is staying calm and breaking complex tasks into clear steps. For example, last quarter I...",
            "सिर्फ विशेषण नहीं — एक छोटा वास्तविक उदाहरण (STAR तरीका) जोड़िए।"
        ),
        CareerTemplate(
            "ct-03", "Interview Blueprint", "Tell me about a challenge you solved",
            "Use STAR: Situation → Task → Action → Result.",
            "When [situation happened], I was responsible for [task]. I [action taken], which led to [clear outcome].",
            "समस्या छोटी रखें, अपनी पहल साफ़ बताएं, और परिणाम स्पष्ट रखें।"
        ),
        CareerTemplate(
            "ct-04", "Interview Blueprint", "Salary & closing questions",
            "Always prepare one thoughtful question for the interviewer.",
            "What does success in the first 90 days look like for this role? Thank you for the conversation — I look forward to hearing from you.",
            "इंटरव्यू के अंत में टीम या 90-दिन के लक्ष्य से जुड़ा एक सवाल ज़रूर पूछें।"
        ),
        CareerTemplate(
            "ct-05", "Email Upgrade", "Asking for a reply",
            "Avoid: Please revert back ASAP.",
            "Could you please share your update by 4 PM tomorrow?",
            "'revert back' की जगह 'reply' या 'share your update' सबसे स्वाभाविक है।"
        ),
        CareerTemplate(
            "ct-06", "Email Upgrade", "Requesting an action politely",
            "Avoid: Kindly do the needful.",
            "Could you approve this request so we can proceed before Friday?",
            "साफ़ एक्शन और समय सीमा लिखने से ईमेल तुरंत पढ़े और निपटाए जाते हैं।"
        ),
        CareerTemplate(
            "ct-07", "Email Upgrade", "Rescheduling a meeting",
            "Avoid: Today meeting is prepone.",
            "Could we move our meeting earlier to 11 AM today, or would 3 PM work better?",
            "अंतर्राष्ट्रीय अंग्रेज़ी में 'prepone' नहीं, 'move earlier / bring forward' प्रयोग होता है।"
        ),
        CareerTemplate(
            "ct-08", "Email Upgrade", "Confirming receipt",
            "Avoid: I have received the same.",
            "Thanks for sending this over — I've received it and will review it today.",
            "'the same' दोहराने की जगह 'it' या फ़ाइल का छोटा नाम लिखिए।"
        ),
        CareerTemplate(
            "ct-09", "Email Upgrade", "Introducing a colleague",
            "Avoid: Myself Rahul from IT team.",
            "I'm Rahul from the IT team, writing to coordinate tomorrow's release.",
            "'Myself Rahul' गलत है — हमेशा 'I'm...' या 'My name is...' बोलें।"
        ),
        CareerTemplate(
            "ct-10", "Email Upgrade", "Follow-up without sounding pushy",
            "Avoid: Gentle reminder — no reply yet.",
            "Following up on my earlier note — let me know if you need any extra details to move ahead.",
            "विनम्र फॉलो-अप में मदद की पेशकश जोड़ने से टोन पेशेवर रहती है।"
        )
    )

    // ------------------------------------------------------------------------
    // 6. Clear Pronunciation & Stress Traps (10 common words)
    // ------------------------------------------------------------------------
    val pronunciationTips: List<PronunciationTip> = listOf(
        PronunciationTip("pr-01", "Comfortable", "KUMF-ter-bul (3 syllables)", "Skip the extra vowel in the middle.", "चार नहीं, तीन हिस्सों में आराम से बोलें: कम्फ़-टर्-बल।"),
        PronunciationTip("pr-02", "Wednesday", "WENZ-day", "The first 'd' is completely silent.", "पहला 'd' साइलेंट है — वेन्ज़-डे।"),
        PronunciationTip("pr-03", "Receipt", "ri-SEET", "The 'p' is silent; stress the second syllable.", "'p' बिल्कुल नहीं बोला जाता — रि-सीट।"),
        PronunciationTip("pr-04", "Subtle", "SUT-ul", "The 'b' is silent.", "'b' साइलेंट रखें — सट-ल।"),
        PronunciationTip("pr-05", "Schedule", "SHED-yool / SKED-jool", "Both UK and US pronunciations are clear — pick one consistently.", "UK और US दोनों सही हैं; अपने प्रवाह में एक को स्थिर रखें।"),
        PronunciationTip("pr-06", "Develop", "di-VEL-up", "Stress the middle syllable, not the start.", "बीच वाले हिस्से 'VEL' पर हल्का ज़ोर दें।"),
        PronunciationTip("pr-07", "Hotel", "hoh-TEL", "Stress the second syllable 'TEL'.", "'HO' नहीं, 'TEL' पर ज़ोर दें: हो-टेल।"),
        PronunciationTip("pr-08", "Pronunciation", "pro-NUN-see-AY-shun", "Say 'nun', not 'noun'.", "'प्रो-नाउन-सिएशन' नहीं — सही रूप 'प्रो-नन-सिएशन' है।"),
        PronunciationTip("pr-09", "Debt", "DET", "The 'b' is silent.", "'b' साइलेंट है — डेट।"),
        PronunciationTip("pr-10", "Career", "kuh-REER", "Keep the ending vowel long and clear ('REER').", "अंत को 'रियर' की तरह हल्का लंबा बोलें।")
    )

    // ------------------------------------------------------------------------
    // 7. Methods, Writing Tips, AI Playbooks (from yvoronoy/awesome-english, CC0-1.0)
    //    & Daily Fluency Habits
    // ------------------------------------------------------------------------
    val learningMethods: List<LearningMethod> = listOf(
        LearningMethod(
            "lm-01", "Method · CC0", "Comprehensible Input",
            "Acquire English mainly by reading and listening to content slightly above your current level, rather than only memorizing rules.",
            "Open Home → Stories or From the web and read articles where you understand 85–90% comfortably.",
            "https://yvoronoy.github.io/awesome-english/go/comprehensible-input/"
        ),
        LearningMethod(
            "lm-02", "Method · CC0", "Shadowing",
            "Play native audio and echo sentences aloud right behind the speaker to train rhythm, stress, and clear pronunciation.",
            "Play any SpeakX phrase or tutor reply, then echo it aloud at natural speed twice.",
            "https://yvoronoy.github.io/awesome-english/go/shadowing/"
        ),
        LearningMethod(
            "lm-03", "Method · CC0", "Sentence Mining",
            "Save full real-life sentences instead of isolated words so you always learn grammar and context together.",
            "Long-press words while reading in SpeakX and keep the whole sentence in your Notebook.",
            "https://yvoronoy.github.io/awesome-english/go/sentence-mining/"
        ),
        LearningMethod(
            "lm-04", "Method · CC0", "Extensive Reading",
            "Read large amounts of enjoyable, easy material for meaning to build vocabulary and intuition naturally.",
            "Use Books and Stories daily for 10 uninterrupted minutes without pausing for every single word.",
            "https://yvoronoy.github.io/awesome-english/go/extensive-reading/"
        ),
        LearningMethod(
            "lm-05", "Method · CC0", "Paul Nation's Four Strands",
            "Balance weekly study equally across four strands: meaningful input, meaningful output, deliberate study, and fluency speed practice.",
            "Rotate: Stories (input), Live Tutor (output), Grammar/Vocab Hub (study), and Word-Match/Speaking drills (fluency).",
            "https://yvoronoy.github.io/awesome-english/go/paul-nations-four-strands-guide/"
        ),
        LearningMethod(
            "lm-06", "Method · CC0", "Refold Immersion Roadmap",
            "A step-by-step free roadmap sequencing comprehensible input, daily immersion, and targeted sentence mining.",
            "Pair 15 minutes of daily SpeakX reading with 5 minutes of speaking recap in Live Tutor.",
            "https://yvoronoy.github.io/awesome-english/go/refold/"
        ),
        LearningMethod(
            "lm-07", "Method · CC0", "Antimoon Self-Study",
            "Classic six-step framework built around real English input, learner dictionaries, careful pronunciation, and spaced repetition.",
            "Review your Saved Notebook SM-2 deck daily before starting a new chapter lesson.",
            "https://yvoronoy.github.io/awesome-english/go/antimoon/"
        ),
        LearningMethod(
            "lm-08", "Daily Habits", "15-Minute Speaking Routine",
            "Consistency beats intensity: 5 min reading aloud, 5 min shadowing phrases, and 5 min summarizing your day in Live Tutor.",
            "Start with Daily Warmup on Practice, then switch to Live Voice for a 3-turn recap."
        ),
        LearningMethod(
            "lm-09", "Writing Tips · CC0", "Write 15 Minutes Daily & Read Aloud",
            "Keep a short English journal every day, start simple, and read sentences aloud to catch awkward phrasing naturally.",
            "Use Tutor Chat for polite feedback on tone, clarity, and natural rewrites."
        ),
        LearningMethod(
            "lm-10", "AI Playbook · CC0", "Targeted Role-Play & Feedback",
            "Use AI tutors for job interviews, client meetings, email rewrites, applied grammar examples, and custom pronunciation drills.",
            "Try Live Tutor or Tutor Chat with a real scenario from your week and ask for one improved rewrite."
        )
    )

    // ------------------------------------------------------------------------
    // 8. Curated Open-Access Resources (from yvoronoy/awesome-english, CC0-1.0)
    // ------------------------------------------------------------------------
    val curatedResources: List<CuratedResource> = listOf(
        // Listening & Podcasts
        CuratedResource("ar-01", "Listening", "A2–B1", "6 Minute English (BBC)", "Short topical discussions with transcript, vocabulary, and comprehension aids.", "https://yvoronoy.github.io/awesome-english/go/6-minute-english/"),
        CuratedResource("ar-02", "Listening", "A1–C1", "ELLLO Listening Library", "3,000+ free audio/video listening lessons with transcripts, notes, and quizzes.", "https://yvoronoy.github.io/awesome-english/go/elllo/"),
        CuratedResource("ar-03", "Listening", "A1–B1", "VOA Learning English", "Slow, clear American English news stories with audio and full transcripts.", "https://yvoronoy.github.io/awesome-english/go/voa-learning-english/"),
        CuratedResource("ar-04", "Listening", "A2–B1", "Slow English FM", "Free 24/7 slow English radio with news, stories, and word-by-word transcripts.", "https://yvoronoy.github.io/awesome-english/go/slow-english-fm/"),
        CuratedResource("ar-05", "Listening", "B1–C1", "Luke's English Podcast", "Engaging conversational English taught by a qualified teacher and comedian.", "https://yvoronoy.github.io/awesome-english/go/lukes-english-podcast/"),
        CuratedResource("ar-06", "Listening", "B2–C2", "NPR (with Transcripts)", "Daily journalism and interviews with readable transcripts for active listening.", "https://yvoronoy.github.io/awesome-english/go/npr/"),
        CuratedResource("ar-07", "Listening", "B1–B2", "All Ears English", "Natural conversational American English idioms, etiquette, and connection skills.", "https://yvoronoy.github.io/awesome-english/go/all-ears-english/"),
        // Speaking & Pronunciation
        CuratedResource("ar-08", "Speaking", "A2–C1", "Speechling", "Record sentences and get free pronunciation feedback from human coaches.", "https://yvoronoy.github.io/awesome-english/go/speechling/"),
        CuratedResource("ar-09", "Speaking", "A2–C1", "Free4Talk", "Free global voice rooms to practice spontaneous English conversation live.", "https://yvoronoy.github.io/awesome-english/go/free4talk/"),
        CuratedResource("ar-10", "Speaking", "A2–C1", "Rachel's English", "Deep pronunciation lessons on American stress, rhythm, and mouth placement.", "https://yvoronoy.github.io/awesome-english/go/rachels-english/"),
        CuratedResource("ar-11", "Speaking", "B1–C1", "YouGlish", "Hear any English word spoken inside thousands of real talks and interviews.", "https://yvoronoy.github.io/awesome-english/go/youglish/"),
        CuratedResource("ar-12", "Speaking", "B1–C2", "Pronounce (Tech Jargon)", "IPA and audio dictionary for developer & engineering terms with quiz mode.", "https://yvoronoy.github.io/awesome-english/go/pronounce/"),
        // Reading & Books
        CuratedResource("ar-13", "Reading", "A1–B2", "News in Levels", "Daily world news rewritten across three difficulty levels for graded reading.", "https://yvoronoy.github.io/awesome-english/go/news-in-levels/"),
        CuratedResource("ar-14", "Reading", "A1–C1", "Breaking News English", "Graded news reading with listening, dictation, and vocabulary exercises.", "https://yvoronoy.github.io/awesome-english/go/breaking-news-english/"),
        CuratedResource("ar-15", "Reading", "B1–C2", "Standard Ebooks", "Carefully formatted, clean public-domain classic ebooks for phones and readers.", "https://yvoronoy.github.io/awesome-english/go/standard-ebooks/"),
        CuratedResource("ar-16", "Reading", "A2–C2", "Project Gutenberg", "75,000+ free public-domain English books, essays, and short stories.", "https://yvoronoy.github.io/awesome-english/go/project-gutenberg/"),
        CuratedResource("ar-17", "Reading", "B1–C2", "LibriVox Audiobooks", "Free volunteer-read public-domain audiobooks ideal for reading along.", "https://yvoronoy.github.io/awesome-english/go/librivox/"),
        // Writing & Grammar
        CuratedResource("ar-18", "Writing", "A2–C1", "Write & Improve (Cambridge)", "Free automated CEFR feedback on everyday notes, emails, and essays.", "https://yvoronoy.github.io/awesome-english/go/write-and-improve-by-cambridge/"),
        CuratedResource("ar-19", "Writing", "B1–C2", "Purdue OWL (ESL Writing)", "University-grade guides for grammar, academic tone, and concise business writing.", "https://yvoronoy.github.io/awesome-english/go/purdue-owl/"),
        CuratedResource("ar-20", "Writing", "A2–C1", "LangCorrect", "Write journal entries and receive free sentence-by-sentence peer corrections.", "https://yvoronoy.github.io/awesome-english/go/langcorrect/"),
        CuratedResource("ar-21", "Writing", "B1–C2", "LanguageTool", "Open-source grammar, spelling, and style checker for everyday English writing.", "https://yvoronoy.github.io/awesome-english/go/languagetool/"),
        CuratedResource("ar-22", "Grammar", "A1–C1", "Perfect English Grammar", "Clear grammar explanations with 400+ free exercises and downloadable sheets.", "https://yvoronoy.github.io/awesome-english/go/perfect-english-grammar/"),
        CuratedResource("ar-23", "Grammar", "A1–C2", "Cambridge English Grammar Today", "Trusted reference with hundreds of examples from natural spoken and written English.", "https://yvoronoy.github.io/awesome-english/go/english-grammar-today-cambridge-dictionary/"),
        // Vocabulary & Dictionaries
        CuratedResource("ar-24", "Vocabulary", "A1–B2", "New General Service List (NGSL)", "Free CC-licensed 2,809-word core list covering ~92% of everyday English.", "https://yvoronoy.github.io/awesome-english/go/new-general-service-list-ngsl/"),
        CuratedResource("ar-25", "Vocabulary", "A1–C1", "Oxford 3000 & 5000", "CEFR-graded core frequency word lists with British and American audio.", "https://yvoronoy.github.io/awesome-english/go/oxford-3000-and-5000/"),
        CuratedResource("ar-26", "Vocabulary", "A1–A2", "Ogden's Basic English", "850 essential foundation words behind Simple English Wikipedia.", "https://yvoronoy.github.io/awesome-english/go/ogdens-basic-english/"),
        CuratedResource("ar-27", "Vocabulary", "A2–C2", "Tatoeba Sentence Corpus", "Open database of millions of real example sentences with translations and audio.", "https://yvoronoy.github.io/awesome-english/go/tatoeba/"),
        CuratedResource("ar-28", "Vocabulary", "B1–C2", "Ozdic Collocation Dictionary", "Shows which natural words go together (e.g., 'make a decision', not 'do').", "https://yvoronoy.github.io/awesome-english/go/ozdic/"),
        CuratedResource("ar-29", "Vocabulary", "A1–C1", "Longman Learner's Dictionary", "Plain-English definitions written using the 2,000 most common words.", "https://yvoronoy.github.io/awesome-english/go/longman-dictionary-of-contemporary-english/"),
        CuratedResource("ar-30", "Vocabulary", "A1–C2", "Anki Spaced Repetition", "Free open-source flashcard app ideal for sentence mining and long-term memory.", "https://yvoronoy.github.io/awesome-english/go/anki/"),
        // Assessment & Exam Prep
        CuratedResource("ar-31", "Exams & Tests", "A1–C2", "EF SET CEFR Test", "Free standardized 15/50/90-minute English level test with shareable certificate.", "https://yvoronoy.github.io/awesome-english/go/ef-set/"),
        CuratedResource("ar-32", "Exams & Tests", "A0–C1", "Test-English", "Level-sorted grammar, listening, reading, and writing tests from A0 to C1.", "https://yvoronoy.github.io/awesome-english/go/test-english/"),
        CuratedResource("ar-33", "Exams & Tests", "B1–C2", "IELTS Liz", "Free lessons, topic lists, and model answers by a trained IELTS examiner.", "https://yvoronoy.github.io/awesome-english/go/ielts-liz/"),
        CuratedResource("ar-34", "Exams & Tests", "B1–C2", "Test Your Vocab", "Quickly estimate your English passive vocabulary size.", "https://yvoronoy.github.io/awesome-english/go/test-your-vocab/"),
        // Watching & YouTube
        CuratedResource("ar-35", "Watching", "A2–B2", "Oxford Online English", "Structured free video lessons on speaking, grammar, pronunciation, and IELTS.", "https://yvoronoy.github.io/awesome-english/go/oxford-online-english/"),
        CuratedResource("ar-36", "Watching", "B1–C1", "TED Talks (Interactive Transcripts)", "Inspiring talks across every field with searchable transcripts for shadowing.", "https://yvoronoy.github.io/awesome-english/go/ted/")
    )

    // Convenience pure-Kotlin search helpers (unit-testable)
    fun filterPhrases(query: String, situation: String = "All"): List<DailyPhrase> {
        val q = query.trim().lowercase()
        return dailyPhrases.filter { p ->
            (situation == "All" || p.situation.equals(situation, ignoreCase = true)) &&
                (q.isEmpty() || p.english.lowercase().contains(q) || p.hindi.contains(q) || p.hinglish.lowercase().contains(q) || p.situation.lowercase().contains(q))
        }
    }

    fun filterVerbs(query: String): List<VerbFormEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return verbForms
        return verbForms.filter {
            it.v1.lowercase().contains(q) || it.v2.lowercase().contains(q) || it.v3.lowercase().contains(q) ||
                it.hindi.contains(q) || it.example.lowercase().contains(q)
        }
    }

    fun filterResources(query: String, category: String = "All"): List<CuratedResource> {
        val q = query.trim().lowercase()
        return curatedResources.filter { r ->
            (category == "All" || r.category.equals(category, ignoreCase = true)) &&
                (q.isEmpty() || r.title.lowercase().contains(q) || r.description.lowercase().contains(q) || r.category.lowercase().contains(q) || r.level.lowercase().contains(q))
        }
    }
}
