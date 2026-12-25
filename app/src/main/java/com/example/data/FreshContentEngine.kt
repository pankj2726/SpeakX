package com.example.data

import android.content.Context
import kotlin.random.Random

/**
 * Ensures learners get fresh, non-repeating daily tasks and shuffled practice questions every time.
 * Tracks recently shown IDs locally in SharedPreferences so consecutive refreshes never repeat the same set.
 */
object FreshContentEngine {
    private const val PREFS_NAME = "speakx_fresh_rotation"
    private const val KEY_SEEN_QUESTIONS = "seen_questions_"
    private const val KEY_SEEN_TASKS = "seen_tasks"
    private const val MAX_SEEN_MEMORY = 40

    /** Extra offline questions merged with catalog-v1.json so every level has rich rotation depth. */
    val extraQuestionBank: Map<String, List<ChallengeQuestion>> = mapOf(
        "A1" to listOf(
            ChallengeQuestion("a1-x1", "VOCABULARY", "Choose the natural phrase.", listOf("I am 22 years old.", "I have 22 years.", "I am having 22 years."), 0, "Use *be + age* in English: *I am 22 years old.*", "अंग्रेज़ी में उम्र बताने के लिए ‘I am’ का प्रयोग करें।"),
            ChallengeQuestion("a1-x2", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("We listens to music.", "We listen to music.", "We listening to music."), 1, "With *we*, use the base verb *listen* without *-s*.", "‘We’ के साथ verb के अंत में ‘-s’ नहीं लगता।"),
            ChallengeQuestion("a1-x3", "PREPOSITION", "Choose the correct sentence.", listOf("My birthday is on Monday.", "My birthday is in Monday.", "My birthday is at Monday."), 0, "Use *on* for days of the week: *on Monday*.", "सप्ताह के दिनों के साथ ‘on’ का प्रयोग होता है।"),
            ChallengeQuestion("a1-x4", "GRAMMAR CHECK", "Choose the correct question.", listOf("Do she work here?", "Does she work here?", "Does she works here?"), 1, "Use *does* with *she* and keep the main verb in base form: *work*.", "‘She’ के साथ सवाल में ‘does’ और मूल क्रिया ‘work’ आती है।"),
            ChallengeQuestion("a1-x5", "VOCABULARY", "Choose the polite request.", listOf("Give me water.", "I want water now.", "Could I have some water, please?"), 2, "*Could I have..., please?* sounds warm and polite.", "विनम्र अनुरोध के लिए ‘Could I have..., please?’ कहें।"),
            ChallengeQuestion("a1-x6", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("There is two books.", "There are two books.", "There am two books."), 1, "Use *there are* for plural nouns like *two books*.", "बहुवचन चीज़ों के साथ ‘There are’ आता है।")
        ),
        "A2" to listOf(
            ChallengeQuestion("a2-x1", "PREPOSITION", "Choose the correct sentence.", listOf("The train leaves at 6 PM.", "The train leaves on 6 PM.", "The train leaves in 6 PM."), 0, "Use *at* for exact clock times: *at 6 PM*.", "सटीक समय के लिए ‘at’ का प्रयोग होता है।"),
            ChallengeQuestion("a2-x2", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("He is good in cricket.", "He is good at cricket.", "He is good on cricket."), 1, "Say *good at* a skill or sport.", "किसी कौशल में अच्छे होने के लिए ‘good at’ कहें।"),
            ChallengeQuestion("a2-x3", "PAST TENSE", "Choose the correct sentence.", listOf("We buyed a new phone.", "We bought a new phone.", "We buying a new phone."), 1, "*Buy* is irregular; its past form is *bought*.", "‘buy’ का past रूप ‘bought’ होता है।"),
            ChallengeQuestion("a2-x4", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("She can sings well.", "She cans sing well.", "She can sing well."), 2, "After *can*, always use the base verb: *sing*.", "‘can’ के बाद हमेशा क्रिया का मूल रूप आता है।"),
            ChallengeQuestion("a2-x5", "VOCABULARY", "Choose the correct sentence.", listOf("I made my homework.", "I did my homework.", "I worked my homework."), 1, "We always collocate *do homework*, not *make homework*.", "होमवर्क के साथ ‘do’ आता है, ‘make’ नहीं।")
        ),
        "B1" to listOf(
            ChallengeQuestion("b1-x1", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("She has worked here for three years.", "She is working here since three years.", "She worked here for three years ago."), 0, "Use *for* with a duration (*three years*) and present perfect.", "समय की अवधि के लिए ‘for’ और ‘has worked’ का उपयोग करें।"),
            ChallengeQuestion("b1-x2", "CONNECTORS", "Choose the correct sentence.", listOf("Although it rained, we still played.", "Although it rained, but we still played.", "Though it rained, yet but we played."), 0, "Never pair *although* with *but* in the same sentence.", "‘although’ के साथ एक ही वाक्य में ‘but’ नहीं लगाते।"),
            ChallengeQuestion("b1-x3", "VOCABULARY", "Choose the natural phrase.", listOf("Please revert back soon.", "Please get back to me soon.", "Please return back me soon."), 1, "*Get back to me* sounds natural and clear in modern English.", "‘revert back’ की जगह ‘get back to me’ अधिक स्वाभाविक है।"),
            ChallengeQuestion("b1-x4", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("One of my friend is here.", "One of my friends is here.", "One of my friends are here."), 1, "*One of my* takes a plural noun (*friends*) and a singular verb (*is*).", "‘One of my’ के बाद बहुवचन संज्ञा और एकवचन क्रिया ‘is’ आती है।"),
            ChallengeQuestion("b1-x5", "PREPOSITION", "Choose the correct sentence.", listOf("I am married with a doctor.", "I am married to a doctor.", "I am married by a doctor."), 1, "The correct preposition after *married* is *to*.", "‘married’ के साथ ‘to’ लगता है।")
        ),
        "B2" to listOf(
            ChallengeQuestion("b2-x1", "WORKPLACE", "Choose the most professional line.", listOf("Send me the file fast.", "Could you please share the file by 4 PM?", "You must give the file now."), 1, "A polite modal + clear deadline gets faster, friendlier responses.", "विनम्र निवेदन और स्पष्ट समय-सीमा पेशेवर लगती है।"),
            ChallengeQuestion("b2-x2", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("No sooner had I reached than it started.", "No sooner I reached when it started.", "No sooner had I reached when it started."), 0, "*No sooner* uses inversion (*had I*) and pairs with *than*.", "‘No sooner’ के साथ ‘had I’ और ‘than’ का जोड़ा होता है।"),
            ChallengeQuestion("b2-x3", "CONDITIONALS", "Choose the correct sentence.", listOf("If she studied harder, she would pass.", "If she studies harder, she would pass.", "If she would study harder, she passed."), 0, "Second conditional: *if + past simple*, *would + base verb*.", "काल्पनिक वर्तमान स्थिति के लिए ‘if + past’ और ‘would’ आता है।"),
            ChallengeQuestion("b2-x4", "VOCABULARY", "Choose the correct sentence.", listOf("The meeting was postponed until Friday.", "The meeting was preponed back to Friday.", "The meeting got postpone till Friday."), 0, "*Postponed until* is standard globally; avoid *preponed* in global teams.", "बैठक आगे बढ़ाने के लिए ‘postponed until’ मानक प्रयोग है।"),
            ChallengeQuestion("b2-x5", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("I wish I knew the answer.", "I wish I know the answer.", "I wish I would know the answer."), 0, "After *I wish* for a present regret, use the past tense: *knew*.", "वर्तमान की इच्छा जताने के लिए ‘I wish’ के बाद past रूप आता है।")
        ),
        "C1" to listOf(
            ChallengeQuestion("c1-x1", "NUANCE", "Choose the most tactful feedback.", listOf("Your slide is confusing.", "This slide might be clearer if we trimmed the bullet points.", "You made too many words on this slide."), 1, "Hedging (*might be clearer if*) softens critique while staying actionable.", "सुझाव को विनम्र और उपयोगी बनाने के लिए ‘might be clearer if’ कहें।"),
            ChallengeQuestion("c1-x2", "INVERSION", "Choose the correct sentence.", listOf("Seldom have I seen such dedication.", "Seldom I have seen such dedication.", "Seldom I saw such dedication."), 0, "Negative adverbs like *seldom* at the start trigger subject-verb inversion.", "‘Seldom’ से वाक्य शुरू होने पर सहायक क्रिया पहले आती है।"),
            ChallengeQuestion("c1-x3", "STYLE", "Choose the most concise sentence.", listOf("Due to the fact that it rained, we stayed.", "Because it rained, we stayed.", "Owing to the reason of rain, we stayed."), 1, "Strong C1 English replaces wordy fillers with direct verbs and connectors.", "अनावश्यक शब्दों से बचकर सरल ‘Because’ कहना बेहतर है।"),
            ChallengeQuestion("c1-x4", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("Had I known earlier, I would have adjusted the plan.", "If I had knew earlier, I would adjust the plan.", "Have I known earlier, I would have adjusted."), 0, "Inverted third conditional drops *if*: *Had I known*.", "औपचारिक तीसरी शर्त में ‘If I had known’ को ‘Had I known’ लिखा जाता है।"),
            ChallengeQuestion("c1-x5", "COLLOCATION", "Choose the natural collocation.", listOf("He raised a compelling point.", "He did a compelling point.", "He told a compelling point."), 0, "We *raise* or *make* a point, not *do* or *tell* one.", "किसी तर्क को उठाने के लिए ‘raise a point’ कहा जाता है।")
        ),
        "C2" to listOf(
            ChallengeQuestion("c2-x1", "PRECISION", "Choose the idiomatic line.", listOf("We need to bite the bullet and ship the fix.", "We need to eat the bullet and ship the fix.", "We need to chew the bullet and ship the fix."), 0, "*Bite the bullet* means facing an unavoidable difficult task bravely.", "‘bite the bullet’ का अर्थ कठिन काम का साहस से सामना करना है।"),
            ChallengeQuestion("c2-x2", "SUBJUNCTIVE", "Choose the correct sentence.", listOf("It is imperative that every member be informed.", "It is imperative that every member is informed.", "It is imperative that every member are informed."), 0, "Formal mandative subjunctive uses the bare infinitive: *be*.", "औपचारिक निर्देश के बाद ‘that... be’ रूप का उपयोग होता है।"),
            ChallengeQuestion("c2-x3", "STYLE", "Choose the correct usage.", listOf("The outcome was wholly unanticipated.", "The outcome was holy unanticipated.", "The outcome was whole unanticipated."), 0, "*Wholly* means completely; *holy* means sacred.", "‘wholly’ का अर्थ पूरी तरह से होता है।"),
            ChallengeQuestion("c2-x4", "NUANCE", "Choose the sharper sentence.", listOf("Her remarks were understated yet incisive.", "Her remarks were low yet cut.", "Her remarks were small yet sharp like knife."), 0, "*Understated yet incisive* conveys quiet precision with high register.", "परिष्कृत अभिव्यक्ति में सटीक विशेषण प्रभाव बढ़ाते हैं।"),
            ChallengeQuestion("c2-x5", "GRAMMAR CHECK", "Choose the correct sentence.", listOf("Neither the director nor the engineers were convinced.", "Neither the director nor the engineers was convinced.", "Neither the director nor the engineers is convinced."), 0, "With *neither...nor*, the verb agrees with the nearer subject (*engineers*).", "‘neither...nor’ में क्रिया निकटतम कर्ता (‘engineers’) के अनुसार होती है।")
        )
    )

