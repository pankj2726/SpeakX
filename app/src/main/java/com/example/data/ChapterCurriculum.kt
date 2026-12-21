package com.example.data

import android.content.Context
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject

data class FillBlankQuestion(
    val id: String,
    val sentenceWithBlank: String,
    val answer: String,
    val choices: List<String>,
    val topic: String,
    val goalTags: Set<Goal>,
    val explanationEn: String,
    val explanationHi: String
)

data class ChapterLesson(
    val id: String,
    val chapterIndex: Int,
    val lessonIndex: Int,
    val title: String,
    val summary: String,
    val topic: String,
    val minutes: Int,
    val goalTags: Set<Goal>,
    val keyPoints: List<String>,
    val examples: List<String>,
    val speakPrompt: String
)

data class Chapter(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val goalTags: Set<Goal>,
    val lessons: List<ChapterLesson>
)

data class ChapterProgress(
    val completedLessonIds: Set<String> = emptySet(),
    val weakTopics: Map<String, Int> = emptyMap(),
    val seenQuestionIds: Set<String> = emptySet()
)

/**
 * Sequential Chapter-wise curriculum that adapts to selected goals, age, and weak areas.
 * No next lesson unlocks until the current lesson is read AND both its Fill-in-the-Blank
 * and Multiple-Choice Options mastery tests are passed.
 */
object ChapterCurriculum {
    private const val PREFS_NAME = "speakx_chapters_v1"
    private const val KEY_COMPLETED = "completed_lesson_ids"
    private const val KEY_WEAK = "weak_topics"
    private const val KEY_SEEN = "seen_question_ids"

