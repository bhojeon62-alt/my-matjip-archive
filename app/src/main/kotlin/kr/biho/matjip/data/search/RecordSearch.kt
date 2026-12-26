package kr.biho.matjip.data.search

import kr.biho.matjip.data.Record

/** 검색 규칙(UC-02 2~3단계, TRD.md 4장 '검색'·'정렬'). 순수 함수라 화면 없이 시험한다. */
object RecordSearch {
    const val INCOMPLETE_WORD = "미입력"

    /** 앞뒤 공백 제거, 띄어쓰기로 분리, 영어 소문자화. 공백뿐이면 빈 목록(검색 아님). */
    fun words(query: String): List<String> = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.lowercase() }

    fun isSearching(query: String): Boolean = words(query).isNotEmpty()

    /** 모든 단어가 식당명·지역·메뉴·카테고리 중 한 칸에라도(부분 일치) 들어 있어야 한다. '미입력'은 빈 칸이 있는 기록에 맞는다. */
    fun matches(record: Record, words: List<String>): Boolean {
        if (words.isEmpty()) return true
        val fields = listOfNotNull(record.restaurant, record.region, record.menu, record.category?.label).map { it.lowercase() }
        return words.all { w ->
            (w == INCOMPLETE_WORD && record.isIncomplete) || fields.any { it.contains(w) }
        }
    }

    /** 검색 결과 순서: 추천 먼저 → 방문일 최근순(빈 것은 각 묶음 맨 뒤) → 만든 때 최근순. */
    fun order(results: List<Record>): List<Record> = results.sortedWith(
        compareByDescending<Record> { it.recommended }
            .thenBy { it.visitDate == null }                 // 빈 방문일은 뒤로
            .thenByDescending { it.visitDate }
            .thenByDescending { it.createdAt },
    )

    /** 검색어가 비어 있으면 그대로 돌려준다(호출자가 평소 순서로). */
    fun search(records: List<Record>, query: String): List<Record> {
        val w = words(query)
        if (w.isEmpty()) return records
        return order(records.filter { matches(it, w) })
    }
}
