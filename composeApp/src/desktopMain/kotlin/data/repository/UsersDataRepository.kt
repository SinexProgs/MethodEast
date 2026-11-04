package data.repository

import data.db.PostgresService
import data.entity.UserEntity
import db.AppDatabase
import entity.UserListSortType
import domain.UsersRepository
import entity.UserStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import utils.millisToLocalDate
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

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
            ) { id, login, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel, canViewUsers,
                canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
                UserEntity.fromSelectData(
                    id = id,
                    login = login,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    status = status,
                    roleId = roleId,
                    roleName = name ?: throw NullPointerException("Роль не найдена"),
                    roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                    roleCanViewUsers = canViewUsers ?: throw NullPointerException("Роль не найдена"),
                    roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanContributeToAssignedProjects = canContributeToAssignedProjects ?: throw NullPointerException(
                        "Роль не найдена"
                    ),
                    roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                )
            }.executeAsOneOrNull() ?: throw NullPointerException("Неверный логин или пароль")
            if (user.status == UserStatus.FIRED) {
                throw Exception("Сотрудник был уволен")
            }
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
            if (user.status == UserStatus.FIRED) {
                _appLoginState.update { it.copy(isLoggedIn = false, loggedInUser = null) }
                throw Exception("Сотрудник был уволен")
            }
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

            delay(1.seconds) //TODO DELETE
            var totalCount: Long = 0
            Pair(
                database.usersQueries.selectUsersPaged(
                    searchRegex = searchRegex,
                    sortType = sortType.toString(),
                    usersPerPage = usersPerPage,
                    page = currentPage
                ) { id, login, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel, canViewUsers,
                    canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports,
                    curTotalCount ->
                    totalCount = curTotalCount
                    UserEntity.fromSelectData(
                        id = id,
                        login = login,
                        firstName = firstName,
                        lastName = lastName,
                        middleName = middleName,
                        hireDate = hireDate ?: LocalDate.MIN,
                        status = status,
                        roleId = roleId,
                        roleName = name ?: throw NullPointerException("Роль не найдена"),
                        roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                        roleCanViewUsers = canViewUsers ?: throw NullPointerException("Роль не найдена"),
                        roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanContributeToAssignedProjects = canContributeToAssignedProjects
                            ?: throw NullPointerException("Роль не найдена"),
                        roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                    )
                }.executeAsList(), totalCount
            )
        }
    }

    override suspend fun getAllUsers(): Result<List<UserEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.usersQueries.selectAllUsersWithRole { id, login, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel, canViewUsers,
                                                           canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
                UserEntity.fromSelectData(
                    id = id,
                    login = login,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    status = status,
                    roleId = roleId,
                    roleName = name ?: throw NullPointerException("Роль не найдена"),
                    roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                    roleCanViewUsers = canViewUsers ?: throw NullPointerException("Роль не найдена"),
                    roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanContributeToAssignedProjects = canContributeToAssignedProjects
                        ?: throw NullPointerException("Роль не найдена"),
                    roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                    roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                )
            }.executeAsList()
        }
    }

    override suspend fun updateUserRole(userId: Int, newRoleId: Int): Result<Unit> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.roleEntity.isAdmin)
                throw Exception("Недостаточно прав для редактирования ролей пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val targetUser = getUserByIdInternal(userId, database) ?: throw NullPointerException("Пользователь не найден")

            if (targetUser.roleEntity.adminLevel >= state.loggedInUser.roleEntity.adminLevel)
                throw Exception("Недостаточно прав для изменения роли этого пользователя")

            val assignedRole = database.rolesQueries.selectRole(newRoleId).executeAsOneOrNull() ?: throw NullPointerException("Выбранная роль не найдена")
            if (assignedRole.admin_level >= state.loggedInUser.roleEntity.adminLevel) {
                throw Exception("Нельзя назначить роль с уровнем администратора, равным или превышающим ваш")
            }

            database.usersQueries.updateUserRole(roleId = newRoleId, id = userId)
        }
    }

    override suspend fun getUserAndPasswordById(id: Int): Result<Pair<UserEntity, String>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            val loggedInUser =
                appLoginState.value.loggedInUser ?: throw NullPointerException("Пользователь не в аккаунте")
            database.usersQueries.selectWithPasswordById(
                id
            ) { id, login, password, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel, canViewUsers,
                canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
                Pair(
                    UserEntity.fromSelectData(
                        id = id,
                        login = login,
                        firstName = firstName,
                        lastName = lastName,
                        middleName = middleName,
                        hireDate = hireDate ?: LocalDate.MIN,
                        status = status,
                        roleId = roleId,
                        roleName = name ?: throw NullPointerException("Роль не найдена"),
                        roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                        roleCanViewUsers = canViewUsers ?: throw NullPointerException("Роль не найдена"),
                        roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanContributeToAssignedProjects = canContributeToAssignedProjects
                            ?: throw NullPointerException("Роль не найдена"),
                        roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                        roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
                    ),
                    if (loggedInUser.roleEntity.isAdmin && (loggedInUser.id == id || loggedInUser.roleEntity.adminLevel > adminLevel))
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
        status: UserStatus,
        roleId: Int
    ): Result<Int> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.roleEntity.isAdmin)
                throw Exception("Недостаточно прав для создания пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val assignedRole = database.rolesQueries.selectRole(roleId).executeAsOneOrNull() ?: throw NullPointerException("Выбранная роль не найдена")
            if (assignedRole.admin_level >= state.loggedInUser.roleEntity.adminLevel)
                throw Exception("Нельзя назначить роль с уровнем администратора, равным или превышающим ваш")

            database.usersQueries.insertUser(
                login = login,
                password = password,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = millisToLocalDate(hireDate),
                status = status,
                roleId = roleId).executeAsOne()
        }
    }

    override suspend fun deleteUser(id: Int): Result<Unit> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.roleEntity.isAdmin)
                throw Exception("Недостаточно прав для удаления пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val userToDelete =
                getUserByIdInternal(id, database) ?: throw NullPointerException("Удаляемого пользователя не существует")

            if (userToDelete.id == state.loggedInUser.id ||
                userToDelete.roleEntity.adminLevel >= state.loggedInUser.roleEntity.adminLevel
            ) {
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
        status: UserStatus?,
        roleId: Int?
    ): Result<Unit> {
        return runCatching {
            refreshLoggedInUser()
            val state = _appLoginState.value

            if (!state.isLoggedIn || state.loggedInUser == null)
                throw Exception("Пользователь не в аккаунте")

            if (!state.loggedInUser.roleEntity.isAdmin)
                throw Exception("Недостаточно прав для редактирования пользователей")

            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")

            val userToEdit =
                getUserByIdInternal(id, database) ?: throw NullPointerException("Редактируемого пользователя не существует")

            if (userToEdit.id != state.loggedInUser.id &&
                userToEdit.roleEntity.adminLevel >= state.loggedInUser.roleEntity.adminLevel
            ) {
                throw Exception("Недостаточно прав для редактирования этого пользователя")
            }

            if (roleId != null) {
                val assignedRole = database.rolesQueries.selectRole(roleId).executeAsOneOrNull() ?: throw NullPointerException("Выбранная роль не найдена")
                if (assignedRole.admin_level >= state.loggedInUser.roleEntity.adminLevel)
                    throw Exception("Нельзя назначить роль с уровнем администратора, равным или превышающим ваш")
            }

            database.usersQueries.updateUser(
                login = login,
                password = password,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = if (hireDate == null) null else millisToLocalDate(hireDate),
                status = status,
                roleId = roleId,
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
        ) { id, login, firstName, lastName, middleName, hireDate, status, roleId, name, adminLevel, canViewUsers,
            canAddProjects, canEditProjects, canContributeToAssignedProjects, canArchiveProjects, canMakeReports ->
            UserEntity.fromSelectData(
                id = id,
                login = login,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDate = hireDate ?: LocalDate.MIN,
                status = status,
                roleId = roleId,
                roleName = name ?: throw NullPointerException("Роль не найдена"),
                roleAdminLevel = adminLevel ?: throw NullPointerException("Роль не найдена"),
                roleCanViewUsers = canViewUsers ?: throw NullPointerException("Роль не найдена"),
                roleCanAddProjects = canAddProjects ?: throw NullPointerException("Роль не найдена"),
                roleCanEditProjects = canEditProjects ?: throw NullPointerException("Роль не найдена"),
                roleCanContributeToAssignedProjects = canContributeToAssignedProjects
                    ?: throw NullPointerException("Роль не найдена"),
                roleCanArchiveProjects = canArchiveProjects ?: throw NullPointerException("Роль не найдена"),
                roleCanMakeReports = canMakeReports ?: throw NullPointerException("Роль не найдена"),
            )
        }.executeAsOneOrNull()
}