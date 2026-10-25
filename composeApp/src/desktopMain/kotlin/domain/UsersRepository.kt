package domain

import data.entity.UserEntity

interface UsersRepository {
    suspend fun tryLoginUser(login: String, password: String): Result<UserEntity>
    suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean>
}