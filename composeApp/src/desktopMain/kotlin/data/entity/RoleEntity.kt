package data.entity

data class RoleEntity(
    val id: Int,
    val name: String,
    val adminLevel: Short = -1,
    val canAddProjects: Boolean = false,
    val canEditProjects: Boolean = false,
    val canContributeToAssignedProjects: Boolean = false,
    val canArchiveProjects: Boolean = false,
    val canMakeReports: Boolean = false
)
