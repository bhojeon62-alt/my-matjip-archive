package kr.biho.matjip.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kr.biho.matjip.data.Category
import kr.biho.matjip.data.Record
import java.time.Instant
import java.time.LocalDate

/**
 * records 표(TRD.md 3장). 열 이름은 TRD 표와 같다.
 * 날짜는 글자("2026-12-20"), 시각은 1970년 기준 밀리초로 저장한다. 구조를 바꾸면 반드시 마이그레이션을 쓴다(TRD.md 6장 규칙 3).
 */
@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "photo_file") val photoFile: String,
    val restaurant: String?,
    val region: String?,
    val menu: String?,
    val category: String?,
    val recommended: Boolean,
    @ColumnInfo(name = "visit_date") val visitDate: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
) {
    fun toRecord(): Record = Record(
        id = id,
        photoFile = photoFile,
        restaurant = restaurant,
        region = region,
        menu = menu,
        category = Category.fromStored(category),
        recommended = recommended,
        visitDate = visitDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
    )

    companion object {
        fun fromRecord(r: Record): RecordEntity = RecordEntity(
            id = r.id,
            photoFile = r.photoFile,
            restaurant = r.restaurant,
            region = r.region,
            menu = r.menu,
            category = r.category?.name,
            recommended = r.recommended,
            visitDate = r.visitDate?.toString(),
            createdAt = r.createdAt.toEpochMilli(),
            updatedAt = r.updatedAt.toEpochMilli(),
        )
    }
}
