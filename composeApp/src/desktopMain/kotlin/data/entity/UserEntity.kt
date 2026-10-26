package data.entity

import db.UserStatus

data class UserEntity(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val middleName: String?,
    val hireDateMillis: Long = System.currentTimeMillis(),
    val status: UserStatus = UserStatus.ACTIVE,
    val roleEntity: RoleEntity
)
