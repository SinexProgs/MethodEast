package ui.app

import ui.utils.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppUiState(
    val isDarkTheme: Boolean = true,
    val isLoggedIn: Boolean = false
)

class AppViewModel(isDefaultDarkTheme: Boolean) : BaseViewModel<AppUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(AppUiState(isDarkTheme = isDefaultDarkTheme))
    override val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun onIsDarkThemeChanged(value: Boolean) {
        _uiState.update { it.copy(isDarkTheme = value) }
    }

    fun onIsLoggedInChanged(value: Boolean) {
        _uiState.update { it.copy(isLoggedIn = value) }
    }
}