    val taskTemplates: List<DailyTask> = listOf(
        DailyTask("t-live-morning", "2-min warm-up chat", "Tell Ananya about your morning routine", "SPEAK", 2, "LIVE"),
        DailyTask("t-story-fresh", "Read & save 2 words", "Long-press new words in the online library", "READ", 4, "STORY"),
        DailyTask("t-quiz-fresh", "Fresh grammar sprint", "Solve 5 newly shuffled sentences", "PRACTICE", 3, "PRACTICE"),
        DailyTask("t-word-stress", "Clear pronunciation check", "Record a tricky word and get feedback", "PRONOUNCE", 2, "WORD"),
        DailyTask("t-interview-q", "Answer 1 interview prompt", "Practice “Tell us about yourself” aloud", "ROLEPLAY", 3, "INTERVIEW"),
        DailyTask("t-library-rev", "Review your saved words", "Speak every word in your Library aloud", "LIBRARY", 2, "LIBRARY"),
        DailyTask("t-course-ext", "Explore a free course", "Open a British Council or BBC lesson", "COURSE", 5, "LEARN"),
        DailyTask("t-live-opinion", "Give a 60-sec opinion", "Agree or disagree politely on a topic", "SPEAK", 3, "LIVE"),
        DailyTask("t-story-classic", "Read a classic excerpt", "Refresh the feed for a novel from Gutenberg", "READ", 5, "STORY"),
        DailyTask("t-quiz-fast", "Zero-repeat drill", "Beat your previous grammar score", "PRACTICE", 3, "PRACTICE"),
        DailyTask("t-word-mirror", "Slow-speech shadowing", "Toggle slow speech and echo each syllable", "PRONOUNCE", 3, "WORD"),
        DailyTask("t-live-story", "Describe yesterday", "Use past tense smoothly for 3 sentences", "SPEAK", 3, "LIVE")
    )

