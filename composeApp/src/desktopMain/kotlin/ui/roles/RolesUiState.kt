package ui.roles

import data.entity.RoleEntity
import data.entity.UserEntity
import ui.entity.GeneralScreenState

data class RolesUiState(
    val loggedInUser: UserEntity,
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val roles: List<RoleEntity> = emptyList(),
    val selectedRole: RoleEntity? = null,
    val roleNameText: String = "",
    val isAdmin: Boolean = false,
    val adminLevelText: String = "0",
    val canViewUsers: Boolean = false,
    val canAddProjects: Boolean = false,
    val canEditProjects: Boolean = false,
    val canContributeToAssignedProjects: Boolean = false,
    val canArchiveProjects: Boolean = false,
    val canMakeReports: Boolean = false,
    val isUnsavedChangesDialogOpened: Boolean = false,
    val isDeleteConfirmDialogOpened: Boolean = false,
    val pendingRoleToSelect: RoleEntity? = null,
    val isPendingCreateNew: Boolean = false,
    val isPendingNavigateBack: Boolean = false
) {
    val isEditMode: Boolean
        get() = selectedRole != null

    fun isRoleReadOnly(role: RoleEntity?): Boolean {
        if (!loggedInUser.roleEntity.isAdmin) return true
        if (role == null) return false
        return role.adminLevel >= loggedInUser.roleEntity.adminLevel
    }

    val isSelectedRoleReadOnly: Boolean
        get() = isRoleReadOnly(selectedRole)

    val maxAdminLevel: Int
        get() = (loggedInUser.roleEntity.adminLevel - 1).coerceAtLeast(0)

    val canMakeAdmin: Boolean
        get() = loggedInUser.roleEntity.adminLevel > 0

    val adminLevelHint: String
        get() = "(значение от 0 до $maxAdminLevel)"

    val hasUnsavedChanges: Boolean
        get() {
            val role = selectedRole
            return if (role == null) {
                roleNameText.isNotBlank() || isAdmin ||
                        canViewUsers || canAddProjects || canEditProjects ||
                        canContributeToAssignedProjects || canArchiveProjects || canMakeReports
            } else {
                roleNameText != role.name ||
                        isAdmin != role.isAdmin ||
                        (isAdmin && adminLevelText != role.adminLevel.toString()) ||
                        (!isAdmin && (
                                canViewUsers != role.canViewUsers ||
                                canAddProjects != role.canAddProjects ||
                                canEditProjects != role.canEditProjects ||
                                canContributeToAssignedProjects != role.canContributeToAssignedProjects ||
                                canArchiveProjects != role.canArchiveProjects ||
                                canMakeReports != role.canMakeReports
                        ))
            }
        }

    val effectiveCanViewUsers: Boolean
        get() = isAdmin || canViewUsers

    val effectiveCanAddProjects: Boolean
        get() = isAdmin || canAddProjects

    val effectiveCanEditProjects: Boolean
        get() = isAdmin || canEditProjects

    val effectiveCanContributeToAssignedProjects: Boolean
        get() = isAdmin || canContributeToAssignedProjects

    val effectiveCanArchiveProjects: Boolean
        get() = isAdmin || canArchiveProjects

    val effectiveCanMakeReports: Boolean
        get() = isAdmin || canMakeReports

    companion object {
        fun fromRole(role: RoleEntity, loggedInUser: UserEntity, roles: List<RoleEntity>): RolesUiState {
            return RolesUiState(
                loggedInUser = loggedInUser,
                state = GeneralScreenState.LOADED,
                roles = roles,
                selectedRole = role,
                roleNameText = role.name,
                isAdmin = role.isAdmin,
                adminLevelText = if (role.isAdmin) role.adminLevel.toString() else "0",
                canViewUsers = role.canViewUsers,
                canAddProjects = role.canAddProjects,
                canEditProjects = role.canEditProjects,
                canContributeToAssignedProjects = role.canContributeToAssignedProjects,
                canArchiveProjects = role.canArchiveProjects,
                canMakeReports = role.canMakeReports
            )
        }
    }
}
