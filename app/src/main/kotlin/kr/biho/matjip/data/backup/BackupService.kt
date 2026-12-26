package kr.biho.matjip.data.backup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kr.biho.matjip.MatjipApplication
import kr.biho.matjip.R
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID

/**
 * 백업 내보내기·불러오기를 화면 밖에서도 끝까지 돌리는 포그라운드 서비스(TRD.md 4장, 종류 dataSync).
 * 알림 권한이 없으면 알림만 안 뜨고 작업은 진행된다(UC-15 예외).
 */
class BackupService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as MatjipApplication
        val progress = app.container.backupProgress
        val uri = intent?.data
        val action = intent?.action
        if (uri == null || action == null || progress.isBusy) { stopSelf(startId); return START_NOT_STICKY }

        startAsForeground(getString(R.string.notif_backup_title))
        scope.launch {
            try {
                when (action) {
                    ACTION_EXPORT -> export(uri, progress)
                    ACTION_IMPORT -> import(uri, progress)
                }
            } finally {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    /** UC-15 4~7단계: 목록 고정 → zip 쓰기 → 다시 열어 검증 → 마지막 백업 시각 갱신. 실패하면 만들다 만 파일 삭제. */
    private suspend fun export(uri: Uri, progress: BackupProgress) {
        val c = (application as MatjipApplication).container
        val records = c.recordDao.getAll().map { it.toRecord() }
        progress.set(BackupState.Exporting(0, records.size))
        val now = Instant.now()
        val summary = try {
            val out = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("cannot open $uri")
            val s = out.use { BackupWriter.write(it, records, { r -> c.photoStore.photoFile(r.photoFile) }, now) { done, total ->
                progress.set(BackupState.Exporting(done, total)); notify(getString(R.string.settings_export_progress, total, done))
            } }
            val ok = BackupWriter.verify({ contentResolver.openInputStream(uri) ?: throw IOException("cannot reopen $uri") }, s)
            if (!ok) throw IOException("verify failed")
            s
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(contentResolver, uri) }
            progress.finish(BackupOutcome.ExportFailed); return
        }
        c.settings.setLastBackupAt(now)
        progress.finish(BackupOutcome.Exported(summary))
    }

    /** UC-16 4~9단계: 임시 폴더에 풀기 → 검사 → 병합 → 마지막 백업 시각 채우기 → 임시 폴더 비우기. */
    private suspend fun import(uri: Uri, progress: BackupProgress) {
        val c = (application as MatjipApplication).container
        progress.set(BackupState.Importing(0, 0))
        val dir = File(c.photoStore.tempDir, "import-${UUID.randomUUID()}")
        try {
            val validated = try {
                val input = contentResolver.openInputStream(uri) ?: throw IOException("cannot open $uri")
                input.use { BackupReader.extract(it, dir) }
                BackupReader.validate(dir) { f -> BackupReader.looksLikeJpeg(f) && c.photoStore.isDecodableBlocking(f) }
            } catch (e: BackupError) {
                progress.finish(BackupOutcome.ImportFailed(e)); return
            } catch (e: IOException) {
                progress.finish(BackupOutcome.ImportStorageFull); return
            }
            progress.set(BackupState.Importing(0, validated.records.size))
            val importer = BackupImporter(c.recordDao, c.photoStore.photosDir, c.photoStore::fileNameFor)
            val result = importer.import(validated) { done, total ->
                progress.set(BackupState.Importing(done, total)); notify(getString(R.string.settings_import_progress, total, done))
            }
            if (result.stoppedByStorage) { progress.finish(BackupOutcome.ImportStorageFull); return }
            if (c.settings.getLastBackupAt() == null) c.settings.setLastBackupAt(Instant.ofEpochMilli(validated.manifest.createdAt))
            progress.finish(BackupOutcome.Imported(result))
        } finally {
            runCatching { dir.deleteRecursively() }
        }
    }

    // ---- 알림 ----
    private fun startAsForeground(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.notif_channel_backup), NotificationManager.IMPORTANCE_LOW))
        val n = build(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(NOTIF_ID, n)
    }
    private fun notify(text: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, build(text))
    }
    private fun build(text: String): Notification = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setContentTitle(getString(R.string.notif_backup_title))
        .setContentText(text)
        .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
        .build()

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    companion object {
        const val ACTION_EXPORT = "kr.biho.matjip.backup.EXPORT"
        const val ACTION_IMPORT = "kr.biho.matjip.backup.IMPORT"
        private const val CHANNEL = "backup"
        private const val NOTIF_ID = 1

        fun start(context: Context, action: String, uri: Uri) {
            val i = Intent(context, BackupService::class.java).setAction(action).setData(uri)
            ContextCompat.startForegroundService(context, i)
        }
    }
}
