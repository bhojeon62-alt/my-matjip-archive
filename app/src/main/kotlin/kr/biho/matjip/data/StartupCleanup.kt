package kr.biho.matjip.data

import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.photo.PhotoStore

/** 앱을 켤 때 정리(UC-18). 홈을 그리는 것을 막지 않도록 뒤에서 돈다. */
object StartupCleanup {
    /** 순수 규칙: photos 폴더 파일 중 어떤 기록도 가리키지 않는 것. 쓰다 만 ".part" 파일도 치운다. */
    fun orphanPhotoFiles(photoFilesAtStart: List<String>, recordPhotoFiles: Collection<String>): List<String> {
        val owned = recordPhotoFiles.toHashSet()
        return photoFilesAtStart.filter { it !in owned }
    }

    suspend fun run(photoStore: PhotoStore, dao: RecordDao) {
        runCatching { photoStore.clearTemp() }
        val atStart = runCatching { photoStore.listPhotoFiles() }.getOrDefault(emptyList())   // 시작 시점 목록만 대상
        if (atStart.isEmpty()) return
        val owned = runCatching { dao.getAllPhotoFiles() }.getOrNull() ?: return   // DB를 못 읽으면 아무것도 지우지 않는다
        for (name in orphanPhotoFiles(atStart, owned)) {
            photoStore.delete(name)   // 실패하면 다음에 켤 때 다시
        }
    }
}
