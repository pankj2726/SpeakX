package com.example.data

data class GrammarSlide(
    val title: String,
    val example: String,
    val explanation: String,
    val hindiHint: String
)

data class GameMcq(
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String
)

data class GrammarTopic(
    val id: String,
    val number: String,
    val title: String,
    val subtitle: String,
    val slides: List<GrammarSlide>,
    val questions: List<GameMcq>
)

data class VocabWord(
    val word: String,
    val ipa: String,
    val category: String,
    val meaningEn: String,
    val meaningHi: String,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val example: String
)

data class TranslateItem(
    val id: String,
    val hindi: String,
    val romanized: String,
    val primaryEnglish: String,
    val acceptedVariants: List<String>,
    val hinglishNote: String
)

data class ListeningClip(
    val id: String,
    val title: String,
    val setting: String,
    val duration: String,
    val transcript: String,
    val questions: List<GameMcq>
)

object WebAppContent {

    val grammarTopics = listOf(
        GrammarTopic(
            id = "present_perfect",
            number = "01",
            title = "Present Perfect",
            subtitle = "Connect past actions to right now",
            slides = listOf(
                GrammarSlide(
                    title = "When past meets present",
                    example = "I have lived in Delhi for five years.",
                    explanation = "Use have/has + past participle when an action started in the past and still matters now.",
                    hindiHint = "Hindi soch: 'Main paanch saal se Delhi mein reh raha hoon' — ongoing result now uses have + V3."
                ),
                GrammarSlide(
                    title = "Life experiences without exact time",
                    example = "She has visited Jaipur twice.",
                    explanation = "Do not pair Present Perfect with finished past time words like 'yesterday' or 'last year'.",
                    hindiHint = "Tip: 'I have seen him yesterday' galat hai — say 'I saw him yesterday'."
                ),
                GrammarSlide(
                    title = "Already, yet, and just",
                    example = "Have you finished your lunch yet?",
                    explanation = "Use 'just' for moments ago, 'already' for earlier than expected, and 'yet' in questions or negatives.",
                    hindiHint = "Hinglish: 'Abhi tak kiya?' -> 'Have you done it yet?'"
                )
            ),
            questions = listOf(
                GameMcq("Choose the natural sentence:", listOf("I have met him yesterday.", "I met him yesterday.", "I am meeting him yesterday.", "I has met him yesterday."), 1, "Finished past time ('yesterday') takes Simple Past ('met')."),
                GameMcq("She ____ already ____ the report.", listOf("has / sent", "have / send", "is / sent", "did / sent"), 0, "Singular subject 'She' pairs with 'has' + past participle 'sent'."),
                GameMcq("Have you called your mentor ____?", listOf("since", "yesterday", "yet", "ago"), 2, "'Yet' goes at the end of Present Perfect questions.")
            )
        ),
        GrammarTopic(
            id = "past_vs_perfect",
            number = "02",
            title = "Past vs Present Perfect",
            subtitle = "Pick the right tense for time",
            slides = listOf(
                GrammarSlide(
                    title = "Closed time vs open time",
                    example = "I lost my keys this morning. / I have lost my keys!",
                    explanation = "Use Simple Past when the time is finished. Use Present Perfect when the result is happening right now.",
                    hindiHint = "Chaabi abhi bhi gum hai aur aap gate par khade hain -> 'I have lost my keys'."
                ),
                GrammarSlide(
                    title = "Specific year or date",
                    example = "India won the match in 2011.",
                    explanation = "Any specific past date, year, or 'ago' locks the sentence into Simple Past.",
                    hindiHint = "Jab '2011' ya 'two days ago' aaye, sirf V2 (Past Simple) lagayein."
                ),
                GrammarSlide(
                    title = "Unfinished today / this week",
                    example = "We have had two meetings today.",
                    explanation = "If 'today' or 'this week' is not over yet, Present Perfect sounds natural.",
                    hindiHint = "Din abhi khatam nahi hua -> 'have had'."
                )
            ),
            questions = listOf(
                GameMcq("We ____ to Goa in 2023.", listOf("have gone", "went", "have went", "are going"), 1, "'In 2023' is a finished past time -> Simple Past 'went'."),
                GameMcq("Oh no! I ____ my phone at home.", listOf("have left", "leave", "leaving", "was left"), 0, "Present consequence right now -> 'have left'."),
                GameMcq("Did you ____ the email an hour ago?", listOf("sent", "send", "have sent", "sending"), 1, "After 'Did', always use the base verb 'send'.")
            )
        ),
        GrammarTopic(
            id = "articles",
            number = "03",
            title = "Articles: a, an, the",
            subtitle = "Sound rules & specific nouns",
            slides = listOf(
                GrammarSlide(
                    title = "Sound matters, not spelling",
                    example = "an honest person · a university",
                    explanation = "Use 'an' before a vowel sound ('honest' starts with 'o'), and 'a' before a consonant sound ('university' starts with 'yu').",
                    hindiHint = "Hindi swar (a, aa, e, o) ki aawaz aaye toh 'an', warna 'a'."
                ),
                GrammarSlide(
                    title = "First mention vs second mention",
                    example = "I saw a dog. The dog was friendly.",
                    explanation = "Introduce something new with 'a/an'; refer back to the same known item with 'the'.",
                    hindiHint = "Pehli baar 'ek kutta' (a dog), doosri baar 'wahi kutta' (the dog)."
                ),
                GrammarSlide(
                    title = "No article for general plurals",
                    example = "Books give us ideas.",
                    explanation = "Do not add 'the' when talking about plural things or abstract ideas in general.",
                    hindiHint = "Say 'I love music' — not 'I love the music' (unless specific)."
                )
            ),
            questions = listOf(
                GameMcq("He is ____ MBA graduate from Pune.", listOf("a", "an", "the", "no article"), 1, "'MBA' starts with an 'em' vowel sound -> 'an MBA'."),
                GameMcq("Please pass me ____ salt on the table.", listOf("a", "an", "the", "no article"), 2, "Both speaker and listener know which salt -> 'the salt'."),
                GameMcq("She gave me ____ useful advice.", listOf("a", "an", "some", "many"), 2, "'Advice' is uncountable in English — never 'an advice'; use 'some useful advice'.")
            )
        ),
        GrammarTopic(
            id = "prepositions",
            number = "04",
            title = "Prepositions of time & place",
            subtitle = "In, on, at without guesswork",
            slides = listOf(
                GrammarSlide(
                    title = "Time pyramid: at, on, in",
                    example = "at 7 pm · on Monday · in July",
                    explanation = "'At' for exact clock times, 'on' for days/dates, and 'in' for months, years, and seasons.",
                    hindiHint = "Chhota time = at, din/tareekh = on, bada mahina/saal = in."
                ),
                GrammarSlide(
                    title = "Place: at, on, in",
                    example = "at the door · on the table · in the room",
                    explanation = "'At' for a point, 'on' for a surface, 'in' for an enclosed space or city.",
                    hindiHint = "She lives in Mumbai, works at a bank, keeps her laptop on the desk."
                ),
                GrammarSlide(
                    title = "No preposition before 'home'",
                    example = "I am going home.",
                    explanation = "Never say 'going to home' or 'reached to office'. Say 'going home' and 'reached the office'.",
                    hindiHint = "Ghar jaane ke liye 'to' hata dein: 'going home'."
                )
            ),
            questions = listOf(
                GameMcq("The interview is ____ Friday morning.", listOf("at", "in", "on", "by"), 2, "Specific day + part of day uses 'on' -> 'on Friday morning'."),
                GameMcq("Let's meet ____ 6:30 pm outside the metro.", listOf("on", "at", "in", "to"), 1, "Exact clock time uses 'at'."),
                GameMcq("I will call you when I reach ____.", listOf("to home", "at home", "home", "in home"), 2, "'Reach home' takes no preposition.")
            )
        ),
        GrammarTopic(
            id = "subject_verb",
            number = "05",
            title = "Subject–verb agreement",
            subtitle = "Match singular & plural cleanly",
            slides = listOf(
                GrammarSlide(
                    title = "Everyone, each, someone = singular",
                    example = "Everyone is ready for the trip.",
                    explanation = "Words like everyone, everybody, each, and nobody always take a singular verb.",
                    hindiHint = "Chahe matlab sab log ho, grammar mein 'everyone' ke saath 'is / has' aata hai."
                ),
                GrammarSlide(
                    title = "One of my friends...",
                    example = "One of my friends lives in London.",
                    explanation = "The real subject is 'One' (singular), not 'friends'.",
                    hindiHint = "'Mere doston mein se EK' -> 'One ... lives'."
                ),
                GrammarSlide(
                    title = "Collective clarity",
                    example = "The team has finished its work.",
                    explanation = "When a group acts as one unit, use a singular verb.",
                    hindiHint = "Team ek unit hai -> 'The team has'."
                )
            ),
            questions = listOf(
                GameMcq("One of my colleagues ____ from Kerala.", listOf("are", "is", "were", "have"), 1, "Subject is 'One' (singular) -> 'is'."),
                GameMcq("Everybody ____ to speak English fluently.", listOf("want", "wants", "are wanting", "were want"), 1, "'Everybody' is singular -> 'wants'."),
                GameMcq("Neither Ravi nor his sister ____ coming today.", listOf("are", "is", "were", "have"), 1, "Verb agrees with the closer subject 'his sister' (singular) -> 'is'.")
            )
        ),
        GrammarTopic(
            id = "hindi_mistakes",
            number = "06",
            title = "Common Hindi-speaker fixes",
            subtitle = "Break direct translation habits",
            slides = listOf(
                GrammarSlide(
                    title = "Discuss / order without 'about' or 'for'",
                    example = "Let's discuss the plan. / I ordered coffee.",
                    explanation = "Do not say 'discuss about' or 'order for food'. Both verbs already include the object.",
                    hindiHint = "Hindi 'ke baare mein charcha' se 'about' mat jodiye: 'discuss the plan'."
                ),
                GrammarSlide(
                    title = "Revert back & cousin brother",
                    example = "Please reply soon. / He is my cousin.",
                    explanation = "'Revert' already means return, and 'cousin' never needs 'brother' or 'sister'.",
                    hindiHint = "Natural global English: 'my cousin' and 'please reply'."
                ),
                GrammarSlide(
                    title = "Pass out vs graduate",
                    example = "I graduated in 2022.",
                    explanation = "'Pass out' means to faint! Use 'graduated' for finishing college.",
                    hindiHint = "College complete karne ke liye 'graduated' bolein."
                )
            ),
            questions = listOf(
                GameMcq("Choose the natural workplace sentence:", listOf("Let's discuss about the budget.", "Let's discuss the budget.", "Let's discussing the budget.", "Let's discuss on the budget."), 1, "'Discuss' directly takes the object without 'about'."),
                GameMcq("She ____ from Delhi University in 2021.", listOf("passed out", "graduated", "passed away", "did pass"), 1, "Use 'graduated' for completing a degree."),
                GameMcq("Meet Rohan — he is my ____.", listOf("cousin brother", "cousin", "real cousin brother", "brother cousin"), 1, "'Cousin' is gender-neutral; never add 'brother' or 'sister'.")
            )
        )
    )

