package data.repository

import data.db.PostgresService
import data.entity.UserEntity
import domain.UsersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import service.ServiceLocator

data class AppLoginState(
    val isLoggedIn: Boolean = false,
    //val
)

class UsersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : UsersRepository {
    private val _appLoginState = MutableStateFlow(AppLoginState())
    val appLoginState: StateFlow<AppLoginState> = _appLoginState.asStateFlow()

    override suspend fun tryLoginUser(login: String, password: String): Result<UserEntity> {
        val state = _appLoginState.value

        if (state.isLoggedIn)
            return Result.failure(Exception("Пользователь уже в аккаунте"))

        return Result.failure(Exception("динаху"))
    }

    override suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException()
            database.usersQueries.hasLoginPassword(login, password).executeAsOne()
        }
    }
}