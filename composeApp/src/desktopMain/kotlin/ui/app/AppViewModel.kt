package ui.app

import data.entity.UserEntity
import domain.UsersRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import service.ServiceLocator
import ui.utils.BaseViewModel

data class AppUiState(
    val isDarkTheme: Boolean = true,
    val isLoggedIn: Boolean = false,
    val loggedInUser: UserEntity? = null
)

class AppViewModel(
    isDefaultDarkTheme: Boolean,
    val onLogout: () -> Unit,
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<AppUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(AppUiState(isDarkTheme = isDefaultDarkTheme))
    override val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        usersRepository.appLoginState.onEach { new ->
            val wasLoggedIn = _uiState.value.isLoggedIn
            _uiState.update { it.copy(isLoggedIn = new.isLoggedIn, loggedInUser = new.loggedInUser) }
            if (wasLoggedIn && !new.isLoggedIn) {
                onLogout()
            }
        }.launchIn(viewModelScope)
    }

    fun onIsDarkThemeChanged(value: Boolean) {
        _uiState.update { it.copy(isDarkTheme = value) }
    }

    fun logout() {
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.tryLogoutCurrentUser()
                .onSuccess {
                    onLogout()
                }
        }
    }
}