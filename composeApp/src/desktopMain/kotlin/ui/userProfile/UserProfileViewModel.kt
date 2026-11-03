package ui.userProfile

import data.entity.RoleEntity
import data.entity.UserEntity
import domain.RolesRepository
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
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel

data class UserProfileUiState(
    val loggedInUser: UserEntity,
    val state: GeneralScreenState = GeneralScreenState.SILENT_LOADING,
    val errorMessage: String? = null,
    val rolesLoading: Boolean = true,
    val hasUnsavedChanges: Boolean = true,
    val availableRoles: List<RoleEntity>? = null,
    val user: UserEntity? = null,
    val firstNameText: String = "",
    val lastNameText: String = "",
    val middleNameText: String = "",
    var loginText: String = "",
    var passwordText: String = "",
    val hireDateMillis: Long? = null,
    val selectedStatus: UserStatus = UserStatus.ACTIVE,
    val selectedRole: RoleEntity? = null,
    val isHireDatePickerOpened: Boolean = false,
    val isRolesDropdownExpanded: Boolean = false,
) {
    companion object {
        fun fromUser(user: UserEntity, loggedInUser: UserEntity): UserProfileUiState {
            return UserProfileUiState(
                loggedInUser = loggedInUser,
                state = GeneralScreenState.SILENT_LOADING,
                hasUnsavedChanges = false,
                user = user,
                firstNameText = user.firstName,
                lastNameText = user.lastName,
                middleNameText = user.middleName ?: "",
                loginText = user.login,
                hireDateMillis = user.hireDateMillis,
                selectedStatus = user.status,
                selectedRole = user.roleEntity
            )
        }
    }
}

class UserProfileViewModel(
    user: UserEntity?,
    private val usersRepository: UsersRepository = ServiceLocator.get(),
    private val rolesRepository: RolesRepository = ServiceLocator.get()
) : BaseViewModel<UserProfileUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState =
        MutableStateFlow(
            value =
                if (user == null) UserProfileUiState(
                    loggedInUser = usersRepository.getLoggedInUser() ?: throw NullPointerException("Пользователь не в аккаунте"),
                    state = GeneralScreenState.LOADED
                )
                else UserProfileUiState.fromUser(
                    user = user,
                    loggedInUser = usersRepository.getLoggedInUser() ?: throw NullPointerException("Пользователь не в аккаунте")
                )
        )
    override val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    init {
        getRolesList()
    }

    fun onFirstNameChanged(value: String) = _uiState.update { it.copy(firstNameText = value.take(64)) }
    fun onLastNameChanged(value: String) = _uiState.update { it.copy(lastNameText = value.take(64)) }
    fun onMiddleNameChanged(value: String) = _uiState.update { it.copy(middleNameText = value.take(64)) }
    fun onLoginChanged(value: String) {
        val value = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(32)
        _uiState.update { it.copy(loginText = value) }
    }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(passwordText = value.take(128)) }
    fun onHireDateChanged(value: Long?) = _uiState.update { it.copy(hireDateMillis = value) }
    fun onStatusChanged(value: UserStatus) = _uiState.update { it.copy(selectedStatus = value) }
    fun onRoleChanged(value: RoleEntity) = _uiState.update { it.copy(selectedRole = value) }

    fun onIsHireDatePickerOpenedChanged(value: Boolean) = _uiState.update { it.copy(isHireDatePickerOpened = value) }
    fun onIsRolesDropdownExpandedChanged(value: Boolean) = _uiState.update { it.copy(isRolesDropdownExpanded = value) }

    fun getRolesList() {
        _uiState.update { it.copy(rolesLoading = true) }

        viewModelScope.launch(context = Dispatchers.IO) {
            rolesRepository.getAllRoles()
                .onSuccess { roles ->
                    _uiState.update { it.copy(rolesLoading = false, availableRoles = roles) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            rolesLoading = false,
                            state = GeneralScreenState.ERROR,
                            errorMessage = error.localizedMessage
                        )
                    }
                }
        }
    }

    fun refreshUser() {
        val state = _uiState.value
        if (state.user == null) return

        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.getUserAndPasswordById(state.user.id)
                .onSuccess { (user, password) ->
                    _uiState.update { it.copy(user = user) }
                }
        }
    }
}