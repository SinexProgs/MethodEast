package data.entity

import entity.ProjectStatus
import java.time.LocalDate

data class ProjectEntity(
    val id: Int,
    val name: String,
    val description: String?,
    val managerId: Int,
    val managerName: String? = null,
    val status: ProjectStatus,
    val createdDate: LocalDate = LocalDate.now(),
    val finishedDate: LocalDate? = null,
    val isArchived: Boolean = false
) {
    val startDate: LocalDate?
        get() = createdDate

    val endDate: LocalDate?
        get() = finishedDate
}
