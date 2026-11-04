package data.repository

import data.db.PostgresService
import data.entity.ProjectEntity
import domain.ProjectsRepository
import entity.ProjectStatus
import service.ServiceLocator
import java.time.LocalDate

class ProjectsDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : ProjectsRepository {
    override suspend fun getAllProjects(): Result<List<ProjectEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.selectAllProjectsWithDates { id, name, description, manager_id, status, created_date, finished_date, is_archived, manager_first_name, manager_last_name ->
                val managerName = if (manager_last_name != null && manager_first_name != null) {
                    "$manager_last_name $manager_first_name"
                } else null
                ProjectEntity(
                    id = id,
                    name = name,
                    description = description,
                    managerId = manager_id,
                    managerName = managerName,
                    status = status,
                    createdDate = created_date,
                    finishedDate = finished_date,
                    isArchived = is_archived
                )
            }.executeAsList()
        }
    }

    override suspend fun getProjectById(id: Int): Result<ProjectEntity> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.selectProjectById(id) { projId, name, description, manager_id, status, created_date, finished_date, is_archived, manager_first_name, manager_last_name ->
                val managerName = if (manager_last_name != null && manager_first_name != null) {
                    "$manager_last_name $manager_first_name"
                } else null
                ProjectEntity(
                    id = projId,
                    name = name,
                    description = description,
                    managerId = manager_id,
                    managerName = managerName,
                    status = status,
                    createdDate = created_date,
                    finishedDate = finished_date,
                    isArchived = is_archived
                )
            }.executeAsOne()
        }
    }

    override suspend fun insertProject(
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        createdDate: LocalDate,
        finishedDate: LocalDate?,
        isArchived: Boolean
    ): Result<Int> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.insertProject(
                name = name,
                description = description,
                managerId = managerId,
                status = status,
                createdDate = createdDate,
                finishedDate = finishedDate,
                isArchived = isArchived
            ).executeAsOne()
        }
    }

    override suspend fun updateProject(
        id: Int,
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        createdDate: LocalDate,
        finishedDate: LocalDate?,
        isArchived: Boolean
    ): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.updateProject(
                id = id,
                name = name,
                description = description,
                managerId = managerId,
                status = status,
                createdDate = createdDate,
                finishedDate = finishedDate,
                isArchived = isArchived
            )
        }
    }

    override suspend fun archiveProject(id: Int, isArchived: Boolean): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.archiveProject(
                id = id,
                isArchived = isArchived
            )
        }
    }

    override suspend fun deleteProject(id: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.projectsQueries.deleteProject(id)
        }
    }
}
