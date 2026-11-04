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
}