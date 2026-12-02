package data.repository

import data.db.PostgresService
import data.entity.UserEntity
import domain.ProjectStageMembersRepository
import service.ServiceLocator
import java.time.LocalDate

class ProjectStageMembersDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : ProjectStageMembersRepository {
    override suspend fun getAllStageMembers(): Result<List<Pair<Int, Int>>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStageMembersQueries.selectAllStageMembers { stageId, userId ->
                Pair(stageId, userId)
            }.executeAsList()
        }
    }
    override suspend fun getMembersByStageId(stageId: Int): Result<List<UserEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStageMembersQueries.selectMembersByStageId(stageId) { id, login, firstName, lastName, middleName, hireDate, isAdmin ->
                UserEntity.fromSelectData(
                    id = id,
                    login = login,
                    firstName = firstName,
                    lastName = lastName,
                    middleName = middleName,
                    hireDate = hireDate ?: LocalDate.MIN,
                    isAdmin = isAdmin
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
