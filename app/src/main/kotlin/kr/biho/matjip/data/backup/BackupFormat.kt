package kr.biho.matjip.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kr.biho.matjip.data.Category
import kr.biho.matjip.data.Record
import java.time.Instant
import java.time.LocalDate

/**
 * 백업 zip 안의 파일 형식(TRD.md 4장 '백업 내보내기').
 *   manifest.json  형식 버전, 만든 시각, 기록 수
 *   records.json   기록 전체(사진 없는 기록은 photoFile = null)
 *   photos/        사진
 * 형식을 바꾸면 FORMAT_VERSION을 올리고, 옛 버전을 지금 형식으로 바꿔 읽는 코드를 BackupReader에 넣는다.
 */
object BackupFormat {
    const val FORMAT_VERSION = 1
    const val MANIFEST = "manifest.json"
    const val RECORDS = "records.json"
    const val PHOTOS_DIR = "photos/"

    val json: Json = Json { ignoreUnknownKeys = true; prettyPrint = false; encodeDefaults = true }

    /** `맛집백업_2026-12-26.zip` */
    fun fileName(date: LocalDate): String = "맛집백업_$date.zip"
}

@Serializable
data class BackupManifest(
    val formatVersion: Int,
    val createdAt: Long,          // 1970년 기준 밀리초
    val recordCount: Int,
)

@Serializable
data class BackupRecord(
    val id: String,
    val photoFile: String?,       // null = 사진 없음(UC-15 5단계)
    val restaurant: String? = null,
    val region: String? = null,
    val menu: String? = null,
    val category: String? = null,
    val recommended: Boolean = false,
    val visitDate: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    companion object {
        fun from(r: Record, photoExists: Boolean) = BackupRecord(
            id = r.id, photoFile = if (photoExists) r.photoFile else null,
            restaurant = r.restaurant, region = r.region, menu = r.menu, category = r.category?.name,
            recommended = r.recommended, visitDate = r.visitDate?.toString(),
            createdAt = r.createdAt.toEpochMilli(), updatedAt = r.updatedAt.toEpochMilli(),
        )
    }

    /** 사진이 없던 기록도 폰에서는 `기록번호.jpg`를 가리키게 두고, 파일만 없다(자리표시로 보인다). */
    fun toRecord(photoNameFor: (String) -> String): Record = Record(
        id = id, photoFile = photoFile ?: photoNameFor(id),
        restaurant = restaurant, region = region, menu = menu, category = Category.fromStored(category),
        recommended = recommended, visitDate = visitDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        createdAt = Instant.ofEpochMilli(createdAt), updatedAt = Instant.ofEpochMilli(updatedAt),
    )
}
