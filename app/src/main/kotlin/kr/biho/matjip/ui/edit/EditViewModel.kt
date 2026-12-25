package kr.biho.matjip.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kr.biho.matjip.AppContainer
import kr.biho.matjip.data.Category
import kr.biho.matjip.data.NewRecordSaver
import kr.biho.matjip.data.RecordInput
import kr.biho.matjip.data.SaveResult
import java.io.File
import java.time.LocalDate

/** 작성 화면 상태. 회전·전화에도 남도록 SavedStateHandle에 함께 적는다(TRD.md 4장). */
data class EditUiState(
    val input: RecordInput = RecordInput(),
    val saving: Boolean = false,
    val askLeave: Boolean = false,
) {
    /** 방문일이 비었을 때 "방문일을 골라 주세요"(UC-03 예외). */
    val visitDateMissing: Boolean get() = input.visitDate == null
}

sealed interface EditEvent {
    data object Saved : EditEvent
    data object Left : EditEvent
    data object SaveFailed : EditEvent
}

class EditViewModel(
    private val handle: SavedStateHandle,
    private val container: AppContainer,
    /** 새 기록: 임시 사진 파일 경로. */
    val tempPhotoPath: String,
    takenDate: LocalDate?,
) : ViewModel() {
    val tempPhoto: File get() = File(tempPhotoPath)

    /** 사진 촬영일 그대로. 처음 값과 비교해 '바뀐 것이 있는가'를 판단한다(UC-09). */
    private val initial = RecordInput(visitDate = takenDate)

    private val _state = MutableStateFlow(EditUiState(input = restore() ?: initial))
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val saver by lazy { NewRecordSaver(container.recordDao, container.photoStore) }

    val isDirty: Boolean get() = _state.value.input != initial

    fun setRestaurant(v: String) = edit { copy(restaurant = v) }
    fun setRegion(v: String) = edit { copy(region = v) }
    fun setMenu(v: String) = edit { copy(menu = v) }
    /** 고른 것을 한 번 더 누르면 풀린다(UC-05). */
    fun toggleCategory(c: Category) = edit { copy(category = if (category == c) null else c) }
    fun toggleRecommended() = edit { copy(recommended = !recommended) }
    fun setVisitDate(d: LocalDate?) = edit { copy(visitDate = d) }

    /** UC-08. 처리 중에는 버튼이 잠겨 다시 들어오지 않는다. */
    fun save() {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            when (val r = saver.save(tempPhoto, _state.value.input)) {
                is SaveResult.Saved -> { clearSaved(); _events.send(EditEvent.Saved) }
                is SaveResult.Failed -> { _state.update { it.copy(saving = false) }; _events.send(EditEvent.SaveFailed) }
            }
        }
    }

    /** 뒤로 가기(UC-09). 저장 중이면 무시, 바뀐 것이 있으면 묻고, 없으면 바로 나간다. */
    fun onBack() {
        if (_state.value.saving) return
        if (isDirty) _state.update { it.copy(askLeave = true) } else leave()
    }
    fun stay() = _state.update { it.copy(askLeave = false) }
    fun leave() {
        container.photoStore.deleteTemp(tempPhoto)
        clearSaved()
        viewModelScope.launch { _events.send(EditEvent.Left) }
    }

    private fun edit(f: RecordInput.() -> RecordInput) {
        _state.update { it.copy(input = it.input.f()) }
        persist(_state.value.input)
    }

    // ---- SavedStateHandle ----
    private fun persist(i: RecordInput) {
        handle[K_RESTAURANT] = i.restaurant; handle[K_REGION] = i.region; handle[K_MENU] = i.menu
        handle[K_CATEGORY] = i.category?.name; handle[K_RECOMMENDED] = i.recommended; handle[K_VISIT] = i.visitDate?.toString()
        handle[K_HAS] = true
    }
    private fun restore(): RecordInput? {
        if (handle.get<Boolean>(K_HAS) != true) return null
        return RecordInput(
            restaurant = handle[K_RESTAURANT] ?: "", region = handle[K_REGION] ?: "", menu = handle[K_MENU] ?: "",
            category = Category.fromStored(handle[K_CATEGORY]), recommended = handle[K_RECOMMENDED] ?: false,
            visitDate = handle.get<String>(K_VISIT)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        )
    }
    private fun clearSaved() { listOf(K_HAS, K_RESTAURANT, K_REGION, K_MENU, K_CATEGORY, K_RECOMMENDED, K_VISIT).forEach { handle.remove<Any>(it) } }

    private companion object {
        const val K_HAS = "edit.has"; const val K_RESTAURANT = "edit.restaurant"; const val K_REGION = "edit.region"
        const val K_MENU = "edit.menu"; const val K_CATEGORY = "edit.category"; const val K_RECOMMENDED = "edit.recommended"; const val K_VISIT = "edit.visit"
    }
}
