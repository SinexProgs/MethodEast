package domain

import data.entity.RoleEntity

interface RolesRepository {
    fun getRoleById(id: Int): Result<RoleEntity>
    fun getAllRoles(): Result<List<RoleEntity>>
}