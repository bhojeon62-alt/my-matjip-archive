package kr.biho.matjip.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kr.biho.matjip.AppContainer
import kr.biho.matjip.data.Record
import kr.biho.matjip.data.db.RecordEntity
import java.io.File
import java.time.Instant

/** 상세 화면에서 읽는 기록. Missing은 기록이 지워졌거나 찾을 수 없음(UC-10 예외: 홈으로). */
sealed interface DetailRecord {
    data object Loading : DetailRecord
    data object Missing : DetailRecord
    data class Loaded(val record: Record, val photoFile: File, val photoExists: Boolean) : DetailRecord
}

data class DetailUiState(val busy: Boolean = false, val askDelete: Boolean = false)

sealed interface DetailEvent {
    data object Deleted : DetailEvent
    data object SaveFailed : DetailEvent
    data object DeleteFailed : DetailEvent
}

class DetailViewModel(private val container: AppContainer, val recordId: String) : ViewModel() {
    val record: StateFlow<DetailRecord> = container.recordDao.observeById(recordId)
        .map { row ->
            if (row == null) DetailRecord.Missing
            else {
                val r = row.toRecord(); val f = container.photoStore.photoFile(r.photoFile)
                DetailRecord.Loaded(r, f, f.exists())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailRecord.Loading)

    private val _ui = MutableStateFlow(DetailUiState())
    val ui: StateFlow<DetailUiState> = _ui.asStateFlow()

    private val _events = Channel<DetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** UC-07 B: 수정 화면 없이 즉시 뒤집어 저장, 고친 때 갱신. 처리 중엔 잠금. 실패하면 DB 값이 그대로라 화면도 되돌아간다. */
    fun toggleRecommended() {
        val current = (record.value as? DetailRecord.Loaded)?.record ?: return
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                container.recordDao.update(RecordEntity.fromRecord(current.copy(recommended = !current.recommended, updatedAt = Instant.now())))
            } catch (e: Exception) {
                _events.send(DetailEvent.SaveFailed)
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }

    fun askDelete() { if (!_ui.value.busy) _ui.update { it.copy(askDelete = true) } }
    fun cancelDelete() = _ui.update { it.copy(askDelete = false) }

    /** UC-12 4~7단계: 잠금 → 기록 먼저 → 사진 나중 → 홈. 사진 삭제 실패는 UC-18이 치운다. */
    fun confirmDelete() {
        val current = (record.value as? DetailRecord.Loaded)?.record ?: return
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true, askDelete = false) }
        viewModelScope.launch {
            try {
                container.recordDao.deleteById(current.id)
            } catch (e: Exception) {
                _ui.update { it.copy(busy = false) }
                _events.send(DetailEvent.DeleteFailed); return@launch
            }
            container.photoStore.delete(current.photoFile)
            _events.send(DetailEvent.Deleted)
        }
    }
}
