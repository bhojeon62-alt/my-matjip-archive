package kr.biho.matjip.data.backup

import kr.biho.matjip.data.Record
import java.time.Instant

/** 홈의 "백업할 때가 됐어요"(UC-17). 마지막 백업 뒤에 만든 기록이 20개 이상이면 보여 준다. 백업한 적이 없으면 전체 수. */
object BackupReminder {
    const val THRESHOLD = 20
    fun newSinceBackup(records: List<Record>, lastBackupAt: Instant?): Int =
        if (lastBackupAt == null) records.size else records.count { it.createdAt.isAfter(lastBackupAt) }
    fun shouldRemind(records: List<Record>, lastBackupAt: Instant?): Boolean = newSinceBackup(records, lastBackupAt) >= THRESHOLD
}
