package kr.biho.matjip.data.backup

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 백업 작업 상태. 서비스가 바꾸고 설정 화면이 본다. 끝난 결과는 화면이 한 번 보여 준 뒤 지운다. */
sealed interface BackupState {
    data object Idle : BackupState
    data class Exporting(val done: Int, val total: Int) : BackupState
    data class Importing(val done: Int, val total: Int) : BackupState
}

sealed interface BackupOutcome {
    data class Exported(val summary: BackupSummary) : BackupOutcome
    data object ExportFailed : BackupOutcome
    data class Imported(val result: ImportResult) : BackupOutcome
    data class ImportFailed(val error: BackupError) : BackupOutcome
    data object ImportStorageFull : BackupOutcome
}

class BackupProgress {
    private val _state = MutableStateFlow<BackupState>(BackupState.Idle)
    val state: StateFlow<BackupState> = _state.asStateFlow()
    private val _outcome = MutableStateFlow<BackupOutcome?>(null)
    val outcome: StateFlow<BackupOutcome?> = _outcome.asStateFlow()

    val isBusy: Boolean get() = _state.value !is BackupState.Idle
    fun set(state: BackupState) = _state.update { state }
    fun finish(outcome: BackupOutcome) { _state.update { BackupState.Idle }; _outcome.update { outcome } }
    fun consumeOutcome() = _outcome.update { null }
}