    val wordOfTheDay = VocabWord(
        word = "recommend",
        ipa = "/ˌrekəˈmend/",
        category = "Daily life",
        meaningEn = "To suggest that someone or something would be good or suitable for a purpose.",
        meaningHi = "Kisi cheez ya vyakti ki sifarish karna ya sujhav dena.",
        synonyms = listOf("suggest", "advise", "endorse"),
        antonyms = listOf("discourage", "oppose"),
        example = "Could you recommend a quiet cafe near the station?"
    )

    val vocabularyDeck = listOf(
        wordOfTheDay,
        VocabWord("reliable", "/rɪˈlaɪəbl/", "Work", "Consistent and trustworthy; someone you can depend on.", "Bharosemand aur viswasniya.", listOf("dependable", "trustworthy"), listOf("unreliable", "inconsistent"), "Priya is the most reliable teammate on our project."),
        VocabWord("concise", "/kənˈsaɪs/", "Work", "Giving a lot of information clearly and in a few words.", "Sankshipt aur spasht.", listOf("brief", "clear"), listOf("wordy", "rambling"), "Keep your email concise so busy managers read it quickly."),
        VocabWord("clarify", "/ˈklærəfaɪ/", "Work", "To make a statement or situation less confused and more understandable.", "Kisi baat ko aur saaf karna.", listOf("explain", "simplify"), listOf("confuse", "obscure"), "Could you clarify what time the client call starts?"),
        VocabWord("grateful", "/ˈɡreɪtfl/", "Feelings", "Feeling or showing appreciation for kindness.", "Aabhari ya shukraguzar.", listOf("thankful", "appreciative"), listOf("ungrateful", "resentful"), "I am truly grateful for your patient feedback."),
        VocabWord("anxious", "/ˈæŋkʃəs/", "Feelings", "Feeling worried, nervous, or uneasy about something uncertain.", "Chintit ya ghabraya hua.", listOf("nervous", "uneasy"), listOf("calm", "relaxed"), "It is normal to feel a little anxious before your first interview."),
        VocabWord("relieved", "/rɪˈliːvd/", "Feelings", "No longer feeling distressed or anxious; reassured.", "Raahat mehsoos karna.", listOf("reassured", "comforted"), listOf("stressed", "worried"), "She felt relieved as soon as she heard the good news."),
        VocabWord("consistent", "/kənˈsɪstənt/", "Growth", "Acting or done in the same steady way over time.", "Lagatar aur niyamit.", listOf("steady", "regular"), listOf("erratic", "irregular"), "Practicing ten minutes daily builds consistent fluency."),
        VocabWord("resilient", "/rɪˈzɪliənt/", "Growth", "Able to recover quickly from difficulties or setbacks.", "Mushkilon se jaldi ubharne wala.", listOf("adaptable", "strong"), listOf("fragile", "weak"), "Resilient learners treat mistakes as useful clues."),
        VocabWord("articulate", "/ɑːˈtɪkjʊlət/", "Growth", "Able to express thoughts and ideas clearly and effectively.", "Apni baat saaf aur prabhavi dhang se kehna.", listOf("eloquent", "expressive"), listOf("incoherent", "hesitant"), "Reading aloud helps you become more articulate."),
        VocabWord("commute", "/kəˈmjuːt/", "Daily life", "To travel regularly between home and work or school.", "Roz ghar se daftar ya college aana-jaana.", listOf("travel", "journey"), listOf("stay", "remain"), "I listen to English podcasts during my morning commute."),
        VocabWord("affordable", "/əˈfɔːdəbl/", "Daily life", "Reasonably priced; not too expensive for most people.", "Kifayati ya budget ke andar.", listOf("reasonable", "budget-friendly"), listOf("expensive", "costly"), "We found an affordable apartment near the metro line.")
    )

