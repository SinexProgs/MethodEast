package domain

import data.entity.ProjectEntity
import entity.ProjectStatus
import java.time.LocalDate

interface ProjectsRepository {
    suspend fun getAllProjects(): Result<List<ProjectEntity>>
    suspend fun getProjectById(id: Int): Result<ProjectEntity>
    suspend fun insertProject(
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        createdDate: LocalDate = LocalDate.now(),
        finishedDate: LocalDate? = null,
        isArchived: Boolean = false
    ): Result<Int>
    suspend fun updateProject(
        id: Int,
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        createdDate: LocalDate = LocalDate.now(),
        finishedDate: LocalDate? = null,
        isArchived: Boolean = false
    ): Result<Unit>
    suspend fun archiveProject(id: Int, isArchived: Boolean): Result<Unit>
    suspend fun deleteProject(id: Int): Result<Unit>
}
