package kr.biho.matjip.data

import java.time.Instant
import java.time.LocalDate

/**
 * 기록 하나(TRD.md 3장). 화면·검색·정렬·백업은 이 모델을 쓰고, DB 저장 형태는 db/RecordEntity가 맡는다.
 * 글자 칸은 저장 전에 [TextRules.normalize]를 거쳐 앞뒤 공백이 없고 빈칸은 null이다.
 */
data class Record(
    val id: String,
    /** photos/ 폴더 안의 파일 이름("기록번호.jpg"). 파일이 없을 수 있다(UC-18 예외). */
    val photoFile: String,
    val restaurant: String?,
    val region: String?,
    val menu: String?,
    val category: Category?,
    val recommended: Boolean,
    val visitDate: LocalDate?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    /** 다섯 칸(식당명, 지역, 메뉴, 카테고리, 방문일) 중 하나라도 비면 '미입력'. */
    val isIncomplete: Boolean
        get() = restaurant == null || region == null || menu == null || category == null || visitDate == null
}
