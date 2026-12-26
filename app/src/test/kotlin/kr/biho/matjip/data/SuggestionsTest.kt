package kr.biho.matjip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class SuggestionsTest {
    private fun rec(id: String, restaurant: String?, region: String?, category: Category?, created: Long) =
        Record(id, "$id.jpg", restaurant, region, null, category, false, null, Instant.ofEpochMilli(created), Instant.ofEpochMilli(created))

    private val records = listOf(
        rec("1", "오스테리아 길", "홍대", Category.WESTERN, 10),
        rec("2", "오스테리아 길", "홍대", Category.WESTERN, 20),      // 같은 쌍 → 한 번만
        rec("3", "오스테리아 길", "성수", null, 30),                  // 같은 이름 다른 지역 → 따로
        rec("4", null, "합정", Category.JAPANESE, 40),                 // 식당명 빈 기록 → 식당 목록에서 제외, 지역은 포함
        rec("5", "멘야 하나", null, Category.JAPANESE, 50),           // 지역 빈 기록 → 지역 목록에서 제외
        rec("6", "Pasta Bar", "연남", Category.WESTERN, 60),
    )

    @Test fun restaurants_recentFirst_distinctPair_skipsEmpty() {
        val r = Suggestions.restaurants(records, "")
        assertEquals(listOf("Pasta Bar" to "연남", "멘야 하나" to null, "오스테리아 길" to "성수", "오스테리아 길" to "홍대"), r.map { it.restaurant to it.region })
    }
    @Test fun restaurants_filterByTypedIgnoringCase() {
        assertEquals(listOf("Pasta Bar"), Suggestions.restaurants(records, "pasta").map { it.restaurant })
        assertEquals(2, Suggestions.restaurants(records, "오스").size)
        assertEquals(0, Suggestions.restaurants(records, "없는집").size)
    }
    @Test fun restaurants_categoryIsFromMostRecentRecordOfThatPair() {
        val s = Suggestions.restaurants(records, "오스").first { it.region == "홍대" }
        assertEquals(Category.WESTERN, s.category)
    }
    @Test fun regions_recentFirst_distinct_skipsEmpty() = assertEquals(listOf("연남", "합정", "성수", "홍대"), Suggestions.regions(records, ""))
    @Test fun maxTen() {
        val many = (1..30).map { rec("$it", "식당$it", "지역$it", null, it.toLong()) }
        assertEquals(10, Suggestions.restaurants(many, "").size); assertEquals(10, Suggestions.regions(many, "").size)
    }
    @Test fun applyRestaurant_fillsRegion_categoryOnlyWhenEmpty() {
        val s = RestaurantSuggestion("오스테리아 길", "홍대", Category.WESTERN)
        val a = Suggestions.applyRestaurant(RecordInput(region = "합정", category = null), s)
        assertEquals("오스테리아 길", a.restaurant); assertEquals("홍대", a.region); assertEquals(Category.WESTERN, a.category)
        val b = Suggestions.applyRestaurant(RecordInput(category = Category.KOREAN), s)
        assertEquals("이미 고른 카테고리는 건드리지 않는다", Category.KOREAN, b.category)
        val c = Suggestions.applyRestaurant(RecordInput(region = "합정"), RestaurantSuggestion("멘야 하나", null, null))
        assertEquals("고른 식당에 지역이 없으면 기존 지역을 둔다", "합정", c.region); assertNull(c.category)
    }
}
