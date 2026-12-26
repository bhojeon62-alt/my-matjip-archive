package kr.biho.matjip.data

import java.time.Instant

/** 기존 기록에 작성 화면 입력을 적용한다(UC-11). 기록 번호·사진·만든 때는 그대로, 고친 때만 지금으로. */
object RecordEditor {
    fun inputOf(record: Record) = RecordInput(
        restaurant = record.restaurant.orEmpty(),
        region = record.region.orEmpty(),
        menu = record.menu.orEmpty(),
        category = record.category,
        recommended = record.recommended,
        visitDate = record.visitDate,
    )

    /** 공백 정리 뒤 값이 모두 같으면 null(저장하지 않고 돌아간다, 고친 때도 그대로). */
    fun apply(record: Record, input: RecordInput, now: Instant): Record? {
        val edited = record.copy(
            restaurant = TextRules.normalize(input.restaurant),
            region = TextRules.normalize(input.region),
            menu = TextRules.normalize(input.menu),
            category = input.category,
            recommended = input.recommended,
            visitDate = input.visitDate,
        )
        if (edited == record) return null
        return edited.copy(updatedAt = now)
    }
}
