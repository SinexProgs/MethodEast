package ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow

/**
 * Common interface for ViewModels that expose a StateFlow of UiState
 * and support lifecycle cleanup via onCleared().
 */
interface BaseViewModel<UiState> {
    val uiState: StateFlow<UiState>
    fun onCleared() {}
}

/**
 * Generic Composable wrapper that accepts an existing ViewModel (VM) instance
 * and its UiState, automatically collects the state, and passes both VM and UiState
 * into the content lambda.
 *
 * @param viewModel Existing ViewModel instance.
 * @param content Composable slot receiving the typed ViewModel and current UiState.
 */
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

/**
 * Generic Composable wrapper that manages the lifecycle of a ViewModel (VM)
 * and its UiState, automatically collects the state, and passes both VM and UiState
 * into the content lambda.
 *
 * @param factory Lambda producing the ViewModel instance.
 * @param content Composable slot receiving the typed ViewModel and current UiState.
 */
@Composable
fun <VM : BaseViewModel<UiState>, UiState> MvvmScreen(
    factory: () -> VM,
    content: @Composable (viewModel: VM, uiState: UiState) -> Unit
) {
    val viewModel = remember { factory() }
    MvvmScreen(viewModel, content)
}
