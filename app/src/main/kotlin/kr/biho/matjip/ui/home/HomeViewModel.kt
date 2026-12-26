package kr.biho.matjip.ui.home

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kr.biho.matjip.AppContainer
import kr.biho.matjip.data.Record
import kr.biho.matjip.data.RecordOrder
import kr.biho.matjip.data.backup.BackupReminder
import kr.biho.matjip.data.search.RecordSearch
import java.io.File
import java.time.LocalDate

sealed interface HomeEvent {
    data class OpenNewRecord(val tempPhoto: File, val takenDate: LocalDate?) : HomeEvent
    data object PhotoUnreadable : HomeEvent
    data object PhotoCopyFailed : HomeEvent
}

/** 홈에 보여 줄 것. null은 아직 읽는 중. */
data class HomeList(
    val all: List<Record>,          // 전체 기록(평소 순서)
    val shown: List<Record>,        // 검색 중이면 결과, 아니면 all
    val searching: Boolean,
    val newSinceBackup: Int,      // 마지막 백업 뒤 만든 기록 수(UC-17)
) {
    val remindBackup: Boolean get() = newSinceBackup >= BackupReminder.THRESHOLD
}

class HomeViewModel(private val container: AppContainer, private val handle: SavedStateHandle) : ViewModel() {
    /** 검색어. 상세를 봤다 돌아오거나 회전해도 남는다(UC-02 5단계). */
    val query: StateFlow<String> = handle.getStateFlow(K_QUERY, "")

    private val all = container.recordDao.observeAll().map { rows -> RecordOrder.home(rows.map { it.toRecord() }) }

    /** 글자가 바뀔 때마다 다시 계산한다. conflate로 빠르게 칠 때는 마지막 입력만 그린다(UC-02 예외). */
    val list: StateFlow<HomeList?> = combine(all, query, container.settings.lastBackupAt) { records, q, lastBackup ->
        val searching = RecordSearch.isSearching(q)
        HomeList(
            all = records, shown = if (searching) RecordSearch.search(records, q) else records, searching = searching,
            newSinceBackup = BackupReminder.newSinceBackup(records, lastBackup),
        )
    }.conflate().flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(q: String) { handle[K_QUERY] = q }
    fun clearQuery() = setQuery("")

    fun photoFile(record: Record): File = container.photoStore.photoFile(record.photoFile)

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** 사진 선택 창에서 사진 1장을 받았을 때(UC-03 4~6단계). 취소(uri == null)면 아무것도 하지 않는다. */
    fun onPhotoPicked(resolver: ContentResolver, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val store = container.photoStore
            val temp = try {
                store.copyToTemp(resolver, uri)
            } catch (e: Exception) {
                _events.send(HomeEvent.PhotoCopyFailed); return@launch
            }
            if (!store.isDecodable(temp)) {
                store.deleteTemp(temp)
                _events.send(HomeEvent.PhotoUnreadable); return@launch
            }
            val taken = store.readTakenDate(temp)
            _events.send(HomeEvent.OpenNewRecord(temp, taken))
        }
    }

    private companion object { const val K_QUERY = "home.query" }
}
