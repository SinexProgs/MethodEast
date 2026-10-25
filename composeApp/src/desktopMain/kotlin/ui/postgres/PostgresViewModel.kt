package ui.postgres

import ui.utils.BaseViewModel
import data.db.ConnectionStatus
import data.db.DbItem
import data.db.PostgresConfig
import data.db.PostgresService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import service.ServiceLocator

data class PostgresUiState(
    val host: String = "localhost",
    val port: String = "5432",
    val database: String = "postgres",
    val user: String = "postgres",
    val password: String = "postgres",
    val showSettings: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Disconnected,
    val items: List<DbItem> = emptyList(),
    val isLoadingList: Boolean = false,
    val deletingId: Long? = null,
    val isAdding: Boolean = false,
    val inputText: String = "",
    val errorMessage: String? = null
)

class PostgresViewModel(
    private val postgresService: PostgresService = ServiceLocator.get()
) : BaseViewModel<PostgresUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(PostgresUiState())
    override val uiState: StateFlow<PostgresUiState> = _uiState.asStateFlow()

    fun onHostChange(value: String) = _uiState.update { it.copy(host = value) }
    fun onPortChange(value: String) = _uiState.update { it.copy(port = value) }
    fun onDatabaseChange(value: String) = _uiState.update { it.copy(database = value) }
    fun onUserChange(value: String) = _uiState.update { it.copy(user = value) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }
    fun onInputTextChange(value: String) = _uiState.update { it.copy(inputText = value) }
    fun toggleSettings() = _uiState.update { it.copy(showSettings = !it.showSettings) }

    fun connect() {
        val state = _uiState.value
        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.Connecting,
                    errorMessage = null
                )
            }
            val config = PostgresConfig(
                host = state.host.trim(),
                port = state.port.trim().toIntOrNull() ?: 5432,
                database = state.database.trim(),
                user = state.user.trim(),
                password = state.password
            )
            postgresService.connect(config)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.Connected(
                                info = "${config.user}@${config.host}:${config.port}/${config.database}",
                                isDemo = false
                            ),
                            showSettings = false
                        )
                    }
                    fetchItems()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.Error(
                                error.localizedMessage ?: "Failed to connect to database."
                            )
                        )
                    }
                }
        }
    }

    fun enableDemoMode() {
        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.Connecting,
                    errorMessage = null
                )
            }
            postgresService.enableDemoMode()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.Connected(
                                info = "Demo Mode (in-memory emulation)",
                                isDemo = true
                            ),
                            showSettings = false
                        )
                    }
                    fetchItems()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.Error(
                                error.localizedMessage ?: "Failed to start demo mode."
                            )
                        )
                    }
                }
        }
    }

    fun disconnect() {
        viewModelScope.launch(context = Dispatchers.IO) {
            postgresService.disconnect()
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.Disconnected,
                    items = emptyList(),
                    errorMessage = null
                )
            }
        }
    }

    fun fetchItems() {
        if (!postgresService.isConnected()) return
        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update { it.copy(isLoadingList = true, errorMessage = null) }
            postgresService.fetchItems()
                .onSuccess { list ->
                    _uiState.update { it.copy(items = list, isLoadingList = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = "Error loading data: ${error.localizedMessage}",
                            isLoadingList = false
                        )
                    }
                }
        }
    }

    fun addItem(onItemAdded: suspend () -> Unit = {}) {
        val state = _uiState.value
        val textToAdd = state.inputText.trim()
        if (textToAdd.isEmpty() || state.isAdding || !postgresService.isConnected()) return

        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update { it.copy(isAdding = true, errorMessage = null) }
            postgresService.addItem(textToAdd)
                .onSuccess { newItem ->
                    _uiState.update {
                        it.copy(
                            items = it.items + newItem,
                            inputText = "",
                            isAdding = false
                        )
                    }
                    onItemAdded()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = "Error adding row: ${error.localizedMessage}",
                            isAdding = false
                        )
                    }
                }
        }
    }

    fun insertItems(contents: List<String>, onItemsAdded: suspend () -> Unit = {}) {
        val validItems = contents.map { it.trim() }.filter { it.isNotEmpty() }
        val state = _uiState.value
        if (validItems.isEmpty() || state.isAdding || !postgresService.isConnected()) return

        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update { it.copy(isAdding = true, errorMessage = null) }
            postgresService.insertItems(validItems)
                .onSuccess { newItems ->
                    _uiState.update {
                        it.copy(
                            items = it.items + newItems,
                            isAdding = false
                        )
                    }
                    onItemsAdded()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = "Error adding rows: ${error.localizedMessage}",
                            isAdding = false
                        )
                    }
                }
        }
    }

    fun deleteItem(id: Long) {
        val state = _uiState.value
        if (state.deletingId != null || !postgresService.isConnected()) return

        viewModelScope.launch(context = Dispatchers.IO) {
            _uiState.update { it.copy(deletingId = id, errorMessage = null) }
            postgresService.deleteItem(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            items = it.items.filterNot { item -> item.id == id },
                            deletingId = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = "Error deleting row #$id: ${error.localizedMessage}",
                            deletingId = null
                        )
                    }
                }
        }
    }

    override fun onCleared() {
        CoroutineScope(Dispatchers.IO).launch {
            postgresService.disconnect()
        }
        viewModelScope.cancel()
    }
}
