package ui.login

import domain.UsersRepository
import ui.utils.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import service.ServiceLocator

enum class LoginState {
    UNLOGGED,
    LOADING,
    ERROR,
    LOGGED_IN
}

data class LoginUiState(
    val login: String = "",
    val password: String = "",
    val state: LoginState = LoginState.UNLOGGED,
    val errorMessage: String? = null
)

class LoginViewModel(
    private val onLogin: () -> Unit,
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<LoginUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(LoginUiState())
    override val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onLoginChanged(value: String) {
        val value = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
        _uiState.update { it.copy(login = value) }
    }

    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value) }

    fun tryLogin() {
        _uiState.update { it.copy(state = LoginState.LOADING) }

        val state = _uiState.value
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.hasUserWithLoginPassword(state.login, state.password)
                .onSuccess { hasUser ->
                    if (hasUser) {
                        _uiState.update { it.copy(state = LoginState.LOGGED_IN) }
                        onLogin()
                    } else
                        _uiState.update {
                            it.copy(
                                state = LoginState.ERROR,
                                errorMessage = "Неверный логин или пароль"
                            )
                        }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = LoginState.ERROR, errorMessage = error.localizedMessage) }
                }
        }
    }
}