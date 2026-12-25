package kr.biho.matjip.data.photo

import java.time.LocalDate

/**
 * 촬영일 읽기 규칙(TRD.md 3장): 사진에 적힌 날짜 글자("2026:12:20 23:50:00")를 그대로 날짜로 쓴다.
 * 시간대 변환을 하지 않으므로 자정 무렵 사진의 날짜가 하루 어긋나지 않는다.
 */
object ExifDates {
    private val pattern = Regex("""^(\d{4}):(\d{2}):(\d{2})""")

    fun parse(exifDateTime: String?): LocalDate? {
        val m = pattern.find(exifDateTime?.trim() ?: return null) ?: return null
        val (y, mo, d) = m.destructured
        val year = y.toInt()
        val month = mo.toInt()
        val day = d.toInt()
        if (year == 0 || month == 0 || day == 0) return null   // "0000:00:00 00:00:00"은 '없음'
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }
}
