package data.entity

import entity.StageStatus
import java.time.LocalDate

data class ProjectStageEntity(
    val id: Int,
    val projectId: Int,
    val name: String,
    val taskDescription: String?,
    val plannedStartDate: LocalDate,
    val plannedEndDate: LocalDate,
    val actualStartDate: LocalDate? = null,
    val actualEndDate: LocalDate? = null,
    val status: StageStatus = StageStatus.SCHEDULED
)
