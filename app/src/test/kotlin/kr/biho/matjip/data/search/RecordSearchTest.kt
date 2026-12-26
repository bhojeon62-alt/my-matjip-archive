package kr.biho.matjip.data.search

import kr.biho.matjip.data.Category
import kr.biho.matjip.data.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random

class RecordSearchTest {
    private fun rec(
        id: String = "r", restaurant: String? = "식당", region: String? = "홍대", menu: String? = "봉골레 파스타",
        category: Category? = Category.WESTERN, recommended: Boolean = false, visit: LocalDate? = LocalDate.of(2026, 12, 1), created: Long = 0,
    ) = Record(id, "$id.jpg", restaurant, region, menu, category, recommended, visit, Instant.ofEpochMilli(created), Instant.ofEpochMilli(created))

    private fun found(query: String, r: Record) = RecordSearch.matches(r, RecordSearch.words(query))

    // ---- TRD.md 4장 / UC-02 예시표 5줄 ----
    @Test fun trdRow1_regionAndMenu() = assertTrue(found("홍대 파스타", rec(region = "홍대", menu = "봉골레 파스타")))
    @Test fun trdRow2_partialMatch() = assertTrue(found("홍대 파스타", rec(region = "홍대입구", menu = "크림파스타")))
    @Test fun trdRow3_oneWordMissing() = assertFalse(found("홍대 파스타", rec(region = "홍대", menu = "봉골레")))
    @Test fun trdRow4_wrongRegion() = assertFalse(found("홍대 파스타", rec(region = "합정", menu = "봉골레 파스타")))
    @Test fun trdRow5_incompleteWord() = assertTrue(found("홍대 미입력", rec(region = "홍대", restaurant = null)))

    @Test fun incompleteWordDoesNotMatchCompleteRecord() = assertFalse(found("미입력", rec()))
    @Test fun categoryLabelMatches() = assertTrue(found("양식", rec()))
    @Test fun englishIgnoresCase() = assertTrue(found("PASTA", rec(menu = "Pasta Bar")))
    @Test fun blankQueryIsNotASearch() {
        assertFalse(RecordSearch.isSearching("   "))
        val list = listOf(rec("a"), rec("b"))
        assertEquals(list, RecordSearch.search(list, "  "))
    }
    @Test fun wordsTrimAndSplitOnAnyWhitespace() = assertEquals(listOf("홍대", "파스타"), RecordSearch.words("  홍대   파스타 "))

    // ---- 정렬: 추천 → 방문일 최근(빈 것은 묶음 맨 뒤) → 만든 때 ----
    @Test fun orderRecommendedFirstThenVisitThenCreated_emptyVisitLast() {
        val list = listOf(
            rec("plain-nodate", recommended = false, visit = null, created = 9),
            rec("rec-old", recommended = true, visit = LocalDate.of(2026, 1, 1), created = 1),
            rec("plain-new", recommended = false, visit = LocalDate.of(2026, 12, 20), created = 2),
            rec("rec-nodate", recommended = true, visit = null, created = 3),
            rec("rec-new-late", recommended = true, visit = LocalDate.of(2026, 12, 20), created = 8),
            rec("rec-new-early", recommended = true, visit = LocalDate.of(2026, 12, 20), created = 4),
        )
        assertEquals(
            listOf("rec-new-late", "rec-new-early", "rec-old", "rec-nodate", "plain-new", "plain-nodate"),
            RecordSearch.order(list).map { it.id },
        )
    }

    // ---- 속도: 기록 1,000개에서 0.5초 안(TRD.md 10장) ----
    @Test fun thousandRecordsSearchUnderHalfSecond() {
        val rnd = Random(42)
        val regions = listOf("홍대", "홍대입구", "합정", "을지로", "성수", "연남", "망원", "종로")
        val menus = listOf("봉골레 파스타", "크림파스타", "평양냉면", "돈코츠 라멘", "플랫화이트", "양꼬치", "수제버거", "모둠 초밥")
        val records = (1..1000).map { i ->
            rec("r$i", restaurant = "식당 $i", region = regions[rnd.nextInt(regions.size)], menu = menus[rnd.nextInt(menus.size)],
                category = Category.entries[rnd.nextInt(Category.entries.size)], recommended = rnd.nextBoolean(),
                visit = if (rnd.nextInt(10) == 0) null else LocalDate.of(2026, 1 + rnd.nextInt(12), 1 + rnd.nextInt(28)), created = i.toLong())
        }
        repeat(3) { RecordSearch.search(records, "홍대 파스타") }   // 워밍업
        val t0 = System.nanoTime()
        val result = RecordSearch.search(records, "홍대 파스타")
        val ms = (System.nanoTime() - t0) / 1_000_000.0
        println("search 1000 records: ${"%.2f".format(ms)} ms, ${result.size} results")
        assertTrue("1,000개 검색이 ${ms}ms 걸렸다(목표 500ms)", ms < 500)
        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.region!!.contains("홍대") && it.menu!!.contains("파스타") })
    }
}
