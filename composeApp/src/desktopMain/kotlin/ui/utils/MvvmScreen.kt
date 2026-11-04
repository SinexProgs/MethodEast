package ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow

interface BaseViewModel<UiState> {
    val uiState: StateFlow<UiState>
    fun onCleared() {}
}

@Composable
fun <VM : BaseViewModel<UiState>, UiState> MvvmScreen(
    viewModel: VM,
    content: @Composable (viewModel: VM, uiState: UiState) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.onCleared()
        }
    }

    content(viewModel, uiState)
}

@Composable
fun <VM : BaseViewModel<UiState>, UiState> MvvmScreen(
    factory: () -> VM,
    content: @Composable (viewModel: VM, uiState: UiState) -> Unit
) {
    val viewModel = remember { factory() }
    MvvmScreen(viewModel, content)
}
