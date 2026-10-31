package ui.userList

import data.entity.UserEntity
import entity.UserListSortType
import domain.UsersRepository
import entity.UserStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.ServiceLocator
import ui.utils.BaseViewModel
import ui.utils.ceilDiv
import kotlin.time.Duration.Companion.milliseconds

enum class UserListState {
    LOADING,
    SILENT_LOADING,
    ERROR,
    BROWSING
}

data class UserListUiState(
    val currentPage: Long = 0,
    val usersPerPage: Long = 25,
    val totalUserCount: Long = 0,
    val pageCount: Long = 0,
    val users: List<UserEntity> = emptyList(),
    val state: UserListState = UserListState.LOADING,
    val searchText: String = "",
    val sortMenuExpanded: Boolean = false,
    val sortType: UserListSortType = UserListSortType.NAME,
    val showFired: Boolean = false,
    val errorMessage: String? = null,
    val adminControls: Boolean = false,
    val adminLevel: Short = -1,
)

class UserListViewModel(
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<UserListUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(UserListUiState())
    override val uiState: StateFlow<UserListUiState> = _uiState.asStateFlow()

    fun onSearchTextChanged(value: String) = _uiState.update { it.copy(searchText = value) }
    fun onSortMenuExpandedChanged(value: Boolean) = _uiState.update { it.copy(sortMenuExpanded = value) }
    fun onSortTypeChanged(value: UserListSortType) = _uiState.update { it.copy(sortType = value) }
    fun onShowFiredChanged(value: Boolean) = _uiState.update { it.copy(showFired = value) }
    fun testChangeUserStatus(value: UserStatus) {
        val state = _uiState.value
        var usr = state.users[0]
        usr = usr.copy( id = state.users.size + 1, status = value )
        _uiState.update { it.copy(users = state.users + usr) }
    }

    init {
        val adminLevel = usersRepository.getLoggedUser()?.roleEntity?.adminLevel ?: -1
        _uiState.update { it.copy(adminControls = adminLevel >= 0, adminLevel = adminLevel) }
        search(loadSilently = false)
    }

    fun search(loadSilently: Boolean = true, onSearchEnd: (suspend () -> Unit)? = null) {
        _uiState.update { it.copy(state = if (loadSilently) UserListState.SILENT_LOADING else UserListState.LOADING) }

        val state = _uiState.value
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.searchUsersPaged(
                searchQuery = state.searchText,
                sortType = state.sortType,
                currentPage = state.currentPage,
                usersPerPage = state.usersPerPage
            )
                .onSuccess { (users, userCount) ->
                    val pageCount = ceilDiv(userCount, state.usersPerPage)
                    _uiState.update {
                        it.copy(
                            state = UserListState.BROWSING,
                            users = users,
                            currentPage = 0,
                            totalUserCount = userCount,
                            pageCount = pageCount
                        )
                    }
                    withContext(Dispatchers.Main) {
                        onSearchEnd?.invoke()
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = UserListState.ERROR, errorMessage = error.localizedMessage) }
                    withContext(Dispatchers.Main) {
                        onSearchEnd?.invoke()
                    }
                }
        }
    }
}