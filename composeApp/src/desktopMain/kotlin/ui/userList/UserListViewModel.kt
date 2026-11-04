package ui.userList

import data.entity.UserEntity
import entity.UserListSortType
import domain.UsersRepository
import entity.UserStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel
import ui.utils.ceilDiv

data class UserListSearchParams(val searchText: String, val sortType: UserListSortType)

data class UserListUiState(
    val currentPage: Long = 0,
    val usersPerPage: Long = 15,
    val totalUserCount: Long = 0,
    val pageCount: Long = 0,
    val users: List<UserEntity> = emptyList(),
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val searchText: String = "",
    val isSortMenuExpanded: Boolean = false,
    val sortType: UserListSortType = UserListSortType.NAME,
    val lastSearchParams: UserListSearchParams = UserListSearchParams(
        searchText = "",
        sortType = UserListSortType.NAME
    ),
    val showFired: Boolean = false,
    val errorMessage: String? = null,
    val loggedInUser: UserEntity
)

class UserListViewModel(
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<UserListUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(
        UserListUiState(
            loggedInUser = usersRepository.getLoggedInUser() ?: throw NullPointerException("Пользователь не в аккаунте")
        )
    )
    override val uiState: StateFlow<UserListUiState> = _uiState.asStateFlow()

    fun onSearchTextChanged(value: String) = _uiState.update { it.copy(searchText = value) }
    fun onSortMenuExpandedChanged(value: Boolean) = _uiState.update { it.copy(isSortMenuExpanded = value) }
    fun onSortTypeChanged(value: UserListSortType) = _uiState.update { it.copy(sortType = value) }
    fun onShowFiredChanged(value: Boolean) = _uiState.update { it.copy(showFired = value) }
    fun testChangeUserStatus(value: UserStatus) {
        val state = _uiState.value
        var usr = state.users[0]
        usr = usr.copy(id = state.users.size + 1, status = value)
        _uiState.update { it.copy(users = state.users + usr) }
    }

    init {
        //search(loadSilently = false)
        println("reveal the hi")
    }

    fun switchToPage(page: Long, onSwitch: (suspend () -> Unit)? = null) {
        _uiState.update { it.copy(currentPage = page) }
        search(loadSilently = false, onSearchEnd = onSwitch, updateSearchParams = false, resetPage = false)
    }
    fun search(
        loadSilently: Boolean = true,
        onSearchEnd: (suspend () -> Unit)? = null,
        updateSearchParams: Boolean = true,
        resetPage: Boolean = true
    ) {
        var state = _uiState.value

        _uiState.update {
            it.copy(
                state = if (loadSilently) GeneralScreenState.SILENT_LOADING else GeneralScreenState.LOADING,
                lastSearchParams = if (updateSearchParams) UserListSearchParams(
                    state.searchText,
                    state.sortType
                ) else state.lastSearchParams,
                currentPage = if (resetPage || state.pageCount == 0L) 0 else state.currentPage.coerceIn(0..<state.pageCount),
            )
        }
        state = _uiState.value

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.searchUsersPaged(
                searchQuery = state.lastSearchParams.searchText,
                sortType = state.lastSearchParams.sortType,
                currentPage = state.currentPage,
                usersPerPage = state.usersPerPage
            )
                .onSuccess { (users, userCount) ->
                    val pageCount = ceilDiv(userCount, state.usersPerPage)
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            users = users,
                            totalUserCount = userCount,
                            pageCount = pageCount
                        )
                    }
                    withContext(Dispatchers.Main) {
                        onSearchEnd?.invoke()
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.ERROR, errorMessage = error.localizedMessage) }
                    withContext(Dispatchers.Main) {
                        onSearchEnd?.invoke()
                    }
                }
        }
    }

    fun deleteUser(id: Int, onSuccess: (() -> Unit)? = null, onError: ((String) -> Unit)? = null) {
        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.deleteUser(id)
                .onSuccess {
                    search(updateSearchParams = false, resetPage = false)
                    onSuccess?.invoke()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                    onError?.invoke(error.localizedMessage)
                }
        }
    }
}