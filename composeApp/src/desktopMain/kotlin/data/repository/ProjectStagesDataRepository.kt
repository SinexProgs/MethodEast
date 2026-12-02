package data.repository

import data.db.PostgresService
import data.entity.ProjectStageEntity
import domain.ProjectStagesRepository
import entity.StageStatus
import service.ServiceLocator
import java.time.LocalDate

class ProjectStagesDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : ProjectStagesRepository {
    override suspend fun getAllStages(): Result<List<ProjectStageEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStagesQueries.selectAllStages { id, projId, name, taskDescription, plannedStartDate, plannedEndDate, actualStartDate, actualEndDate, status ->
                ProjectStageEntity(
                    id = id,
                    projectId = projId,
                    name = name,
                    taskDescription = taskDescription,
                    plannedStartDate = plannedStartDate,
                    plannedEndDate = plannedEndDate,
                    actualStartDate = actualStartDate,
                    actualEndDate = actualEndDate,
                    status = status
                )
            }.executeAsList()
        }
    }

    override suspend fun getStagesByProjectId(projectId: Int): Result<List<ProjectStageEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStagesQueries.selectStagesByProjectId(projectId) { id, projId, name, taskDescription, plannedStartDate, plannedEndDate, actualStartDate, actualEndDate, status ->
                ProjectStageEntity(
                    id = id,
                    projectId = projId,
                    name = name,
                    taskDescription = taskDescription,
                    plannedStartDate = plannedStartDate,
                    plannedEndDate = plannedEndDate,
                    actualStartDate = actualStartDate,
                    actualEndDate = actualEndDate,
                    status = status
                )
            }.executeAsList()
        }
    }

    override suspend fun insertStage(
        projectId: Int,
        name: String,
        taskDescription: String?,
        plannedStartDate: LocalDate,
        plannedEndDate: LocalDate,
        actualStartDate: LocalDate?,
        actualEndDate: LocalDate?,
        status: StageStatus
    ): Result<Int> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStagesQueries.insertStage(
                projectId = projectId,
                name = name,
                taskDescription = taskDescription,
                plannedStartDate = plannedStartDate,
                plannedEndDate = plannedEndDate,
                actualStartDate = actualStartDate,
                actualEndDate = actualEndDate,
                status = status
            ).executeAsOne()
        }
    }

    override suspend fun updateStage(
        id: Int,
        name: String,
        taskDescription: String?,
        plannedStartDate: LocalDate,
        plannedEndDate: LocalDate,
        actualStartDate: LocalDate?,
        actualEndDate: LocalDate?,
        status: StageStatus
    ): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStagesQueries.updateStage(
                id = id,
                name = name,
                taskDescription = taskDescription,
                plannedStartDate = plannedStartDate,
                plannedEndDate = plannedEndDate,
                actualStartDate = actualStartDate,
                actualEndDate = actualEndDate,
                status = status
            )
        }
    }

    override suspend fun deleteStage(id: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectStagesQueries.deleteStage(id)
        }
    }
}
