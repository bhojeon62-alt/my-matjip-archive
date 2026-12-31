package kr.biho.matjip.ui.edit

import kr.biho.matjip.ui.common.KeyboardAwareBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material.icons.outlined.History
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import kr.biho.matjip.ui.common.PhotoPlaceholder
import kr.biho.matjip.ui.common.toShortText
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kr.biho.matjip.R
import kr.biho.matjip.data.Category
import kr.biho.matjip.ui.appViewModel
import kr.biho.matjip.ui.theme.DateStyle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * 화면 2. 기록 작성(새 기록). 수정 모드는 5단계에서 같은 화면을 재사용한다.
 * 위에서 아래로: 사진 200dp → 식당명 → 지역 → 메뉴 이름 → 카테고리 칩 → 추천 토글 → 방문일 → [저장](아래 고정).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(mode: EditMode, onFinished: () -> Unit) {
    val vm = appViewModel { c, h -> EditViewModel(h, c, mode) }
    val ui by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val msgSaveFailed = stringResource(R.string.error_save_failed)

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                EditEvent.Saved, EditEvent.Left -> onFinished()
                EditEvent.SaveFailed -> snackbar.showSnackbar(msgSaveFailed)
            }
        }
    }
    // UC-09. 키보드가 열려 있으면 키보드부터 닫는다
    KeyboardAwareBackHandler { vm.onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (vm.isEditing) R.string.edit_title_edit else R.string.edit_title_new), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = vm::onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.edit_back))
                    }
                },
            )
        },
        bottomBar = {
            // 엣지 투 엣지: bottomBar 슬롯은 내비게이션 바 여백을 주지 않는다. 키보드가 열리면 imePadding이 나머지를 더한다
            Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = vm::save,
                    enabled = !ui.saving && ui.loaded,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    if (ui.saving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.edit_saving))
                    } else Text(stringResource(R.string.edit_save))
                }
            }
        },
    ) { inner ->
        EditForm(ui = ui, vm = vm, modifier = Modifier.padding(inner))
    }

    if (ui.askLeave) {
        AlertDialog(
            onDismissRequest = vm::stay,
            title = { Text(stringResource(R.string.edit_leave_title)) },
            confirmButton = { TextButton(onClick = vm::leave) { Text(stringResource(R.string.edit_leave_leave)) } },
            dismissButton = { TextButton(onClick = vm::stay) { Text(stringResource(R.string.edit_leave_stay)) } },
            shape = MaterialTheme.shapes.extraLarge,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditForm(ui: EditUiState, vm: EditViewModel, modifier: Modifier = Modifier) {
    val input = ui.input
    var showDatePicker by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            SubcomposeAsyncImage(
                model = ui.photo,
                contentDescription = stringResource(R.string.edit_photo_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { PhotoPlaceholder() },
            )
            if (vm.isEditing) {
                // 수정 중에는 사진을 바꿀 수 없다(UC-11 2단계): 오른쪽 아래 자물쇠 배지
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(8.dp).height(24.dp).clip(CircleShape)
                        .background(Color(0xFF0E0E10).copy(alpha = 0.6f)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.edit_photo_locked), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                FieldText(input.restaurant, vm::setRestaurant, stringResource(R.string.edit_field_restaurant), enabled = !ui.saving,
                    onFocus = { vm.setFocus(if (it) EditViewModel.Field.RESTAURANT else null) })
                // 전에 쓴 식당(UC-04 2단계): 최근 순 최대 10개, '식당명 · 지역'
                SuggestionList(
                    items = ui.restaurantSuggestions,
                    label = { it.restaurant }, sub = { it.region },
                    onPick = vm::pickRestaurant,
                )
            }
            Column {
                FieldText(input.region, vm::setRegion, stringResource(R.string.edit_field_region), placeholder = stringResource(R.string.edit_field_region_hint), enabled = !ui.saving,
                    onFocus = { vm.setFocus(if (it) EditViewModel.Field.REGION else null) })
                SuggestionList(items = ui.regionSuggestions, label = { it }, sub = { null }, onPick = vm::pickRegion)
            }
            FieldText(input.menu, vm::setMenu, stringResource(R.string.edit_field_menu), placeholder = stringResource(R.string.edit_field_menu_hint), enabled = !ui.saving, imeAction = ImeAction.Done)

            Text(stringResource(R.string.edit_field_category), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { c ->
                    val selected = input.category == c
                    FilterChip(
                        selected = selected,
                        onClick = { vm.toggleCategory(c) },
                        enabled = !ui.saving,
                        label = { Text(c.label) },
                        leadingIcon = if (selected) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = input.recommended,
                    onClick = vm::toggleRecommended,
                    enabled = !ui.saving,
                    label = { Text(stringResource(R.string.edit_recommend)) },
                    leadingIcon = { Icon(if (input.recommended) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, Modifier.size(18.dp)) },
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.heightIn(min = 40.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                Text(stringResource(R.string.edit_recommend_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // 방문일: 입력칸 모양, 누르면 달력. 비었으면 앰버 안내(UC-03 예외)
            val pickLabel = stringResource(R.string.edit_visit_date_pick)
            OutlinedTextField(
                value = input.visitDate?.toShortText() ?: "",
                onValueChange = {},
                readOnly = true,
                enabled = !ui.saving,
                label = { Text(stringResource(R.string.edit_field_visit_date)) },
                textStyle = DateStyle,
                trailingIcon = {
                    if (input.visitDate != null) {
                        IconButton(onClick = { vm.setVisitDate(null) }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.edit_visit_date_clear)) }
                    } else {
                        IconButton(onClick = { showDatePicker = true }) { Icon(Icons.Rounded.CalendarMonth, contentDescription = pickLabel) }
                    }
                },
                supportingText = if (ui.visitDateMissing) ({ Text(stringResource(R.string.edit_visit_date_missing), color = MaterialTheme.colorScheme.primary) }) else null,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, focusedLabelColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = pickLabel }.clickable(enabled = !ui.saving) { showDatePicker = true },
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showDatePicker) {
        VisitDatePicker(initial = input.visitDate, onPick = { vm.setVisitDate(it); showDatePicker = false }, onCancel = { showDatePicker = false })
    }
}

/** 드롭다운(DG.md 14항): Surface High, 4dp 모서리, 그림자 8dp, 항목 48dp, 시계 아이콘 20dp + 이름 + ' · 지역'(보조색). */
@Composable
private fun <T> SuggestionList(items: List<T>, label: (T) -> String, sub: (T) -> String?, onPick: (T) -> Unit) {
    if (items.isEmpty()) return
    // 키보드가 열리면 남는 화면이 좁아 목록이 [저장] 아래로 숨는다(폰에서 확인). 목록이 생기거나 바뀔 때 화면 안으로 끌어올린다
    val bringIntoView = remember { BringIntoViewRequester() }
    // 바로 위의 입력칸(56dp + 간격)까지 포함한 아주 긴 사각형을 요청하면 입력칸 위쪽이 화면 맨 위에 오도록 스크롤된다
    val fieldPx = with(LocalDensity.current) { 64.dp.toPx() }
    LaunchedEffect(items) { bringIntoView.bringIntoView(Rect(0f, -fieldPx, 1f, 100_000f)) }
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).bringIntoViewRequester(bringIntoView),
    ) {
        Column {
            items.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(item) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(buildAnnotatedString {
                        append(label(item))
                        sub(item)?.let { withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" · $it") } }
                    }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun FieldText(value: String, onChange: (String) -> Unit, label: String, placeholder: String? = null, enabled: Boolean, imeAction: ImeAction = ImeAction.Next, onFocus: ((Boolean) -> Unit)? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, focusedLabelColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().then(if (onFocus != null) Modifier.onFocusChanged { onFocus(it.isFocused) } else Modifier),
    )
}

/** M3 달력. 시간은 고르지 않는다(UC-06). 취소하면 원래 값 그대로. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitDatePicker(initial: LocalDate?, onPick: (LocalDate) -> Unit, onCancel: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = (initial ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onCancel()
            }) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.dialog_cancel)) } },
    ) { DatePicker(state = state, showModeToggle = false) }
}
