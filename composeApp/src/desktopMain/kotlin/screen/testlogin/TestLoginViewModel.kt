package screen.testlogin

import common.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TestLoginUiState(
    val login: String = "",
    val password: String = "",
    val testSlider: Float = 0.25f
)

class TestLoginViewModel : BaseViewModel<TestLoginUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(TestLoginUiState())
    override val uiState: StateFlow<TestLoginUiState> = _uiState.asStateFlow()

    fun onLoginChanged(value: String) {
        val value = value.lowercase().filter{it in 'a'..'z' || it in '0'..'9' || it == '_'}
        _uiState.update { it.copy(login = value) }
    }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value) }
    fun onTestSliderChanged(value: Float) = _uiState.update { it.copy(testSlider = value) }
}