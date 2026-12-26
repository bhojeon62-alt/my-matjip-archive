package kr.biho.matjip.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RecordOrderTest {
    private fun rec(id: String, visit: LocalDate?, createdMillis: Long) = Record(
        id = id, photoFile = "$id.jpg", restaurant = null, region = null, menu = null, category = null,
        recommended = false, visitDate = visit, createdAt = Instant.ofEpochMilli(createdMillis), updatedAt = Instant.ofEpochMilli(createdMillis),
    )

    @Test fun emptyVisitDateFirstThenRecentVisitThenRecentCreated() {
        val list = listOf(
            rec("old-visit", LocalDate.of(2026, 11, 1), 10),
            rec("no-date-early", null, 1),
            rec("recent-visit-created-first", LocalDate.of(2026, 12, 20), 20),
            rec("no-date-late", null, 5),
            rec("recent-visit-created-later", LocalDate.of(2026, 12, 20), 30),
        )
        assertEquals(
            listOf("no-date-late", "no-date-early", "recent-visit-created-later", "recent-visit-created-first", "old-visit"),
            RecordOrder.home(list).map { it.id },
        )
    }

    @Test fun emptyListStaysEmpty() { assertEquals(emptyList<Record>(), RecordOrder.home(emptyList())) }
}
