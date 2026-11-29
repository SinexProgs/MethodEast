package data.repository

import data.db.PostgresService
import data.entity.UserEntity
import db.AppDatabase
import domain.UsersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import utils.millisToLocalDate
import java.time.LocalDate

data class AppLoginState(
    val isLoggedIn: Boolean = false,
    val loggedInUser: UserEntity? = null,
)

private val multipleWhitespaceRegex = """\s+""".toRegex()

class UsersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : UsersRepository {
    private val _appLoginState = MutableStateFlow(AppLoginState())
    override val appLoginState: StateFlow<AppLoginState> = _appLoginState.asStateFlow()

    override fun getLoggedInUser(): UserEntity? = _appLoginState.value.loggedInUser

    override suspend fun tryLoginUser(login: String, password: String): Result<UserEntity> {
        return runCatching {
            val state = _appLoginState.value

            if (state.isLoggedIn)
                throw Exception("Пользователь уже в аккаунте")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            val user = database.usersQueries.selectByLoginPassword(
                login,
                password
            ) { id, login, firstName, lastName, middleName, hireDate, isAdmin ->
                UserEntity.fromSelectData(
                    id = id,
                    login = login,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    isAdmin = isAdmin,
                )
            }.executeAsOneOrNull() ?: throw NullPointerException("Неверный логин или пароль")
            _appLoginState.update { it.copy(isLoggedIn = true, loggedInUser = user) }

            user
        }
    }

    override suspend fun refreshLoggedInUser(): Result<UserEntity> {
        return runCatching {
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            val user = getUserByIdInternal(state.loggedInUser.id)
                ?: throw NullPointerException("Пользователя больше не существует")
            _appLoginState.update { it.copy(isLoggedIn = true, loggedInUser = user) }

            user
        }
    }

    override suspend fun tryLogoutCurrentUser(): Result<UserEntity> {
        return runCatching {
            val state = _appLoginState.value

            if (!state.isLoggedIn)
                throw Exception("Пользователь ещё не в аккаунте")

            val user = state.loggedInUser ?: throw NullPointerException("Пользователя не существовало")
            _appLoginState.update { it.copy(isLoggedIn = false, loggedInUser = null) }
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
                    usersPerPage = usersPerPage,
                    page = currentPage
                ) { id, login, firstName, lastName, middleName, hireDate, isAdmin, curTotalCount ->
                    totalCount = curTotalCount
                    UserEntity.fromSelectData(
                        id = id,
                        login = login,
                        firstName = firstName,
                        lastName = lastName,
                        middleName = middleName,
                        hireDate = hireDate ?: LocalDate.MIN,
                        isAdmin = isAdmin
                    )
                }.executeAsList(), totalCount
            )
        }
    }

    override suspend fun getAllUsers(): Result<List<UserEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.usersQueries.selectAllUsersWithRole { id, login, firstName, lastName, middleName, hireDate, isAdmin ->
                UserEntity.fromSelectData(
                    id = id,
                    login = login,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    isAdmin = isAdmin
                )
            }.executeAsList()
        }
    }

    override suspend fun getUserAndPasswordById(id: Int): Result<Pair<UserEntity, String>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            val loggedInUser =
                appLoginState.value.loggedInUser ?: throw NullPointerException("Пользователь не в аккаунте")
            database.usersQueries.selectWithPasswordById(
                id
            ) { id, login, password, firstName, lastName, middleName, hireDate, isAdmin ->
                Pair(
                    UserEntity.fromSelectData(
                        id = id,
                        login = login,
                        firstName = firstName,
                        lastName = lastName,
                        middleName = middleName,
                        hireDate = hireDate ?: LocalDate.MIN,
                        isAdmin = isAdmin,
                    ),
                    if (loggedInUser.isAdmin && (loggedInUser.id == id || !isAdmin))
                        password
                    else
                        ""
                )
            }.executeAsOneOrNull() ?: throw NullPointerException("Пользователь не был найден")
        }
    }

    override suspend fun insertUser(
        login: String,
        password: String,
        firstName: String,
        lastName: String,
        middleName: String?,
        hireDate: Long,
    ): Result<Int> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.isAdmin)
                throw Exception("Недостаточно прав для создания пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            database.usersQueries.insertUser(
                login = login,
                password = password,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = millisToLocalDate(hireDate),
                isAdmin = false
            ).executeAsOne()
        }
    }

    override suspend fun deleteUser(id: Int): Result<Unit> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.isAdmin)
                throw Exception("Недостаточно прав для удаления пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val userToDelete =
                getUserByIdInternal(id, database) ?: throw NullPointerException("Удаляемого пользователя не существует")

            if (!state.loggedInUser.isAdmin || userToDelete.id == state.loggedInUser.id || userToDelete.isAdmin) {
                throw Exception("Недостаточно прав для удаления этого пользователя")
            }

            database.usersQueries.deleteUser(id)
        }
    }

    override suspend fun updateUser(
        id: Int,
        login: String?,
        password: String?,
        firstName: String?,
        lastName: String?,
        middleName: String?,
        hireDate: Long?,
    ): Result<Unit> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.isAdmin)
                throw Exception("Недостаточно прав для редактирования пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val userToEdit =
                getUserByIdInternal(id, database)
                    ?: throw NullPointerException("Редактируемого пользователя не существует")

            if (!state.loggedInUser.isAdmin || userToEdit.id == state.loggedInUser.id || userToEdit.isAdmin) {
                throw Exception("Недостаточно прав для редактирования этого пользователя")
            }

            database.usersQueries.updateUser(
                login = login,
                password = password,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = if (hireDate == null) null else millisToLocalDate(hireDate),
                isAdmin = null,
                id = id
            )
        }
    }

    fun getUserById(id: Int) = getUserByIdInternal(id)

    private fun getUserByIdInternal(
        id: Int,
        database: AppDatabase = postgresService.database
            ?: throw NullPointerException("База данных не инициализирована")
    ): UserEntity? =
        database.usersQueries.selectById(
            id
        ) { id, login, firstName, lastName, middleName, hireDate, isAdmin ->
            UserEntity.fromSelectData(
                id = id,
                login = login,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = hireDate ?: LocalDate.MIN,
                isAdmin = isAdmin,
            )
        }.executeAsOneOrNull()
}