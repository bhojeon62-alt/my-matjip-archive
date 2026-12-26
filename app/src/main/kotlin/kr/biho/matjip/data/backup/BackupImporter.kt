package kr.biho.matjip.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.db.RecordEntity
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext

data class ImportResult(val added: Int, val skipped: Int, val stoppedByStorage: Boolean = false)

/**
 * 검사를 모두 통과한 백업을 병합한다(UC-16 7단계). 기존 기록은 어떤 경우에도 바꾸지 않는다.
 * 기록 번호가 이미 있으면 건너뛰고, 없으면 사진을 먼저 복사한 뒤 기록을 넣는다. 반쪽(사진만/기록만)은 남기지 않는다.
 */
class BackupImporter(
    private val dao: RecordDao,
    private val photosDir: File,
    private val photoNameFor: (String) -> String,
) {
    suspend fun import(backup: ValidatedBackup, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): ImportResult = withContext(Dispatchers.IO) {
        photosDir.mkdirs()
        var added = 0; var skipped = 0
        backup.records.forEachIndexed { i, br ->
            coroutineContext.ensureActive()
            if (dao.getById(br.id) != null) { skipped++; onProgress(i + 1, backup.records.size); return@forEachIndexed }
            val record = br.toRecord(photoNameFor)
            val target = File(photosDir, record.photoFile)
            val source = backup.photoFile(br)
            try {
                if (source != null) copyAtomically(source, target)
            } catch (e: IOException) {
                runCatching { target.delete() }
                return@withContext ImportResult(added, skipped, stoppedByStorage = true)
            }
            try {
                dao.insert(RecordEntity.fromRecord(record))
            } catch (e: Exception) {
                if (source != null) runCatching { target.delete() }
                return@withContext ImportResult(added, skipped, stoppedByStorage = true)
            }
            added++
            onProgress(i + 1, backup.records.size)
        }
        ImportResult(added, skipped)
    }

    private fun copyAtomically(source: File, target: File) {
        val part = File(target.parentFile, target.name + ".part")
        try {
            source.inputStream().use { i -> part.outputStream().use { o -> i.copyTo(o) } }
            if (!part.renameTo(target)) throw IOException("rename failed: ${target.name}")
        } finally { runCatching { part.delete() } }
    }
}
