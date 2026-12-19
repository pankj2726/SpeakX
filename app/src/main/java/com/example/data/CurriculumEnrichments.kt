package com.example.data

import com.example.model.ChapterLesson
import com.example.model.LessonExercise

internal data class LessonEnrichment(
    val cefrBadge: String,
    val objective: String,
    val acceptedAnswers: List<String>,
    val exercises: List<LessonExercise>
)

/**
 * Pedagogical metadata, accepted natural translation variants, and interactive
 * error-spotting / fill-in-the-blank drills for every chapter lesson (A1–C1).
 */
internal object CurriculumEnrichments {

    private val byLessonId: Map<String, LessonEnrichment> = mapOf(
        // --- Chapter 1: Foundations (A1 – A2) ---
        "ch1_l1" to LessonEnrichment(
            cefrBadge = "A1",
            objective = "Replace literal word-for-word translation with ready-made everyday English chunks.",
            acceptedAnswers = listOf(
                "I'm just about to head out.",
                "I am just about to leave.",
                "I'm about to leave now.",
                "I'm just about to step out."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch1_l1_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which sentence sounds most natural to tell a friend you're leaving right now?",
                    options = listOf(
                        "I am going to leave only now.",
                        "I'm just about to head out.",
                        "Now only I will be leaving."
                    ),
                    correctIndex = 1,
                    explanation = "Use the chunk 'just about to' instead of translating 'abhi' as 'only now'—that keeps your rhythm natural and clear."
                ),
                LessonExercise(
                    id = "ch1_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Sorry I'm late—I got ______ in traffic near MG Road.",
                    options = listOf("held up", "kept down", "become slow"),
                    correctIndex = 0,
                    explanation = "'Got held up' is the standard everyday phrase for unexpected delays like traffic or a late meeting."
                )
            )
        ),
        "ch1_l2" to LessonEnrichment(
            cefrBadge = "A1",
            objective = "Use 'a', 'an', 'the', and 'some' accurately with countable and uncountable nouns.",
            acceptedAnswers = listOf(
                "I have a meeting with the client at 4 PM.",
                "I have a meeting with my client at 4 PM.",
                "I've got a meeting with the client at 4 PM."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch1_l2_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Pick the grammatically correct sentence.",
                    options = listOf(
                        "He gave me an useful advice.",
                        "He gave me a useful advice.",
                        "He gave me some useful advice."
                    ),
                    correctIndex = 2,
                    explanation = "'Advice' is uncountable (never 'an advice'), and 'useful' starts with a 'yoo' consonant sound anyway. Say 'some advice' or 'a piece of advice'."
                ),
                LessonExercise(
                    id = "ch1_l2_ex2",
                    kind = "FILL_BLANK",
                    prompt = "I sent ______ report to my manager before lunch.",
                    options = listOf("a", "the", "an"),
                    correctIndex = 1,
                    explanation = "Use 'the' when both you and the listener already know which specific report you mean."
                )
            )
        ),
        "ch1_l3" to LessonEnrichment(
            cefrBadge = "A1",
            objective = "Choose 'in', 'on', or 'at' confidently for months, days, dates, and exact clock times.",
            acceptedAnswers = listOf(
                "Let's meet on Monday morning.",
                "Let us meet on Monday morning.",
                "Can we meet on Monday morning?"
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch1_l3_ex1",
                    kind = "FILL_BLANK",
                    prompt = "Our sprint call starts ______ 10:30 AM sharp.",
                    options = listOf("in", "on", "at"),
                    correctIndex = 2,
                    explanation = "Exact clock times always take 'at' (at 6 PM, at 10:30 AM, at noon)."
                ),
                LessonExercise(
                    id = "ch1_l3_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Spot the natural phrasing for scheduling a meeting:",
                    options = listOf(
                        "Let's meet in Thursday on the morning.",
                        "Let's meet on Thursday morning.",
                        "Let's meet at Thursday morning."
                    ),
                    correctIndex = 1,
                    explanation = "Days of the week always use 'on'—say 'on Thursday' or 'on Thursday morning'."
                )
            )
        ),
        "ch1_l4" to LessonEnrichment(
            cefrBadge = "A2",
            objective = "Ask polite embedded questions using statement word order and natural question tags.",
            acceptedAnswers = listOf(
                "Could you tell me where the conference room is?",
                "Can you tell me where the conference room is?",
                "Do you know where the conference room is?"
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch1_l4_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Choose the most natural polite question:",
                    options = listOf(
                        "Could you tell me where is the station?",
                        "Could you tell me where the station is?",
                        "Tell me where station is?"
                    ),
                    correctIndex = 1,
                    explanation = "After polite openers like 'Could you tell me' or 'Do you know', keep normal statement order: subject ('the station') before verb ('is')."
                ),
                LessonExercise(
                    id = "ch1_l4_ex2",
                    kind = "FILL_BLANK",
                    prompt = "You're joining the call tomorrow, ______?",
                    options = listOf("no", "aren't you", "isn't it"),
                    correctIndex = 1,
                    explanation = "Match the helper verb in the statement: 'You are' pairs with 'aren't you?' (or a casual 'right?'), never 'isn't it?'."
                )
            )
        ),

        // --- Chapter 2: Tenses (A2 – B1) ---
        "ch2_l1" to LessonEnrichment(
            cefrBadge = "A2",
            objective = "Distinguish habits from actions happening now and avoid '-ing' on stative verbs.",
            acceptedAnswers = listOf(
                "I've known him since college.",
                "I have known him since college.",
                "I know him from college."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch2_l1_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which sentence uses the state verb correctly?",
                    options = listOf(
                        "I am having two years of experience.",
                        "I have two years of experience.",
                        "I am having a laptop in my bag."
                    ),
                    correctIndex = 1,
                    explanation = "'Have' for possession, family, or experience is a stative verb—don't add '-ing'. Use 'I have two years of experience'."
                ),
                LessonExercise(
                    id = "ch2_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "I usually work from Pune, but this week I ______ from Delhi.",
                    options = listOf("work", "am working", "am work"),
                    correctIndex = 1,
                    explanation = "Use Present Continuous ('am working') for a temporary situation happening around now."
                )
            )
        ),
        "ch2_l2" to LessonEnrichment(
            cefrBadge = "A2",
            objective = "Tell clear past stories using Past Simple and 'didn't + base verb'.",
            acceptedAnswers = listOf(
                "I didn't know the meeting started early.",
                "I did not know the meeting started early.",
                "I didn't realize the meeting started early."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch2_l2_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Fix the classic 'didn't' mistake:",
                    options = listOf(
                        "I didn't knew the deadline changed.",
                        "I didn't known the deadline changed.",
                        "I didn't know the deadline changed."
                    ),
                    correctIndex = 2,
                    explanation = "'Didn't' already carries the past tense—the main verb must stay in its base form ('know', 'go', 'see')."
                ),
                LessonExercise(
                    id = "ch2_l2_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Yesterday I ______ the updated form before 5 PM.",
                    options = listOf("have submitted", "submitted", "was submit"),
                    correctIndex = 1,
                    explanation = "With a finished past time marker like 'yesterday' or 'last week', use Past Simple ('submitted'), not Present Perfect."
                )
            )
        ),
        "ch2_l3" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Use 'have/has + V3' to talk about life experiences ('I have been to Delhi') and past actions tied to now.",
            acceptedAnswers = listOf(
                "I have been to Delhi.",
                "I've been to Delhi.",
                "I have visited Delhi before."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch2_l3_ex1",
                    kind = "FILL_BLANK",
                    prompt = "I ______ to Delhi twice for work.",
                    options = listOf("have been", "am gone", "went have"),
                    correctIndex = 0,
                    explanation = "Use 'have been to' to share a life experience when you visited a place and returned—no specific date needed."
                ),
                LessonExercise(
                    id = "ch2_l3_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Which sentence correctly uses 'since' with duration?",
                    options = listOf(
                        "I am working here since 2023.",
                        "I have been working here since 2023.",
                        "I worked here since 2023."
                    ),
                    correctIndex = 1,
                    explanation = "An action that started in the past and continues right now needs Present Perfect Continuous ('have been working'), not 'am working'."
                )
            )
        ),
        "ch2_l4" to LessonEnrichment(
            cefrBadge = "A2",
            objective = "Pick 'will' for instant promises, 'going to' for set plans, and 'might' for possibilities.",
            acceptedAnswers = listOf(
                "I'll send the file right over.",
                "I will send the file right away.",
                "I'll share the file right now."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch2_l4_ex1",
                    kind = "FILL_BLANK",
                    prompt = "Don't worry about the link—I ______ share it in the group right now.",
                    options = listOf("will", "am going", "was"),
                    correctIndex = 0,
                    explanation = "Use 'will' (or 'I'll') for decisions and promises you make in the moment of speaking."
                ),
                LessonExercise(
                    id = "ch2_l4_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Pick the cleanest way to state a weekend plan you already booked:",
                    options = listOf(
                        "I will be going to visit Jaipur this weekend.",
                        "I'm going to visit Jaipur this weekend.",
                        "I going visit Jaipur this weekend."
                    ),
                    correctIndex = 1,
                    explanation = "For plans decided before the conversation, 'I'm going to + verb' sounds crisp and natural."
                )
            )
        ),

        // --- Chapter 3: Everyday Confidence (B1) ---
        "ch3_l1" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Pause gracefully with natural transition phrases instead of repetitive fillers.",
            acceptedAnswers = listOf(
                "Let me put it this way—the main takeaway is simple.",
                "Let me put it this way: the main takeaway is clear.",
                "In other words, the key takeaway is simple."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch3_l1_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which opener sounds most calm and confident when you need 2 seconds to think?",
                    options = listOf(
                        "Actually... umm... basically...",
                        "That's a great question—let me think for a second.",
                        "No idea wait wait..."
                    ),
                    correctIndex = 1,
                    explanation = "A calm bridge phrase buys thinking time while keeping you sounding composed and thoughtful."
                ),
                LessonExercise(
                    id = "ch3_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Off the top of my ______, we shipped four releases this quarter.",
                    options = listOf("head", "mind", "brain"),
                    correctIndex = 0,
                    explanation = "'Off the top of my head' is the fixed idiom meaning 'from quick memory without checking notes'."
                )
            )
        ),
        "ch3_l2" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Decline requests warmly while offering a realistic alternative.",
            acceptedAnswers = listOf(
                "I'd love to help, but my plate is full today—could we look at it tomorrow morning?",
                "I would love to help, though I'm tied up today. Can we check tomorrow morning?",
                "My plate is full today—could we look at this tomorrow morning?"
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch3_l2_ex1",
                    kind = "FILL_BLANK",
                    prompt = "I'd love to join, though I'm ______ up until 6 PM today.",
                    options = listOf("tied", "closed", "locked"),
                    correctIndex = 0,
                    explanation = "'Tied up' is a polite, natural way to say you are busy with prior commitments."
                ),
                LessonExercise(
                    id = "ch3_l2_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Which decline keeps the relationship warm and professional?",
                    options = listOf(
                        "No, I cannot do today. Very busy.",
                        "I'm tied up this evening—would tomorrow at 10 AM work instead?",
                        "Don't disturb me after 6 PM."
                    ),
                    correctIndex = 1,
                    explanation = "A confident boundary pairs a clear 'not today' with an actionable alternative time."
                )
            )
        ),
        "ch3_l3" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Start friendly conversations with natural openers instead of literal translations.",
            acceptedAnswers = listOf(
                "Hi, I'm Aarav—lovely to meet you! What brings you here today?",
                "Hi, I'm Aarav—nice to meet you! What brings you here?",
                "Hello, I'm Aarav. What brings you here today?"
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch3_l3_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Replace the literal Hindi translation 'What is your good name?':",
                    options = listOf(
                        "Tell me your good name please.",
                        "May I catch your name?",
                        "What name you keep?"
                    ),
                    correctIndex = 1,
                    explanation = "'Good name' comes from 'shubh naam'. Globally, say 'May I catch your name?' or simply 'What's your name?'."
                ),
                LessonExercise(
                    id = "ch3_l3_ex2",
                    kind = "FILL_BLANK",
                    prompt = "How has your first week been ______ in so far?",
                    options = listOf("settling", "putting", "sitting"),
                    correctIndex = 0,
                    explanation = "'Settling in' means getting comfortable in a new job, city, or home."
                )
            )
        ),
        "ch3_l4" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Handle choppy phone or video calls clearly and politely.",
            acceptedAnswers = listOf(
                "Sorry, you're breaking up a bit—could you say that last part again?",
                "Sorry, your audio broke up—could you repeat that?",
                "You're breaking up a little. Could you repeat the last line?"
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch3_l4_ex1",
                    kind = "FILL_BLANK",
                    prompt = "Sorry, your audio ______ up right during the timeline.",
                    options = listOf("broke", "cracked", "cutted"),
                    correctIndex = 0,
                    explanation = "Use 'broke up' (past) or 'you're breaking up' (now) when a call drops in and out."
                ),
                LessonExercise(
                    id = "ch3_l4_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Pick the clearest line for a client call:",
                    options = listOf(
                        "Voice cracking, not audible, tell again.",
                        "Sorry to interrupt, could you run through that figure once more?",
                        "Speak loudly, I am not getting."
                    ),
                    correctIndex = 1,
                    explanation = "Polite phrasing like 'could you run through that once more?' stays calm and professional."
                )
            )
        ),

        // --- Chapter 4: Indian English -> Global Clarity (B1 – B2) ---
        "ch4_l1" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Swap regional office idioms for globally clear, specific phrasing.",
            acceptedAnswers = listOf(
                "Could we move the demo earlier? I'll be out of town on Friday.",
                "Can we move the demo earlier? I am out of town on Friday.",
                "Could we bring the demo forward? I'll be out of town Friday."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch4_l1_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which sentence is immediately clear to a colleague in London or New York?",
                    options = listOf(
                        "Please prepone the sync; I am out of station.",
                        "Could we move the sync earlier? I'll be out of town tomorrow.",
                        "Kindly do the needful for the demo."
                    ),
                    correctIndex = 1,
                    explanation = "'Prepone' and 'out of station' aren't widely understood outside South Asia. Say 'move earlier' and 'out of town'."
                ),
                LessonExercise(
                    id = "ch4_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Instead of 'do the needful', write: 'Could you please ______ the invoice by 5 PM?'",
                    options = listOf("approve", "needful", "kindly"),
                    correctIndex = 0,
                    explanation = "Naming the exact action ('approve', 'send', 'confirm') gets much faster replies."
                )
            )
        ),
        "ch4_l2" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Avoid false friends like 'revert back', 'passed out', and 'I have a doubt'.",
            acceptedAnswers = listOf(
                "I graduated in 2022 and have a quick question about the role.",
                "I graduated in 2022 and I have a question about the role.",
                "I finished college in 2022 and have a quick question."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch4_l2_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Fix the false friend in this interview introduction:",
                    options = listOf(
                        "I passed out from Delhi University in 2022.",
                        "I graduated from Delhi University in 2022.",
                        "I have one doubt about my salary."
                    ),
                    correctIndex = 1,
                    explanation = "Globally, 'passed out' means fainted! Use 'graduated' for completing college, and 'I have a question' instead of 'I have a doubt'."
                ),
                LessonExercise(
                    id = "ch4_l2_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Instead of 'Please revert back', write: 'Please ______ once you check the draft.'",
                    options = listOf("get back to me", "revert again", "return back"),
                    correctIndex = 0,
                    explanation = "'Get back to me' or 'reply' sounds warm and natural worldwide."
                )
            )
        ),
        "ch4_l3" to LessonEnrichment(
            cefrBadge = "B1",
            objective = "Drop redundant words like 'about', 'back', and 'for' after verbs that already carry that meaning.",
            acceptedAnswers = listOf(
                "Let's discuss this when we get back.",
                "Let's discuss this when we return.",
                "We can discuss this when we get back."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch4_l3_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which sentence removes redundant words cleanly?",
                    options = listOf(
                        "Let's discuss about the budget when we return back.",
                        "Let's discuss the budget when we return.",
                        "Let's order for pizza and discuss about it."
                    ),
                    correctIndex = 1,
                    explanation = "'Discuss' already includes 'about', and 'return' already includes 'back'. Drop the extra word for sharper English."
                ),
                LessonExercise(
                    id = "ch4_l3_ex2",
                    kind = "FILL_BLANK",
                    prompt = "My ______ ordered dinner so we could catch up after work.",
                    options = listOf("cousin", "cousin brother", "cousin sister boy"),
                    correctIndex = 0,
                    explanation = "In standard global English, 'cousin' stands alone (say 'he/she' only if gender matters)."
                )
            )
        ),
        "ch4_l4" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Replace stiff legacy email phrases with warm, modern clarity.",
            acceptedAnswers = listOf(
                "I've attached the document—please let me know once you've received it.",
                "I've attached the file. Please let me know when you get it.",
                "Attached is the document—let me know once you receive it."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch4_l4_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Pick the warmest, clearest follow-up message:",
                    options = listOf(
                        "Gentle reminder. Kindly update status immediately.",
                        "Just following up—could you share a quick update when you have a moment?",
                        "Kindly acknowledge receipt of attached."
                    ),
                    correctIndex = 1,
                    explanation = "Modern workplace writing blends warmth with clarity—'when you have a moment' softens a follow-up without losing urgency."
                ),
                LessonExercise(
                    id = "ch4_l4_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Just a quick ______: the client review moved to 3 PM.",
                    options = listOf("heads-up", "information", "notice kindly"),
                    correctIndex = 0,
                    explanation = "'A quick heads-up' is a crisp, friendly way to share an update before a change."
                )
            )
        ),

        // --- Chapter 5: Workplace & Interviews (B2 – C1) ---
        "ch5_l1" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Deliver a crisp 45-second interview intro using Present → Past Highlight → Future Fit.",
            acceptedAnswers = listOf(
                "Hi, I'm Neha. I'm a backend developer with three years of experience scaling payment APIs.",
                "I'm Neha, a backend developer with three years of experience."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch5_l1_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which interview opening sounds most confident?",
                    options = listOf(
                        "Myself Neha, I belong to Indore.",
                        "Hi, I'm Neha—I'm a backend developer who scales payment APIs.",
                        "I am telling you about myself today."
                    ),
                    correctIndex = 1,
                    explanation = "Never open with 'Myself [name]'. Start with 'I'm [name]', then state your role and concrete impact."
                ),
                LessonExercise(
                    id = "ch5_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "I have three years of experience ______ reliable mobile apps.",
                    options = listOf("building", "to builded", "build"),
                    correctIndex = 0,
                    explanation = "After 'experience', use a gerund ('-ing'): 'experience building/scaling/leading'."
                )
            )
        ),
        "ch5_l2" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Structure standup updates around Outcome → Priority → Blocker.",
            acceptedAnswers = listOf(
                "Yesterday I isolated the login timeout bug; today I'm deploying the fix and need QA sign-off by 3 PM.",
                "Yesterday I fixed the login bug and today I need QA sign-off."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch5_l2_ex1",
                    kind = "FILL_BLANK",
                    prompt = "I'm blocked right now—I'm waiting on design ______ for the empty state.",
                    options = listOf("sign-off", "telling", "reply back"),
                    correctIndex = 0,
                    explanation = "'Sign-off' is standard workplace English for final approval before shipping."
                ),
                LessonExercise(
                    id = "ch5_l2_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Choose the sharpest standup update:",
                    options = listOf(
                        "Yesterday I was doing that bug only.",
                        "Yesterday I wrapped up the onboarding UI; today I'm wiring the API.",
                        "Still checking same thing maybe tomorrow."
                    ),
                    correctIndex = 1,
                    explanation = "Strong action verbs ('wrapped up', 'wiring', 'isolated') instantly show ownership."
                )
            )
        ),
        "ch5_l3" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Highlight personal ownership and measurable results using the STAR framework.",
            acceptedAnswers = listOf(
                "When a key API slipped two days before launch, I prioritized the core checkout flow.",
                "I prioritized the core checkout flow and we launched on time."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch5_l3_ex1",
                    kind = "FILL_BLANK",
                    prompt = "By automating the report template, I ______ prep time by four hours a week.",
                    options = listOf("cut", "decreased down", "dropped out"),
                    correctIndex = 0,
                    explanation = "'Cut [time/cost] by...' is punchy, idiomatic, and interviewer-friendly."
                ),
                LessonExercise(
                    id = "ch5_l3_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "What makes the strongest STAR 'Action' line?",
                    options = listOf(
                        "We worked very hard together.",
                        "I set up hourly syncs and cut the blocker in half a day.",
                        "Team finished somehow."
                    ),
                    correctIndex = 1,
                    explanation = "Interviewers want to know what YOU specifically did—switch from vague 'we' to clear 'I'."
                )
            )
        ),
        "ch5_l4" to LessonEnrichment(
            cefrBadge = "C1",
            objective = "Disagree constructively using Validate → Concern → Proposal.",
            acceptedAnswers = listOf(
                "I love the speed of this plan; my one concern is skipping regression testing.",
                "I see the upside of this plan, though my one concern is skipping testing."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch5_l4_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which pushback sounds calm and collaborative?",
                    options = listOf(
                        "No, this plan will definitely fail.",
                        "I see the upside of shipping Friday; my one concern is skipping QA—could we add a 2-hour check?",
                        "This is a bad idea."
                    ),
                    correctIndex = 1,
                    explanation = "Validating intent first lowers defensiveness so your risk callout gets heard."
                ),
                LessonExercise(
                    id = "ch5_l4_ex2",
                    kind = "FILL_BLANK",
                    prompt = "One angle to ______ is how new users will find this button.",
                    options = listOf("consider", "argue", "tell"),
                    correctIndex = 0,
                    explanation = "'One angle to consider is...' invites discussion instead of starting an argument."
                )
            )
        ),

        // --- Chapter 6: Idioms & Expressive Stories (B2 – C2) ---
        "ch6_l1" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Use concise workplace idioms like 'on the same page' and 'ballpark figure' naturally.",
            acceptedAnswers = listOf(
                "Let's make sure we're on the same page about the ballpark budget.",
                "Let's make sure everyone is on the same page about the budget."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch6_l1_ex1",
                    kind = "FILL_BLANK",
                    prompt = "We need a quick call so everyone is on the same ______ before launch.",
                    options = listOf("page", "sheet", "note"),
                    correctIndex = 0,
                    explanation = "'On the same page' means everyone shares the exact same understanding."
                ),
                LessonExercise(
                    id = "ch6_l1_ex2",
                    kind = "FILL_BLANK",
                    prompt = "Even a ______ figure helps us plan the budget today.",
                    options = listOf("ballpark", "playground", "field"),
                    correctIndex = 0,
                    explanation = "'Ballpark figure' means a reasonable rough estimate."
                )
            )
        ),
        "ch6_l2" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Understand modern casual expressions and choose the right register for each audience.",
            acceptedAnswers = listOf(
                "Accepting this offer was a total no-brainer.",
                "Taking this offer was a no-brainer."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch6_l2_ex1",
                    kind = "FILL_BLANK",
                    prompt = "At half the price with twice the battery, choosing that laptop was a ______.",
                    options = listOf("no-brainer", "mind-blank", "brainless"),
                    correctIndex = 0,
                    explanation = "'No-brainer' means an obviously easy decision requiring little hesitation."
                ),
                LessonExercise(
                    id = "ch6_l2_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Where does casual slang like 'low-key' fit best?",
                    options = listOf(
                        "A formal board email to investors.",
                        "A relaxed chat with friends or peers.",
                        "A legal contract notice."
                    ),
                    correctIndex = 1,
                    explanation = "Register awareness matters: keep slang for friends and casual chats, and switch to crisp clarity in formal writing."
                )
            )
        ),
        "ch6_l3" to LessonEnrichment(
            cefrBadge = "B2",
            objective = "Hook listeners by opening stories right inside the pivotal moment.",
            acceptedAnswers = listOf(
                "Ten minutes before the biggest interview of my life, my cab hit a standstill.",
                "Five minutes before going on stage, my laptop battery died."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch6_l3_ex1",
                    kind = "ERROR_SPOT",
                    prompt = "Which opening pulls a listener in immediately?",
                    options = listOf(
                        "So last year I woke up, ate breakfast, then went out.",
                        "Ten minutes before my interview, the cab stopped completely on Silk Board junction.",
                        "Today I will tell a story about traffic."
                    ),
                    correctIndex = 1,
                    explanation = "Starting right inside the tension hooks attention far better than a slow timeline."
                ),
                LessonExercise(
                    id = "ch6_l3_ex2",
                    kind = "FILL_BLANK",
                    prompt = "______ this: five minutes before launch, the Wi-Fi vanished.",
                    options = listOf("Picture", "Photo", "Draw"),
                    correctIndex = 0,
                    explanation = "'Picture this' invites listeners to visualize the scene with you."
                )
            )
        ),
        "ch6_l4" to LessonEnrichment(
            cefrBadge = "C1",
            objective = "Persuade calmly using numbered signposting ('for two reasons...').",
            acceptedAnswers = listOf(
                "I'm a strong advocate for hybrid work for two reasons: it eliminates commute fatigue and protects deep-focus hours.",
                "I support hybrid work for two reasons: less commuting and better focus."
            ),
            exercises = listOf(
                LessonExercise(
                    id = "ch6_l4_ex1",
                    kind = "FILL_BLANK",
                    prompt = "I'm a strong ______ for daily speaking practice for two clear reasons.",
                    options = listOf("advocate", "speaker", "fanatic"),
                    correctIndex = 0,
                    explanation = "'Strong advocate for' sounds balanced, credible, and executive-ready."
                ),
                LessonExercise(
                    id = "ch6_l4_ex2",
                    kind = "ERROR_SPOT",
                    prompt = "Why does numbered signposting ('First... Second...') help listeners?",
                    options = listOf(
                        "It makes your speech longer.",
                        "It gives listeners a clear mental map of your argument.",
                        "It avoids giving reasons."
                    ),
                    correctIndex = 1,
                    explanation = "Signposting reduces cognitive load so your point lands cleanly the first time."
                )
            )
        )
    )

    fun apply(lesson: ChapterLesson): ChapterLesson {
        val extra = byLessonId[lesson.id] ?: return lesson
        return lesson.copy(
            cefrBadge = extra.cefrBadge,
            objective = extra.objective,
            acceptedAnswers = extra.acceptedAnswers,
            exercises = extra.exercises
        )
    }
}
