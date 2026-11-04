package data.repository

import data.db.PostgresService
import data.entity.RoleEntity
import domain.RolesRepository
import service.ServiceLocator

class RolesDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : RolesRepository {
    override fun getRoleById(id: Int): Result<RoleEntity> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.selectRole(id, ::RoleEntity).executeAsOneOrNull() ?: throw NullPointerException("Роли не существует")
        }
    }

    override fun getAllRoles(): Result<List<RoleEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.selectAllRoles(::RoleEntity).executeAsList()
        }
    }

    override suspend fun insertRole(
        name: String,
        adminLevel: Short,
        canViewUsers: Boolean,
        canAddProjects: Boolean,
        canEditProjects: Boolean,
        canContributeToAssignedProjects: Boolean,
        canArchiveProjects: Boolean,
        canMakeReports: Boolean
    ): Result<Int> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.insertRole(
                name = name,
                adminLevel = adminLevel,
                canViewUsers = canViewUsers,
                canAddProjects = canAddProjects,
                canEditProjects = canEditProjects,
                canContributeToAssignedProjects = canContributeToAssignedProjects,
                canArchiveProjects = canArchiveProjects,
                canMakeReports = canMakeReports
            ).executeAsOne()
        }
    }

    override suspend fun updateRole(
        id: Int,
        name: String,
        adminLevel: Short,
        canViewUsers: Boolean,
        canAddProjects: Boolean,
        canEditProjects: Boolean,
        canContributeToAssignedProjects: Boolean,
        canArchiveProjects: Boolean,
        canMakeReports: Boolean
    ): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.updateRole(
                id = id,
                name = name,
                adminLevel = adminLevel,
                canViewUsers = canViewUsers,
                canAddProjects = canAddProjects,
                canEditProjects = canEditProjects,
                canContributeToAssignedProjects = canContributeToAssignedProjects,
                canArchiveProjects = canArchiveProjects,
                canMakeReports = canMakeReports
            )
        }
    }

    override suspend fun deleteRole(id: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.deleteRole(id)
        }
    }
}
