package kr.biho.matjip.data

/** 홈 목록 순서(UC-01 3단계, IA.md 화면 1). 순수 함수라 자동 시험한다. 검색 중 순서는 6단계(RecordSearch). */
object RecordOrder {
    /** 방문일 빈 기록 맨 위 → 방문일 최근순 → 같으면 만든 때 최근순. */
    fun home(records: List<Record>): List<Record> = records.sortedWith(
        compareBy<Record> { it.visitDate != null }            // null(false)이 먼저
            .thenByDescending { it.visitDate }               // null끼리는 동률
            .thenByDescending { it.createdAt },
    )
}
