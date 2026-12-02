package utils

import entity.ProjectListFilterType
import entity.ProjectStatus
import entity.StageStatus
import ui.report.ReportPeriod
import ui.report.ReportType
import java.time.LocalDate

data class ProjectReportRow(
    val name: String,
    val status: ProjectStatus,
    val createdDate: LocalDate,
    val finishedDate: LocalDate?,
    val totalStageCount: Int,
    val finishedStageCount: Int,
    val overdueStageCount: Int,
    val attachmentCount: Int
)

data class StageReportRow(
    val name: String,
    val status: StageStatus,
    val plannedStartDate: LocalDate,
    val plannedEndDate: LocalDate,
    val actualStartDate: LocalDate? = null,
    val actualEndDate: LocalDate? = null,
    val startDateOverdue: Boolean,
    val endDateOverdue: Boolean,
    val teamSize: Int,
    val attachmentCount: Int
)

data class AttachmentReportRow(
    val name: String,
    val stageName: String,
    val authorFullName: String,
    val createdDate: LocalDate,
    val sizeString: String
)

data class EmployeeReportRow(
    val fullName: String,
    val assignedStageCount: Int,
    val inProgressStageCount: Int,
    val completedStageCount: Int,
    val overdueStageCount: Int,
    val attachmentCount: Int
)

object ReportUtils {
    private fun dateToString(date: LocalDate?): String {
        if (date == null) return "-"
        else return getLocalDateAsString(date)
    }

    fun getReportName(
        reportType: ReportType,
        projectFilter: ProjectListFilterType? = null,
        reportPeriod: ReportPeriod? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
        projectName: String? = null
    ): String {
        when {
            reportType == ReportType.PROJECTS && projectFilter != null && reportPeriod != null && startDate != null -> {
                val headerProjectStatus = when (projectFilter) {
                    ProjectListFilterType.ALL_EXCEPT_ARCHIVED -> "всем проектам (кроме архивированных)"
                    ProjectListFilterType.DRAFT -> "черновым проектам"
                    ProjectListFilterType.SCHEDULED -> "запланированным проектам"
                    ProjectListFilterType.IN_PROGRESS -> "разрабатываемым проектам"
                    ProjectListFilterType.COMPLETED -> "завершённым проектам"
                    ProjectListFilterType.CANCELLED -> "отменённым проектам"
                    ProjectListFilterType.ARCHIVED -> "архивированным проектам"
                }
                val headerStartDate = getLocalDateAsString(startDate)
                val headerEndDate = if (endDate != null) " по " + getLocalDateAsString(endDate) else ""
                return "Отчёт по $headerProjectStatus за ${reportPeriod.displayName.lowercase()} с $headerStartDate$headerEndDate"
            }

            reportType == ReportType.STAGES && projectName != null -> {
                return "Отчёт по этапам у проекта \"$projectName\""
            }

            reportType == ReportType.ATTACHMENTS && projectName != null -> {
                return "Отчёт по созданным методическим материалам для проекта \"$projectName\""
            }

            reportType == ReportType.EMPLOYEES && reportPeriod != null && startDate != null -> {
                val headerStartDate = getLocalDateAsString(startDate)
                val headerEndDate = if (endDate != null) " по " + getLocalDateAsString(endDate) else ""
                return "Отчёт по производительности и занятости сотрудников за ${reportPeriod.displayName.lowercase()} с $headerStartDate$headerEndDate"
            }
        }
        return "Неверные параметры!"
    }

