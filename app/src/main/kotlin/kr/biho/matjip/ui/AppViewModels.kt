package kr.biho.matjip.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kr.biho.matjip.AppContainer
import kr.biho.matjip.MatjipApplication

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as MatjipApplication).container

/** 화면마다 ViewModel을 AppContainer와 SavedStateHandle로 만든다. 화면 회전에도 살아남는다. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer, SavedStateHandle) -> VM): VM {
    val container = appContainer()
    return viewModel(factory = viewModelFactory { initializer { create(container, createSavedStateHandle()) } })
}
