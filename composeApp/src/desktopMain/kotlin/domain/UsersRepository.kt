package domain

import data.entity.UserEntity
import data.repository.AppLoginState
import kotlinx.coroutines.flow.StateFlow

interface UsersRepository {
    val appLoginState: StateFlow<AppLoginState>
        get

    fun getLoggedInUser(): UserEntity?
    suspend fun tryLoginUser(login: String, password: String): Result<UserEntity>
    suspend fun refreshLoggedInUser(): Result<UserEntity>
    suspend fun tryLogoutCurrentUser(): Result<UserEntity>
    suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean>
    suspend fun getAllUsers(): Result<List<UserEntity>>
    suspend fun searchUsersPaged(
        searchQuery: String,
        currentPage: Long,
        usersPerPage: Long
    ): Result<Pair<List<UserEntity>, Long>>

    suspend fun getUserAndPasswordById(id: Int): Result<Pair<UserEntity, String>>
    suspend fun insertUser(
        login: String,
        password: String,
        firstName: String,
        lastName: String,
        middleName: String?,
        hireDate: Long,
    ): Result<Int>
    suspend fun deleteUser(id: Int): Result<Unit>
    suspend fun updateUser(
        id: Int,
        login: String?,
        password: String?,
        firstName: String?,
        lastName: String?,
        middleName: String?,
        hireDate: Long?
    ): Result<Unit>
}
