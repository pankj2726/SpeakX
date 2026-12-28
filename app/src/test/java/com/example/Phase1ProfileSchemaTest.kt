package com.example

import com.example.data.UserRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1ProfileSchemaTest {

    @Test
    fun cefrMapsToValidStrictProfileLevels() {
        assertEquals("beginner", UserRepository.cefrToProfileLevel("A1"))
        assertEquals("elementary", UserRepository.cefrToProfileLevel("A2"))
        assertEquals("intermediate", UserRepository.cefrToProfileLevel("B1"))
        assertEquals("upper_intermediate", UserRepository.cefrToProfileLevel("B2"))
        assertEquals("advanced", UserRepository.cefrToProfileLevel("C1"))
        assertEquals("advanced", UserRepository.cefrToProfileLevel("C2"))
        assertEquals("beginner", UserRepository.cefrToProfileLevel("UNKNOWN"))
        listOf("A1", "A2", "B1", "B2", "C1", "C2", "INVALID").forEach { cefr ->
            assertTrue(UserRepository.cefrToProfileLevel(cefr) in UserRepository.VALID_LEVELS)
        }
    }

    @Test
    fun profileLevelsMapBackToValidCefrCodes() {
        assertEquals("A1", UserRepository.profileLevelToCefr("beginner"))
        assertEquals("A2", UserRepository.profileLevelToCefr("elementary"))
        assertEquals("B1", UserRepository.profileLevelToCefr("intermediate"))
        assertEquals("B2", UserRepository.profileLevelToCefr("upper_intermediate"))
        assertEquals("C1", UserRepository.profileLevelToCefr("advanced"))
        assertEquals("A1", UserRepository.profileLevelToCefr("something_else"))
    }
}