    val translateExercises = listOf(
        TranslateItem("tr1", "आप कैसे हैं?", "Aap kaise hain?", "How are you?", listOf("how are you", "how are you doing", "how's it going"), "Warm, natural everyday greeting."),
        TranslateItem("tr2", "क्या आप इसे दोबारा कह सकते हैं?", "Kya aap ise dobara keh sakte hain?", "Could you repeat that, please?", listOf("could you repeat that please", "could you repeat that", "can you say that again", "could you say that again"), "'Could you...' sounds much politer than 'Say again'."),
        TranslateItem("tr3", "मुझे थोड़ी देर हो जाएगी।", "Mujhe thodi der ho jayegi.", "I'll be a little late.", listOf("i will be a little late", "i'll be a little late", "i am running a little late", "i'm running late"), "'Running a little late' is very natural in office chats."),
        TranslateItem("tr4", "मैं दिल्ली से हूँ।", "Main Delhi se hoon.", "I'm from Delhi.", listOf("i am from delhi", "i'm from delhi", "i belong to delhi"), "Prefer 'I'm from Delhi' over 'I belong from Delhi'."),
        TranslateItem("tr5", "यह बहुत अच्छा विचार है।", "Yeh bahut achha vichar hai.", "That's a great idea.", listOf("that is a great idea", "that's a great idea", "this is a great idea", "that is a good idea"), "'That's a great idea' sounds crisp and enthusiastic."),
        TranslateItem("tr6", "कृपया धीरे बोलिए।", "Kripya dheere boliye.", "Please speak a little slowly.", listOf("please speak slowly", "please speak a little slowly", "could you speak slowly", "could you speak a bit slower"), "Polite way to ask someone to slow down."),
        TranslateItem("tr7", "मैं कल तक जवाब दूँगा।", "Main kal tak jawab doonga.", "I'll get back to you by tomorrow.", listOf("i will reply by tomorrow", "i'll reply by tomorrow", "i'll get back to you by tomorrow", "i will get back to you by tomorrow"), "'Get back to you' is standard workplace English."),
        TranslateItem("tr8", "आपकी मदद के लिए धन्यवाद।", "Aapki madad ke liye dhanyavaad.", "Thank you for your help.", listOf("thank you for your help", "thanks for your help", "thanks for helping"), "Simple, warm, and always appreciated.")
    )

