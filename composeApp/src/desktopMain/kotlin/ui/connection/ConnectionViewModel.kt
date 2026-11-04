package ui.connection

import data.db.PostgresConfig
import data.db.PostgresService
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

data class ConnectionUiState(
    val isConnected: Boolean = false,
    val isError: Boolean = false,
    val errorMessage: String? = null
)

class ConnectionViewModel(
    private val postgresService: PostgresService = ServiceLocator.get()
) : BaseViewModel<ConnectionUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(ConnectionUiState())
    override val uiState: StateFlow<ConnectionUiState> = _uiState.asStateFlow()

    fun onIsErrorChanged(value: Boolean) {
        _uiState.update { it.copy(isError = value) }
    }

    init {
        startConnection()
    }

    fun startConnection() {
        viewModelScope.launch(context = Dispatchers.IO) {
            val pgHost = System.getenv("METHODEAST_PG_HOST") ?: "localhost"
            val pgPort = System.getenv("METHODEAST_PG_PORT")?.toIntOrNull() ?: 5432
            val pgName = System.getenv("METHODEAST_PG_DB") ?: "methodeast"
            val pgUser = System.getenv("METHODEAST_PG_USER")
            val pgPassword = System.getenv("METHODEAST_PG_PASSWORD")

            if (pgUser == null) {
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isError = true,
                        errorMessage = "Системная переменная METHODEAST_PG_USER должна быть задана."
                    )
                }
                return@launch
            }
            if (pgPassword == null) {
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isError = true,
                        errorMessage = "Системная переменная METHODEAST_PG_PASSWORD должна быть задана."
                    )
                }
                return@launch
            }

            if (false) { //TODO DELETE DELETE DELETE DELETE
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isError = true,
                        errorMessage = "Ну просто так блин да класс блин ёмаё привет блин блин блин блин блин блин блин\nклас клас класс класс!!."
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isConnected = false,
                    isError = false,
                    errorMessage = null
                )
            }
            val config = PostgresConfig(
                host = pgHost,
                port = pgPort,
                database = pgName,
                user = pgUser,
                password = pgPassword
            )
            postgresService.connect(config)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isConnected = true,
                            isError = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isConnected = false,
                            isError = true,
                            errorMessage = error.localizedMessage ?: "Не удалось подключиться к базе данных."
                        )
                    }
                }
        }
    }
}
