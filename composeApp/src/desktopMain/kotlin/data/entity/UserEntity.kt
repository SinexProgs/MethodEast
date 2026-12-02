package data.entity

import utils.localDateToMillis
import java.time.LocalDate

data class UserEntity(
    val id: Int,
    val login: String,
    val firstName: String,
    val lastName: String,
    val middleName: String?,
    val hireDateMillis: Long = System.currentTimeMillis(),
    val isAdmin: Boolean = false
) {
    val fullNameString = "$lastName $firstName".let {
        if (middleName == null) it else "$it $middleName"
    }

    companion object {
        fun fromSelectData(
            id: Int,
            login: String,
            firstName: String,
            lastName: String,
            middleName: String?,
            hireDate: LocalDate = LocalDate.now(),
            isAdmin: Boolean
        ): UserEntity {
            return UserEntity(
                id = id,
                login = login,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDateMillis = localDateToMillis(hireDate),
                isAdmin = isAdmin
            )
        }
    }
}