    val baseChapters: List<Chapter> = listOf(
        Chapter(
            id = "ch-1", number = 1, title = "First Impressions", subtitle = "Greetings, introductions & calm confidence",
            goalTags = setOf(Goal.CONFIDENCE, Goal.JOB_CAREER, Goal.TRAVEL),
            lessons = listOf(
                ChapterLesson("c1-l1", 1, 1, "Natural Introductions", "Introduce yourself clearly without sounding scripted.", "Introductions", 5, setOf(Goal.CONFIDENCE, Goal.JOB_CAREER),
                    listOf("Start with your name and what you do now.", "Use contractions like 'I'm' and 'it's' to sound relaxed.", "Add one memorable detail people can reply to."),
                    listOf("Hi, I'm Priya — I design mobile apps in Pune.", "Nice to meet you! What brings you here today?"),
                    "Introduce yourself in two friendly sentences."),
                ChapterLesson("c1-l2", 1, 2, "Polite Requests", "Ask for help, directions, or time with warmth.", "Politeness", 5, setOf(Goal.TRAVEL, Goal.CONFIDENCE),
                    listOf("Soften direct orders with 'Could I' or 'Would you mind'.", "Always end requests with 'please' or a warm thank you.", "Use 'Excuse me' before interrupting someone."),
                    listOf("Excuse me, could you point me toward platform four?", "Would you mind repeating that a little slower?"),
                    "Politely ask a stranger for directions to the nearest metro station."),
                ChapterLesson("c1-l3", 1, 3, "Everyday Routines", "Describe your mornings, habits, and work cleanly.", "Present Simple", 6, setOf(Goal.CONFIDENCE, Goal.OTHERS),
                    listOf("Use simple present for habits and daily facts.", "Add '-s' for he/she/it ('She walks', 'He reads').", "Say 'every day' (two words) for routines."),
                    listOf("I usually start my morning with ten minutes of reading.", "She takes the bus to the office every day."),
                    "Walk me through your normal weekday morning.")
            )
        ),
        Chapter(
            id = "ch-2", number = 2, title = "Workplace & Career", subtitle = "Meetings, emails & interview clarity",
            goalTags = setOf(Goal.JOB_CAREER),
            lessons = listOf(
                ChapterLesson("c2-l1", 2, 1, "Tell Us About Yourself", "Structure confident 60-second interview answers.", "Interviews", 7, setOf(Goal.JOB_CAREER),
                    listOf("Use Present → Past → Future so answers stay focused.", "Highlight one concrete result, not vague adjectives.", "Close with why this role excites you."),
                    listOf("I'm a developer who builds fast Android apps; last year I cut crash rates by 40%.", "I'm excited to bring that focus to your team."),
                    "Give a 45-second interview introduction."),
                ChapterLesson("c2-l2", 2, 2, "Crisp Workplace Emails", "Write short messages people read and answer fast.", "Emails", 6, setOf(Goal.JOB_CAREER),
                    listOf("Put the main request in the first two lines.", "Replace wordy fillers ('revert back') with direct verbs ('reply', 'share').", "Always state a clear deadline when asking for action."),
                    listOf("Could you share the updated deck by 4 PM Thursday?", "Thanks for sending this over — I'll review it tonight."),
                    "Reschedule a team meeting politely."),
                ChapterLesson("c2-l3", 2, 3, "Agreeing & Pushing Back", "Disagree diplomatically without sounding harsh.", "Diplomacy", 6, setOf(Goal.JOB_CAREER, Goal.CONFIDENCE),
                    listOf("Acknowledge the other person's point before countering.", "Use hedging: 'That makes sense, though one risk might be…'.", "Offer an alternative instead of only saying no."),
                    listOf("I see your point about speed, though we might want to test billing first.", "What if we ship the core flow on Monday and refine polish next?"),
                    "Politely push back on an unrealistic deadline.")
            )
        ),
        Chapter(
            id = "ch-3", number = 3, title = "Around the World", subtitle = "Airports, cafés & confident travel talk",
            goalTags = setOf(Goal.TRAVEL),
            lessons = listOf(
                ChapterLesson("c3-l1", 3, 1, "Airport & Check-in", "Handle boarding gates, seats, and luggage smoothly.", "Travel", 6, setOf(Goal.TRAVEL),
                    listOf("Use 'I'd like' instead of 'I want' at counters.", "Listen for key gate terms: boarding, layover, baggage claim.", "Ask 'Is this flight on time?' for quick clarity."),
                    listOf("I'd like a window seat if one is still available.", "Where should I collect my checked luggage?"),
                    "Check in for an international flight and request a window seat."),
                ChapterLesson("c3-l2", 3, 2, "Cafés & Ordering", "Order food and customize meals naturally.", "Dining", 5, setOf(Goal.TRAVEL, Goal.CONFIDENCE),
                    listOf("Use 'Could I have…' or 'I'll go with…'.", "Specify preferences cleanly: 'less sugar', 'on the side'.", "Thank servers naturally when they check in."),
                    listOf("I'll go with the masala chai and a toasted sandwich, please.", "Could I get the bill whenever you're ready?"),
                    "Order a drink and ask what the waiter recommends."),
                ChapterLesson("c3-l3", 3, 3, "Solving Small Problems", "Handle wrong orders, lost keys, or delays calmly.", "Problem Solving", 6, setOf(Goal.TRAVEL, Goal.CONFIDENCE),
                    listOf("Stay polite and factual: 'I think there's a small mix-up.'", "Describe what happened clearly in past tense.", "End with the exact solution you need."),
                    listOf("Excuse me, I ordered iced coffee, not hot.", "Could we switch to a quieter room if one is open?"),
                    "Politely explain a hotel room mix-up.")
            )
        ),
        Chapter(
            id = "ch-4", number = 4, title = "Campus & Ideas", subtitle = "Presentations, debates & clear reasoning",
            goalTags = setOf(Goal.STUDY_ABROAD, Goal.CONFIDENCE),
            lessons = listOf(
                ChapterLesson("c4-l1", 4, 1, "Presenting a Clear Point", "Hook listeners and signpost your structure.", "Presentations", 7, setOf(Goal.STUDY_ABROAD, Goal.JOB_CAREER),
                    listOf("Open with one surprising fact or question.", "Use signposts: 'First…', 'Next…', 'The key takeaway is…'.", "Pause one full beat after your main point."),
                    listOf("Today I'll cover three reasons remote teams outperform silos.", "The main takeaway is simple: clarity saves hours."),
                    "Present one idea to improve your college or workplace in 45 seconds."),
                ChapterLesson("c4-l2", 4, 2, "Asking Sharp Questions", "Join seminars and discussions with confidence.", "Academic", 6, setOf(Goal.STUDY_ABROAD),
                    listOf("Build on what the speaker just said.", "Use exact frames: 'Could you elaborate on…?', 'How does that apply to…?'", "Keep questions short and focused on one idea."),
                    listOf("Could you share an example of how that works in smaller cities?", "I'm curious whether the same trend shows up in younger learners."),
                    "Ask a thoughtful follow-up question after a lecture."),
                ChapterLesson("c4-l3", 4, 3, "Storytelling in Past Tense", "Tell memorable stories with crisp sequence.", "Past Tense", 6, setOf(Goal.CONFIDENCE, Goal.OTHERS),
                    listOf("Keep the timeline in simple past ('went', 'saw', 'felt').", "Use time anchors: 'At first', 'Suddenly', 'In the end'.", "Show emotion with specific verbs instead of repeating 'very'."),
                    listOf("At first I felt nervous, but the moment I smiled, the room warmed up.", "In the end, missing that train led to the best trip of my year."),
                    "Tell a short story about a surprising day.")
            )
        ),
        Chapter(
            id = "ch-5", number = 5, title = "Fluency & Nuance", subtitle = "Idioms, conditionals & natural rhythm",
            goalTags = setOf(Goal.CONFIDENCE, Goal.OTHERS, Goal.STUDY_ABROAD),
            lessons = listOf(
                ChapterLesson("c5-l1", 5, 1, "Imagining 'What If'", "Use conditionals cleanly for plans and regrets.", "Conditionals", 7, setOf(Goal.STUDY_ABROAD, Goal.JOB_CAREER),
                    listOf("Real future: If + present, will + verb.", "Unreal present: If + past, would + verb.", "Past regret: If + had + V3, would have + V3."),
                    listOf("If it rains tonight, we'll move the dinner indoors.", "If I had known earlier, I would have joined you."),
                    "Share one 'what if' scenario about next year."),
                ChapterLesson("c5-l2", 5, 2, "Natural Idioms & Style", "Sound effortless without forcing slang.", "Idioms", 6, setOf(Goal.OTHERS, Goal.CONFIDENCE),
                    listOf("Use common global idioms like 'think on your feet' or 'on the same page'.", "Avoid piling two idioms into one sentence.", "Match tone: keep slang for friends, plain clarity for formal talks."),
                    listOf("Let's make sure we're all on the same page before we launch.", "She had to think on her feet when the projector failed."),
                    "Use 'on the same page' in a real sentence about your week.")
            )
        )
    )

