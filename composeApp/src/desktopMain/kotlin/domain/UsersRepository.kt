package domain

interface UsersRepository {
    suspend fun hasUserWithLoginPassword(login: String, password: String): Result<Boolean>
}