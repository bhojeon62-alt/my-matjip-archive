package kr.biho.matjip.ui.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kr.biho.matjip.R
import kr.biho.matjip.data.Record
import kr.biho.matjip.ui.appViewModel
import kr.biho.matjip.ui.common.PhotoPlaceholder
import kr.biho.matjip.ui.common.toLongText
import kr.biho.matjip.ui.theme.DateStyle

/**
 * 화면 3. 기록 상세(UC-10). 큰 사진 → 식당명·지역 → 메뉴·카테고리·방문일 → [추천] → [수정]·[삭제].
 * '미입력' 칸을 누르면 수정 화면(UC-13). 기록이 사라지면 홈으로(UC-10 예외).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(recordId: String, onEdit: (String) -> Unit, onGone: () -> Unit, onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> DetailViewModel(c, recordId) }
    val rec by vm.record.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val msgSaveFailed = stringResource(R.string.error_save_failed)
    val msgDeleteFailed = stringResource(R.string.error_delete_failed)

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                DetailEvent.Deleted -> onGone()
                DetailEvent.SaveFailed -> snackbar.showSnackbar(msgSaveFailed)
                DetailEvent.DeleteFailed -> snackbar.showSnackbar(msgDeleteFailed)
            }
        }
    }
    LaunchedEffect(rec) { if (rec is DetailRecord.Missing) onGone() }
    // UC-19: 처리 중에는 뒤로 가기 무시, 묻는 창이 열려 있으면 창만 닫는다
    BackHandler(enabled = ui.busy || ui.askDelete) { if (ui.askDelete) vm.cancelDelete() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(title = {}, navigationIcon = {
                IconButton(onClick = onBack, enabled = !ui.busy) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.detail_back))
                }
            })
        },
    ) { inner ->
        when (val r = rec) {
            is DetailRecord.Loaded -> DetailBody(
                r = r, busy = ui.busy,
                onToggleRecommend = vm::toggleRecommended,
                onEdit = { onEdit(recordId) },
                onDelete = vm::askDelete,
                modifier = Modifier.padding(inner),
            )
            else -> Box(Modifier.fillMaxSize().padding(inner))
        }
    }

    if (ui.askDelete) {
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_body)) },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text(stringResource(R.string.detail_delete_confirm))
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text(stringResource(R.string.dialog_cancel)) } },
            shape = MaterialTheme.shapes.extraLarge,
        )
    }
}

@Composable
private fun DetailBody(r: DetailRecord.Loaded, busy: Boolean, onToggleRecommend: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val rec = r.record
    val density = LocalDensity.current
    val maxPhotoHeight = with(density) { (LocalWindowInfo.current.containerSize.height * 0.6f).toDp() }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (r.photoExists) {
            AsyncImage(
                model = r.photoFile,
                contentDescription = stringResource(R.string.home_record_photo),
                contentScale = ContentScale.Fit, // 높이 상한에 걸려도 잘라내지 않는다
                modifier = Modifier.fillMaxWidth().heightIn(max = maxPhotoHeight),
            )
        } else {
            PhotoPlaceholder(Modifier.fillMaxWidth().height(200.dp), message = stringResource(R.string.detail_photo_missing))
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ValueText(rec.restaurant, missing = stringResource(R.string.missing_restaurant), style = MaterialTheme.typography.titleMedium, onEdit = onEdit)
                ValueText(rec.region, missing = stringResource(R.string.missing_region), style = MaterialTheme.typography.bodyMedium, muted = true, onEdit = onEdit)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyValue(stringResource(R.string.detail_label_menu), rec.menu, onEdit = onEdit)
                KeyValue(stringResource(R.string.detail_label_category), rec.category?.label, onEdit = onEdit)
                KeyValue(stringResource(R.string.detail_label_visit_date), rec.visitDate?.toLongText(), mono = true, onEdit = onEdit)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                RecommendButton(rec, busy, onToggleRecommend)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onEdit, enabled = !busy) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.detail_edit))
                    }
                    TextButton(onClick = onDelete, enabled = !busy, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.detail_delete))
                    }
                }
            }
        }
    }
}

/** 켜짐: Tonal + 채운 별 + '추천함'. 꺼짐: Outlined + 빈 별 + '추천'. 높이 40dp. */
@Composable
private fun RecommendButton(rec: Record, busy: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (rec.recommended) R.string.detail_recommend_on else R.string.detail_recommend_off)
    val icon = if (rec.recommended) Icons.Rounded.Star else Icons.Rounded.StarBorder
    if (rec.recommended) {
        FilledTonalButton(onClick = onClick, enabled = !busy, modifier = Modifier.heightIn(min = 40.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, enabled = !busy, modifier = Modifier.heightIn(min = 40.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(label)
        }
    }
}

/** 라벨(Body Small 보조색, 64dp) + 값. 비었으면 밑줄 '미입력', 누르면 수정(UC-13). */
@Composable
private fun KeyValue(label: String, value: String?, mono: Boolean = false, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
        ValueText(value, missing = stringResource(R.string.missing), style = if (mono) DateStyle else MaterialTheme.typography.bodyMedium, onEdit = onEdit)
    }
}

@Composable
private fun ValueText(value: String?, missing: String, style: TextStyle, muted: Boolean = false, onEdit: () -> Unit) {
    if (value != null) {
        Text(value, style = style, color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
    } else {
        Text(
            missing,
            style = style.copy(textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable(onClick = onEdit).padding(vertical = 4.dp),
        )
    }
}
