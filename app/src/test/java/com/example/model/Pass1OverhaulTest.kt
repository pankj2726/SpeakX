package com.example.model

import com.example.data.ChapterCatalog
import com.example.data.ReadingCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass1OverhaulTest {

    private val rawGeminiVoiceIds = listOf(
        "Charon", "Kore", "Puck", "Aoede", "Zephyr", "Orus", "Leda", "Fenrir"
    )

    @Test
    fun tutorRoster_hasExactFourAuthoritativeTutors_withOfficialGeminiVoiceNames() {
        val tutors = TutorRoster.tutors
        assertEquals(4, tutors.size)
        assertEquals(listOf("Charon", "Kore", "Puck", "Aoede"), tutors.map { it.name })
        assertEquals(listOf("Male", "Female", "Male", "Female"), tutors.map { it.gender })

        tutors.forEach { tutor ->
            assertEquals(
                "Tutor ${tutor.name} must display its exact Gemini Live voice model name",
                tutor.geminiVoiceName,
                tutor.name
            )
            assertTrue("Internal Gemini voice name must be populated for ${tutor.name}", tutor.geminiVoiceName.isNotBlank())
            assertTrue("Role subtitle must be populated for ${tutor.name}", tutor.roleSubtitle.isNotBlank())
            assertTrue("Tone tag must be populated for ${tutor.name}", tutor.toneTag.isNotBlank())
        }
    }

    @Test
    fun tutorRoster_resolvesLegacyRawAndNamedVoiceIdsGracefully() {
        assertEquals("charon", TutorRoster.resolve("Charon").id)
        assertEquals("kore", TutorRoster.resolve("Kore").id)
        assertEquals("puck", TutorRoster.resolve("Puck").id)
        assertEquals("aoede", TutorRoster.resolve("Aoede").id)
        assertEquals("charon", TutorRoster.resolve("arjun").id)
        assertEquals("kore", TutorRoster.resolve("ananya").id)
        assertEquals("puck", TutorRoster.resolve("david").id)
        assertEquals("aoede", TutorRoster.resolve("sophia").id)
        assertEquals("charon", TutorRoster.resolve("in_arjun").id)
        assertEquals("kore", TutorRoster.resolve("in_priya").id)
        assertEquals("puck", TutorRoster.resolve("uk_oliver").id)
        assertEquals("aoede", TutorRoster.resolve("us_claire").id)
        assertEquals("aoede", TutorRoster.resolve("Zephyr").id)
        assertEquals("kore", TutorRoster.resolve(null).id)
        assertEquals("kore", TutorRoster.resolve("nonexistent").id)
    }

    @Test
    fun profileAvatars_hasSixBespokeGenderBalancedAvatars_andMigratesLegacyIds() {
        val avatars = SpeakXProfileAvatarCatalog
        assertEquals(6, avatars.size)
        assertEquals(2, avatars.count { it.gender == UserGender.FEMALE })
        assertEquals(2, avatars.count { it.gender == UserGender.MALE })
        assertEquals(2, avatars.count { it.gender == UserGender.NEUTRAL })

        assertEquals(UserGender.FEMALE, avatarsForGender(UserGender.FEMALE).first().gender)
        assertEquals(UserGender.MALE, avatarsForGender(UserGender.MALE).first().gender)
        assertEquals(UserGender.NEUTRAL, avatarsForGender(UserGender.NEUTRAL).first().gender)
        assertEquals("avatar_female_1", defaultAvatarIdForGender(UserGender.FEMALE))
        assertEquals("avatar_male_1", defaultAvatarIdForGender(UserGender.MALE))
        assertEquals("avatar_neutral_1", defaultAvatarIdForGender(UserGender.NEUTRAL))

        assertEquals("avatar_neutral_1", resolveProfileAvatar("owl").id)
        assertEquals("avatar_neutral_2", resolveProfileAvatar("spark").id)
        assertEquals("avatar_female_1", resolveProfileAvatar("wave").id)
        assertEquals("avatar_male_1", resolveProfileAvatar("compass").id)
        assertEquals("avatar_neutral_1", resolveProfileAvatar("unknown_legacy").id)
        assertEquals(listOf("Meera", "Riya", "Kabir", "Aarav", "Sam", "Noor"), avatars.map { it.label })
    }

    @Test
    fun curriculum_everyLessonHasCefrBadgeObjectiveExercisesAndAcceptedAnswers() {
        val allLessons = ChapterCatalog.chapters.flatMap { it.lessons }
        assertTrue("Expected 24 lessons across 6 chapters", allLessons.size >= 24)

        allLessons.forEach { lesson ->
            assertTrue("${lesson.id} missing cefrBadge", lesson.cefrBadge.isNotBlank())
            assertTrue("${lesson.id} missing objective", lesson.objective.isNotBlank())
            assertTrue("${lesson.id} missing acceptedAnswers", lesson.acceptedAnswers.isNotEmpty())
            assertTrue("${lesson.id} should have at least 2 interactive exercises", lesson.exercises.size >= 2)
            lesson.exercises.forEach { ex ->
                assertTrue("${ex.id} needs >= 3 options", ex.options.size >= 3)
                assertTrue("${ex.id} correctIndex out of range", ex.correctIndex in ex.options.indices)
                assertTrue("${ex.id} missing explanation", ex.explanation.isNotBlank())
            }
        }

        val presentPerfect = allLessons.firstOrNull { it.id == "ch2_l3" }
        assertNotNull("Present Perfect lesson ch2_l3 missing", presentPerfect)
        assertTrue(
            "Present Perfect lesson must include 'I have been to Delhi.'",
            presentPerfect!!.comparisons.any { it.naturalTarget == "I have been to Delhi." }
        )

        assertTrue(
            "wordsOfTheDay must feature 'opportunity'",
            ChapterCatalog.wordsOfTheDay.any { it.word.equals("opportunity", ignoreCase = true) }
        )
    }

    @Test
    fun readingStories_sixHumanStories_zeroAiSlop_andTwoToThreeQuizQuestions() {
        val stories = ReadingCatalog.stories
        assertEquals(6, stories.size)
        assertTrue(stories.any { it.title == "A New Beginning" })

        val bannedSlop = listOf(
            "tapestry",
            "echoed",
            "testament",
            "embark",
            "delve",
            "whispered winds",
            "journey of self-discovery",
            "new chapter awaited"
        )

        stories.forEach { story ->
            assertTrue("${story.id} should have >= 3 paragraphs", story.paragraphs.size >= 3)
            assertTrue("${story.id} should have 4–6 keyWords", story.keyWords.size in 4..6)
            assertTrue("${story.id} should have 2–3 quiz questions", story.quiz.size in 2..3)
            val fullText = (listOf(story.title, story.subtitle) + story.paragraphs).joinToString(" ")
            bannedSlop.forEach { phrase ->
                assertFalse(
                    "Story '${story.title}' contains banned AI-slop phrase '$phrase'",
                    fullText.contains(phrase, ignoreCase = true)
                )
            }
        }
    }
}
