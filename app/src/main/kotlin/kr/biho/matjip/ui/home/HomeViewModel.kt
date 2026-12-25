package kr.biho.matjip.ui.home

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kr.biho.matjip.AppContainer
import java.io.File
import java.time.LocalDate

sealed interface HomeEvent {
    data class OpenNewRecord(val tempPhoto: File, val takenDate: LocalDate?) : HomeEvent
    data object PhotoUnreadable : HomeEvent
    data object PhotoCopyFailed : HomeEvent
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    /** 4단계 임시: 기록 수만 본다. 격자 목록은 5단계. */
    val recordCount: StateFlow<Int?> = container.recordDao.observeAll().map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
}