    val fillBlankPool: List<FillBlankQuestion> = listOf(
        FillBlankQuestion("fb-1", "Excuse me, ___ you show me the way to the station?", "could", listOf("could", "do", "are"), "Politeness", setOf(Goal.TRAVEL, Goal.CONFIDENCE), "Use *could* for warm, polite requests.", "विनम्र निवेदन के लिए ‘could’ का प्रयोग करें।"),
        FillBlankQuestion("fb-2", "I ___ to the office every morning at nine.", "walk", listOf("walk", "walks", "walking"), "Present Simple", setOf(Goal.CONFIDENCE, Goal.JOB_CAREER), "With *I*, use the base verb *walk*.", "‘I’ के साथ verb का मूल रूप ‘walk’ आता है।"),
        FillBlankQuestion("fb-3", "She ___ two languages fluently.", "speaks", listOf("speak", "speaks", "speaking"), "Present Simple", setOf(Goal.CONFIDENCE, Goal.OTHERS), "Add *-s* with *he/she/it* in simple present.", "‘She’ के साथ क्रिया में ‘-s’ जुड़ता है।"),
        FillBlankQuestion("fb-4", "Could you please ___ the report by 4 PM?", "share", listOf("share", "sharing", "shared"), "Emails", setOf(Goal.JOB_CAREER), "After *please* with *could you*, use the base verb *share*.", "‘Could you please’ के बाद मूल क्रिया ‘share’ आती है।"),
        FillBlankQuestion("fb-5", "I'd ___ a window seat if one is available.", "like", listOf("like", "liking", "likes"), "Travel", setOf(Goal.TRAVEL), "Always follow *I'd* (*I would*) with the base verb *like*.", "‘I'd’ के बाद क्रिया का मूल रूप आता है।"),
        FillBlankQuestion("fb-6", "Yesterday we ___ a brilliant documentary.", "watched", listOf("watch", "watched", "watches"), "Past Tense", setOf(Goal.OTHERS, Goal.CONFIDENCE), "*Yesterday* signals finished past time, so use *watched*.", "बीते हुए कल के लिए past रूप ‘watched’ लगाएँ।"),
        FillBlankQuestion("fb-7", "Last semester, I ___ a small team of developers.", "led", listOf("lead", "led", "leading"), "Interviews", setOf(Goal.JOB_CAREER, Goal.STUDY_ABROAD), "The past tense of *lead* is *led*.", "‘lead’ का past रूप ‘led’ होता है।"),
        FillBlankQuestion("fb-8", "We should make sure everyone is on the same ___.", "page", listOf("page", "book", "line"), "Idioms", setOf(Goal.JOB_CAREER, Goal.CONFIDENCE), "*On the same page* means sharing the same understanding.", "‘on the same page’ का अर्थ एक ही समझ होना है।"),
        FillBlankQuestion("fb-9", "If it rains tomorrow, we ___ stay indoors.", "will", listOf("will", "would", "did"), "Conditionals", setOf(Goal.STUDY_ABROAD, Goal.CONFIDENCE), "First conditional uses *if + present*, then *will*.", "पहली शर्त वाले वाक्य में दूसरे हिस्से में ‘will’ आता है।"),
        FillBlankQuestion("fb-10", "Could you ___ on that point with a quick example?", "elaborate", listOf("elaborate", "elaborating", "elaborates"), "Academic", setOf(Goal.STUDY_ABROAD), "After *could you*, keep the verb in base form: *elaborate*.", "‘Could you’ के बाद verb का मूल रूप आता है।"),
        FillBlankQuestion("fb-11", "Although it was late, ___ kept practicing.", "we", listOf("we", "but we", "yet we"), "Diplomacy", setOf(Goal.JOB_CAREER, Goal.STUDY_ABROAD), "Never pair *although* with *but* or *yet* in one sentence.", "‘although’ के साथ ‘but’ नहीं लगाया जाता।"),
        FillBlankQuestion("fb-12", "I look forward to ___ from you soon.", "hearing", listOf("hear", "hearing", "heard"), "Emails", setOf(Goal.JOB_CAREER), "After *look forward to*, always use the *-ing* form.", "‘look forward to’ के बाद ‘-ing’ रूप आता है।"),
        FillBlankQuestion("fb-13", "Where should I ___ my checked luggage?", "collect", listOf("collect", "collects", "collected"), "Travel", setOf(Goal.TRAVEL), "After *should I*, use the base verb *collect*.", "‘should’ के बाद verb का मूल रूप आता है।"),
        FillBlankQuestion("fb-14", "He ___ not realize how late it had become.", "did", listOf("did", "do", "does"), "Past Tense", setOf(Goal.OTHERS, Goal.CONFIDENCE), "Use *did not* with past-time negatives.", "भूतकाल के नकारात्मक वाक्य में ‘did not’ आता है।"),
        FillBlankQuestion("fb-15", "I ___ have a coffee and a croissant, please.", "will", listOf("will", "am", "was"), "Dining", setOf(Goal.TRAVEL, Goal.CONFIDENCE), "*I'll have…* is the most natural way to order.", "ऑर्डर करते समय ‘I will have…’ स्वाभाविक है।"),
        FillBlankQuestion("fb-16", "If I ___ known earlier, I would have joined you.", "had", listOf("had", "have", "has"), "Conditionals", setOf(Goal.STUDY_ABROAD, Goal.JOB_CAREER), "Third conditional uses *if + had + past participle*.", "बीती काल्पनिक शर्त में ‘if + had’ आता है।")
    )

