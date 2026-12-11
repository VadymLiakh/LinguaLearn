package ua.kpi.lingualearn.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidationTest {

    @Test
    fun `registration and login fields`() {
        assertNull(AuthRules.validate("Вадим", " vadym@kpi.ua ", "secret1"))
        assertNull(AuthRules.validate(null, "vadym@kpi.ua", "secret1"))
        assertEquals("Вкажіть ім'я", AuthRules.validate("  ", "a@b.cc", "secret1"))
        assertEquals("Ім'я задовге (максимум 50 символів)", AuthRules.validate("я".repeat(51), "a@b.cc", "secret1"))
        assertEquals("Вкажіть email", AuthRules.validate(null, " ", "secret1"))
        assertEquals("Некоректний email", AuthRules.validate(null, "wrong", "secret1"))
        assertEquals("Некоректний email", AuthRules.validate(null, "a b@c.de", "secret1"))
        assertEquals("Некоректний email", AuthRules.validate(null, "a".repeat(250) + "@b.cc", "secret1"))
        assertEquals("Вкажіть пароль", AuthRules.validate(null, "a@b.cc", "      "))
        assertEquals("Пароль має містити щонайменше 6 символів", AuthRules.validate(null, "a@b.cc", "123"))
        assertEquals("Пароль задовгий", AuthRules.validate(null, "a@b.cc", "п".repeat(40)))
    }

    @Test
    fun `result limits`() {
        val ok = ResultDto("id-1", 101, "LESSON", 7, 8, 70, 60, 1L)
        assertTrue(ResultRules.isValid(ok))
        assertTrue(ResultRules.isValid(ok.copy(lessonId = null, exerciseType = "EXAM")))
        assertFalse(ResultRules.isValid(ok.copy(correct = 9)))
        assertFalse(ResultRules.isValid(ok.copy(correct = -1)))
        assertFalse(ResultRules.isValid(ok.copy(xp = -5)))
        assertFalse(ResultRules.isValid(ok.copy(xp = 1_000_000)))
        assertFalse(ResultRules.isValid(ok.copy(durationSec = -1)))
        assertFalse(ResultRules.isValid(ok.copy(exerciseType = "HACK")))
        assertFalse(ResultRules.isValid(ok.copy(clientId = " ")))
        assertFalse(ResultRules.isValid(ok.copy(clientId = "x".repeat(65))))
    }
}