    val listeningClips = listOf(
        ListeningClip(
            id = "clip_tea",
            title = "At the tea stall",
            setting = "Everyday conversation · Ordering & small talk",
            duration = "0:45",
            transcript = "Asha: Good morning! One ginger tea with less sugar, please.\nVendor: Sure, coming right up. Heading to the office early today?\nAsha: Yes, I have a client presentation at nine, so I want to reach fifteen minutes early.\nVendor: Best of luck! Here is your hot tea.",
            questions = listOf(
                GameMcq("What kind of tea did Asha order?", listOf("Black coffee", "Ginger tea with less sugar", "Cold iced tea", "Green tea with honey"), 1, "She asked for 'One ginger tea with less sugar, please.'"),
                GameMcq("Why is Asha leaving early?", listOf("To catch a train", "She has a 9 am client presentation", "To meet a friend for lunch", "The stall closes early"), 1, "She has a client presentation at nine.")
            )
        ),
        ListeningClip(
            id = "clip_interview",
            title = "A job interview introduction",
            setting = "Workplace · Calm self-introduction",
            duration = "1:05",
            transcript = "Interviewer: Welcome, Rohan. Tell me briefly about your recent work.\nRohan: Thank you for having me. Over the past two years, I worked as a support coordinator where I handled customer calls and trained three new teammates. Now I am excited to grow into a team lead role.",
            questions = listOf(
                GameMcq("How long did Rohan work in his previous role?", listOf("Six months", "Two years", "Five years", "One month"), 1, "He mentioned 'Over the past two years'."),
                GameMcq("What role is Rohan aiming for next?", listOf("Graphic designer", "Team lead", "Finance intern", "Store manager"), 1, "He wants to grow into a team lead role.")
            )
        ),
        ListeningClip(
            id = "clip_airport",
            title = "Airport announcement",
            setting = "Travel · Listening for key numbers",
            duration = "0:40",
            transcript = "Attention passengers traveling on Flight 408 to Bengaluru. Boarding will begin in twenty minutes from Gate 12. Please keep your boarding pass and photo ID ready. Passengers needing extra assistance may board first.",
            questions = listOf(
                GameMcq("Which gate is Flight 408 boarding from?", listOf("Gate 4", "Gate 8", "Gate 12", "Gate 20"), 2, "The announcement stated 'from Gate 12'."),
                GameMcq("Who may board first?", listOf("Only business class", "Passengers needing extra assistance", "Passengers without bags", "Crew only"), 1, "Passengers needing extra assistance may board first.")
            )
        )
    )