    /** Returns chapters re-ordered to prioritize the learner's selected goals (Chapter 1 always unlocks first). */
    fun chaptersForGoals(goals: Set<Goal>): List<Chapter> {
        if (goals.isEmpty()) return baseChapters
        return baseChapters.sortedByDescending { ch ->
            ch.goalTags.count { it in goals } * 2 +
                ch.lessons.sumOf { l -> l.goalTags.count { it in goals } }
        }.mapIndexed { idx, ch ->
            ch.copy(number = idx + 1)
        }
    }

    /** Flat sequential lesson list used for strict lock/unlock checking. */
    fun flatLessons(chapters: List<Chapter>): List<ChapterLesson> =
        chapters.flatMap { it.lessons }

    fun isLessonUnlocked(
        lessonId: String,
        chapters: List<Chapter>,
        completedIds: Set<String>
    ): Boolean {
        val flat = flatLessons(chapters)
        val index = flat.indexOfFirst { it.id == lessonId }
        if (index <= 0) return true
        return flat[index - 1].id in completedIds
    }

    /** Builds a dynamic, non-repeating Fill-in-the-Blank quiz tailored to topic, goals & weak areas. */
    fun generateFillTest(
        lesson: ChapterLesson,
        goals: Set<Goal>,
        seenIds: Set<String>,
        weakTopics: Map<String, Int>,
        count: Int = 3,
        random: Random = Random.Default
    ): List<FillBlankQuestion> {
        val weighted = fillBlankPool.sortedByDescending { q ->
            (if (q.topic == lesson.topic) 6 else 0) +
                (if (q.goalTags.any { it in goals }) 3 else 0) +
                ((weakTopics[q.topic] ?: 0) * 2) +
                (if (q.id !in seenIds) 4 else 0) +
                random.nextInt(3)
        }
        return weighted.take(count).map { q ->
            q.copy(choices = q.choices.shuffled(random))
        }
    }

