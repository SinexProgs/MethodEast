package domain

import data.entity.RoleEntity

interface RolesRepository {
    fun getRoleById(id: Int): Result<RoleEntity>
    fun getAllRoles(): Result<List<RoleEntity>>
    suspend fun insertRole(
        name: String,
        adminLevel: Short,
        canViewUsers: Boolean,
        canAddProjects: Boolean,
        canEditProjects: Boolean,
        canContributeToAssignedProjects: Boolean,
        canArchiveProjects: Boolean,
        canMakeReports: Boolean
    ): Result<Int>
    suspend fun updateRole(
        id: Int,
        name: String,
        adminLevel: Short,
        canViewUsers: Boolean,
        canAddProjects: Boolean,
        canEditProjects: Boolean,
        canContributeToAssignedProjects: Boolean,
        canArchiveProjects: Boolean,
        canMakeReports: Boolean
    ): Result<Unit>
    suspend fun deleteRole(id: Int): Result<Unit>
}
