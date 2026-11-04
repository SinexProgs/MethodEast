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

            if (rolesRes.isSuccess) {
                val roles = rolesRes.getOrThrow()
                val loggedInUser = loggedUserRes.getOrNull() ?: _uiState.value.loggedInUser

                withContext(Dispatchers.Main) {
                    _uiState.update { current ->
                        val currentSelected = current.selectedRole
                        val selectedRole = if (currentSelected != null && roles.any { it.id == currentSelected.id }) {
                            roles.first { it.id == currentSelected.id }
                        } else {
                            roles.firstOrNull()
                        }

                        current.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = loggedInUser,
                            roles = roles,
                            selectedRole = selectedRole,
                            roleNameText = selectedRole?.name ?: "",
                            isAdmin = selectedRole?.isAdmin ?: false,
                            adminLevelText = if (selectedRole?.isAdmin == true) selectedRole.adminLevel.toString() else "0",
                            canViewUsers = selectedRole?.canViewUsers ?: false,
                            canAddProjects = selectedRole?.canAddProjects ?: false,
                            canEditProjects = selectedRole?.canEditProjects ?: false,
                            canContributeToAssignedProjects = selectedRole?.canContributeToAssignedProjects ?: false,
                            canArchiveProjects = selectedRole?.canArchiveProjects ?: false,
                            canMakeReports = selectedRole?.canMakeReports ?: false,
                            isUnsavedChangesDialogOpened = false,
                            isDeleteConfirmDialogOpened = false,
                            pendingRoleToSelect = null,
                            isPendingCreateNew = false,
                            isPendingNavigateBack = false
                        )
                    }
                }
            } else {
                val error = rolesRes.exceptionOrNull()
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.ERROR,
                            errorMessage = error?.localizedMessage ?: "Не удалось загрузить роли"
                        )
                    }
                }
            }
        }
    }

    fun onRoleClicked(role: RoleEntity) {
        val current = _uiState.value
        if (current.selectedRole?.id == role.id) return

        if (current.hasUnsavedChanges) {
            _uiState.update {
                it.copy(
                    isUnsavedChangesDialogOpened = true,
                    pendingRoleToSelect = role,
                    isPendingCreateNew = false,
                    isPendingNavigateBack = false
                )
            }
        } else {
            selectRole(role)
        }
    }

    fun onAddNewRoleClicked() {
        val current = _uiState.value
        if (current.selectedRole == null && !current.hasUnsavedChanges) return

        if (current.hasUnsavedChanges) {
            _uiState.update {
                it.copy(
                    isUnsavedChangesDialogOpened = true,
                    pendingRoleToSelect = null,
                    isPendingCreateNew = true,
                    isPendingNavigateBack = false
                )
            }
        } else {
            startCreateRole()
        }
    }

    fun onBackClicked(onCanNavigateBack: () -> Unit) {
        if (_uiState.value.hasUnsavedChanges) {
            _uiState.update {
                it.copy(
                    isUnsavedChangesDialogOpened = true,
                    pendingRoleToSelect = null,
                    isPendingCreateNew = false,
                    isPendingNavigateBack = true
                )
            }
        } else {
            onCanNavigateBack()
        }
    }

    fun confirmDiscardChanges(onNavigateBack: (() -> Unit)? = null) {
        val current = _uiState.value
        val pendingRole = current.pendingRoleToSelect
        val isPendingCreate = current.isPendingCreateNew
        val isPendingBack = current.isPendingNavigateBack

        _uiState.update {
            it.copy(
                isUnsavedChangesDialogOpened = false,
                pendingRoleToSelect = null,
                isPendingCreateNew = false,
                isPendingNavigateBack = false
            )
        }

        when {
            isPendingBack -> onNavigateBack?.invoke()
            isPendingCreate -> startCreateRole()
            pendingRole != null -> selectRole(pendingRole)
            current.selectedRole != null -> selectRole(current.selectedRole)
            else -> startCreateRole()
        }
    }

    fun dismissDiscardChanges() {
        _uiState.update {
            it.copy(
                isUnsavedChangesDialogOpened = false,
                pendingRoleToSelect = null,
                isPendingCreateNew = false,
                isPendingNavigateBack = false
            )
        }
    }

    fun selectRole(role: RoleEntity) {
        _uiState.update {
            it.copy(
                selectedRole = role,
                roleNameText = role.name,
                isAdmin = role.isAdmin,
                adminLevelText = if (role.isAdmin) role.adminLevel.toString() else "0",
                canViewUsers = role.canViewUsers,
                canAddProjects = role.canAddProjects,
                canEditProjects = role.canEditProjects,
                canContributeToAssignedProjects = role.canContributeToAssignedProjects,
                canArchiveProjects = role.canArchiveProjects,
                canMakeReports = role.canMakeReports,
                isUnsavedChangesDialogOpened = false,
                isDeleteConfirmDialogOpened = false,
                pendingRoleToSelect = null,
                isPendingCreateNew = false,
                isPendingNavigateBack = false
            )
        }
    }

    fun startCreateRole() {
        _uiState.update {
            it.copy(
                selectedRole = null,
                roleNameText = "",
                isAdmin = false,
                adminLevelText = "0",
                canViewUsers = false,
                canAddProjects = false,
                canEditProjects = false,
                canContributeToAssignedProjects = false,
                canArchiveProjects = false,
                canMakeReports = false,
                isUnsavedChangesDialogOpened = false,
                isDeleteConfirmDialogOpened = false,
                pendingRoleToSelect = null,
                isPendingCreateNew = false,
                isPendingNavigateBack = false
            )
        }
    }

    fun onRoleNameChanged(value: String) {
        _uiState.update { it.copy(roleNameText = value.take(64)) }
    }

    fun onIsAdminChanged(value: Boolean) {
        val state = _uiState.value
        if (state.isSelectedRoleReadOnly) return
        if (value && !state.canMakeAdmin) return

        _uiState.update {
            val levelText = if (value && (it.adminLevelText.isBlank() || it.adminLevelText == "-1")) {
                "0"
            } else {
                it.adminLevelText
            }
            it.copy(isAdmin = value, adminLevelText = levelText)
        }
    }

    fun onAdminLevelChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(adminLevelText = sanitized) }
    }

    fun onCanViewUsersChanged(value: Boolean) {
        _uiState.update { it.copy(canViewUsers = value) }
    }

    fun onCanAddProjectsChanged(value: Boolean) {
        _uiState.update { it.copy(canAddProjects = value) }
    }

    fun onCanEditProjectsChanged(value: Boolean) {
        _uiState.update { it.copy(canEditProjects = value) }
    }

    fun onCanContributeToAssignedProjectsChanged(value: Boolean) {
        _uiState.update { it.copy(canContributeToAssignedProjects = value) }
    }

    fun onCanArchiveProjectsChanged(value: Boolean) {
        _uiState.update { it.copy(canArchiveProjects = value) }
    }

    fun onCanMakeReportsChanged(value: Boolean) {
        _uiState.update { it.copy(canMakeReports = value) }
    }

    fun openDeleteConfirmDialog() {
        if (_uiState.value.isSelectedRoleReadOnly || _uiState.value.selectedRole == null) return
        _uiState.update { it.copy(isDeleteConfirmDialogOpened = true) }
    }

    fun dismissDeleteConfirmDialog() {
        _uiState.update { it.copy(isDeleteConfirmDialogOpened = false) }
    }

    fun getInputInvalidityReason(): String? {
        val state = _uiState.value
        val trimmedName = state.roleNameText.trim()
        if (trimmedName.isEmpty()) return "Название должности не может быть пустым"
        if (trimmedName.length > 64) return "Название должности не должно превышать 64 символа"

        if (state.isAdmin) {
            val level = state.adminLevelText.toIntOrNull()
                ?: return "Уровень администратора должен быть числом"
            val maxLevel = state.maxAdminLevel
            if (level !in 0..maxLevel) {
                return "Уровень администратора должен быть в диапазоне от 0 до $maxLevel"
            }
        }
        return null
    }

    fun saveRole(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val state = _uiState.value
        if (state.isSelectedRoleReadOnly) {
            viewModelScope.launch { onError("Недостаточно прав для редактирования этой должности") }
            return
        }

        val invalidityReason = getInputInvalidityReason()
        if (invalidityReason != null) {
            viewModelScope.launch { onError(invalidityReason) }
            return
        }

        val trimmedName = state.roleNameText.trim()
        val adminLevel: Short = if (state.isAdmin) {
            state.adminLevelText.toShortOrNull() ?: 0
        } else {
            -1
        }

        val canViewUsers = state.effectiveCanViewUsers
        val canAddProjects = state.effectiveCanAddProjects
        val canEditProjects = state.effectiveCanEditProjects
        val canContribute = state.effectiveCanContributeToAssignedProjects
        val canArchive = state.effectiveCanArchiveProjects
        val canMakeReports = state.effectiveCanMakeReports

        _uiState.update { it.copy(state = GeneralScreenState.SILENT_LOADING) }

        viewModelScope.launch(context = Dispatchers.IO) {
            if (state.isEditMode) {
                val currentRole = state.selectedRole ?: return@launch
                val result = rolesRepository.updateRole(
                    id = currentRole.id,
                    name = trimmedName,
                    adminLevel = adminLevel,
                    canViewUsers = canViewUsers,
                    canAddProjects = canAddProjects,
                    canEditProjects = canEditProjects,
                    canContributeToAssignedProjects = canContribute,
                    canArchiveProjects = canArchive,
                    canMakeReports = canMakeReports
                )

                result.onSuccess {
                    val updatedRoles = rolesRepository.getAllRoles().getOrDefault(emptyList())
                    val updatedRole = updatedRoles.find { it.id == currentRole.id } ?: RoleEntity(
                        id = currentRole.id,
                        name = trimmedName,
                        adminLevel = adminLevel,
                        canViewUsers = canViewUsers,
                        canAddProjects = canAddProjects,
                        canEditProjects = canEditProjects,
                        canContributeToAssignedProjects = canContribute,
                        canArchiveProjects = canArchive,
                        canMakeReports = canMakeReports
                    )

                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                state = GeneralScreenState.LOADED,
                                roles = updatedRoles,
                                selectedRole = updatedRole,
                                roleNameText = updatedRole.name,
                                isAdmin = updatedRole.isAdmin,
                                adminLevelText = if (updatedRole.isAdmin) updatedRole.adminLevel.toString() else "0",
                                canViewUsers = updatedRole.canViewUsers,
                                canAddProjects = updatedRole.canAddProjects,
                                canEditProjects = updatedRole.canEditProjects,
                                canContributeToAssignedProjects = updatedRole.canContributeToAssignedProjects,
                                canArchiveProjects = updatedRole.canArchiveProjects,
                                canMakeReports = updatedRole.canMakeReports
                            )
                        }
                        onSuccess("Должность \"$trimmedName\" успешно обновлена")
                    }
                }.onFailure { error ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                        onError(error.localizedMessage ?: "Ошибка при обновлении должности")
                    }
                }
            } else {
                val result = rolesRepository.insertRole(
                    name = trimmedName,
                    adminLevel = adminLevel,
                    canViewUsers = canViewUsers,
                    canAddProjects = canAddProjects,
                    canEditProjects = canEditProjects,
                    canContributeToAssignedProjects = canContribute,
                    canArchiveProjects = canArchive,
                    canMakeReports = canMakeReports
                )

                result.onSuccess { newRoleId ->
                    val updatedRoles = rolesRepository.getAllRoles().getOrDefault(emptyList())
                    val createdRole = updatedRoles.find { it.id == newRoleId } ?: RoleEntity(
                        id = newRoleId,
                        name = trimmedName,
                        adminLevel = adminLevel,
                        canViewUsers = canViewUsers,
                        canAddProjects = canAddProjects,
                        canEditProjects = canEditProjects,
                        canContributeToAssignedProjects = canContribute,
                        canArchiveProjects = canArchive,
                        canMakeReports = canMakeReports
                    )

                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                state = GeneralScreenState.LOADED,
                                roles = updatedRoles,
                                selectedRole = createdRole,
                                roleNameText = createdRole.name,
                                isAdmin = createdRole.isAdmin,
                                adminLevelText = if (createdRole.isAdmin) createdRole.adminLevel.toString() else "0",
                                canViewUsers = createdRole.canViewUsers,
                                canAddProjects = createdRole.canAddProjects,
                                canEditProjects = createdRole.canEditProjects,
                                canContributeToAssignedProjects = createdRole.canContributeToAssignedProjects,
                                canArchiveProjects = createdRole.canArchiveProjects,
                                canMakeReports = createdRole.canMakeReports
                            )
                        }
                        onSuccess("Должность \"$trimmedName\" успешно создана")
                    }
                }.onFailure { error ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                        onError(error.localizedMessage ?: "Ошибка при создании должности")
                    }
                }
            }
        }
    }

    fun deleteRole(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val state = _uiState.value
        val role = state.selectedRole ?: return
        if (state.isSelectedRoleReadOnly) {
            viewModelScope.launch { onError("Недостаточно прав для удаления этой должности") }
            return
        }

        _uiState.update {
            it.copy(
                state = GeneralScreenState.SILENT_LOADING,
                isDeleteConfirmDialogOpened = false
            )
        }

        viewModelScope.launch(context = Dispatchers.IO) {
            val result = rolesRepository.deleteRole(role.id)
            result.onSuccess {
                val updatedRoles = rolesRepository.getAllRoles().getOrDefault(emptyList())
                val nextRole = updatedRoles.firstOrNull()

                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            roles = updatedRoles,
                            selectedRole = nextRole,
                            roleNameText = nextRole?.name ?: "",
                            isAdmin = nextRole?.isAdmin ?: false,
                            adminLevelText = if (nextRole?.isAdmin == true) nextRole.adminLevel.toString() else "0",
                            canViewUsers = nextRole?.canViewUsers ?: false,
                            canAddProjects = nextRole?.canAddProjects ?: false,
                            canEditProjects = nextRole?.canEditProjects ?: false,
                            canContributeToAssignedProjects = nextRole?.canContributeToAssignedProjects ?: false,
                            canArchiveProjects = nextRole?.canArchiveProjects ?: false,
                            canMakeReports = nextRole?.canMakeReports ?: false
                        )
                    }
                    onSuccess("Должность \"${role.name}\" успешно удалена")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(state = GeneralScreenState.LOADED) }
                    val message = getErrorMessageForRoleDelete(error)
                    onError(message)
                }
            }
        }
    }

    private fun getErrorMessageForRoleDelete(error: Throwable): String {
        val message = error.message.orEmpty()
        val localized = error.localizedMessage.orEmpty()
        val combined = "$message $localized"
        if (combined.contains("violates foreign key constraint", ignoreCase = true) ||
            combined.contains("RESTRICT", ignoreCase = true) ||
            combined.contains("is still referenced", ignoreCase = true) ||
            combined.contains("users_role_id_fkey", ignoreCase = true)
        ) {
            return "Невозможно удалить должность: к ней привязаны сотрудники"
        }
        return localized.ifBlank { message }.ifBlank { "Ошибка при удалении должности" }
    }
}
