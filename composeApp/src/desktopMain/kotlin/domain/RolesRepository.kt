package domain

import data.entity.RoleEntity

interface RolesRepository {
    fun getAllRoles(): Result<List<RoleEntity>>
}