    fun generateProjectsReport(
        rows: List<ProjectReportRow>,
        projectFilter: ProjectListFilterType,
        reportPeriod: ReportPeriod,
        startDate: LocalDate,
        endDate: LocalDate?
    ): ByteArray {
        val isSingleStatus =
            projectFilter != ProjectListFilterType.ALL_EXCEPT_ARCHIVED && projectFilter != ProjectListFilterType.ARCHIVED

        return ExcelReportGenerator.generateReport(
            header = getReportName(
                reportType = ReportType.PROJECTS,
                projectFilter = projectFilter,
                reportPeriod = reportPeriod,
                startDate = startDate,
                endDate = endDate
            ),
            columns = listOfNotNull(
                ExcelColumn("Название", 48f),
                if (!isSingleStatus) ExcelColumn("Статус", 20f) else null,
                ExcelColumn("Дата создания"),
                ExcelColumn("Дата завершения"),
                ExcelColumn("Общее кол-во этапов"),
                ExcelColumn("Этапов завершено"),
                ExcelColumn("Этапов просрочено"),
                ExcelColumn("Кол-во документов")
            ),
            rows = rows,
            rowTransform = { row, _ ->
                listOfNotNull(
                    row.name,
                    if (!isSingleStatus) row.status.displayName else null,
                    dateToString(row.createdDate),
                    dateToString(row.finishedDate),
                    row.totalStageCount.toString(),
                    row.finishedStageCount.toString(),
                    row.overdueStageCount.toString(),
                    row.attachmentCount.toString()
                )
            },
        )
    }

    fun generateStagesReport(rows: List<StageReportRow>, projectName: String): ByteArray {
        return ExcelReportGenerator.generateReport(
            header = getReportName(reportType = ReportType.STAGES, projectName = projectName),
            columns = listOfNotNull(
                ExcelColumn("Название", 38f),
                ExcelColumn("Статус", 20f),
                ExcelColumn("Дата начала"),
                ExcelColumn("Дата окончания"),
                ExcelColumn("Фактическая дата начала"),
                ExcelColumn("Фактическая дата окончания"),
                ExcelColumn("Размер команды сотрудников"),
                ExcelColumn("Кол-во документов")
            ),
            rows = rows,
            rowTransform = { row, _ ->
                val startDateOverdueChar = if (row.startDateOverdue) "\n" else ""
                val endDateOverdueChar = if (row.endDateOverdue) "\n" else ""
                listOfNotNull(
                    row.name,
                    row.status.displayName,
                    startDateOverdueChar + dateToString(row.plannedStartDate),
                    endDateOverdueChar + dateToString(row.plannedEndDate),
                    startDateOverdueChar + dateToString(row.actualStartDate),
                    endDateOverdueChar + dateToString(row.actualEndDate),
                    row.teamSize.toString(),
                    row.attachmentCount.toString()
                )
            },
        )
    }

    fun generateAttachmentsReport(rows: List<AttachmentReportRow>, projectName: String): ByteArray {
        return ExcelReportGenerator.generateReport(
            header = getReportName(reportType = ReportType.ATTACHMENTS, projectName = projectName),
            columns = listOfNotNull(
                ExcelColumn("Название", 40f),
                ExcelColumn("Название этапа", 36f),
                ExcelColumn("Автор", 36f),
                ExcelColumn("Дата загрузки"),
                ExcelColumn("Размер")
            ),
            rows = rows,
            rowTransform = { row, _ ->
                listOfNotNull(
                    row.name,
                    row.stageName,
                    row.authorFullName,
                    dateToString(row.createdDate),
                    row.sizeString
                )
            },
        )
    }

    fun generateEmployeesReport(
        rows: List<EmployeeReportRow>,
        reportPeriod: ReportPeriod,
        startDate: LocalDate,
        endDate: LocalDate?
    ): ByteArray {
        return ExcelReportGenerator.generateReport(
            header = getReportName(
                reportType = ReportType.EMPLOYEES,
                reportPeriod = reportPeriod,
                startDate = startDate,
                endDate = endDate
            ),
            columns = listOfNotNull(
                ExcelColumn("ФИО", 36f),
                ExcelColumn("Назначенных этапов"),
                ExcelColumn("Этапов в работе"),
                ExcelColumn("Этапов выполнено"),
                ExcelColumn("Этапов просрочено"),
                ExcelColumn("Документов прикреплено")
            ),
            rows = rows,
            rowTransform = { row, _ ->
                listOfNotNull(
                    row.fullName,
                    row.assignedStageCount.toString(),
                    row.inProgressStageCount.toString(),
                    row.completedStageCount.toString(),
                    row.overdueStageCount.toString(),
                    row.attachmentCount.toString()
                )
            },
        )
    }
}