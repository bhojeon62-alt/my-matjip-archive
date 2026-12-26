package kr.biho.matjip.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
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
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c) }
    val records by vm.records.collectAsStateWithLifecycle()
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

    val list = records
    when {
        list == null -> Scaffold(containerColor = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize().padding(it)) }
        list.isEmpty() -> HomeEmptyScreen(onAddPhoto = pickPhoto, snackbarHost = snackbar)
        else -> Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { HomeTopBar() },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = pickPhoto,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large,
                ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_add_record), modifier = Modifier.size(26.dp)) }
            },
        ) { inner ->
            RecordGrid(records = list, photoFile = vm::photoFile, onClick = { onOpenRecord(it.id) }, modifier = Modifier.padding(inner))
        }
    }
}

/** 검색창(알약 48dp, Surface) + [설정] 48dp. 입력·검색은 6단계, 설정 화면은 7단계. */
@Composable
private fun HomeTopBar() {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Text(stringResource(R.string.home_search_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { /* 7단계: 설정 화면 */ }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.home_settings), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 2열 격자. 보이는 칸만 그리고 사진도 보이는 만큼만 읽는다(UC-01 예외 3). */
@Composable
private fun RecordGrid(records: List<Record>, photoFile: (Record) -> File, onClick: (Record) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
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
    Box(
        Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable(onClick = onClick),
    ) {
        SubcomposeAsyncImage(
            model = file,
            contentDescription = stringResource(R.string.home_record_photo),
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