    /** Builds a dynamic, non-repeating Multiple-Choice Options quiz tailored to goals & weak areas. */
    fun generateMcqTest(
        catalog: Catalog,
        lesson: ChapterLesson,
        goals: Set<Goal>,
        seenIds: Set<String>,
        count: Int = 3,
        random: Random = Random.Default
    ): List<ChallengeQuestion> {
        val allBase = catalog.challenges.values.flatten()
        val allExtra = FreshContentEngine.extraQuestionBank.values.flatten()
        val pool = (allBase + allExtra).distinctBy { it.id }
        val sorted = pool.sortedByDescending { q ->
            (if (q.id !in seenIds) 5 else 0) +
                (if (Goal.JOB_CAREER in goals && q.kind in listOf("WORKPLACE", "NUANCE", "STYLE")) 3 else 0) +
                (if (Goal.TRAVEL in goals && q.kind in listOf("PREPOSITION", "VOCABULARY")) 3 else 0) +
                (if (q.prompt.contains(lesson.topic, ignoreCase = true)) 4 else 0) +
                random.nextInt(4)
        }
        return sorted.take(count).map { q ->
            val correctText = q.options[q.answer]
            val shuffled = q.options.shuffled(random)
            q.copy(options = shuffled, answer = shuffled.indexOf(correctText))
        }
    }

    fun loadProgress(context: Context): ChapterProgress {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val completed = prefs.getStringSet(KEY_COMPLETED, emptySet()).orEmpty().toSet()
        val seen = prefs.getStringSet(KEY_SEEN, emptySet()).orEmpty().toSet()
        val weakRaw = prefs.getString(KEY_WEAK, null)
        val weak = if (!weakRaw.isNullOrBlank()) runCatching {
            val o = JSONObject(weakRaw)
            o.keys().asSequence().associateWith { o.optInt(it, 0) }
        }.getOrDefault(emptyMap()) else emptyMap()
        return ChapterProgress(completed, weak, seen)
    }

    fun saveProgress(context: Context, progress: ChapterProgress) {
        val weakObj = JSONObject().apply { progress.weakTopics.forEach { (k, v) -> put(k, v) } }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_COMPLETED, progress.completedLessonIds)
            .putStringSet(KEY_SEEN, progress.seenQuestionIds.toList().takeLast(60).toSet())
            .putString(KEY_WEAK, weakObj.toString())
            .apply()
    }
}
