package com.example.data

import com.example.model.CefrLevel
import com.example.model.ReadingStory
import com.example.model.StoryQuizQuestion

/**
 * Six grounded, human-written reading stories across A1–B1 featuring natural dialogue,
 * sensory detail, tappable vocabulary, and inference/detail comprehension checks.
 */
object ReadingCatalog {

    val stories: List<ReadingStory> = listOf(
        ReadingStory(
            id = "story_b1_new_beginning",
            title = "A New Beginning",
            subtitle = "A story about courage and new opportunities.",
            cefrLevel = CefrLevel.B1,
            category = "Travel",
            readMinutes = 3,
            paragraphs = listOf(
                "The suitcase wheel finally broke outside King's Cross station. It was drizzling the thin, cold kind of London rain that wets your collar before you even notice. Meera hauled the bag up the curb, checked her phone battery—eleven percent—and laughed under her breath. She had crossed two time zones for a new job, and the city had already handed her a small test.",
                "Inside the station kiosk, the clerk pointed patiently at the transit map. 'Take the Piccadilly line two stops west, love,' he said, sliding a blue Oyster card across the glass. 'Keep right on the escalator if you're standing.' Meera repeated the rule to herself—stand right, walk left—feeling oddly steadier once she had one clear instruction to follow.",
                "An hour later, her new flatmate Hannah opened the door holding two mismatched mugs of tea. 'You look like you've wrestled a suitcase across half of London,' Hannah teased, kicking the doorstop aside. 'Leave it by the radiator. Dinner's just pasta, nothing fancy, and I promise the heating actually works.'",
                "Meera sat on the edge of the worn green sofa, warming her palms around the mug. London still felt huge and unfamiliar, and Monday's first standup was waiting. Yet with hot tea in her hands and someone already saving her a chair at the table, the move felt less like starting over and more like finally arriving."
            ),
            keyWords = listOf("drizzling", "hauled", "unfamiliar", "mismatched", "opportunity"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "What happened right outside King's Cross station?",
                    options = listOf(
                        "Meera's suitcase wheel broke in the rain",
                        "Her train was cancelled until morning",
                        "She dropped her passport in the street"
                    ),
                    correctIndex = 0,
                    explanation = "The first line notes that her suitcase wheel broke outside the station in a light drizzle."
                ),
                StoryQuizQuestion(
                    question = "Why did Meera feel steadier after speaking to the kiosk clerk?",
                    options = listOf(
                        "He offered to carry her bag home",
                        "She had one clear, practical instruction to follow",
                        "He gave her a free taxi voucher"
                    ),
                    correctIndex = 1,
                    explanation = "Clear, small directions ('stand right, walk left', two stops west) made an overwhelming city feel manageable."
                ),
                StoryQuizQuestion(
                    question = "What does the phrase 'mismatched mugs' suggest about Hannah's flat?",
                    options = listOf(
                        "It is a cold, formal hotel",
                        "It feels lived-in, casual, and welcoming",
                        "They do not own any dishes"
                    ),
                    correctIndex = 1,
                    explanation = "Everyday mismatched mugs and a simple pasta dinner paint a warm, relaxed home rather than a stiff place."
                )
            ),
            retellPrompt = "In 2–3 sentences, explain how Meera's stressful arrival in London slowly turned into a warm welcome.",
            xpReward = 60
        ),
        ReadingStory(
            id = "story_a1_rainy_cafe",
            title = "Rainy Afternoon in Koramangala",
            subtitle = "Casual café chat, ordering politely, and making weekend plans",
            cefrLevel = CefrLevel.A1,
            category = "Everyday",
            readMinutes = 2,
            paragraphs = listOf(
                "At four o'clock, the sky over Koramangala turned dark grey and the rain started pouring. Arjun and Kavya ran under the green awning of a small corner café, shaking water off their umbrellas.",
                "'Two filter coffees, please—less sugar,' Arjun told the man behind the counter. The café smelled of roasted beans and hot samosas. Every window was already foggy with steam.",
                "'So, are you free on Saturday?' Kavya asked, pulling a napkin from the holder. 'My cousin is visiting from Kochi, and we might walk around Cubbon Park.' Arjun smiled. 'Count me in. Just text me the time on Friday night.'"
            ),
            keyWords = listOf("pouring", "awning", "roasted", "napkin"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "Why did Arjun and Kavya go into the corner café?",
                    options = listOf(
                        "To escape sudden heavy rain",
                        "To meet Arjun's manager",
                        "To buy fresh umbrellas"
                    ),
                    correctIndex = 0,
                    explanation = "They ran under the awning because the sky turned dark grey and rain started pouring."
                ),
                StoryQuizQuestion(
                    question = "What does 'Count me in' mean?",
                    options = listOf(
                        "Please leave me out",
                        "Yes, I'd love to join",
                        "Let me check the bill"
                    ),
                    correctIndex = 1,
                    explanation = "'Count me in' is a friendly everyday phrase meaning you happily agree to join a plan."
                )
            ),
            retellPrompt = "Retell what Arjun and Kavya ordered and what they planned for Saturday.",
            xpReward = 45
        ),
        ReadingStory(
            id = "story_a2_missed_train",
            title = "Ten Minutes to Dadar",
            subtitle = "Asking for help politely at a busy station and updating a friend",
            cefrLevel = CefrLevel.A2,
            category = "Travel",
            readMinutes = 2,
            paragraphs = listOf(
                "Rohan sprinted up the stairs at Dadar station just as the 8:15 fast local pulled away. He bent over to catch his breath while commuters streamed past him toward the bridge.",
                "He stepped over to the ticket window and asked politely, 'Excuse me, could you tell me when the next train to Churchgate leaves?' The clerk barely looked up from his keyboard. 'Slow train on platform four in six minutes. Fast one in twelve.'",
                "Rohan sent a quick voice note to his friend Sameer: 'Missed the 8:15 by seconds! I'm catching the slow train instead, so I'll be there around nine. Grab us a table near the door if you're already in.'"
            ),
            keyWords = listOf("sprinted", "commuters", "politely", "instead"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "Which train did Rohan decide to take after missing the 8:15?",
                    options = listOf(
                        "The slow train from platform four",
                        "A cab all the way to Churchgate",
                        "The late-night express"
                    ),
                    correctIndex = 0,
                    explanation = "He messaged Sameer that he was catching the slow train leaving in six minutes."
                ),
                StoryQuizQuestion(
                    question = "Why did Rohan send Sameer a message right away?",
                    options = listOf(
                        "To cancel their meeting",
                        "To share his new arrival time and ask him to save a table",
                        "To complain about the stairs"
                    ),
                    correctIndex = 1,
                    explanation = "Sending an early update with a realistic ETA ('around nine') keeps plans smooth and considerate."
                ),
                StoryQuizQuestion(
                    question = "Notice how Rohan phrased his question at the counter. Which part made it polite?",
                    options = listOf(
                        "Excuse me, could you tell me...",
                        "Hey, tell me fast...",
                        "Where is train?"
                    ),
                    correctIndex = 0,
                    explanation = "'Excuse me, could you tell me...' pairs a polite opener with natural embedded question order."
                )
            ),
            retellPrompt = "In 2 sentences, explain what Rohan missed and how he handled the delay.",
            xpReward = 50
        ),
        ReadingStory(
            id = "story_b1_phone_interview",
            title = "The Call from HR",
            subtitle = "Staying calm during an unexpected phone interview with choppy audio",
            cefrLevel = CefrLevel.B1,
            category = "Workplace",
            readMinutes = 3,
            paragraphs = listOf(
                "Neha's phone buzzed while she was standing in line at the grocery store. It was an unknown landline from Gurgaon. She stepped out into the quiet side lane beside the bakery and answered with a steady 'Hello, Neha speaking.'",
                "Halfway through the recruiter's question about her last project, a scooter honked past and the signal dipped. Instead of guessing, Neha said calmly, 'Sorry, you broke up for a second right after asking about our rollout timeline. Could you repeat that last part?'",
                "The recruiter laughed—she had clearly heard the scooter too—and repeated the question. Neha answered in three clear lines: what broke, what she fixed, and how much time it saved. By the time she walked back for the milk, she had a second-round invite for Thursday at eleven."
            ),
            keyWords = listOf("landline", "recruiter", "dipped", "rollout"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "What did Neha do when the phone signal dipped?",
                    options = listOf(
                        "She guessed what the recruiter asked",
                        "She politely explained the audio broke up and asked her to repeat",
                        "She hung up and called back an hour later"
                    ),
                    correctIndex = 1,
                    explanation = "Calmly asking someone to repeat ('you broke up for a second') sounds far more confident than guessing."
                ),
                StoryQuizQuestion(
                    question = "How did Neha structure her answer about her last project?",
                    options = listOf(
                        "What broke, what she fixed, and the time it saved",
                        "Reading every bullet from her resume",
                        "Talking about her college friends"
                    ),
                    correctIndex = 0,
                    explanation = "Short cause-action-result answers are easy to follow on a phone screen."
                ),
                StoryQuizQuestion(
                    question = "What can we infer about the recruiter's reaction to the scooter noise?",
                    options = listOf(
                        "She was angry and ended the call",
                        "She was understanding and kept the conversation relaxed",
                        "She did not hear it at all"
                    ),
                    correctIndex = 1,
                    explanation = "She laughed lightly and repeated the question before inviting Neha to the next round."
                )
            ),
            retellPrompt = "Explain how Neha handled the surprise call and what helped her earn a Thursday interview.",
            xpReward = 55
        ),
        ReadingStory(
            id = "story_b1_hosting_dinner",
            title = "Dinner at Our Place",
            subtitle = "Warm hosting phrases, laughing off small mistakes, and natural table talk",
            cefrLevel = CefrLevel.B1,
            category = "Everyday",
            readMinutes = 3,
            paragraphs = listOf(
                "Vikram and Sonal invited three colleagues from work for Friday dinner—the first time they had hosted anyone since moving into the new flat. Everything was on track until the smoke alarm chirped softly at 7:45.",
                "Sonal opened the oven with a kitchen towel and pulled out a tray of very dark garlic bread. 'Well,' Vikram announced as the doorbell rang, 'I hope everyone likes their toast extra crispy.' By the time their guests stepped inside with a box of rasmalai, the whole hallway smelled faintly of butter and laughter.",
                "Nobody cared about the bread. Over bowls of lemon rice and paneer, their quiet teammate Daniel talked for twenty minutes about his hometown bakery in Goa. When the clock hit eleven, nobody wanted to put their shoes back on. Hosting, Vikram decided, wasn't about getting every dish right—it was about making people feel glad they stayed."
            ),
            keyWords = listOf("chirped", "announced", "faintly", "hometown"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "What went wrong right before the guests arrived?",
                    options = listOf(
                        "The power went out in the building",
                        "The garlic bread burned and set off the smoke alarm",
                        "The guests got lost on the way"
                    ),
                    correctIndex = 1,
                    explanation = "The smoke alarm chirped softly at 7:45 when the garlic bread overbaked."
                ),
                StoryQuizQuestion(
                    question = "How did Vikram handle the burned bread?",
                    options = listOf(
                        "He apologized repeatedly and looked upset",
                        "He made a light joke that broke the ice",
                        "He cancelled dinner immediately"
                    ),
                    correctIndex = 1,
                    explanation = "Humor ('I hope everyone likes their toast extra crispy') turned an awkward slip into a warm opening."
                ),
                StoryQuizQuestion(
                    question = "What does the last sentence show about how the evening went?",
                    options = listOf(
                        "The guests left early because of the food",
                        "Warm company mattered far more than a perfect meal",
                        "They never want to host again"
                    ),
                    correctIndex = 1,
                    explanation = "Guests stayed comfortably until eleven laughing and sharing stories."
                )
            ),
            retellPrompt = "In 2–3 sentences, describe what happened during Vikram and Sonal's dinner party.",
            xpReward = 55
        ),
        ReadingStory(
            id = "story_a1_sunday_call",
            title = "Calling Home on Sunday",
            subtitle = "Simple, warm everyday English for family updates and checking in",
            cefrLevel = CefrLevel.A1,
            category = "Everyday",
            readMinutes = 2,
            paragraphs = listOf(
                "Every Sunday at eight, Dev puts his phone on speaker by the kitchen sink while he chops onions for dinner. When his mother picks up, she always asks the exact same two questions: 'Did you eat properly?' and 'Is it cold there?'",
                "'Yes, Maa, I made dal and rice,' Dev says, smiling. 'It rained a little on Friday, so I wore my jacket.' Then he tells her the small news from his week: he finished his presentation early, and his bicycle tire needs air.",
                "In the background, his father asks about the cricket score. They only talk for twelve minutes, but when Dev hangs up, the quiet apartment feels much warmer."
            ),
            keyWords = listOf("speaker", "properly", "jacket", "quiet"),
            quiz = listOf(
                StoryQuizQuestion(
                    question = "When does Dev usually call his parents?",
                    options = listOf(
                        "Every Monday morning on the bus",
                        "Every Sunday at eight in the evening",
                        "Only on holidays"
                    ),
                    correctIndex = 1,
                    explanation = "He puts his phone on speaker every Sunday at eight while cooking dinner."
                ),
                StoryQuizQuestion(
                    question = "How does Dev feel after hanging up?",
                    options = listOf(
                        "More rushed and stressed",
                        "Calm and comforted, as if the apartment feels warmer",
                        "Annoyed about the cricket score"
                    ),
                    correctIndex = 1,
                    explanation = "Even a short twelve-minute call home makes his quiet apartment feel warmer."
                )
            ),
            retellPrompt = "Share what Dev tells his parents on Sunday nights in 2 simple sentences.",
            xpReward = 45
        )
    )
}
