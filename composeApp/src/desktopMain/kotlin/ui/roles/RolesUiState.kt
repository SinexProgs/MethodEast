package ui.roles

import data.entity.RoleEntity
import data.entity.UserEntity
import ui.entity.GeneralScreenState

enum class RolesScreenTab(val displayName: String) {
    ROLES("Должности"),
    USERS("Сотрудники и роли")
}

data class RolesUiState(
    val loggedInUser: UserEntity,
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val roles: List<RoleEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val selectedTab: RolesScreenTab = RolesScreenTab.ROLES,
    val selectedRoleIdFilter: Int? = null,
    val searchQuery: String = "",
    val userToEditRole: UserEntity? = null,
    val selectedNewRoleId: Int? = null,
    val isUpdatingRole: Boolean = false
) {
    fun canEditUserRole(user: UserEntity): Boolean {
        if (!loggedInUser.roleEntity.isAdmin) return false
        if (user.id == loggedInUser.id) return false
        return user.roleEntity.adminLevel < loggedInUser.roleEntity.adminLevel
    }

    fun getEditRoleDisabledReason(user: UserEntity): String? {
        if (!loggedInUser.roleEntity.isAdmin) return "Требуются права администратора"
        if (user.id == loggedInUser.id) return "Нельзя изменить роль самому себе"
        if (user.roleEntity.adminLevel >= loggedInUser.roleEntity.adminLevel) {
            return "Нельзя изменить роль пользователю с равным или более высоким уровнем доступа (${user.roleEntity.adminLevel} >= ${loggedInUser.roleEntity.adminLevel})"
        }
        return null
    }

    val assignableRoles: List<RoleEntity>
        get() = roles.filter { it.adminLevel < loggedInUser.roleEntity.adminLevel }

    val filteredUsers: List<UserEntity>
        get() {
            var list = users
            if (selectedRoleIdFilter != null) {
                list = list.filter { it.roleEntity.id == selectedRoleIdFilter }
            }
            if (searchQuery.isNotBlank()) {
                val query = searchQuery.trim().lowercase()
                list = list.filter { user ->
                    val fullName = "${user.lastName} ${user.firstName} ${user.middleName ?: ""}".lowercase()
                    fullName.contains(query) || user.login.lowercase().contains(query)
                }
            }
            return list
        }

    fun getUserCountForRole(roleId: Int): Int {
        return users.count { it.roleEntity.id == roleId }
    }
}
