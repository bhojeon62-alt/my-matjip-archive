package kr.biho.matjip.data

/** 전에 쓴 식당(식당명 + 지역 한 쌍, 가장 최근 기록의 카테고리 포함). */
data class RestaurantSuggestion(val restaurant: String, val region: String?, val category: Category?)

/** 전에 쓴 식당·지역 목록(UC-04, TRD.md 4장). 기존 기록에서 뽑고 따로 저장하지 않는다. 순수 함수. */
object Suggestions {
    const val MAX = 10

    /** 최근에 만든 기록부터, 식당명이 빈 기록은 빼고, 같은 '식당명 + 지역' 쌍은 한 번만. [typed]가 식당명에 들어 있는 것만(대소문자 무시). */
    fun restaurants(records: List<Record>, typed: String): List<RestaurantSuggestion> {
        val q = typed.trim().lowercase()
        return records.asSequence()
            .sortedByDescending { it.createdAt }
            .filter { it.restaurant != null }
            .filter { q.isEmpty() || it.restaurant!!.lowercase().contains(q) }
            .distinctBy { it.restaurant!! to it.region }
            .map { RestaurantSuggestion(it.restaurant!!, it.region, it.category) }
            .take(MAX).toList()
    }

    /** 전에 쓴 지역: 최근 순, 빈 것 제외, 같은 이름 한 번만, [typed]가 들어 있는 것만. */
    fun regions(records: List<Record>, typed: String): List<String> {
        val q = typed.trim().lowercase()
        return records.asSequence()
            .sortedByDescending { it.createdAt }
            .mapNotNull { it.region }
            .filter { q.isEmpty() || it.lowercase().contains(q) }
            .distinct()
            .take(MAX).toList()
    }

    /** 식당을 골랐을 때(UC-04 6단계): 식당명·지역을 채우고, 카테고리는 비어 있을 때만 채운다. */
    fun applyRestaurant(input: RecordInput, s: RestaurantSuggestion): RecordInput = input.copy(
        restaurant = s.restaurant,
        region = s.region ?: input.region,
        category = input.category ?: s.category,
    )
}
