package kr.biho.matjip.data

import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.db.RecordEntity
import kr.biho.matjip.data.photo.PhotoSaver
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** 작성 화면의 입력값. 글자는 아직 공백 정리 전이다. */
data class RecordInput(
    val restaurant: String = "",
    val region: String = "",
    val menu: String = "",
    val category: Category? = null,
    val recommended: Boolean = false,
    val visitDate: LocalDate? = null,
)

sealed interface SaveResult {
    data class Saved(val record: Record) : SaveResult
    /** 사진 저장 또는 기록 저장 실패. 화면은 "저장하지 못했어요…"를 보여 주고 입력을 그대로 둔다. */
    data class Failed(val cause: Throwable) : SaveResult
}

/**
 * 새 기록 저장(UC-08 4~6단계, TRD.md 4장 '사진을 골라 저장하기').
 * 순서: 기록 번호 → 사진 줄여 저장 → 기록 저장 → 임시 사진 삭제.
 * 기록 저장에 실패하면 방금 만든 사진을 지워 사진만 남는 반쪽 상태를 만들지 않는다.
 */
class NewRecordSaver(
    private val dao: RecordDao,
    private val photos: PhotoSaver,
    private val now: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun save(tempPhoto: File, input: RecordInput): SaveResult {
        val id = newId()
        val photoName = photos.fileNameFor(id)
        try {
            photos.saveResized(tempPhoto, id)
        } catch (e: Exception) {
            photos.delete(photoName)
            return SaveResult.Failed(e)
        }
        val record = buildRecord(id, photoName, input, now())
        try {
            dao.insert(RecordEntity.fromRecord(record))
        } catch (e: Exception) {
            photos.delete(photoName)
            return SaveResult.Failed(e)
        }
        runCatching { tempPhoto.delete() }   // 실패해도 UC-18이 치운다
        return SaveResult.Saved(record)
    }

    companion object {
        /** 공백 정리(TextRules)와 시각 채우기. 순수 함수라 따로 시험한다. */
        fun buildRecord(id: String, photoName: String, input: RecordInput, at: Instant): Record = Record(
            id = id,
            photoFile = photoName,
            restaurant = TextRules.normalize(input.restaurant),
            region = TextRules.normalize(input.region),
            menu = TextRules.normalize(input.menu),
            category = input.category,
            recommended = input.recommended,
            visitDate = input.visitDate,
            createdAt = at,
            updatedAt = at,
        )
    }
}
