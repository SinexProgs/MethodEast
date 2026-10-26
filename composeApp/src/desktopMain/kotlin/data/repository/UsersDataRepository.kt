package data.repository

import data.db.PostgresService
import data.entity.RoleEntity
import data.entity.UserEntity
import domain.UsersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import java.time.ZoneOffset

data class AppLoginState(
    val isLoggedIn: Boolean = false,
    val loggedUser: UserEntity? = null,
)

class UsersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : UsersRepository {
    private val _appLoginState = MutableStateFlow(AppLoginState())
    override val appLoginState: StateFlow<AppLoginState> by lazy { _appLoginState.asStateFlow() }

    override suspend fun tryLoginUser(login: String, password: String): Result<UserEntity> {
        return runCatching {
            val state = _appLoginState.value

            if (state.isLoggedIn)
                throw Exception("Пользователь уже в аккаунте")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            val user = database.usersQueries.getByLoginPassword(
                login,
                password
            ) { id, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel,
                canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
                UserEntity(
                    id = id,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDateMillis = hireDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli() ?: 0,
                    status = status,
                    roleEntity = RoleEntity(
                        id = roleId,
                        name = name ?: throw NullPointerException("Роль не найдена"),
                        adminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                        canAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                        canEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                        canContributeToAssignedProjects = canContributeToAssignedProjects ?: throw NullPointerException("Роль не найдена"),
                        canArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                        canMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                    )
                )
            }.executeAsOneOrNull() ?: throw NullPointerException("Неверный логин или пароль")
            _appLoginState.update { it.copy(isLoggedIn = true, loggedUser = user) }

            user
        }
    }

    override suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.usersQueries.hasLoginPassword(login, password).executeAsOne()
        }
    }
}