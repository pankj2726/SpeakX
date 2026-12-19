package com.example.data

import com.example.model.ChapterLesson
import com.example.model.ConfidenceChallenge
import com.example.model.CourseChapter
import com.example.model.EnglishRegister
import com.example.model.LanguageSkill
import com.example.model.LessonComparison
import com.example.model.WordOfTheDayItem
import java.util.Calendar

object ChapterCatalog {

    val chapters: List<CourseChapter> = listOf(
        CourseChapter(
            id = "ch1_foundations",
            number = 1,
            title = "Foundations & Thinking in English",
            subtitle = "Stop translating word-for-word from Hindi and build effortless sentence structure",
            cefrRange = "A1 – A2",
            methodTag = "PATTERN FLUENCY",
            category = "Grammar",
            lessons = listOf(
                ChapterLesson(
                    id = "ch1_l1",
                    chapterId = "ch1_foundations",
                    orderNumber = 1,
                    title = "Think in Chunks, Not Translations",
                    estimatedMinutes = 4,
                    register = EnglishRegister.CASUAL,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Fluent speakers don't assemble one word at a time—they reuse ready-made chunks like 'I'm about to...', 'It turns out...', and 'I'd rather...'.",
                    conceptHinglish = "Fluent English bolne wale ek-ek word Hindi se translate nahi karte—woh ready-made phrases ('I'm about to...', 'I'd rather...') seedha use karte hain.",
                    conceptHindi = "धाराप्रवाह बोलने वाले शब्द-दर-शब्द अनुवाद नहीं करते—वे तैयार वाक्यांशों ('I'm about to...', 'I'd rather...') का सीधा उपयोग करते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I am going to leave only now.",
                            naturalTarget = "I'm just about to head out.",
                            hinglishNote = "'Abhi nikalne hi wala hoon' ke liye 'I'm just about to head out' bilkul natural chunk hai.",
                            hindiNote = "'अभी निकलने ही वाला हूँ' के लिए 'I'm just about to head out' बिल्कुल स्वाभाविक है।",
                            englishNote = "'Just about to' expresses an immediate action cleanly."
                        ),
                        LessonComparison(
                            commonOrIndian = "Because of traffic I became late.",
                            naturalTarget = "I got held up in traffic.",
                            hinglishNote = "'Got held up' har daily ya office call mein crisp aur natural lagta hai.",
                            hindiNote = "'Got held up' रोज़मर्रा और ऑफिस दोनों में स्वाभाविक लगता है।",
                            englishNote = "'Got held up' is the most natural everyday phrasing for unexpected delays."
                        )
                    ),
                    practicePrompt = "Tell a friend you are about to leave home, but might be 10 minutes late due to rain.",
                    modelAnswer = "I'm just about to head out, though I might get held up by 10 minutes because of the rain."
                ),
                ChapterLesson(
                    id = "ch1_l2",
                    chapterId = "ch1_foundations",
                    orderNumber = 2,
                    title = "Articles (a, an, the) Made Effortless",
                    estimatedMinutes = 5,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "Use 'a/an' when introducing something new to the listener, and 'the' when both of you know exactly which one you mean.",
                    conceptHinglish = "Jab kisi cheez ka pehli baar zikr karein toh 'a/an' lagayein; jab dono ko pata ho kis specific cheez ki baat ho rahi hai toh 'the' lagayein.",
                    conceptHindi = "किसी वस्तु का पहली बार उल्लेख करने पर 'a/an' लगाएँ; जब दोनों को ज्ञात हो कि किस विशेष वस्तु की बात है तब 'the' लगाएँ।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I have meeting with client at 4 PM.",
                            naturalTarget = "I have a meeting with the client at 4 PM.",
                            hinglishNote = "'A meeting' (koi ek meeting) aur 'the client' (woh specific client jise team jaanti hai).",
                            hindiNote = "'A meeting' (एक मीटिंग) और 'the client' (वह विशिष्ट क्लाइंट जिसे टीम जानती है)।",
                            englishNote = "Singular countable nouns almost always need an article."
                        ),
                        LessonComparison(
                            commonOrIndian = "He gave me an useful advice.",
                            naturalTarget = "He gave me some useful advice.",
                            hinglishNote = "'Useful' ki sound 'yoo' (consonant) se shuru hoti hai, aur 'advice' uncountable hai isliye 'some advice' ya 'a piece of advice' bolein.",
                            hindiNote = "'Advice' अगणनीय संज्ञा है, इसलिए 'some useful advice' या 'a piece of advice' कहें।",
                            englishNote = "'Advice' is uncountable—use 'some advice' or 'a piece of advice'."
                        )
                    ),
                    practicePrompt = "Fix and rewrite naturally: 'I sent report to manager before lunch.'",
                    modelAnswer = "I sent the report to my manager before lunch."
                ),
                ChapterLesson(
                    id = "ch1_l3",
                    chapterId = "ch1_foundations",
                    orderNumber = 3,
                    title = "Prepositions of Time & Place (in, on, at)",
                    estimatedMinutes = 4,
                    register = EnglishRegister.EMAIL,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "Think of a funnel: IN for wide spaces/months/years, ON for days/dates/surfaces, AT for exact clock times and specific points.",
                    conceptHinglish = "Simple triangle yaad rakhein: IN = bada span (March, 2026, Mumbai), ON = din/date (Monday, 5th May), AT = exact time/point (at 3 PM, at the airport).",
                    conceptHindi = "सरल नियम: IN = महीने/वर्ष/शहर, ON = दिन/तारीख, AT = सटीक समय और स्थान।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Let us meet in Monday at the morning.",
                            naturalTarget = "Let's meet on Monday morning.",
                            hinglishNote = "Days ke saath hamesha 'on' lagta hai—'on Monday morning'.",
                            hindiNote = "दिनों के साथ हमेशा 'on' का प्रयोग होता है—'on Monday morning'।",
                            englishNote = "Use 'on' with days of the week and 'in' with parts of the day."
                        ),
                        LessonComparison(
                            commonOrIndian = "I will reach on 6 PM.",
                            naturalTarget = "I'll get there at 6 PM.",
                            hinglishNote = "Exact clock time ke liye hamesha 'at' use hota hai.",
                            hindiNote = "सटीक घड़ी के समय के लिए हमेशा 'at' प्रयोग होता है।",
                            englishNote = "Clock times always take 'at'."
                        )
                    ),
                    practicePrompt = "Write one sentence inviting a colleague to a call on Thursday at 11 AM in May.",
                    modelAnswer = "Could we connect on Thursday at 11 AM to review our May launch plan?"
                ),
                ChapterLesson(
                    id = "ch1_l4",
                    chapterId = "ch1_foundations",
                    orderNumber = 4,
                    title = "Natural Questions Without Awkward Inversion",
                    estimatedMinutes = 4,
                    register = EnglishRegister.CASUAL,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Direct questions flip the helper verb ('Where are you going?'), while polite embedded questions keep statement order ('Could you tell me where the gate is?').",
                    conceptHinglish = "Seedhe sawaal mein verb pehle aata hai ('Where is it?'), par polite sawaal ('Could you tell me...') ke baad normal order rakhein ('where it is', na ki 'where is it').",
                    conceptHindi = "सीधे प्रश्न में सहायक क्रिया पहले आती है, परंतु विनम्र प्रश्न ('Could you tell me...') के बाद सामान्य क्रम रहता है।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Tell me where is the conference room?",
                            naturalTarget = "Could you tell me where the conference room is?",
                            hinglishNote = "'Could you tell me' ke baad 'the conference room is' bolein—turant polished lagta hai!",
                            hindiNote = "'Could you tell me' के बाद 'the conference room is' बोलें।",
                            englishNote = "Embedded questions keep subject-before-verb word order."
                        ),
                        LessonComparison(
                            commonOrIndian = "You are coming tomorrow, no?",
                            naturalTarget = "You're coming tomorrow, aren't you?",
                            hinglishNote = "End mein ', no?' ki jagah ', right?' ya ', aren't you?' bolein.",
                            hindiNote = "वाक्य के अंत में ', no?' के स्थान पर ', right?' या ', aren't you?' बोलें।",
                            englishNote = "Use natural tag questions or 'right?' instead of trailing 'no?'."
                        )
                    ),
                    practicePrompt = "Politely ask a receptionist what time the interview starts.",
                    modelAnswer = "Excuse me, could you tell me what time the interview starts?"
                )
            )
        ),
        CourseChapter(
            id = "ch2_tenses",
            number = 2,
            title = "Complete 12-Tense Mastery",
            subtitle = "Speak effortlessly across Past, Present & Future without freezing on verb forms",
            cefrRange = "A2 – B1",
            methodTag = "TIMELINE REFLEX",
            category = "Grammar",
            lessons = listOf(
                ChapterLesson(
                    id = "ch2_l1",
                    chapterId = "ch2_tenses",
                    orderNumber = 1,
                    title = "Simple Present vs. Present Continuous",
                    estimatedMinutes = 5,
                    register = EnglishRegister.DAILY_LIFE_BRIDGE,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "Use Simple Present for habits and facts ('I work in Pune'). Use Present Continuous ONLY for actions happening right now or temporarily ('I'm working on a demo this week'). Never add '-ing' to state verbs like know, have (own), or understand.",
                    conceptHinglish = "Rozana ki aadat/fact ke liye Simple Present ('I have a car', 'I understand'). Sirf jo abhi chal raha hai uske liye '-ing' lagayein. 'I am understanding' ya 'I am having a brother' avoid karein!",
                    conceptHindi = "दैनिक आदत या तथ्य के लिए Simple Present और केवल अभी चल रहे कार्य के लिए '-ing' प्रयोग करें। 'Know/Have/Understand' के साथ '-ing' न लगाएँ।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I am knowing him since college.",
                            naturalTarget = "I've known him since college.",
                            hinglishNote = "'Know' state verb hai—'knowing' ki jagah 'I know' ya 'I've known' use karein.",
                            hindiNote = "'Know' स्थिति-क्रिया है—'I've known him since college' सही रूप है।",
                            englishNote = "Stative verbs (know, believe, own) rarely take continuous '-ing'."
                        ),
                        LessonComparison(
                            commonOrIndian = "I am having two years experience.",
                            naturalTarget = "I have two years of experience.",
                            hinglishNote = "Possession ya experience batane ke liye hamesha 'I have', na ki 'I am having'.",
                            hindiNote = "अनुभव या अधिकार बताने के लिए हमेशा 'I have' बोलें।",
                            englishNote = "Use 'I have' for possession, experience, or relationships."
                        )
                    ),
                    practicePrompt = "Describe your current job/studies and one thing you are working on this week.",
                    modelAnswer = "I work as a product analyst in Bengaluru, and this week I'm building our quarterly dashboard."
                ),
                ChapterLesson(
                    id = "ch2_l2",
                    chapterId = "ch2_tenses",
                    orderNumber = 2,
                    title = "Clean Past Stories & 'Didn't + Base Verb'",
                    estimatedMinutes = 5,
                    register = EnglishRegister.STORYTELLING,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "For finished past events with a specific time ('yesterday', 'last year'), use Past Simple. Whenever 'did' or 'didn't' appears, the main verb MUST return to its base form!",
                    conceptHinglish = "Golden Rule: 'Did' ya 'Didn't' ke baad hamesha verb ka FIRST form aata hai ('didn't go', 'did you see')—kabhi 'didn't went' ya 'didn't knew' nahi!",
                    conceptHindi = "स्वर्ण नियम: 'Did' या 'Didn't' के साथ हमेशा क्रिया का पहला रूप (V1) लगता है।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I didn't knew the meeting started early.",
                            naturalTarget = "I didn't know the meeting started early.",
                            hinglishNote = "'Didn't' already past dikha chuka hai—isliye 'knew' nahi, 'know' aayega.",
                            hindiNote = "'Didn't' स्वयं भूतकाल दर्शाता है, इसलिए 'know' लगाएँ।",
                            englishNote = "After 'did/didn't', always use the base verb."
                        ),
                        LessonComparison(
                            commonOrIndian = "Yesterday I have submitted the form.",
                            naturalTarget = "Yesterday I submitted the form.",
                            hinglishNote = "Jab 'yesterday' ya 'last week' diya ho toh 'have' hata kar seedha Past Simple ('submitted') lagayein.",
                            hindiNote = "'Yesterday' जैसे निश्चित भूतकाल समय के साथ सीधा Past Simple लगाएँ।",
                            englishNote = "Finished past time markers pair with Past Simple, not Present Perfect."
                        )
                    ),
                    practicePrompt = "Share something you planned to do yesterday but didn't get time for.",
                    modelAnswer = "I planned to hit the gym yesterday, but I didn't get time because a client call ran late."
                ),
                ChapterLesson(
                    id = "ch2_l3",
                    chapterId = "ch2_tenses",
                    orderNumber = 3,
                    title = "Present Perfect: Linking Past to Now",
                    estimatedMinutes = 5,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "Use 'have been' for experiences ('I have been to Delhi.'). More broadly, use 'have/has + V3' when a past action matters right now, when the time isn't specified, or when an action started in the past and continues today ('since/for').",
                    conceptHinglish = "Use 'have been' for experiences—jaise 'I have been to Delhi.' Jab koi kaam ho chuka hai aur uska asar ABHI hai ('I've already sent the mail'), ya jo purane time se abhi tak chal raha hai ('for 3 years'), tab 'have/has + V3' use karein.",
                    conceptHindi = "अनुभव बताने के लिए 'have been' का उपयोग करें—जैसे 'I have been to Delhi.' जब किसी कार्य का प्रभाव अभी वर्तमान में हो या वह अभी तक जारी हो, तब Present Perfect ('have/has + V3') लगाएँ।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I went Delhi one time before.",
                            naturalTarget = "I have been to Delhi.",
                            hinglishNote = "Use 'have been' for experiences—kisi jagah jaakar wapas aane ka experience batane ke liye 'have been to' bolein.",
                            hindiNote = "किसी स्थान के अनुभव के लिए हमेशा 'have been to' का प्रयोग करें।",
                            englishNote = "Use 'have been' for experiences without a specific past date."
                        ),
                        LessonComparison(
                            commonOrIndian = "I am working here since 2023.",
                            naturalTarget = "I have been working here since 2023.",
                            hinglishNote = "'Since' ya 'for' ke saath hamesha 'have been + ing' lagayein, 'am + ing' nahi!",
                            hindiNote = "'Since' या 'for' के साथ हमेशा 'have been + ing' प्रयोग करें।",
                            englishNote = "Ongoing duration from past to present requires Present Perfect Continuous."
                        ),
                        LessonComparison(
                            commonOrIndian = "Did you ate lunch already?",
                            naturalTarget = "Have you had lunch yet?",
                            hinglishNote = "'Already/yet' ke saath 'Have you had...' zyada smooth aur natural lagta hai.",
                            hindiNote = "'Yet' के साथ 'Have you had...' सबसे स्वाभाविक विकल्प है।",
                            englishNote = "'Have you ... yet?' is the natural way to check completion."
                        ),
                        LessonComparison(
                            commonOrIndian = "I have seen that movie last Sunday.",
                            naturalTarget = "I've seen that movie.",
                            hinglishNote = "Specific date ('last Sunday') dena ho toh 'I saw' bolein; bina date ke experience ke liye 'I've seen'.",
                            hindiNote = "निश्चित समय न होने पर 'I've seen', और समय बताने पर 'I saw' प्रयोग करें।",
                            englishNote = "Leave out finished time words like 'last Sunday' with Present Perfect."
                        )
                    ),
                    practicePrompt = "Tell a teammate two cities you have visited ('I have been to...') and how long you have been learning English.",
                    modelAnswer = "I have been to Delhi and Jaipur, and I've been practicing English consistently for three months."
                ),
                ChapterLesson(
                    id = "ch2_l4",
                    chapterId = "ch2_tenses",
                    orderNumber = 4,
                    title = "Confident Future: Will vs. Going To vs. Might",
                    estimatedMinutes = 4,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Use 'I'll' for instant decisions & promises ('I'll send it right now'), 'going to' for already-decided plans, and 'might' for polite uncertainty.",
                    conceptHinglish = "Turant promise ke liye 'I'll' ('I'll share the link'), pehle se fixed plan ke liye 'going to' ('I'm going to visit Goa'), aur possibility ke liye 'might'.",
                    conceptHindi = "तुरंत निर्णय के लिए 'will', पहले से तय योजना के लिए 'going to', और संभावना के लिए 'might' बोलें।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I will be going to send the file soon.",
                            naturalTarget = "I'll send the file right over.",
                            hinglishNote = "Short aur sharp commitment dein—'I'll send it right over.'",
                            hindiNote = "संक्षिप्त और स्पष्ट वादा करें—'I'll send it right over.'",
                            englishNote = "Spontaneous commitments sound crispest with 'I'll + verb'."
                        )
                    ),
                    practicePrompt = "Promise a teammate you will share the notes after the call and mention your weekend plan.",
                    modelAnswer = "I'll send the meeting notes right after this call, and this weekend I'm going to visit my family in Jaipur."
                )
            )
        ),
        CourseChapter(
            id = "ch3_confidence",
            number = 3,
            title = "Everyday Confidence & Social Flow",
            subtitle = "Beat hesitation, replace awkward fillers, and sound relaxed in every conversation",
            cefrRange = "B1",
            methodTag = "CONFIDENCE STUDIO",
            category = "Conversation",
            lessons = listOf(
                ChapterLesson(
                    id = "ch3_l1",
                    chapterId = "ch3_confidence",
                    orderNumber = 1,
                    title = "Smart Buying-Time Phrases (No More 'Umm...')",
                    estimatedMinutes = 4,
                    register = EnglishRegister.CASUAL,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Confident speakers don't talk faster—they pause cleanly and use graceful bridges like 'That's a great question—let me think for a second' or 'Off the top of my head...'.",
                    conceptHinglish = "Jaldi bolne se confidence nahi aata—aaram se ruk kar smart bridge bolne se aata hai: 'That's a good point...', 'Let me put it this way...'.",
                    conceptHindi = "तेज़ बोलने से नहीं, बल्कि शांत विराम और सहज वाक्यांशों ('That's a great question...') से आत्मविश्वास झलकता है।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Actually... umm... basically what I mean is...",
                            naturalTarget = "Let me put it this way—the main takeaway is...",
                            hinglishNote = "'Actually/basically' repeat karne ke bajay 'Let me put it this way' bolein—instant executive aura!",
                            hindiNote = "'Actually/basically' दोहराने के बजाय 'Let me put it this way' बोलें।",
                            englishNote = "Replace repetitive fillers with structured transition phrases."
                        )
                    ),
                    practicePrompt = "Use a confident bridge phrase to answer: 'What's a skill you want to master this year?'",
                    modelAnswer = "That's a great question—off the top of my head, I really want to master persuasive public speaking this year."
                ),
                ChapterLesson(
                    id = "ch3_l2",
                    chapterId = "ch3_confidence",
                    orderNumber = 2,
                    title = "Saying 'No' Politely Without Guilt",
                    estimatedMinutes = 4,
                    register = EnglishRegister.FORMAL,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "A confident 'no' has 3 parts: Warmth + Clear Boundary + Helpful Alternative.",
                    conceptHinglish = "Polite aur firm 'No' ka formula: Appreciate karein + clearly mana karein + alternative dein.",
                    conceptHindi = "विनम्र लेकिन स्पष्ट 'ना' का सूत्र: सराहना + स्पष्ट सीमा + उपयोगी विकल्प।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "No, I cannot do it today, too busy.",
                            naturalTarget = "I'd love to help, but my plate is full today—could we look at it tomorrow morning?",
                            hinglishNote = "'My plate is full today' bahut hi natural aur respectful tareeka hai busy batane ka.",
                            hindiNote = "'My plate is full today' व्यस्तता बताने का अत्यंत शिष्ट और स्वाभाविक तरीका है।",
                            englishNote = "Pairing a boundary with a realistic timeline builds trust."
                        )
                    ),
                    practicePrompt = "Politely decline an unplanned evening call and suggest tomorrow at 10 AM.",
                    modelAnswer = "I appreciate you reaching out, though I'm tied up this evening—would tomorrow at 10 AM work instead?"
                ),
                ChapterLesson(
                    id = "ch3_l3",
                    chapterId = "ch3_confidence",
                    orderNumber = 3,
                    title = "Effortless Small Talk & Openers",
                    estimatedMinutes = 4,
                    register = EnglishRegister.CASUAL,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Break the ice easily with the FORD cue (Family/Friends, Occupation, Recreation, Dreams) and follow up with 'How did you get into that?'.",
                    conceptHinglish = "Small talk awkward nahi lagta jab aap simple open question poochein: 'How's your week shaping up?' ya 'What's keeping you busy lately?'.",
                    conceptHindi = "'How's your week shaping up?' जैसे सरल खुले प्रश्न बातचीत को तुरंत सहज बना देते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "What is your good name? What you do?",
                            naturalTarget = "Hi, I'm Aarav—lovely to meet you! What brings you here today?",
                            hinglishNote = "'Good name' Hindi 'shubh naam' ka literal translation hai—seedha 'May I catch your name?' ya 'I'm Aarav' bolein.",
                            hindiNote = "'Good name' शाब्दिक अनुवाद है—सीधा 'May I catch your name?' कहें।",
                            englishNote = "Warm open-ended questions keep conversations flowing effortlessly."
                        )
                    ),
                    practicePrompt = "Start a friendly conversation with a new teammate joining from another city.",
                    modelAnswer = "Hey, welcome to the team! How has your first week been settling in so far?"
                ),
                ChapterLesson(
                    id = "ch3_l4",
                    chapterId = "ch3_confidence",
                    orderNumber = 4,
                    title = "Sounding Crisp on Phone & Video Calls",
                    estimatedMinutes = 4,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.LISTENING,
                    conceptEnglish = "Handle bad audio or fast speakers calmly: 'You broke up for a second—could you catch me up on that last point?'",
                    conceptHinglish = "Agar call par awaaz cut jaaye toh hesitate mat karein—calmly bolein: 'Your audio broke up for a second, could you repeat that?'",
                    conceptHindi = "यदि कॉल पर आवाज़ कटे तो शांति से कहें: 'Your audio broke up for a second, could you repeat that?'",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Hello, voice is cracking, not audible, repeat.",
                            naturalTarget = "Sorry, you're breaking up a bit—could you say that last part again?",
                            hinglishNote = "'Voice is cracking' ki jagah 'you're breaking up' global calls par standard phrase hai.",
                            hindiNote = "'Voice is cracking' के बजाय 'you're breaking up' अंतर्राष्ट्रीय मानक वाक्यांश है।",
                            englishNote = "'Breaking up' is the universal phrase for choppy call audio."
                        )
                    ),
                    practicePrompt = "Politely tell a global client their audio cut out during the budget numbers.",
                    modelAnswer = "Sorry to interrupt, your audio broke up right on the budget numbers—could you run through that figure once more?"
                )
            )
        ),
        CourseChapter(
            id = "ch4_indian_to_global",
            number = 4,
            title = "Indian English → Global Clarity",
            subtitle = "Keep your authentic voice while upgrading regionalisms so any global audience understands instantly",
            cefrRange = "B1 – B2",
            methodTag = "GLOBAL CLARITY",
            category = "Vocabulary",
            lessons = listOf(
                ChapterLesson(
                    id = "ch4_l1",
                    chapterId = "ch4_indian_to_global",
                    orderNumber = 1,
                    title = "Beyond 'Prepone' & 'Do the Needful'",
                    estimatedMinutes = 4,
                    register = EnglishRegister.INDIAN_TO_STANDARD,
                    skill = LanguageSkill.VOCABULARY,
                    conceptEnglish = "Your Indian accent is completely valid! Only swap phrases that confuse non-Indian listeners—like 'prepone', 'do the needful', and 'out of station'.",
                    conceptHinglish = "Indian accent par garv rakhein! Bas kuch aise phrases upgrade karein jo global teams ko samajh nahi aate—jaise 'prepone' -> 'move earlier' aur 'out of station' -> 'out of town'.",
                    conceptHindi = "अपने भारतीय लहजे पर गर्व करें! बस उन वाक्यांशों को आधुनिक बनाएँ जो अंतर्राष्ट्रीय टीमों के लिए अस्पष्ट होते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Can we prepone the demo? I am out of station Friday.",
                            naturalTarget = "Could we move the demo earlier? I'll be out of town on Friday.",
                            hinglishNote = "'Move earlier' aur 'out of town' duniya ke har kone mein turant clear hote hain.",
                            hindiNote = "'Move earlier' और 'out of town' विश्व स्तर पर तुरंत समझे जाते हैं।",
                            englishNote = "Direct modern phrasing removes ambiguity immediately."
                        ),
                        LessonComparison(
                            commonOrIndian = "Kindly do the needful at the earliest.",
                            naturalTarget = "Could you please approve the invoice by 5 PM?",
                            hinglishNote = "'Do the needful' ki jagah exact action aur time batayein.",
                            hindiNote = "'Do the needful' के बजाय स्पष्ट कार्य और समय लिखें।",
                            englishNote = "Naming the exact next action speeds up responses."
                        )
                    ),
                    practicePrompt = "Upgrade this message for a London colleague: 'I am out of station tomorrow, please prepone the sync and do the needful.'",
                    modelAnswer = "I'll be out of town tomorrow—could we move our sync earlier to today at 4 PM and finalize the deck?"
                ),
                ChapterLesson(
                    id = "ch4_l2",
                    chapterId = "ch4_indian_to_global",
                    orderNumber = 2,
                    title = "'Revert Back', 'Passed Out' & 'Doubt'",
                    estimatedMinutes = 4,
                    register = EnglishRegister.INDIAN_TO_STANDARD,
                    skill = LanguageSkill.VOCABULARY,
                    conceptEnglish = "Watch out for false friends: globally, 'passed out' means fainted, 'revert' means rolling back code, and 'a doubt' sounds like distrust rather than a question.",
                    conceptHinglish = "Teen classic traps: 'passed out' -> 'graduated', 'revert back' -> 'reply / get back to you', aur 'I have a doubt' -> 'I have a quick question'.",
                    conceptHindi = "तीन आम जाल से बचें: 'passed out' -> 'graduated', 'revert back' -> 'reply', 'doubt' -> 'question'।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I passed out in 2022 and have one doubt about the role.",
                            naturalTarget = "I graduated in 2022 and have a quick question about the role.",
                            hinglishNote = "College degree ke liye hamesha 'graduated' aur clarification ke liye 'a quick question' bolein.",
                            hindiNote = "डिग्री के लिए 'graduated' और स्पष्टीकरण के लिए 'a quick question' बोलें।",
                            englishNote = "Accurate word choice avoids accidental humor in interviews."
                        )
                    ),
                    practicePrompt = "Rewrite cleanly: 'Please revert back once you check my resume. I passed out from Delhi University.'",
                    modelAnswer = "Please let me know once you've had a chance to review my resume. I graduated from Delhi University."
                ),
                ChapterLesson(
                    id = "ch4_l3",
                    chapterId = "ch4_indian_to_global",
                    orderNumber = 3,
                    title = "Drop Redundant Words ('Return Back', 'Cousin Brother')",
                    estimatedMinutes = 4,
                    register = EnglishRegister.INDIAN_TO_STANDARD,
                    skill = LanguageSkill.GRAMMAR,
                    conceptEnglish = "Trim double meanings for crisp, high-impact speech: 'return' (not return back), 'discuss' (not discuss about), 'cousin' (not cousin brother), 'order' (not order for).",
                    conceptHinglish = "Extra words hatayein: 'discuss about' nahi sirf 'discuss', 'return back' nahi sirf 'return', aur 'order for food' nahi sirf 'order food'.",
                    conceptHindi = "अनावश्यक शब्द हटाएँ: 'discuss about' की जगह केवल 'discuss', 'return back' की जगह केवल 'return'।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Let's discuss about this when we return back.",
                            naturalTarget = "Let's discuss this when we get back.",
                            hinglishNote = "'Discuss' ke saath 'about' nahi lagta, aur 'return' mein 'back' pehle se chhupa hai.",
                            hindiNote = "'Discuss' के साथ 'about' और 'return' के साथ 'back' नहीं लगता।",
                            englishNote = "Cutting redundant prepositions makes every sentence sharper."
                        )
                    ),
                    practicePrompt = "Clean up: 'My cousin brother ordered for pizza so we can discuss about our trip.'",
                    modelAnswer = "My cousin ordered pizza so we can discuss our trip."
                ),
                ChapterLesson(
                    id = "ch4_l4",
                    chapterId = "ch4_indian_to_global",
                    orderNumber = 4,
                    title = "Polite Directness vs. Over-Formality",
                    estimatedMinutes = 4,
                    register = EnglishRegister.EMAIL,
                    skill = LanguageSkill.WRITING,
                    conceptEnglish = "Swap stiff 19th-century phrasing ('Kindly acknowledge receipt', 'With due respect') for warm modern clarity ('Thanks for confirming', 'I see your point, and...').",
                    conceptHinglish = "Purane sarkari phrases ('Kindly be informed') ki jagah modern, warm English ('Just a quick heads-up...') use karein.",
                    conceptHindi = "पुराने औपचारिक वाक्यांशों के बजाय आधुनिक, स्पष्ट और विनम्र अंग्रेज़ी का प्रयोग करें।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "PFA the document. Kindly acknowledge receipt.",
                            naturalTarget = "I've attached the document—please let me know once you've received it.",
                            hinglishNote = "Clear aur friendly tone se client ya manager turant connect karta hai.",
                            hindiNote = "स्पष्ट और सौहार्दपूर्ण शैली बेहतर प्रतिक्रिया लाती है।",
                            englishNote = "Modern workplace English values clarity and warmth over stiffness."
                        )
                    ),
                    practicePrompt = "Rewrite warmly: 'Gentle reminder. Kindly update on the status immediately.'",
                    modelAnswer = "Hi! Just following up on this—could you share a quick status update when you have a moment?"
                )
            )
        ),
        CourseChapter(
            id = "ch5_workplace",
            number = 5,
            title = "Workplace, Emails & Interviews",
            subtitle = "Stand out in HR rounds, daily standups, executive emails, and salary discussions",
            cefrRange = "B2 – C1",
            methodTag = "CAREER ACCELERATOR",
            category = "Conversation",
            lessons = listOf(
                ChapterLesson(
                    id = "ch5_l1",
                    chapterId = "ch5_workplace",
                    orderNumber = 1,
                    title = "The 45-Second Interview Self-Introduction",
                    estimatedMinutes = 5,
                    register = EnglishRegister.INTERVIEW,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Structure your 'Tell me about yourself' with Present -> Past Highlight -> Future Fit. Never start with 'Myself...'.",
                    conceptHinglish = "Winning intro formula: Aaj aap kya karte hain + ek solid achievement + is role ke liye kyun excited hain. 'Myself...' bilkul mat bolein!",
                    conceptHindi = "सफल परिचय का सूत्र: वर्तमान भूमिका + प्रमुख उपलब्धि + इस पद के लिए उत्साह।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Myself Neha, I belong to Indore, I did B.Tech and I am hardworking.",
                            naturalTarget = "Hi, I'm Neha. I'm a backend developer with three years of experience scaling payment APIs, and I'm excited to bring that reliability focus to your team.",
                            hinglishNote = "Impact aur numbers batane se interviewer pehle 30 seconds mein impressed ho jaata hai.",
                            hindiNote = "प्रभाव और परिणाम बताने से साक्षात्कारकर्ता तुरंत प्रभावित होता है।",
                            englishNote = "Lead with role, measurable impact, and clear alignment."
                        )
                    ),
                    practicePrompt = "Write or speak a crisp 2-sentence self-introduction for your dream role.",
                    modelAnswer = "Hi, I'm Rohan, a data analyst with two years of experience turning raw customer data into growth insights, and I'm excited to help your product team make faster decisions."
                ),
                ChapterLesson(
                    id = "ch5_l2",
                    chapterId = "ch5_workplace",
                    orderNumber = 2,
                    title = "Crisp Standups & Stakeholder Updates",
                    estimatedMinutes = 4,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Keep standups tight: Yesterday (Outcome) -> Today (Priority) -> Blocker (Clear Ask). Avoid rambling through minor details.",
                    conceptHinglish = "Standup mein crisp rahein: Kal kya ship kiya, aaj kya priority hai, aur kis cheez par help chahiye.",
                    conceptHindi = "स्टैंडअप में संक्षिप्त रहें: कल का परिणाम, आज की प्राथमिकता और आवश्यक सहायता।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Yesterday I was doing that login bug only, today also I will check.",
                            naturalTarget = "Yesterday I isolated the login timeout bug; today I'm deploying the fix and need QA sign-off by 3 PM.",
                            hinglishNote = "Action verbs ('isolated', 'deploying', 'need sign-off') aapko proactive leader dikhate hain.",
                            hindiNote = "सक्रिय क्रियाएँ ('isolated', 'deploying') आपकी नेतृत्व क्षमता दर्शाती हैं।",
                            englishNote = "Action verbs plus a clear ask make standup updates executive-ready."
                        )
                    ),
                    practicePrompt = "Give a crisp 2-sentence standup update mentioning one completed task and one blocker.",
                    modelAnswer = "Yesterday I wrapped up the onboarding screens; today I'm wiring the API, though I'm waiting on design sign-off for the empty state."
                ),
                ChapterLesson(
                    id = "ch5_l3",
                    chapterId = "ch5_workplace",
                    orderNumber = 3,
                    title = "STAR Method for Tough Behavioral Questions",
                    estimatedMinutes = 5,
                    register = EnglishRegister.INTERVIEW,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Answer 'Tell me about a time...' with Situation (1 line) -> Task -> Action (what YOU did) -> Result (metric).",
                    conceptHinglish = "Interview stories mein 'we' ke saath 'I' bhi clear rakhein—aapne khud kya action liya aur final result kya aaya.",
                    conceptHindi = "व्यवहारिक प्रश्नों में STAR संरचना (स्थिति, कार्य, आपका कदम, परिणाम) का पालन करें।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "We had deadline issue so we worked late and completed it.",
                            naturalTarget = "When a key API slipped two days before launch, I prioritized the core checkout flow and coordinated hourly syncs—we launched on time with zero critical bugs.",
                            hinglishNote = "Specific action + measurable result se har answer memorable ban jaata hai.",
                            hindiNote = "विशिष्ट कदम और स्पष्ट परिणाम उत्तर को प्रभावशाली बनाते हैं।",
                            englishNote = "Specific actions and concrete outcomes prove ownership."
                        )
                    ),
                    practicePrompt = "Write a quick STAR Result sentence showing how your effort saved time or improved quality.",
                    modelAnswer = "By automating our weekly report template, I cut preparation time by four hours every week and eliminated manual copy errors."
                ),
                ChapterLesson(
                    id = "ch5_l4",
                    chapterId = "ch5_workplace",
                    orderNumber = 4,
                    title = "Disagreeing Professionally in Meetings",
                    estimatedMinutes = 4,
                    register = EnglishRegister.PRESENTATIONS,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Push back without friction: Validate first ('I see the upside of launching Friday...'), then bridge ('...my one concern is...'), then propose ('What if we...').",
                    conceptHinglish = "'You are wrong' kabhi mat bolein—pehle unka point validate karein, phir 'One angle to consider is...' se apna view rakhein.",
                    conceptHindi = "असहमति जताने से पहले सामने वाले के बिंदु को स्वीकार करें, फिर 'One angle to consider is...' से अपना सुझाव दें।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "No, this plan will fail because testing is not done.",
                            naturalTarget = "I love the speed of this plan; my one concern is skipping regression testing—could we add a quick 2-hour QA pass?",
                            hinglishNote = "Constructive disagreement aapko calm aur senior thinker dikhata hai.",
                            hindiNote = "रचनात्मक असहमति आपको परिपक्व और पेशेवर दर्शाती है।",
                            englishNote = "Acknowledge intent, name the risk, and offer a practical fix."
                        )
                    ),
                    practicePrompt = "Politely disagree with a proposal to cut user research and suggest a 1-day quick test instead.",
                    modelAnswer = "I completely understand wanting to ship faster; my one concern is missing a major usability gap—what if we run five quick 15-minute user calls tomorrow?"
                )
            )
        ),
        CourseChapter(
            id = "ch6_expressive",
            number = 6,
            title = "Idioms, Slangs & Persuasive Stories",
            subtitle = "Unlock natural native expression, modern slang fluency, and memorable storytelling",
            cefrRange = "B2 – C2",
            methodTag = "NATIVE EXPRESSION",
            category = "Vocabulary",
            lessons = listOf(
                ChapterLesson(
                    id = "ch6_l1",
                    chapterId = "ch6_expressive",
                    orderNumber = 1,
                    title = "High-Impact Workplace Idioms",
                    estimatedMinutes = 4,
                    register = EnglishRegister.BUSINESS,
                    skill = LanguageSkill.VOCABULARY,
                    conceptEnglish = "Sprinkle 1–2 crisp idioms like 'on the same page', 'ballpark figure', or 'hit the ground running' to sound effortlessly fluent in global teams.",
                    conceptHinglish = "Rozana ke office talks mein 'on the same page' (sab ek hi samajh par) aur 'ballpark figure' (andaza) bahut natural lagte hain.",
                    conceptHindi = "ऑफिस की बातचीत में 'on the same page' और 'ballpark figure' जैसे मुहावरे स्वाभाविक प्रवाह लाते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Let's make sure everyone has the same understanding of the rough cost.",
                            naturalTarget = "Let's make sure we're on the same page about the ballpark budget.",
                            hinglishNote = "Lambi line chhoti aur super fluent ban gayi!",
                            hindiNote = "लंबा वाक्य संक्षिप्त और अत्यंत प्रभावशाली बन गया।",
                            englishNote = "Workplace idioms compress complex ideas into crisp language."
                        )
                    ),
                    practicePrompt = "Use 'on the same page' or 'hit the ground running' in a sentence about a new project.",
                    modelAnswer = "Let's sync for ten minutes on Monday so everyone is on the same page and can hit the ground running."
                ),
                ChapterLesson(
                    id = "ch6_l2",
                    chapterId = "ch6_expressive",
                    orderNumber = 2,
                    title = "Modern Casual Slang (And When NOT to Use It)",
                    estimatedMinutes = 4,
                    register = EnglishRegister.SOCIAL_MEDIA,
                    skill = LanguageSkill.VOCABULARY,
                    conceptEnglish = "Understanding modern slang ('low-key', 'no-brainer', 'vibe check', 'burnout') helps you follow podcasts, shows, and peers—while register awareness keeps your emails sharp.",
                    conceptHinglish = "Friends ke saath 'no-brainer' ya 'low-key' mast lagta hai, par client email mein unka formal version use karein!",
                    conceptHindi = "मित्रों के साथ आधुनिक स्लैंग स्वाभाविक हैं, परंतु क्लाइंट ईमेल में औपचारिक विकल्प चुनें।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "Choosing this offer was a very easy obvious decision.",
                            naturalTarget = "Accepting this offer was a total no-brainer.",
                            hinglishNote = "'No-brainer' = itna aasaan faisla jisme zyada sochna hi na pade (casual & semi-formal dono mein chalta hai!).",
                            hindiNote = "'No-brainer' = अत्यंत सरल और स्पष्ट निर्णय।",
                            englishNote = "'No-brainer' works great in casual chats and relaxed team calls."
                        )
                    ),
                    practicePrompt = "Describe a movie, trip, or purchase that was a 'no-brainer' or 'game-changer' for you.",
                    modelAnswer = "Switching to a daily 15-minute speaking routine was an absolute game-changer for my confidence."
                ),
                ChapterLesson(
                    id = "ch6_l3",
                    chapterId = "ch6_expressive",
                    orderNumber = 3,
                    title = "Storytelling Hooks & Vivid Verbs",
                    estimatedMinutes = 5,
                    register = EnglishRegister.STORYTELLING,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Open stories right inside the moment ('Picture this...', 'Two minutes before my interview, the Wi-Fi died...') instead of a slow chronological warmup.",
                    conceptHinglish = "Kahani shuru karne ke liye boring intro chhodein—seedha exciting moment se shuru karein: 'You won't believe what happened right before...'.",
                    conceptHindi = "कहानी की शुरुआत सीधे रोमांचक क्षण से करें—इससे श्रोता तुरंत जुड़ जाते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "So last year I went to Bengaluru for an interview and then traffic happened.",
                            naturalTarget = "Ten minutes before the biggest interview of my life, my cab hit a standstill on Silk Board junction.",
                            hinglishNote = "Direct scene paint karne se listener turant hook ho jaata hai!",
                            hindiNote = "जीवंत दृश्य प्रस्तुत करने से श्रोता तुरंत आकर्षित हो जाते हैं।",
                            englishNote = "Starting in the middle of the action makes any anecdote gripping."
                        )
                    ),
                    practicePrompt = "Write a 1-sentence hook for a memorable travel, work, or college moment.",
                    modelAnswer = "Five minutes before I was supposed to go on stage, my laptop battery flashed two percent."
                ),
                ChapterLesson(
                    id = "ch6_l4",
                    chapterId = "ch6_expressive",
                    orderNumber = 4,
                    title = "Persuasive Opinions & Executive Signposting",
                    estimatedMinutes = 5,
                    register = EnglishRegister.PRESENTATIONS,
                    skill = LanguageSkill.SPEAKING,
                    conceptEnglish = "Guide your audience effortlessly with signposts: 'There are three reasons...', 'First and foremost...', 'To wrap up...'.",
                    conceptHinglish = "Jab aap 'There are two key reasons...' bol kar start karte hain, toh aapki baat turant structured aur persuasive lagti hai.",
                    conceptHindi = "'There are two key reasons...' जैसे संकेत श्रोताओं को आपकी बात आसानी से समझने में मदद करते हैं।",
                    comparisons = listOf(
                        LessonComparison(
                            commonOrIndian = "I think remote work is good because time saves and also focus is better.",
                            naturalTarget = "I'm a strong advocate for hybrid work for two reasons: it eliminates commute fatigue and protects deep-focus hours.",
                            hinglishNote = "'Strong advocate for...' aur 'for two reasons' bolte hi delivery TED-talk level lagti hai.",
                            hindiNote = "'Strong advocate for...' बोलने से आपका वक्तव्य अत्यंत प्रभावशाली बनता है।",
                            englishNote = "Numbered signposting makes spoken arguments effortless to follow."
                        )
                    ),
                    practicePrompt = "Give your opinion on AI tools or hybrid work using a clear two-point signpost.",
                    modelAnswer = "I believe daily AI speaking practice accelerates fluency for two reasons: it removes fear of judgment and gives instant, tailored feedback."
                )
            )
        )
    ).map { chapter ->
        chapter.copy(lessons = chapter.lessons.map(CurriculumEnrichments::apply))
    }

    val wordsOfTheDay: List<WordOfTheDayItem> = listOf(
        WordOfTheDayItem(
            id = "wotd_opportunity",
            word = "opportunity",
            ipa = "/.ɒpəˈtjuːnəti/",
            partOfSpeech = "Noun",
            registerTag = "Everyday & Career",
            meaningEnglish = "A chance to do something good or move forward.",
            meaningHinglish = "Kuch achha karne ya aage badhne ka mauka.",
            meaningHindi = "कुछ अच्छा करने या आगे बढ़ने का अवसर।",
            exampleSentence = "Moving to a new city gave her an opportunity to grow in her career.",
            synonymTip = "Chance · Opening · Moment"
        ),
        WordOfTheDayItem(
            id = "wotd_articulate",
            word = "Articulate",
            ipa = "/ɑːrˈtɪk.jə.lət/",
            partOfSpeech = "Adjective / Verb",
            registerTag = "Workplace & Confidence",
            meaningEnglish = "Able to express ideas clearly, smoothly, and effectively in speech or writing.",
            meaningHinglish = "Apni baat ko bilkul saaf, crisp aur prabhavshali tareeke se bol paana.",
            meaningHindi = "अपने विचारों को स्पष्ट और प्रभावशाली ढंग से व्यक्त करने में सक्षम।",
            exampleSentence = "She was remarkably articulate during the client Q&A, answering every question calmly.",
            synonymTip = "Eloquent · Clear · Well-spoken"
        ),
        WordOfTheDayItem(
            id = "wotd_resilient",
            word = "Resilient",
            ipa = "/rɪˈzɪl.jənt/",
            partOfSpeech = "Adjective",
            registerTag = "Interviews & Life",
            meaningEnglish = "Able to recover quickly and stay strong after setbacks or pressure.",
            meaningHinglish = "Mushkil ya failure ke baad jaldi sambhal kar aur mazbooti se wapas khade hona.",
            meaningHindi = "कठिनाइयों या असफलता के बाद शीघ्र उबरने और मजबूत बने रहने वाला।",
            exampleSentence = "Staying resilient through three tough rejections helped him land his dream offer.",
            synonymTip = "Adaptable · Tough · Steady"
        ),
        WordOfTheDayItem(
            id = "wotd_concise",
            word = "Concise",
            ipa = "/kənˈsaɪs/",
            partOfSpeech = "Adjective",
            registerTag = "Emails & Meetings",
            meaningEnglish = "Giving a lot of clear information in very few words; brief yet complete.",
            meaningHinglish = "Kam shabdon mein poori aur bilkul saaf baat keh dena (bina ghuma-fira ke).",
            meaningHindi = "कम शब्दों में स्पष्ट और पूर्ण जानकारी देने वाला; संक्षिप्त।",
            exampleSentence = "Her concise two-minute update saved the entire team half an hour.",
            synonymTip = "Brief · Crisp · To the point"
        ),
        WordOfTheDayItem(
            id = "wotd_pragmatic",
            word = "Pragmatic",
            ipa = "/præɡˈmæt.ɪk/",
            partOfSpeech = "Adjective",
            registerTag = "Business & Leadership",
            meaningEnglish = "Dealing with problems realistically and practically rather than only in theory.",
            meaningHinglish = "Practical aur realistic soch rakhna—jo asal mein kaam kare uspe focus karna.",
            meaningHindi = "व्यावहारिक और यथार्थवादी दृष्टिकोण रखने वाला।",
            exampleSentence = "We took a pragmatic approach and shipped the core feature first.",
            synonymTip = "Practical · Realistic · Sensible"
        ),
        WordOfTheDayItem(
            id = "wotd_nuance",
            word = "Nuance",
            ipa = "/ˈnjuː.ɑːns/",
            partOfSpeech = "Noun",
            registerTag = "Advanced Fluency",
            meaningEnglish = "A subtle difference in tone, meaning, or expression that makes communication richer.",
            meaningHinglish = "Tone ya matlab ka chhota sa bareek farq jo baat ko zyada samajhdar banata hai.",
            meaningHindi = "अर्थ, लहजे या अभिव्यक्ति का सूक्ष्म अंतर।",
            exampleSentence = "Understanding the nuance between 'could you' and 'you must' transforms workplace emails.",
            synonymTip = "Subtlety · Shade · Fine distinction"
        ),
        WordOfTheDayItem(
            id = "wotd_proactive",
            word = "Proactive",
            ipa = "/ˌproʊˈæk.tɪv/",
            partOfSpeech = "Adjective",
            registerTag = "Career & Interviews",
            meaningEnglish = "Taking initiative to prevent problems or create progress before being asked.",
            meaningHinglish = "Kisi ke bolne se pehle khud aage badh kar kaam aur solution nikalna.",
            meaningHindi = "पहले से पहल करने वाला और समस्या आने से पहले समाधान खोजने वाला।",
            exampleSentence = "Managers love proactive teammates who flag risks early with a proposed fix.",
            synonymTip = "Forward-thinking · Driven · Self-starting"
        ),
        WordOfTheDayItem(
            id = "wotd_candid",
            word = "Candid",
            ipa = "/ˈkæn.dɪd/",
            partOfSpeech = "Adjective",
            registerTag = "Everyday & Feedback",
            meaningEnglish = "Honest, straightforward, and sincere in speech without being rude.",
            meaningHinglish = "Dil se sach aur seedha bolna—bina kisi banawat ke.",
            meaningHindi = "स्पष्टवादी, ईमानदार और निष्कपट।",
            exampleSentence = "Thank you for your candid feedback on my presentation—it really helped.",
            synonymTip = "Frank · Honest · Direct"
        ),
        WordOfTheDayItem(
            id = "wotd_momentum",
            word = "Momentum",
            ipa = "/məˈmen.təm/",
            partOfSpeech = "Noun",
            registerTag = "Habits & Growth",
            meaningEnglish = "The growing energy and speed you build by taking consistent action.",
            meaningHinglish = "Lagatar koshish se banne wali speed aur rhythm jo aage badhna aasaan kar deti hai.",
            meaningHindi = "निरंतर प्रयास से उत्पन्न गति और प्रवाह।",
            exampleSentence = "Practicing for just ten minutes every morning keeps my English momentum alive.",
            synonymTip = "Drive · Energy · Forward push"
        )
    )

    val confidenceChallenges: List<ConfidenceChallenge> = listOf(
        ConfidenceChallenge(
            id = "conf_proud_moment",
            title = "60-Second Proud Moment",
            prompt = "Speak continuously about one challenge you overcame recently—what happened, what you did, and how you felt.",
            starterHint = "Start with: 'One moment I'm genuinely proud of happened when...'"
        ),
        ConfidenceChallenge(
            id = "conf_favorite_city",
            title = "Sell Your Favorite Place",
            prompt = "Imagine a global friend is visiting India. Describe your favorite city or food in 4–5 lively sentences.",
            starterHint = "Start with: 'If you ever visit my city, the first thing you have to experience is...'"
        ),
        ConfidenceChallenge(
            id = "conf_two_year_goal",
            title = "Your Next Big Milestone",
            prompt = "Explain where you want to be 2 years from now and two habits you're building to get there.",
            starterHint = "Start with: 'Over the next two years, my main focus is...'"
        ),
        ConfidenceChallenge(
            id = "conf_movie_pitch",
            title = "Review a Movie or Book",
            prompt = "Recommend a movie, series, or book you loved without spoiling the ending—explain why it stood out.",
            starterHint = "Start with: 'If you haven't watched this yet, it's a total must-see because...'"
        ),
        ConfidenceChallenge(
            id = "conf_teach_skill",
            title = "Teach Something in 60s",
            prompt = "Explain a skill you know well (coding, cooking chai, cricket, investing) as if to a curious beginner.",
            starterHint = "Start with: 'Most people think this is complicated, but there are really just three simple steps...'"
        )
    )

    fun todayWordOfTheDay(offset: Int = 0): WordOfTheDayItem {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val idx = ((dayOfYear + offset) % wordsOfTheDay.size + wordsOfTheDay.size) % wordsOfTheDay.size
        return wordsOfTheDay[idx]
    }

    fun todayConfidenceChallenge(offset: Int = 0): ConfidenceChallenge {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val idx = ((dayOfYear + offset) % confidenceChallenges.size + confidenceChallenges.size) % confidenceChallenges.size
        return confidenceChallenges[idx]
    }
}

private val EnglishRegister.Companion.DAILY_LIFE_BRIDGE: EnglishRegister
    get() = EnglishRegister.CASUAL
