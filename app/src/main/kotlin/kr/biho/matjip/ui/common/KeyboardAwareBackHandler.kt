package kr.biho.matjip.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * 키보드가 열려 있으면 뒤로 가기는 먼저 키보드만 닫는다(일부 키보드는 시스템이 닫아 주지 않아 앱의 뒤로 가기가 먼저 실행된다).
 * 닫혀 있을 때만 [onBack]을 실행한다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardAwareBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val imeVisible = WindowInsets.isImeVisible
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    BackHandler(enabled = enabled || imeVisible) {
        if (imeVisible) { keyboard?.hide(); focusManager.clearFocus() } else onBack()
    }
}
