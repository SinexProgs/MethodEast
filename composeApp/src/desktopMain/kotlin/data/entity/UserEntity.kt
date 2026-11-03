package data.entity

import entity.UserStatus
import java.time.LocalDate
import java.time.ZoneOffset

data class UserEntity(
    val id: Int,
    val login: String,
    val firstName: String,
    val lastName: String,
    val middleName: String?,
    val hireDateMillis: Long = System.currentTimeMillis(),
    val status: UserStatus = UserStatus.ACTIVE,
    val roleEntity: RoleEntity
) {
    companion object {
        fun fromSelectData(
            id: Int,
            login: String,
            firstName: String,
            lastName: String,
            middleName: String?,
            hireDate: LocalDate = LocalDate.now(),
            status: UserStatus = UserStatus.ACTIVE,
            roleId: Int,
            roleName: String,
            roleAdminLevel: Short,
            roleCanViewUsers: Boolean,
            roleCanAddProjects: Boolean,
            roleCanEditProjects: Boolean,
            roleCanContributeToAssignedProjects: Boolean,
            roleCanArchiveProjects: Boolean,
            roleCanMakeReports: Boolean,
        ): UserEntity {
            return UserEntity(
                id = id,
                login = login,
                firstName = firstName,
                lastName = lastName,
                middleName = middleName,
                hireDateMillis = hireDate.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli() ?: 0,
                status = status,
                roleEntity = RoleEntity(
                    id = roleId,
                    name = roleName,
                    adminLevel = roleAdminLevel,
                    canViewUsers = roleCanViewUsers,
                    canAddProjects = roleCanAddProjects,
                    canEditProjects = roleCanEditProjects,
                    canContributeToAssignedProjects = roleCanContributeToAssignedProjects,
                    canArchiveProjects = roleCanArchiveProjects,
                    canMakeReports = roleCanMakeReports,
                )
            )
        }
    }
}
