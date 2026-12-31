package kr.biho.matjip.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kr.biho.matjip.ui.common.KeyboardAwareBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import kr.biho.matjip.R
import kr.biho.matjip.data.Record
import kr.biho.matjip.ui.appViewModel
import kr.biho.matjip.ui.common.PhotoPlaceholder
import kr.biho.matjip.ui.common.toShortText
import kr.biho.matjip.ui.theme.DarkroomColors
import kr.biho.matjip.ui.theme.DateStyleSmall
import java.io.File
import java.time.LocalDate

/**
 * 화면 1. 홈(UC-01). 검색창 + [설정] → 격자 → [+].
 * 검색 동작과 백업 알림 줄은 6·7단계. [+]/[사진 올리기] → 사진 선택 창(1장, 권한 없음) → 작성 화면(UC-03).
 */
@Composable
fun HomeScreen(
    onOpenNewRecord: (tempPhoto: File, takenDate: LocalDate?) -> Unit,
    onOpenRecord: (recordId: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val vm = appViewModel { c, h -> HomeViewModel(c, h) }
    val home by vm.list.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    val snackbar = remember { SnackbarHostState() }
    val msgUnreadable = stringResource(R.string.error_photo_unreadable)
    val msgCopyFailed = stringResource(R.string.error_photo_copy_failed)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        vm.onPhotoPicked(resolver, uri)
    }
    val pickPhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is HomeEvent.OpenNewRecord -> onOpenNewRecord(e.tempPhoto, e.takenDate)
                HomeEvent.PhotoUnreadable -> snackbar.showSnackbar(msgUnreadable)
                HomeEvent.PhotoCopyFailed -> snackbar.showSnackbar(msgCopyFailed)
            }
        }
    }

    // UC-19: 검색어가 있으면 뒤로 가기는 앱을 끄지 않고 검색어만 지운다
    // UC-19: 검색어가 있으면 앱을 끄지 않고 검색어만 지운다. 키보드가 열려 있으면 키보드부터 닫는다
    KeyboardAwareBackHandler(enabled = query.isNotEmpty()) { vm.clearQuery() }

    val h = home
    when {
        h == null -> Scaffold(containerColor = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize().padding(it)) }
        h.all.isEmpty() -> HomeEmptyScreen(onAddPhoto = pickPhoto, snackbarHost = snackbar, onSettings = onOpenSettings)
        else -> Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { HomeTopBar(query = query, searching = h.searching, onQueryChange = vm::setQuery, onClear = vm::clearQuery, onSettings = onOpenSettings) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = pickPhoto,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large,
                ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_add_record), modifier = Modifier.size(26.dp)) }
            },
        ) { inner ->
            Column(Modifier.padding(inner).fillMaxSize()) {
                if (h.remindBackup && !h.searching) BackupBanner(count = h.newSinceBackup, onClick = onOpenSettings)
                if (h.searching && h.shown.isNotEmpty()) {
                    // 결과 수 줄(시안 1-B)
                    Text(
                        stringResource(R.string.home_result_count, h.shown.size),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                if (h.searching && h.shown.isEmpty()) {
                    NoResults(onClear = vm::clearQuery)
                } else {
                    RecordGrid(records = h.shown, photoFile = vm::photoFile, onClick = { onOpenRecord(it.id) })
                }
            }
        }
    }
}

/** 백업 알림 줄(UC-17, 시안 1-A): 44dp 이상, 12dp 모서리, Surface. 닫기 버튼은 없다. 누르면 설정. */
@Composable
private fun BackupBanner(count: Int, onClick: () -> Unit) {
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).fillMaxWidth().heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            stringResource(R.string.home_backup_banner) + stringResource(R.string.caption_sep) + stringResource(R.string.home_backup_banner_count, count),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f),
        )
        Text(stringResource(R.string.home_backup_banner_action), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** 결과 없음(시안 1-C, UC-02 예외): 빈 화면 형식 + Outlined [검색어 지우기]. */
@Composable
private fun NoResults(onClear: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.SearchOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.home_no_results), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onClear, modifier = Modifier.heightIn(min = 40.dp)) { Text(stringResource(R.string.home_search_clear)) }
    }
}

