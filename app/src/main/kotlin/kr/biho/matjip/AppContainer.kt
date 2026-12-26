package kr.biho.matjip

import android.content.Context
import kr.biho.matjip.data.backup.BackupProgress
import kr.biho.matjip.data.db.AppDatabase
import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.photo.PhotoStore
import kr.biho.matjip.data.settings.SettingsStore

/** 앱에서 하나씩만 있는 객체들. 화면은 이 컨테이너에서 꺼내 쓴다. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val recordDao: RecordDao get() = database.recordDao()
    val photoStore: PhotoStore by lazy { PhotoStore(appContext.filesDir) }
    val settings: SettingsStore by lazy { SettingsStore(appContext) }
    val backupProgress: BackupProgress by lazy { BackupProgress() }
}