    /** Pure-Kotlin selector suitable for unit tests. */
    fun pickFreshQuestions(
        pool: List<ChallengeQuestion>,
        seenIds: Set<String>,
        count: Int = 5,
        random: Random = Random.Default
    ): Pair<List<ChallengeQuestion>, Set<String>> {
        if (pool.isEmpty()) return emptyList<ChallengeQuestion>() to emptySet()
        val unseen = pool.filter { it.id !in seenIds }.shuffled(random)
        val picked = if (unseen.size >= count) {
            unseen.take(count)
        } else {
            val remainder = pool.filter { it.id in seenIds }.shuffled(random)
            (unseen + remainder).take(minOf(count, pool.size))
        }
        val nextSeen = if (unseen.size < count) {
            picked.map { it.id }.toSet()
        } else {
            (seenIds + picked.map { it.id }).toList().takeLast(MAX_SEEN_MEMORY).toSet()
        }
        return picked to nextSeen
    }

    /** Pure-Kotlin selector for rotating daily tasks without repeating the previous set. */
    fun pickFreshTasks(
        allTasks: List<DailyTask> = taskTemplates,
        seenIds: Set<String>,
        count: Int = 3,
        random: Random = Random.Default
    ): Pair<List<DailyTask>, Set<String>> {
        val unseen = allTasks.filter { it.id !in seenIds }.shuffled(random)
        val picked = if (unseen.size >= count) {
            unseen.take(count)
        } else {
            val remainder = allTasks.filter { it.id in seenIds }.shuffled(random)
            (unseen + remainder).take(minOf(count, allTasks.size))
        }
        val nextSeen = if (unseen.size < count) {
            picked.map { it.id }.toSet()
        } else {
            (seenIds + picked.map { it.id }).toSet()
        }
        return picked to nextSeen
    }