/** 검색창(알약 48dp, Surface; 검색 중엔 테두리·돋보기 앰버, 오른쪽 ×) + [설정] 48dp(설정 화면은 7단계). */
@Composable
private fun HomeTopBar(query: String, searching: Boolean, onQueryChange: (String) -> Unit, onClear: () -> Unit, onSettings: () -> Unit) {
    val accent = if (searching) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    // 엣지 투 엣지: Scaffold의 topBar 슬롯은 상태 표시줄 여백을 주지 않으므로 직접 넣는다
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
                .then(if (searching) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text(stringResource(R.string.home_search_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    inner()
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.home_search_clear), tint = accent, modifier = Modifier.size(24.dp))
                }
            }
        }
        IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.home_settings), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 2열 격자. 보이는 칸만 그리고 사진도 보이는 만큼만 읽는다(UC-01 예외 3). */
@Composable
private fun RecordGrid(records: List<Record>, photoFile: (Record) -> File, onClick: (Record) -> Unit, modifier: Modifier = Modifier) {
    // 세로 2열, 가로 3열(DG.md)
    val size = LocalWindowInfo.current.containerSize
    val columns = if (size.width > size.height) 3 else 2
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = rememberLazyGridState(),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(records, key = { it.id }) { r -> RecordCard(r, photoFile(r), onClick = { onClick(r) }) }
    }
}

/** 격자 칸(DG.md 3항·5항): 1:1 사진, 12dp 모서리, 아래 55% 그라데이션 위 캡션, 배지 2종. */
@Composable
private fun RecordCard(r: Record, file: File, onClick: () -> Unit) {
    // TalkBack(DG.md 6항): 칸 하나를 "식당명, 지역, 메뉴, 추천, 미입력"으로 한 번에 읽는다
    val missing = stringResource(R.string.missing)
    val a11y = listOfNotNull(
        r.restaurant ?: stringResource(R.string.missing_restaurant), r.region ?: stringResource(R.string.missing_region), r.menu ?: stringResource(R.string.missing_menu),
        r.visitDate?.toShortText() ?: stringResource(R.string.missing_visit_date),
        if (r.recommended) stringResource(R.string.badge_recommended) else null,
        if (r.isIncomplete) missing else null,
    ).joinToString(", ")
    Box(
        Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = a11y },
    ) {
        SubcomposeAsyncImage(
            model = file,
            contentDescription = null,   // 칸 전체가 하나의 이름을 가진다
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            error = { PhotoPlaceholder() },
        )
        // 그라데이션: 아래 55%, 투명 → 검정 82%
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxSize(0.55f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))),
        )
        if (r.recommended) Badge(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = DarkroomColors.Primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.badge_recommended), style = MaterialTheme.typography.labelSmall, color = DarkroomColors.Primary)
        }
        if (r.isIncomplete) Badge(Modifier.align(Alignment.TopStart).padding(8.dp)) {
            Text(stringResource(R.string.badge_incomplete), style = MaterialTheme.typography.labelSmall, color = DarkroomColors.OnSurface)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                r.restaurant ?: stringResource(R.string.missing_restaurant),
                color = DarkroomColors.OnSurface, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val sub = if (r.visitDate == null) {
                // 방문일이 빈 기록은 날짜 줄 대신 캡션에 '방문일 미입력'(시안 1-A)
                stringResource(R.string.missing_visit_date) + stringResource(R.string.caption_sep) + (r.menu ?: stringResource(R.string.missing_menu))
            } else {
                (r.region ?: stringResource(R.string.missing_region)) + stringResource(R.string.caption_sep) + (r.menu ?: stringResource(R.string.missing_menu))
            }
            Text(sub, color = DarkroomColors.OnPhoto, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            r.visitDate?.let { Text(it.toShortText(), style = DateStyleSmall, color = DarkroomColors.Primary) }
        }
    }
}

@Composable
private fun Badge(modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.height(24.dp).clip(CircleShape).background(Color(0xFF0E0E10).copy(alpha = 0.6f)).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
