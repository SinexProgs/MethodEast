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
import utils.nullIf
import utils.nullIfEquals

data class UserProfileUiState(
    val loggedInUser: UserEntity,
    val state: GeneralScreenState = GeneralScreenState.SILENT_LOADING,
    val errorMessage: String? = null,
    val rolesLoading: Boolean = true,
    val hasUnsavedChanges: Boolean = false,
    val availableRoles: List<RoleEntity>? = null,
    val userId: Int? = null,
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
    val isPasswordShowed: Boolean = false,
) {
    companion object {
        fun fromUser(user: UserEntity, loggedInUser: UserEntity): UserProfileUiState {
            return UserProfileUiState(
                loggedInUser = loggedInUser,
                state = GeneralScreenState.SILENT_LOADING,
                userId = user.id,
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
                    loggedInUser = usersRepository.getLoggedInUser()
                        ?: throw NullPointerException("Пользователь не в аккаунте"),
                    state = GeneralScreenState.LOADED
                )
                else UserProfileUiState.fromUser(
                    user = user,
                    loggedInUser = usersRepository.getLoggedInUser()
                        ?: throw NullPointerException("Пользователь не в аккаунте")
                )
        )
    override val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    init {
        getRolesList()
        refreshUser()
    }

    fun onFirstNameChanged(value: String) = _uiState.update { it.copy(firstNameText = value.take(64), hasUnsavedChanges = true) }
    fun onLastNameChanged(value: String) = _uiState.update { it.copy(lastNameText = value.take(64), hasUnsavedChanges = true) }
    fun onMiddleNameChanged(value: String) = _uiState.update { it.copy(middleNameText = value.take(64), hasUnsavedChanges = true) }
    fun onLoginChanged(value: String) {
        val value = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(32)
        _uiState.update { it.copy(loginText = value, hasUnsavedChanges = true) }
    }

    fun onPasswordChanged(value: String) = _uiState.update { it.copy(passwordText = value.take(128), hasUnsavedChanges = true) }
    fun onHireDateChanged(value: Long?) = _uiState.update { it.copy(hireDateMillis = value, hasUnsavedChanges = true) }
    fun onStatusChanged(value: UserStatus) = _uiState.update { it.copy(selectedStatus = value, hasUnsavedChanges = true) }
    fun onRoleChanged(value: RoleEntity) = _uiState.update { it.copy(selectedRole = value, hasUnsavedChanges = true) }

    fun onIsHireDatePickerOpenedChanged(value: Boolean) = _uiState.update { it.copy(isHireDatePickerOpened = value) }
    fun onIsRolesDropdownExpandedChanged(value: Boolean) = _uiState.update { it.copy(isRolesDropdownExpanded = value) }
    fun onIsPasswordShowedChanged(value: Boolean) = _uiState.update { it.copy(isPasswordShowed = value) }

    fun getInputInvalidityReason(): String? {
        val state = _uiState.value
        if (state.loginText.length < 4) return "Логин должен содержать не менее 4 символов"
        if (state.loggedInUser.roleEntity.isAdmin && state.passwordText.isEmpty()) return "Пароль не может быть пустым"
        if (state.firstNameText.isEmpty()) return "Имя не может быть пустым"
        if (state.lastNameText.isEmpty()) return "Фамилия не может быть пустой"
        if (state.hireDateMillis == null) return "Дата найма должна быть указана"
        if (state.selectedRole == null) return "Должность должна быть указана"
        return null
    }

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
        if (state.user == null || state.userId == null) return

        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.getUserAndPasswordById(state.userId)
                .onSuccess { (user, password) ->
                    _uiState.update {
                        it.copy(
                            user = user,
                            state = GeneralScreenState.LOADED,
                            firstNameText = user.firstName,
                            lastNameText = user.lastName,
                            middleNameText = user.middleName ?: "",
                            loginText = user.login,
                            passwordText = password,
                            hireDateMillis = user.hireDateMillis,
                            selectedStatus = user.status,
                            selectedRole = user.roleEntity
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.ERROR, errorMessage = error.localizedMessage) }
                }
        }
    }

    fun updateUser(onSuccess: (() -> Unit)? = null, onError: ((String) -> Unit)? = null) {
        val state = _uiState.value
        if (state.user == null || state.userId == null) return

        val invalidityReason = getInputInvalidityReason()
        if (invalidityReason != null) {
            onError?.invoke(invalidityReason)
            return
        }

        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        val oldUser = state.user
        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.updateUser(
                id = state.userId,
                login = state.loginText.trim().nullIfEquals(oldUser.login),
                password = state.passwordText.nullIf(state.passwordText.isEmpty()),
                firstName = state.firstNameText.trim().nullIfEquals(oldUser.firstName),
                lastName = state.lastNameText.trim().nullIfEquals(oldUser.lastName),
                middleName = state.middleNameText.trim().nullIfEquals(oldUser.middleName),
                hireDate = state.hireDateMillis.nullIfEquals(oldUser.hireDateMillis),
                status = state.selectedStatus.nullIfEquals(oldUser.status),
                roleId = state.selectedRole?.id.nullIfEquals(oldUser.roleEntity.id),
            )
                .onSuccess {
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED, hasUnsavedChanges = false) }
                    onSuccess?.invoke()
                    refreshUser()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                    onError?.invoke("Ошибка: ${error.localizedMessage}")
                }
        }
    }

    fun createUser(onSuccess: (() -> Unit)? = null, onError: ((String) -> Unit)? = null) {
        val state = _uiState.value
        if (state.user != null || state.userId != null) return

        val invalidityReason = getInputInvalidityReason()
        if (invalidityReason != null) {
            onError?.invoke(invalidityReason)
            return
        }

        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.insertUser(
                login = state.loginText.trim(),
                password = state.passwordText,
                firstName = state.firstNameText.trim(),
                lastName = state.lastNameText.trim(),
                middleName = state.middleNameText.trim(),
                hireDate = state.hireDateMillis ?: -1,
                status = state.selectedStatus,
                roleId = state.selectedRole?.id ?: -1,
            )
                .onSuccess { newUserId ->
                    _uiState.update { it.copy(userId = newUserId, state = GeneralScreenState.LOADED, hasUnsavedChanges = false) }
                    onSuccess?.invoke()
                    refreshUser()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                    onError?.invoke("Ошибка: ${error.localizedMessage}")
                }
        }
    }

    fun deleteUser(id: Int, onSuccess: (() -> Unit)? = null, onError: ((String) -> Unit)? = null) {
        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            usersRepository.deleteUser(id)
                .onSuccess {
                    onSuccess?.invoke()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                    onError?.invoke("Ошибка: ${error.localizedMessage}")
                }
        }
    }
}