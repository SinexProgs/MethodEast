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
) {
    val isStartDateOverdue: Boolean
        get() = if (actualStartDate != null) (actualStartDate > plannedStartDate) else (status == StageStatus.SCHEDULED && LocalDate.now() > plannedStartDate)

    val isEndDateOverdue: Boolean
        get() = if (actualEndDate != null) (actualEndDate > plannedEndDate) else ((status != StageStatus.COMPLETED && status != StageStatus.CANCELLED) && LocalDate.now() > plannedEndDate)
}
