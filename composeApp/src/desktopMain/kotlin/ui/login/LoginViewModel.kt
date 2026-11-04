package ui.login

import domain.UsersRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import service.ServiceLocator
import ui.utils.BaseViewModel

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
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<LoginUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(LoginUiState())
    override val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onLoginChanged(value: String) {
        val value = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(32)
        _uiState.update { it.copy(login = value) }
    }

    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value.take(128)) }

    fun tryLogin(onLogin: () -> Unit) {
        _uiState.update { it.copy(state = LoginState.LOADING) }

        val state = _uiState.value
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.tryLoginUser(state.login, state.password)
                .onSuccess {
                    _uiState.update { it.copy(state = LoginState.LOGGED_IN) }
                    onLogin()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = LoginState.ERROR, errorMessage = error.localizedMessage) }
                }
        }
    }
}