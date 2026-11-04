package ui.roles

import data.entity.RoleEntity
import data.entity.UserEntity
import ui.entity.GeneralScreenState

enum class RolesScreenTab() {
    ROLES,
    USERS
}

data class RolesUiState(
    val loggedInUser: UserEntity,
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val roles: List<RoleEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val selectedTab: RolesScreenTab = RolesScreenTab.ROLES,
    val selectedRoleIdFilter: Int? = null,
    val searchText: String = "",
    val userToEditRole: UserEntity? = null,
    val selectedNewRoleId: Int? = null,
    val isUpdatingRole: Boolean = false
) {
    fun canEditUserRole(user: UserEntity): Boolean {
        if (!loggedInUser.roleEntity.isAdmin) return false
        if (user.id == loggedInUser.id) return false
        return user.roleEntity.adminLevel < loggedInUser.roleEntity.adminLevel
    }

    val assignableRoles: List<RoleEntity>
        get() = roles.filter { it.adminLevel < loggedInUser.roleEntity.adminLevel }

    val filteredUsers: List<UserEntity>
        get() {
            var list = users
            if (selectedRoleIdFilter != null) {
                list = list.filter { it.roleEntity.id == selectedRoleIdFilter }
            }
            if (searchText.isNotBlank()) {
                val query = searchText.trim().lowercase()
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
