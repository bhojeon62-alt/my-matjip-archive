package kr.biho.matjip.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kr.biho.matjip.R
import kr.biho.matjip.ui.appViewModel
import java.io.File
import java.time.LocalDate

/**
 * 화면 1. 홈. 4단계에서는 '기록 없음' 상태와 임시 기록 수만 보여 준다. 격자·검색·백업 알림은 5~7단계.
 * [+] / [사진 올리기] → 안드로이드 사진 선택 창(1장, 사진첩 권한 없음) → 작성 화면(UC-03).
 */
@Composable
fun HomeScreen(onOpenNewRecord: (tempPhoto: File, takenDate: LocalDate?) -> Unit) {
    val vm = appViewModel { c, _ -> HomeViewModel(c) }
    val count by vm.recordCount.collectAsStateWithLifecycle()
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

    when (count) {
        null -> Scaffold(containerColor = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize().padding(it)) }
        0 -> HomeEmptyScreen(onAddPhoto = pickPhoto, snackbarHost = snackbar)
        else -> Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = pickPhoto,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large,
                ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_add_record), modifier = Modifier.size(26.dp)) }
            },
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                // 5단계에서 격자 목록으로 바뀐다
                Text(stringResource(R.string.home_record_count, count ?: 0), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