    fun combinedPool(catalog: Catalog, level: String): List<ChallengeQuestion> {
        val base = catalog.challenges[level] ?: catalog.challenges["A1"].orEmpty()
        val extra = extraQuestionBank[level].orEmpty()
        return (base + extra).distinctBy { it.id }
    }

    fun nextQuestions(context: Context, catalog: Catalog, level: String, count: Int = 5): List<ChallengeQuestion> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_SEEN_QUESTIONS$level"
        val seen = prefs.getStringSet(key, emptySet()).orEmpty()
        val (picked, nextSeen) = pickFreshQuestions(combinedPool(catalog, level), seen, count)
        prefs.edit().putStringSet(key, nextSeen).apply()
        return picked
    }

    /**
     * Generates 3–5 adaptive daily tasks deterministically per date key, scaled to `dailyMinutes`.
     * Pure Kotlin so unit tests can assert counts and rollover cleanly.
     */
    fun adaptiveDailyTasks(
        dateKey: String,
        dailyMinutes: Int,
        goals: Set<Goal> = emptySet(),
        allTasks: List<DailyTask> = taskTemplates
    ): List<DailyTask> {
        if (allTasks.isEmpty()) return emptyList()
        val targetCount = when {
            dailyMinutes >= 25 -> 5
            dailyMinutes >= 15 -> 4
            else -> 3
        }.coerceAtMost(allTasks.size)
        val seed = dateKey.fold(17) { acc, ch -> acc * 31 + ch.code }
        val prioritized = allTasks.sortedByDescending { t ->
            when {
                Goal.JOB_CAREER in goals && t.targetRoute == "INTERVIEW" -> 3
                Goal.CONFIDENCE in goals && t.targetRoute == "LIVE" -> 2
                Goal.STUDY_ABROAD in goals && t.targetRoute == "STORY" -> 2
                else -> 0
            }
        }
        val offset = ((seed % prioritized.size) + prioritized.size) % prioritized.size
        val picked = mutableListOf<DailyTask>()
        for (i in prioritized.indices) {
            if (picked.size >= targetCount) break
            picked.add(prioritized[(offset + i) % prioritized.size])
        }
        return picked
    }

    fun nextTasks(context: Context, count: Int = 3): List<DailyTask> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_TASKS, emptySet()).orEmpty()
        val (picked, nextSeen) = pickFreshTasks(taskTemplates, seen, count)
        prefs.edit().putStringSet(KEY_SEEN_TASKS, nextSeen).apply()
        return picked
    }
}
