package kr.biho.matjip.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kr.biho.matjip.R
import kr.biho.matjip.data.backup.BackupError
import kr.biho.matjip.data.backup.BackupFormat
import kr.biho.matjip.data.backup.BackupOutcome
import kr.biho.matjip.data.backup.BackupService
import kr.biho.matjip.data.backup.BackupState
import kr.biho.matjip.ui.appViewModel
import kr.biho.matjip.ui.common.toLongText
import kr.biho.matjip.ui.theme.DateStyle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 화면 4. 설정(UC-14~16). 마지막 백업 → [백업 파일 내보내기] → [백업 파일 불러오기] → 안내 줄.
 * 백업 작업은 BackupService가 돌리고, 여기서는 진행률과 결과만 보여 준다. 화면을 나가도 작업은 계속된다(UC-19 예외).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> SettingsViewModel(c) }
    val lastBackup by vm.lastBackupAt.collectAsStateWithLifecycle()
    val count by vm.recordCount.collectAsStateWithLifecycle()
    val state by vm.backupState.collectAsStateWithLifecycle()
    val outcome by vm.outcome.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val busy = state !is BackupState.Idle
    var errorDialog by remember { mutableStateOf<String?>(null) }

    // 결과 문구(IA.md 화면 4 표). 읽고 닫아야 하는 불러오기 오류는 Dialog, 나머지는 Snackbar(DG.md).
    val msgExportDone = stringResource(R.string.settings_export_done, (outcome as? BackupOutcome.Exported)?.summary?.recordCount ?: 0)
    val msgExportMissing = stringResource(R.string.settings_export_done_missing, (outcome as? BackupOutcome.Exported)?.summary?.missingPhotoCount ?: 0)
    val msgExportFailed = stringResource(R.string.settings_export_failed)
    val msgImportDone = (outcome as? BackupOutcome.Imported)?.result?.let { stringResource(R.string.settings_import_done, it.added, it.skipped) } ?: ""
    val msgNotBackup = stringResource(R.string.settings_import_not_backup)
    val msgNewer = stringResource(R.string.settings_import_newer)
    val msgBroken = stringResource(R.string.settings_import_broken_photo, ((outcome as? BackupOutcome.ImportFailed)?.error as? BackupError.BrokenPhoto)?.fileName ?: "")
    val msgStorage = stringResource(R.string.error_save_failed)
    val msgEmpty = stringResource(R.string.settings_export_empty)
    LaunchedEffect(outcome) {
        when (val o = outcome) {
            null -> {}
            is BackupOutcome.Exported -> { vm.consumeOutcome(); snackbar.showSnackbar(if (o.summary.missingPhotoCount > 0) "$msgExportDone. $msgExportMissing" else msgExportDone) }
            BackupOutcome.ExportFailed -> { vm.consumeOutcome(); snackbar.showSnackbar(msgExportFailed) }
            is BackupOutcome.Imported -> { vm.consumeOutcome(); snackbar.showSnackbar(msgImportDone) }
            is BackupOutcome.ImportFailed -> { vm.consumeOutcome(); errorDialog = when (o.error) { BackupError.NotABackup -> msgNotBackup; is BackupError.NewerVersion -> msgNewer; is BackupError.BrokenPhoto -> msgBroken } }
            BackupOutcome.ImportStorageFull -> { vm.consumeOutcome(); errorDialog = msgStorage }
        }
    }

    // ---- 파일 선택 창 ----
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) BackupService.start(context, BackupService.ACTION_EXPORT, uri)   // 취소면 아무것도 안 함
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) BackupService.start(context, BackupService.ACTION_IMPORT, uri)
    }
    val startExport = { exportLauncher.launch(BackupFormat.fileName(LocalDate.now())) }
    // 알림 권한(Android 13+): 거부해도 백업은 진행한다(UC-15 예외)
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { startExport() }
    val onExport = {
        if (count == 0) scope.launch { snackbar.showSnackbar(msgEmpty) }
        else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else startExport()
    }
    val onImport = { importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }

    BackHandler(enabled = errorDialog != null) { errorDialog = null }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.settings_back)) } },
            )
        },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            // 마지막 백업(72dp)
            ListRow(icon = { Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, height = 72.dp) {
                Text(stringResource(R.string.settings_last_backup), style = MaterialTheme.typography.titleSmall)
                val lb = lastBackup
                if (lb != null) Text(lb.toSettingsText(), style = DateStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Text(stringResource(R.string.settings_never_backed_up), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

            ListRow(icon = { Icon(Icons.Outlined.FileUpload, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, enabled = !busy, onClick = onExport, chevron = !busy) {
                Text(stringResource(R.string.settings_export), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.settings_export_sub, count), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            (state as? BackupState.Exporting)?.let { s -> ProgressBlock(s.done, s.total, stringResource(R.string.settings_export_progress, s.total, s.done)) }

            ListRow(icon = { Icon(Icons.Outlined.FileDownload, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, enabled = !busy, onClick = onImport, chevron = !busy) {
                Text(stringResource(R.string.settings_import), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.settings_import_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            (state as? BackupState.Importing)?.let { s -> ProgressBlock(s.done, s.total, stringResource(R.string.settings_import_progress, s.total, s.done)) }

            Spacer(Modifier.weight(1f))
            // 안내 카드(DG.md 14항): 진행 중엔 '화면을 나가도 계속', 평소엔 폰 밖 보관 안내(UC-15 8단계)
            HintCard(
                icon = if (busy) Icons.Rounded.Info else Icons.Rounded.Cloud,
                text = stringResource(if (busy) R.string.settings_hint_background else R.string.settings_hint_offsite),
            )
        }
    }

    errorDialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { errorDialog = null },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { errorDialog = null }) { Text(stringResource(R.string.dialog_ok)) } },
            shape = MaterialTheme.shapes.extraLarge,
        )
    }
}

/** "2026.12.20 (일) 21:40" */
private fun Instant.toSettingsText(): String {
    val z = atZone(ZoneId.systemDefault())
    return z.toLocalDate().toLongText() + " " + z.format(DateTimeFormatter.ofPattern("HH:mm"))
}

@Composable
private fun ListRow(icon: @Composable () -> Unit, height: androidx.compose.ui.unit.Dp = 56.dp, enabled: Boolean = true, onClick: (() -> Unit)? = null, chevron: Boolean = false, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = height)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        icon()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
        if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Linear 4dp(트랙 Primary Container / 막대 앰버) + 아래 8dp 문구(숫자 Mono는 Text 하나로 단순화). */
@Composable
private fun ProgressBlock(done: Int, total: Int, text: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer,
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HintCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
