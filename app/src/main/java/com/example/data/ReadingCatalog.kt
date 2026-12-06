package com.example.data

import com.example.model.CefrLevel
import com.example.model.ReadingStory
import com.example.model.StoryQuizQuestion

object ReadingCatalog {

    val stories: List<ReadingStory> = listOf(
        ReadingStory(
            id = "story_a2_morning_chai",
            title = "Morning Chai & a Missed Metro",
            subtitle = "Everyday pacing, polite apologies, and natural time expressions",
            cefrLevel = CefrLevel.A2,
            category = "Everyday",
            readMinutes = 2,
            paragraphs = listOf(
                "Riya left her apartment in Indiranagar ten minutes later than usual because she stopped to make fresh ginger chai. When she reached the metro station, the platform doors were already closing.",
                "Instead of panicking, she sent a quick message to her teammate Kabir: 'I just missed the 8:40 train, so I will be about ten minutes late. Feel free to start the review without me.'",
                "Kabir replied warmly: 'No worries at all! Take your time—we will save the design feedback for when you get here.' Riya smiled, realizing how much calmer mornings feel when you communicate early and clearly."
            ),
            keyWords = listOf("panicking", "teammate", "communicate", "realizing"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "Why was Riya running late for the metro?",
                    options = listOf(
                        "She stopped to make fresh ginger chai",
                        "Her alarm did not ring",
                        "The metro line was closed"
                    ),
                    correctIndex = 0,
                    explanation = "She left ten minutes later than usual after making fresh ginger chai."
                ),
                StoryQuizQuestion(
                    question = "Which natural phrase did Kabir use to put Riya at ease?",
                    options = listOf(
                        "Kindly do the needful",
                        "No worries at all! Take your time",
                        "You must arrive immediately"
                    ),
                    correctIndex = 1,
                    explanation = "'No worries at all! Take your time' is warm, modern conversational English."
                )
            ),
            retellPrompt = "In 2-3 sentences, summarize what happened to Riya and how she handled being late.",
            xpReward = 45
        ),
        ReadingStory(
            id = "story_b1_bengaluru_standup",
            title = "The Five-Minute Standup Turnaround",
            subtitle = "Crisp workplace updates, active verbs, and naming blockers clearly",
            cefrLevel = CefrLevel.B1,
            category = "Workplace",
            readMinutes = 3,
            paragraphs = listOf(
                "For months, Dev dreaded the 10 AM engineering standup. Whenever his manager asked for an update, he would ramble through minor bug details and repeat 'actually' five times.",
                "Last Monday, he tried a simple three-part structure: what he shipped yesterday, his top priority today, and the exact blocker holding him up. 'Yesterday I resolved the payment timeout,' he said calmly. 'Today I am writing automated tests, and I need staging access from Ops by 2 PM.'",
                "The entire update took forty seconds. His tech lead immediately tagged the Ops engineer in chat, unblocking Dev before lunch. Clear structure did not just save time—it made Dev sound like a senior owner."
            ),
            keyWords = listOf("dreaded", "ramble", "priority", "unblocking"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "What structure helped Dev deliver a crisp standup update?",
                    options = listOf(
                        "Yesterday's outcome, today's priority, and the exact blocker",
                        "Reading every line of code he wrote",
                        "Waiting until the end of the week to share issues"
                    ),
                    correctIndex = 0,
                    explanation = "Leading with outcome, priority, and a clear ask keeps standups sharp."
                ),
                StoryQuizQuestion(
                    question = "What does 'ramble' mean in this story?",
                    options = listOf(
                        "Speak quickly and clearly",
                        "Talk at length in a confused or unfocused way",
                        "Stay completely silent"
                    ),
                    correctIndex = 1,
                    explanation = "To 'ramble' means talking on and on without a crisp point."
                )
            ),
            retellPrompt = "Explain in your own words how Dev changed his standup updates and why it worked.",
            xpReward = 55
        ),
        ReadingStory(
            id = "story_b1_airport_upgrade",
            title = "Storm Delay at Terminal 2",
            subtitle = "Polite requests, travel vocabulary, and staying calm under pressure",
            cefrLevel = CefrLevel.B1,
            category = "Travel",
            readMinutes = 3,
            paragraphs = listOf(
                "Heavy monsoon rain delayed Meera's connecting flight from Mumbai to London by three hours. Around her, frustrated passengers began raising their voices at the boarding counter.",
                "When Meera stepped up, she took a breath and spoke warmly: 'I know it has been a tough evening with the weather. Is there any chance you could check if an earlier partner flight has a spare seat?'",
                "The gate agent appreciated her patience and spent an extra minute checking standby inventory. Five minutes later, Meera walked away with a confirmed boarding pass and an aisle seat on the very next departure."
            ),
            keyWords = listOf("connecting", "frustrated", "patience", "standby"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "How did Meera open her conversation with the gate agent?",
                    options = listOf(
                        "She demanded a free upgrade immediately",
                        "She acknowledged how tough the evening had been with empathy",
                        "She asked to speak to the pilot"
                    ),
                    correctIndex = 1,
                    explanation = "Showing empathy first ('I know it has been a tough evening') builds instant goodwill."
                ),
                StoryQuizQuestion(
                    question = "Which phrase makes a polite request without sounding pushy?",
                    options = listOf(
                        "Is there any chance you could check...",
                        "Do the needful right now",
                        "Give me a seat immediately"
                    ),
                    correctIndex = 0,
                    explanation = "'Is there any chance you could...' is soft, respectful, and effective globally."
                )
            ),
            retellPrompt = "Retell Meera's airport story and explain why her tone helped her get on the next flight.",
            xpReward = 55
        ),
        ReadingStory(
            id = "story_b2_salary_conversation",
            title = "Making the Case for a Promotion",
            subtitle = "Executive framing, measurable impact, and confident negotiation",
            cefrLevel = CefrLevel.B2,
            category = "Leadership",
            readMinutes = 3,
            paragraphs = listOf(
                "Ananya had been quietly mentoring two junior analysts while managing three enterprise accounts. Yet when her annual review approached, she hesitated to ask for a promotion because she worried about sounding boastful.",
                "Instead of making vague claims about working hard, she prepared a one-page impact brief. During the meeting she said, 'Over the past two quarters, the onboarding playbook I built reduced client ramp-up time by thirty percent. I would love to discuss what stepping into a Senior Analyst role could look like this cycle.'",
                "Her director leaned in, impressed by the concrete metrics and collaborative tone. Asking with evidence turned an awkward conversation into a clear roadmap for her promotion."
            ),
            keyWords = listOf("boastful", "vague", "metrics", "collaborative"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "What replaced vague claims about 'working hard' in Ananya's review?",
                    options = listOf(
                        "A one-page brief with measurable impact metrics",
                        "Comparing her salary to a friend's salary",
                        "Sending an urgent late-night email"
                    ),
                    correctIndex = 0,
                    explanation = "Concrete numbers ('reduced ramp-up time by 30%') make achievements objective."
                ),
                StoryQuizQuestion(
                    question = "What does 'collaborative tone' mean here?",
                    options = listOf(
                        "Issuing an ultimatum",
                        "Partnering constructively to explore next steps together",
                        "Refusing to negotiate"
                    ),
                    correctIndex = 1,
                    explanation = "Collaborative framing invites your manager to solve the path forward with you."
                )
            ),
            retellPrompt = "Summarize how Ananya framed her promotion request without sounding boastful.",
            xpReward = 65
        ),
        ReadingStory(
            id = "story_b2_global_client_sync",
            title = "Bridging Bengaluru & Zurich",
            subtitle = "Cross-cultural directness, clarifying timelines, and crisp follow-ups",
            cefrLevel = CefrLevel.B2,
            category = "Workplace",
            readMinutes = 3,
            paragraphs = listOf(
                "Early in his consulting career, Vikram noticed a recurring misunderstanding on calls with his Zurich client. Whenever the client asked if a tight deadline was feasible, Vikram politely replied, 'We will try our best,' meaning it was risky.",
                "The Zurich team interpreted 'We will try our best' as a firm 'Yes,' leading to friction on Friday mornings. Vikram's mentor advised him to replace soft ambiguity with warm transparency.",
                "On the next sprint call, Vikram said, 'We can reliably ship the core checkout flow by Thursday; the analytics widget will need until Tuesday so we do not compromise quality.' The client thanked him immediately—clarity earned far more trust than saying yes to everything."
            ),
            keyWords = listOf("feasible", "ambiguity", "transparency", "compromise"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "Why did 'We will try our best' cause friction with the Zurich client?",
                    options = listOf(
                        "The client heard it as a confirmed promise rather than a risk warning",
                        "The internet connection dropped",
                        "The client wanted the call moved earlier"
                    ),
                    correctIndex = 0,
                    explanation = "In direct global business culture, hedged phrases can be misread as commitments."
                ),
                StoryQuizQuestion(
                    question = "What earned the client's immediate trust on the next call?",
                    options = listOf(
                        "Promising everything by Wednesday",
                        "Giving a clear, realistic split of deliverables and dates",
                        "Canceling the analytics feature silently"
                    ),
                    correctIndex = 1,
                    explanation = "Warm transparency ('reliably ship X by Thursday, Y by Tuesday') shows ownership."
                )
            ),
            retellPrompt = "Retell what Vikram learned about communicating deadlines to global clients.",
            xpReward = 65
        ),
        ReadingStory(
            id = "story_c1_product_keynote",
            title = "Winning the Room in Ninety Seconds",
            subtitle = "Persuasive storytelling, contrast hooks, and executive presence",
            cefrLevel = CefrLevel.C1,
            category = "Leadership",
            readMinutes = 3,
            paragraphs = listOf(
                "Most product demos lose their audience in the first minute by drowning listeners in architecture diagrams. When Priya stepped onstage to pitch her fintech team's rural micro-savings app, she left the slides blank for ten seconds.",
                "'Imagine running a tailoring shop where every customer pays in cash and every unexpected expense wipes out your month,' she began. By anchoring the room in a vivid human stakes story before showing a single screen, every executive leaned forward.",
                "Only after the problem felt unmistakable did she reveal the product: 'Now imagine turning loose change into an automated safety net in three taps.' Great speakers do not just transmit information—they sequence emotion before evidence."
            ),
            keyWords = listOf("drowning", "anchoring", "unmistakable", "sequence"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "Why did Priya leave her slides blank for the first ten seconds?",
                    options = listOf(
                        "The projector stopped working",
                        "To anchor the audience in a vivid human story before showing features",
                        "She forgot her script"
                    ),
                    correctIndex = 1,
                    explanation = "Starting with human stakes creates emotional relevance before showing technical details."
                ),
                StoryQuizQuestion(
                    question = "What is the key speaking principle at the end of the story?",
                    options = listOf(
                        "Sequence emotion before evidence",
                        "Put as many charts on slide one as possible",
                        "Speak as fast as you can"
                    ),
                    correctIndex = 0,
                    explanation = "Emotion earns attention; evidence seals conviction."
                )
            ),
            retellPrompt = "Explain Priya's presentation strategy in your own words and how you could apply it.",
            xpReward = 75
        )
    )
}
