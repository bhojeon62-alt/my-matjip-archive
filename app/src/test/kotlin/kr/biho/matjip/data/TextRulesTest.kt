package kr.biho.matjip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TextRulesTest {
    @Test fun trimsEnds() = assertEquals("을지 면가", TextRules.normalize("  을지 면가 "))
    @Test fun blankBecomesNull() { assertNull(TextRules.normalize("   ")); assertNull(TextRules.normalize("")); assertNull(TextRules.normalize(null)) }
    @Test fun keepsInnerSpaces() = assertEquals("봉골레  파스타", TextRules.normalize("봉골레  파스타"))

    private fun record(restaurant: String? = "a", region: String? = "b", menu: String? = "c", category: Category? = Category.KOREAN, visit: LocalDate? = LocalDate.of(2026, 12, 20)) =
        Record("id", "id.jpg", restaurant, region, menu, category, false, visit, Instant.EPOCH, Instant.EPOCH)

    @Test fun completeRecordIsNotIncomplete() = assertFalse(record().isIncomplete)
    @Test fun anyEmptyFieldMakesIncomplete() {
        assertTrue(record(restaurant = null).isIncomplete)
        assertTrue(record(region = null).isIncomplete)
        assertTrue(record(menu = null).isIncomplete)
        assertTrue(record(category = null).isIncomplete)
        assertTrue(record(visit = null).isIncomplete)
    }
    @Test fun recommendedDoesNotAffectIncomplete() = assertFalse(record().copy(recommended = true).isIncomplete)
}
