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
import kr.biho.matjip.data.Record
import kr.biho.matjip.data.RecordEditor
import kr.biho.matjip.data.RecordInput
import kr.biho.matjip.data.SaveResult
import kr.biho.matjip.data.RestaurantSuggestion
import kr.biho.matjip.data.Suggestions
import kr.biho.matjip.data.db.RecordEntity
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** 새 기록(임시 사진) 또는 기존 기록 수정(UC-11, 사진 잠금). */
sealed interface EditMode {
    data class New(val tempPhotoPath: String, val takenDate: LocalDate?) : EditMode
    data class Existing(val recordId: String) : EditMode
}

/** 작성 화면 상태. 회전·전화에도 남도록 SavedStateHandle에 함께 적는다(TRD.md 4장). */
data class EditUiState(
    val input: RecordInput = RecordInput(),
    val photo: File? = null,          // 보여 줄 사진(새 기록: 임시 파일, 수정: 저장된 사진)
    val loaded: Boolean = false,
    val saving: Boolean = false,
    val askLeave: Boolean = false,
    val restaurantSuggestions: List<RestaurantSuggestion> = emptyList(),   // 식당명 칸에 포커스가 있을 때만 채운다
    val regionSuggestions: List<String> = emptyList(),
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
    val mode: EditMode,
) : ViewModel() {
    val isEditing: Boolean get() = mode is EditMode.Existing

    /** 처음 값. 이것과 다르면 '바뀐 것이 있다'(UC-09, UC-11). */
    private var initial: RecordInput = RecordInput()
    private var original: Record? = null

    private val _state = MutableStateFlow(EditUiState())
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val saver by lazy { NewRecordSaver(container.recordDao, container.photoStore) }

    /** 전에 쓴 식당·지역의 출처. 화면을 열 때 한 번 읽는다(TRD.md 4장: 따로 저장하지 않는다). */
    private var allRecords: List<Record> = emptyList()
    private var focus: Field? = null
    enum class Field { RESTAURANT, REGION }

    init {
        viewModelScope.launch {
            allRecords = runCatching { container.recordDao.getAll().map { it.toRecord() } }.getOrDefault(emptyList())
            refreshSuggestions()
        }
        when (mode) {
            is EditMode.New -> {
                initial = RecordInput(visitDate = mode.takenDate)
                _state.update { it.copy(input = restore() ?: initial, photo = File(mode.tempPhotoPath), loaded = true) }
            }
            is EditMode.Existing -> viewModelScope.launch {
                val row = container.recordDao.getById(mode.recordId)
                if (row == null) { _events.send(EditEvent.Left); return@launch }   // 기록이 사라짐(UC-10 예외)
                val rec = row.toRecord()
                original = rec
                initial = RecordEditor.inputOf(rec)
                _state.update { it.copy(input = restore() ?: initial, photo = container.photoStore.photoFile(rec.photoFile), loaded = true) }
            }
        }
    }

    val isDirty: Boolean get() = _state.value.input != initial

    fun setRestaurant(v: String) = edit { copy(restaurant = v) }
    fun setRegion(v: String) = edit { copy(region = v) }

    /** 어느 칸에 포커스가 있는지(UC-04 1·7단계). 목록은 그 칸 아래에만 보인다. */
    fun setFocus(field: Field?) { focus = field; refreshSuggestions() }
    fun pickRestaurant(s: RestaurantSuggestion) { edit { Suggestions.applyRestaurant(this, s) }; setFocus(null) }
    fun pickRegion(region: String) { edit { copy(region = region) }; setFocus(null) }

    private fun refreshSuggestions() {
        val i = _state.value.input
        _state.update {
            it.copy(
                restaurantSuggestions = if (focus == Field.RESTAURANT) Suggestions.restaurants(allRecords, i.restaurant) else emptyList(),
                regionSuggestions = if (focus == Field.REGION) Suggestions.regions(allRecords, i.region) else emptyList(),
            )
        }
    }
    fun setMenu(v: String) = edit { copy(menu = v) }
    /** 고른 것을 한 번 더 누르면 풀린다(UC-05). */
    fun toggleCategory(c: Category) = edit { copy(category = if (category == c) null else c) }
    fun toggleRecommended() = edit { copy(recommended = !recommended) }
    fun setVisitDate(d: LocalDate?) = edit { copy(visitDate = d) }

    /** UC-08(새 기록) / UC-11(수정). 처리 중에는 버튼이 잠겨 다시 들어오지 않는다. */
    fun save() {
        val s = _state.value
        if (s.saving || !s.loaded) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            when (val m = mode) {
                is EditMode.New -> when (saver.save(File(m.tempPhotoPath), s.input)) {
                    is SaveResult.Saved -> { clearSaved(); _events.send(EditEvent.Saved) }
                    is SaveResult.Failed -> { _state.update { it.copy(saving = false) }; _events.send(EditEvent.SaveFailed) }
                }
                is EditMode.Existing -> {
                    val before = original ?: return@launch
                    val after = RecordEditor.apply(before, s.input, Instant.now())
                    if (after == null) { clearSaved(); _events.send(EditEvent.Saved); return@launch }   // 바뀐 것 없음: 저장 안 함
                    try {
                        container.recordDao.update(RecordEntity.fromRecord(after))
                        clearSaved(); _events.send(EditEvent.Saved)
                    } catch (e: Exception) {
                        _state.update { it.copy(saving = false) }; _events.send(EditEvent.SaveFailed)
                    }
                }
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
        (mode as? EditMode.New)?.let { container.photoStore.deleteTemp(File(it.tempPhotoPath)) }
        clearSaved()
        viewModelScope.launch { _events.send(EditEvent.Left) }
    }

    private fun edit(f: RecordInput.() -> RecordInput) {
        _state.update { it.copy(input = it.input.f()) }
        persist(_state.value.input)
        refreshSuggestions()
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
