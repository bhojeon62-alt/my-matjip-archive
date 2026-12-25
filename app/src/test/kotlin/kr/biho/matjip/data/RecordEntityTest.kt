package kr.biho.matjip.data.db

import kr.biho.matjip.data.Category
import kr.biho.matjip.data.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RecordEntityTest {
    @Test fun roundTripKeepsEveryField() {
        val r = Record("u1", "u1.jpg", "을지 면가", "을지로", "평양냉면", Category.KOREAN, true,
            LocalDate.of(2026, 12, 14), Instant.ofEpochMilli(1_700_000_000_000), Instant.ofEpochMilli(1_700_000_001_000))
        assertEquals(r, RecordEntity.fromRecord(r).toRecord())
    }

    @Test fun storedFormIsStable() {
        val e = RecordEntity.fromRecord(Record("u1", "u1.jpg", null, null, null, Category.CAFE_DESSERT, false, LocalDate.of(2026, 1, 5), Instant.EPOCH, Instant.EPOCH))
        assertEquals("CAFE_DESSERT", e.category)   // 백업 형식과 같은 이름
        assertEquals("2026-01-05", e.visitDate)
    }

    @Test fun unknownCategoryBecomesBlank() {
        val e = RecordEntity("u", "u.jpg", null, null, null, "PIZZA", false, null, 0, 0)
        assertNull(e.toRecord().category)
    }
}
