package ui.roles

import data.entity.RoleEntity
import data.entity.UserEntity
import domain.RolesRepository
import domain.UsersRepository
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

class RolesViewModel(
    private val rolesRepository: RolesRepository = ServiceLocator.get(),
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<RolesUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(
        RolesUiState(
            loggedInUser = usersRepository.getLoggedInUser() ?: UserEntity(
                id = -1,
                login = "admin",
                firstName = "Администратор",
                lastName = "Системы",
                middleName = null,
                roleEntity = RoleEntity(
                    id = 1,
                    name = "Главный администратор",
                    adminLevel = 100,
                    canViewUsers = true,
                    canAddProjects = true,
                    canEditProjects = true,
                    canContributeToAssignedProjects = true,
                    canArchiveProjects = true,
                    canMakeReports = true
                )
            )
        )
    )
    override val uiState: StateFlow<RolesUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        _uiState.update { it.copy(state = GeneralScreenState.LOADING, errorMessage = null) }

        viewModelScope.launch(context = Dispatchers.IO) {
            val loggedUserRes = usersRepository.refreshLoggedInUser()
            val rolesRes = rolesRepository.getAllRoles()
            val usersRes = usersRepository.getAllUsers()

            if (rolesRes.isSuccess && usersRes.isSuccess) {
                val roles = rolesRes.getOrThrow()
                val users = usersRes.getOrThrow()
                val loggedInUser = loggedUserRes.getOrNull() ?: _uiState.value.loggedInUser

                _uiState.update {
                    it.copy(
                        state = GeneralScreenState.LOADED,
                        loggedInUser = loggedInUser,
                        roles = roles,
                        users = users
                    )
                }
            } else {
                val error = rolesRes.exceptionOrNull() ?: usersRes.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        state = GeneralScreenState.ERROR,
                        errorMessage = error?.localizedMessage ?: "Не удалось загрузить данные"
                    )
                }
            }
        }
    }

    fun onTabSelected(tab: RolesScreenTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchText = query) }
    }

    fun onRoleFilterChanged(roleId: Int?) {
        _uiState.update { it.copy(selectedRoleIdFilter = roleId) }
    }

    fun filterByRoleAndSwitchToUsers(roleId: Int) {
        _uiState.update {
            it.copy(
                selectedTab = RolesScreenTab.USERS,
                selectedRoleIdFilter = roleId
            )
        }
    }

    fun openChangeRoleDialog(user: UserEntity) {
        if (!_uiState.value.canEditUserRole(user)) return
        _uiState.update {
            it.copy(
                userToEditRole = user,
                selectedNewRoleId = user.roleEntity.id
            )
        }
    }

    fun closeChangeRoleDialog() {
        _uiState.update {
            it.copy(
                userToEditRole = null,
                selectedNewRoleId = null
            )
        }
    }

    fun onNewRoleSelected(roleId: Int) {
        _uiState.update { it.copy(selectedNewRoleId = roleId) }
    }

    fun confirmChangeRole(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val state = _uiState.value
        val user = state.userToEditRole ?: return
        val newRoleId = state.selectedNewRoleId ?: return

        if (newRoleId == user.roleEntity.id) {
            closeChangeRoleDialog()
            return
        }

        _uiState.update { it.copy(isUpdatingRole = true) }

        viewModelScope.launch(context = Dispatchers.IO) {
            val result = usersRepository.updateUserRole(user.id, newRoleId)
            result.onSuccess {
                val updatedUsersRes = usersRepository.getAllUsers()
                val updatedRolesRes = rolesRepository.getAllRoles()
                val newRole = state.roles.find { it.id == newRoleId }
                val newRoleName = newRole?.name ?: "новая роль"
                val fullName = "${user.lastName} ${user.firstName}"

                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isUpdatingRole = false,
                            userToEditRole = null,
                            selectedNewRoleId = null,
                            users = updatedUsersRes.getOrDefault(it.users),
                            roles = updatedRolesRes.getOrDefault(it.roles)
                        )
                    }
                    onSuccess("Должность сотрудника $fullName изменена на \"$newRoleName\"")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isUpdatingRole = false) }
                    onError(error.localizedMessage ?: "Ошибка при изменении должности")
                }
            }
        }
    }
}
