package data.repository

import data.db.PostgresService
import data.entity.RoleEntity
import data.entity.UserEntity
import domain.ProjectStageMembersRepository
import service.ServiceLocator

class ProjectStageMembersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : ProjectStageMembersRepository {
    override suspend fun getMembersByStageId(stageId: Int): Result<List<UserEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStageMembersQueries.selectMembersByStageId(stageId) { id, login, first_name, last_name, middle_name, role_id, role_name, admin_level, can_view_users, can_add_projects, can_edit_projects, can_contribute_to_assigned_projects, can_archive_projects, can_make_reports ->
                val role = RoleEntity(
                    id = role_id,
                    name = role_name,
                    adminLevel = admin_level,
                    canViewUsers = can_view_users,
                    canAddProjects = can_add_projects,
                    canEditProjects = can_edit_projects,
                    canContributeToAssignedProjects = can_contribute_to_assigned_projects,
                    canArchiveProjects = can_archive_projects,
                    canMakeReports = can_make_reports
                )
                UserEntity(
                    id = id,
                    login = login,
                    firstName = first_name,
                    lastName = last_name,
                    middleName = middle_name,
                    roleEntity = role
                )
            }.executeAsList()
        }
    }

    override suspend fun addMember(stageId: Int, userId: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStageMembersQueries.insertMember(stageId = stageId, userId = userId)
        }
    }

    override suspend fun removeMember(stageId: Int, userId: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStageMembersQueries.deleteMember(stageId = stageId, userId = userId)
        }
    }
}
