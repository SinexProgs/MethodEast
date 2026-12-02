package domain

import data.entity.ProjectStageEntity
import entity.StageStatus
import java.time.LocalDate

interface ProjectStagesRepository {
    suspend fun getAllStages(): Result<List<ProjectStageEntity>>
    suspend fun getStagesByProjectId(projectId: Int): Result<List<ProjectStageEntity>>
    suspend fun insertStage(
        projectId: Int,
        name: String,
        taskDescription: String?,
        plannedStartDate: LocalDate,
        plannedEndDate: LocalDate,
        actualStartDate: LocalDate?,
        actualEndDate: LocalDate?,
        status: StageStatus
    ): Result<Int>
    suspend fun updateStage(
        id: Int,
        name: String,
        taskDescription: String?,
        plannedStartDate: LocalDate,
        plannedEndDate: LocalDate,
        actualStartDate: LocalDate?,
        actualEndDate: LocalDate?,
        status: StageStatus
    ): Result<Unit>
    suspend fun deleteStage(id: Int): Result<Unit>
}