    val tenseMachineQuestions = listOf(
        GameMcq("Change to past simple: \"She goes to the market every Sunday.\"", listOf("She went to the market on Sunday.", "She gone to the market.", "She is going to the market.", "She has went to the market."), 0, "'Goes' shifts to 'went' in Simple Past."),
        GameMcq("Change to present continuous: \"They work on a new app.\"", listOf("They worked on a new app.", "They are working on a new app.", "They will working on a new app.", "They has worked on a new app."), 1, "Present Continuous uses 'are + verb-ing'."),
        GameMcq("Change to future simple: \"I finish the report at 5.\"", listOf("I will finish the report at 5.", "I finished the report at 5.", "I am finish the report.", "I have finish the report."), 0, "Future Simple uses 'will + base verb'."),
        GameMcq("Change to present perfect: \"He writes three emails.\"", listOf("He wrote three emails.", "He has written three emails.", "He have written three emails.", "He is wrote three emails."), 1, "'He' takes 'has' + past participle 'written'."),
        GameMcq("Change to negative past simple: \"We saw the movie.\"", listOf("We didn't saw the movie.", "We didn't see the movie.", "We not saw the movie.", "We haven't see the movie."), 1, "After 'didn't', always use the base verb 'see'."),
        GameMcq("Change to past continuous: \"Rain falls outside.\"", listOf("Rain was falling outside.", "Rain were falling outside.", "Rain is falling outside.", "Rain fell outside."), 0, "Singular 'Rain' takes 'was falling'.")
    )

