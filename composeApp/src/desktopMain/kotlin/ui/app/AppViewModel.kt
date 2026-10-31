package ui.app

import domain.UsersRepository
import ui.utils.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.subscribe
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import service.ServiceLocator

data class AppUiState(
    val isDarkTheme: Boolean = true,
    val isLoggedIn: Boolean = false
)

class AppViewModel(
    isDefaultDarkTheme: Boolean,
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<AppUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(AppUiState(isDarkTheme = isDefaultDarkTheme))
    override val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        usersRepository.appLoginState.onEach {
            onIsLoggedInChanged(it.isLoggedIn)
        }.launchIn(viewModelScope)
    }

    fun onIsDarkThemeChanged(value: Boolean) {
        _uiState.update { it.copy(isDarkTheme = value) }
    }

    fun onIsLoggedInChanged(value: Boolean) {
        _uiState.update { it.copy(isLoggedIn = value) }
    }

    fun logout(onLogout: () -> Unit) {
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.tryLogoutCurrentUser()
                .onSuccess {
                    onLogout()
                }
        }
    }
}