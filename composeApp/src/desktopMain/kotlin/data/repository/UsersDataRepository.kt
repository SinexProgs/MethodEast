package data.repository

import data.db.PostgresService
import data.entity.UserEntity
import entity.UserListSortType
import domain.UsersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import java.time.LocalDate

data class AppLoginState(
    val isLoggedIn: Boolean = false,
    val loggedUser: UserEntity? = null,
)

private val multipleWhitespaceRegex = """\s+""".toRegex()

class UsersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : UsersRepository {
    private val _appLoginState = MutableStateFlow(AppLoginState())
    override val appLoginState: StateFlow<AppLoginState> = _appLoginState.asStateFlow()

    override fun getLoggedUser(): UserEntity? = _appLoginState.value.loggedUser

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
                UserEntity.fromSelectData(
                    id = id,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    status = status,
                    roleId = roleId,
                    roleName = name ?: throw NullPointerException("Роль не найдена"),
                    roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                    roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanContributeToAssignedProjects = canContributeToAssignedProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                )
            }.executeAsOneOrNull() ?: throw NullPointerException("Неверный логин или пароль")
            _appLoginState.update { it.copy(isLoggedIn = true, loggedUser = user) }

            user
        }
    }

    override suspend fun tryLogoutCurrentUser(): Result<UserEntity> {
        return runCatching {
            val state = _appLoginState.value

            if (!state.isLoggedIn)
                throw Exception("Пользователь ещё не в аккаунте")

            val user = state.loggedUser ?: throw NullPointerException("Пользователя не существовало")
            _appLoginState.update { it.copy(isLoggedIn = false, loggedUser = null) }
            user
        }
    }

    override suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.usersQueries.hasLoginPassword(login, password).executeAsOne()
        }
    }

    override suspend fun searchUsersPaged(
        searchQuery: String,
        sortType: UserListSortType,
        currentPage: Long,
        usersPerPage: Long
    ): Result<Pair<List<UserEntity>, Long>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val searchRegex: String?
            if (searchQuery.isBlank())
                searchRegex = null
            else {
                searchRegex = """\y.*(${searchQuery.replace(multipleWhitespaceRegex, "|")}).*\y"""
            }

            var totalCount: Long = 0
            Pair(
                database.usersQueries.selectUsersPaged(
                    searchRegex = searchRegex,
                    sortType = sortType.toString(),
                    usersPerPage = usersPerPage,
                    page = currentPage
                ) { id, login, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel,
                    canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports,
                    curTotalCount ->
                    totalCount = curTotalCount
                    UserEntity.fromSelectData(
                        id = id,
                        firstName = firstName,
                        lastName = lastName,
                        middleName = middleName,
                        hireDate = hireDate ?: LocalDate.MIN,
                        status = status,
                        roleId = roleId,
                        roleName = name ?: throw NullPointerException("Роль не найдена"),
                        roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                        roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanContributeToAssignedProjects = canContributeToAssignedProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                    )
                }.executeAsList(), totalCount)
        }
    }
}