    val idiomQuestions = listOf(
        GameMcq("What does \"break the ice\" mean?", listOf("Drop something cold", "Start a friendly conversation in a tense or quiet room", "End a meeting early", "Argue loudly"), 1, "Example: A warm smile helps break the ice at networking events."),
        GameMcq("What does \"on the same page\" mean?", listOf("Reading the same book", "Agreeing and understanding the plan together", "Sitting next to each other", "Working late"), 1, "Example: Let's have a quick call so everyone is on the same page."),
        GameMcq("What does \"hit the nail on the head\" mean?", listOf("Make a repair", "Say something that is exactly right", "Hurt your hand", "Guess randomly"), 1, "Example: Your point about daily practice really hit the nail on the head."),
        GameMcq("What does \"piece of cake\" mean?", listOf("A dessert recipe", "Something very easy to do", "A small portion", "An expensive gift"), 1, "Example: Once you practice the pattern, that grammar rule is a piece of cake."),
        GameMcq("What does \"call it a day\" mean?", listOf("Check the calendar", "Stop working for the rest of the day", "Make a phone call", "Start early"), 1, "Example: We finished all five tasks—let's call it a day."),
        GameMcq("What does \"once in a blue moon\" mean?", listOf("Every night", "Very rarely", "During monsoon", "At midnight"), 1, "Example: He lives abroad, so we only meet once in a blue moon.")
    )

    val wordMatchQuestions = listOf(
        GameMcq("What does \"concise\" mean?", listOf("Long and detailed", "Clear and expressed in few words", "Hard to hear", "Very formal"), 1, "Example: Write a concise summary in three lines."),
        GameMcq("What does \"reliable\" mean?", listOf("Always late", "Trustworthy and dependable", "Easily forgotten", "Expensive"), 1, "Example: She is a reliable colleague you can count on."),
        GameMcq("What does \"clarify\" mean?", listOf("Make something clearer to understand", "Hide the facts", "Cancel a plan", "Speak faster"), 0, "Example: Let me clarify the schedule before we begin."),
        GameMcq("What does \"grateful\" mean?", listOf("Feeling thankful", "Feeling bored", "Feeling angry", "Feeling tired"), 0, "Example: I am grateful for your encouragement."),
        GameMcq("What does \"resilient\" mean?", listOf("Gives up easily", "Recovers quickly from setbacks", "Afraid to try", "Very quiet"), 1, "Example: Resilient learners keep practicing after mistakes."),
        GameMcq("What does \"commute\" mean?", listOf("Travel regularly between home and work", "Stay indoors", "Take a vacation", "Move to a new city"), 0, "Example: My morning commute takes thirty minutes."),
        GameMcq("What does \"articulate\" mean?", listOf("Mumble softly", "Express ideas clearly and effectively", "Draw pictures", "Memorize lists"), 1, "Example: She is calm and articulate during presentations."),
        GameMcq("What does \"affordable\" mean?", listOf("Too costly", "Reasonably priced", "Broken", "Rare"), 1, "Example: They opened an affordable cafe near campus.")
    )

    val weeklyTestQuestions = listOf(
        grammarTopics[0].questions[0],
        grammarTopics[2].questions[0],
        grammarTopics[3].questions[2],
        grammarTopics[5].questions[0],
        tenseMachineQuestions[0],
        idiomQuestions[1],
        wordMatchQuestions[0],
        wordMatchQuestions[2]
    )

    val speakingPrompts = listOf(
        "Describe your morning routine in 3–4 calm sentences.",
        "Introduce yourself as if you are meeting a new teammate at work.",
        "Explain your favorite weekend meal and why you enjoy it.",
        "Describe a recent challenge you solved and what you learned.",
        "Give simple directions from your home to the nearest market."
    )
}
