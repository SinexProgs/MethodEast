package domain

import data.entity.ProjectEntity
import entity.ProjectStatus

interface ProjectsRepository {
    suspend fun getAllProjects(): Result<List<ProjectEntity>>
    suspend fun insertProject(
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus
    ): Result<Int>
    suspend fun updateProject(
        id: Int,
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus
    ): Result<Unit>
    suspend fun deleteProject(id: Int): Result<Unit>
}
