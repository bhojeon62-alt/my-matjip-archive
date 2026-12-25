package kr.biho.matjip.data.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExifDatesTest {
    @Test fun parsesExifFormat() = assertEquals(LocalDate.of(2026, 12, 20), ExifDates.parse("2026:12:20 14:03:11"))

    /** 자정 직전 사진: 시간대 변환 없이 적힌 날짜 그대로(TRD.md 3장). */
    @Test fun keepsDateAroundMidnight() {
        assertEquals(LocalDate.of(2026, 12, 20), ExifDates.parse("2026:12:20 23:59:59"))
        assertEquals(LocalDate.of(2026, 12, 21), ExifDates.parse("2026:12:21 00:00:01"))
    }

    @Test fun missingOrZeroIsNull() {
        assertNull(ExifDates.parse(null)); assertNull(ExifDates.parse("")); assertNull(ExifDates.parse("0000:00:00 00:00:00"))
    }

    @Test fun garbageIsNull() {
        assertNull(ExifDates.parse("yesterday")); assertNull(ExifDates.parse("2026-12-20")); assertNull(ExifDates.parse("2026:13:40 00:00:00"))
    }

    @Test fun dateOnlyWithoutTimeStillParses() = assertEquals(LocalDate.of(2024, 2, 29), ExifDates.parse("2024:02:29"))
}
