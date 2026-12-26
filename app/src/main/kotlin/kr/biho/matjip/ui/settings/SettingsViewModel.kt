package kr.biho.matjip.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kr.biho.matjip.AppContainer
import kr.biho.matjip.data.backup.BackupOutcome
import kr.biho.matjip.data.backup.BackupState
import java.time.Instant

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val lastBackupAt: StateFlow<Instant?> = container.settings.lastBackupAt.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val recordCount: StateFlow<Int> = container.recordDao.observeAll().map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val backupState: StateFlow<BackupState> = container.backupProgress.state
    val outcome: StateFlow<BackupOutcome?> = container.backupProgress.outcome
    fun consumeOutcome() = container.backupProgress.consumeOutcome()
}
