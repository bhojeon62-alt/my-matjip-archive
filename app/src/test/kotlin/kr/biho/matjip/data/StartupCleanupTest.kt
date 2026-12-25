package kr.biho.matjip.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StartupCleanupTest {
    @Test fun deletesOnlyFilesNoRecordOwns() {
        val files = listOf("a.jpg", "b.jpg", "c.jpg", "d.jpg.part")
        val owned = setOf("a.jpg", "c.jpg")
        assertEquals(listOf("b.jpg", "d.jpg.part"), StartupCleanup.orphanPhotoFiles(files, owned))
    }

    @Test fun recordWithoutFileIsNotTouched() {
        // 기록은 있는데 파일이 없는 경우: 지울 파일이 없을 뿐, 기록을 지우지 않는다(UC-18 예외)
        assertEquals(emptyList<String>(), StartupCleanup.orphanPhotoFiles(emptyList(), setOf("ghost.jpg")))
    }

    @Test fun fileCreatedAfterSnapshotIsNotInScope() {
        // 정리는 시작 시점 목록만 대상으로 한다: 나중에 생긴 new.jpg는 목록에 없으므로 안전하다
        val snapshot = listOf("old.jpg")
        assertEquals(listOf("old.jpg"), StartupCleanup.orphanPhotoFiles(snapshot, emptySet()))
    }
}
