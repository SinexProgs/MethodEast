package data.entity

data class UserEntity(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val middleName: String?,
    val hire_date: Date
)
