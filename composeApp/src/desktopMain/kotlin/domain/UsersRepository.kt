package domain

import data.entity.UserEntity
import data.repository.AppLoginState
import kotlinx.coroutines.flow.StateFlow

interface UsersRepository {
    suspend fun tryLoginUser(login: String, password: String): Result<UserEntity>
    suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean>
    val appLoginState: StateFlow<AppLoginState>
        get
}