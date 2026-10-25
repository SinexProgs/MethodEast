package data.repositories

import data.db.PostgresService
import db.AppDatabase
import domain.UsersRepository
import service.ServiceLocator

class UsersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : UsersRepository {

    override suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException()
            database.usersQueries.hasLoginPassword(login, password).executeAsOne()
        }
    }
}