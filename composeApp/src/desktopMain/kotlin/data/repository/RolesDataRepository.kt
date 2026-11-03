package data.repository

import data.db.PostgresService
import data.entity.RoleEntity
import domain.RolesRepository
import service.ServiceLocator

class RolesDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : RolesRepository {
    override fun getAllRoles(): Result<List<RoleEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.rolesQueries.selectAllRoles { id, name, adminLevel, canViewUsers, canAddProjects, canEditProjects,
                                                   canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
                RoleEntity(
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
            }.executeAsList()
        }
    }
}