package kr.biho.matjip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RecordEditorTest {
    private val created = Instant.ofEpochMilli(1_000)
    private val now = Instant.ofEpochMilli(9_000)
    private val base = Record(
        id = "r1", photoFile = "r1.jpg", restaurant = "을지 면가", region = "을지로", menu = "평양냉면",
        category = Category.KOREAN, recommended = false, visitDate = LocalDate.of(2026, 12, 14), createdAt = created, updatedAt = created,
    )

    @Test fun inputOfMirrorsRecord() {
        val i = RecordEditor.inputOf(base)
        assertEquals("을지 면가", i.restaurant); assertEquals(Category.KOREAN, i.category); assertEquals(base.visitDate, i.visitDate)
        assertEquals("", RecordEditor.inputOf(base.copy(region = null)).region)
    }

    @Test fun unchangedInputReturnsNull_evenWithExtraSpaces() {
        val i = RecordEditor.inputOf(base).copy(restaurant = "  을지 면가 ")
        assertNull("공백만 다르면 바뀐 것이 아니다", RecordEditor.apply(base, i, now))
    }

    @Test fun changedInputKeepsIdPhotoCreatedAndBumpsUpdated() {
        val i = RecordEditor.inputOf(base).copy(menu = "어복쟁반", recommended = true, visitDate = null)
        val r = RecordEditor.apply(base, i, now)
        assertNotNull(r); r!!
        assertEquals("r1", r.id); assertEquals("r1.jpg", r.photoFile); assertEquals(created, r.createdAt)
        assertEquals(now, r.updatedAt); assertEquals("어복쟁반", r.menu); assertEquals(true, r.recommended); assertNull(r.visitDate)
    }

    @Test fun clearingAFieldCountsAsChange() {
        val r = RecordEditor.apply(base, RecordEditor.inputOf(base).copy(region = "   "), now)
        assertNotNull(r); assertNull(r!!.region)
    }
}
