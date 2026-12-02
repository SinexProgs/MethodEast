package ui.report

import data.entity.ProjectEntity
import data.entity.UserEntity
import domain.AttachmentsRepository
import domain.ProjectStageMembersRepository
import domain.ProjectStagesRepository
import domain.ProjectsRepository
import domain.UsersRepository
import entity.ProjectListFilterType
import entity.ProjectStatus
import entity.StageStatus
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel
import utils.AttachmentReportRow
import utils.EmployeeReportRow
import utils.ProjectReportRow
import utils.ReportUtils
import utils.StageReportRow
import utils.millisToLocalDate
import java.io.File
import java.time.LocalDate
import java.time.temporal.IsoFields

enum class ReportType(val displayName: String) {
    PROJECTS("Отчёт по проектам за период"),
    STAGES("Отчёт по этапам у проекта"),
    ATTACHMENTS("Отчёт по созданным методическим материалам для проекта"),
    EMPLOYEES("Отчёт по производительности и занятости сотрудников за период")
}

enum class ReportPeriod(val displayName: String) {
    MONTH("Месяц"),
    QUARTER("Квартал"),
    YEAR("Год"),
    ALL_TIME("Всё время")
}

data class ReportUiState(
    val loggedInUser: UserEntity = UserEntity(
        id = -1,
        login = "",
        firstName = "",
        lastName = "",
        middleName = null,
    ),
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val allProjects: List<ProjectEntity> = emptyList(),
    val reportType: ReportType = ReportType.PROJECTS,
    val period: ReportPeriod = ReportPeriod.MONTH,
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val filterType: ProjectListFilterType = ProjectListFilterType.COMPLETED,
    val selectedProject: ProjectEntity? = null,
    val isReportTypeExpanded: Boolean = false,
    val isDatePickerOpen: Boolean = false,
    val isFilterMenuExpanded: Boolean = false,
    val isGenerating: Boolean = false
) {
    val canMakeReports: Boolean
        get() = true

    val earliestProjectDate: LocalDate
        get() = allProjects.minOfOrNull { it.createdDate } ?: LocalDate.now()

    val endDate: LocalDate?
        get() = when (period) {
            ReportPeriod.MONTH -> startDate.withDayOfMonth(startDate.lengthOfMonth())
            ReportPeriod.QUARTER -> startDate.with(
                IsoFields.DAY_OF_QUARTER,
                startDate.range(IsoFields.DAY_OF_QUARTER).maximum
            )

            ReportPeriod.YEAR -> startDate.withDayOfYear(startDate.lengthOfYear())
            ReportPeriod.ALL_TIME -> null
        }
}

class ReportViewModel(
    private val projectsRepository: ProjectsRepository = ServiceLocator.get(),
    private val projectStagesRepository: ProjectStagesRepository = ServiceLocator.get(),
    private val projectStageMembersRepository: ProjectStageMembersRepository = ServiceLocator.get(),
    private val attachmentsRepository: AttachmentsRepository = ServiceLocator.get(),
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<ReportUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(ReportUiState())
    override val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        _uiState.update { it.copy(state = GeneralScreenState.LOADING, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val userRes = usersRepository.refreshLoggedInUser()
            val currentUser = userRes.getOrNull() ?: _uiState.value.loggedInUser

            val projectsRes = projectsRepository.getAllProjects()
            val projects = projectsRes.getOrDefault(emptyList())

            withContext(Dispatchers.Main) {
                val currentPeriod = _uiState.value.period
                val earliest = projects.minOfOrNull { it.createdDate } ?: LocalDate.now()
                val calculatedStartDate = when (currentPeriod) {
                    ReportPeriod.MONTH -> LocalDate.now().withDayOfMonth(1)
                    ReportPeriod.QUARTER -> LocalDate.now().with(IsoFields.DAY_OF_QUARTER, 1)
                    ReportPeriod.YEAR -> LocalDate.now().withDayOfYear(1)
                    ReportPeriod.ALL_TIME -> earliest
                }
                _uiState.update {
                    it.copy(
                        state = GeneralScreenState.LOADED,
                        loggedInUser = currentUser,
                        allProjects = projects,
                        startDate = calculatedStartDate
                    )
                }
            }
        }
    }

    fun onPeriodChanged(newPeriod: ReportPeriod) {
        val earliest = _uiState.value.earliestProjectDate
        val newStartDate = when (newPeriod) {
            ReportPeriod.MONTH -> LocalDate.now().withDayOfMonth(1)
            ReportPeriod.QUARTER -> LocalDate.now().with(IsoFields.DAY_OF_QUARTER, 1)
            ReportPeriod.YEAR -> LocalDate.now().withDayOfYear(1)
            ReportPeriod.ALL_TIME -> earliest
        }
        _uiState.update {
            it.copy(
                period = newPeriod,
                startDate = newStartDate
            )
        }
    }

    fun onStartDateChanged(dateMillis: Long?) {
        if (dateMillis == null) return
        val date = millisToLocalDate(dateMillis)
        _uiState.update {
            it.copy(
                startDate = date,
                isDatePickerOpen = false
            )
        }
    }

    fun onReportTypeExpandedChanged(expanded: Boolean) {
        _uiState.update { it.copy(isReportTypeExpanded = expanded) }
    }

    fun onIsDatePickerOpenChanged(open: Boolean) {
        _uiState.update { it.copy(isDatePickerOpen = open) }
    }

    fun onProjectSelected(project: ProjectEntity) {
        _uiState.update { it.copy(selectedProject = project) }
    }

    fun onReportTypeChanged(type: ReportType) {
        _uiState.update {
            it.copy(
                reportType = type,
                isReportTypeExpanded = false
            )
        }
    }

    fun onFilterTypeChanged(filterType: ProjectListFilterType) {
        _uiState.update {
            it.copy(
                filterType = filterType,
                isFilterMenuExpanded = false
            )
        }
    }

    fun onFilterMenuExpandedChanged(expanded: Boolean) {
        _uiState.update { it.copy(isFilterMenuExpanded = expanded) }
    }

    fun generateReport(
        targetFile: File,
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        if (!_uiState.value.canMakeReports) {
            viewModelScope.launch { onError("Недостаточно прав для формирования отчётов") }
            return
        }

        _uiState.update { it.copy(isGenerating = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val freshProjectsRes = projectsRepository.getAllProjects()
            val state = _uiState.value
            val projects = freshProjectsRes.getOrDefault(state.allProjects)

            runCatching {
                var bytes = ByteArray(0);

                when (state.reportType) {
                    ReportType.PROJECTS -> {
                        val filtered = projects.filter { proj ->
                            proj.createdDate >= state.startDate &&
                                    (state.endDate == null || proj.createdDate <= state.endDate) &&
                                    when (state.filterType) {
                                        ProjectListFilterType.ALL_EXCEPT_ARCHIVED -> !proj.isArchived
                                        ProjectListFilterType.DRAFT -> proj.status == ProjectStatus.DRAFT && !proj.isArchived
                                        ProjectListFilterType.SCHEDULED -> proj.status == ProjectStatus.SCHEDULED && !proj.isArchived
                                        ProjectListFilterType.IN_PROGRESS -> proj.status == ProjectStatus.IN_PROGRESS && !proj.isArchived
                                        ProjectListFilterType.COMPLETED -> proj.status == ProjectStatus.COMPLETED && !proj.isArchived
                                        ProjectListFilterType.CANCELLED -> proj.status == ProjectStatus.CANCELLED && !proj.isArchived
                                        ProjectListFilterType.ARCHIVED -> proj.isArchived
                                    }
                        }.sortedBy { it.createdDate }
                        val rows = filtered.map { proj ->
                            val stages = projectStagesRepository.getStagesByProjectId(proj.id).getOrDefault(emptyList())
                            val attachments =
                                attachmentsRepository.getAttachmentsByProjectId(proj.id).getOrDefault(emptyList())
                            ProjectReportRow(
                                name = proj.name,
                                status = proj.status,
                                createdDate = proj.createdDate,
                                finishedDate = proj.finishedDate,
                                totalStageCount = stages.size,
                                finishedStageCount = stages.count { it.status == StageStatus.COMPLETED },
                                overdueStageCount = stages.count { it.isStartDateOverdue || it.isEndDateOverdue },
                                attachmentCount = attachments.size
                            )
                        }
                        bytes = ReportUtils.generateProjectsReport(
                            rows = rows,
                            projectFilter = state.filterType,
                            reportPeriod = state.period,
                            startDate = state.startDate,
                            endDate = state.endDate
                        )
                    }

                    ReportType.STAGES -> {
                        val project = state.selectedProject ?: ProjectEntity(
                            id = -1,
                            name = "",
                            description = null,
                            managerId = -1,
                            managerName = null,
                            status = ProjectStatus.DRAFT
                        )
                        val stages = projectStagesRepository.getStagesByProjectId(project.id).getOrDefault(emptyList())
                            .sortedBy { it.plannedStartDate }
                        val attachments =
                            attachmentsRepository.getAttachmentsByProjectId(project.id).getOrDefault(emptyList())
                        val rows = stages.map { stage ->
                            val team =
                                projectStageMembersRepository.getMembersByStageId(stage.id).getOrDefault(emptyList())
                            StageReportRow(
                                name = stage.name,
                                status = stage.status,
                                plannedStartDate = stage.plannedStartDate,
                                plannedEndDate = stage.plannedEndDate,
                                actualStartDate = stage.actualStartDate,
                                actualEndDate = stage.actualEndDate,
                                startDateOverdue = stage.isStartDateOverdue,
                                endDateOverdue = stage.isEndDateOverdue,
                                teamSize = team.size,
                                attachmentCount = attachments.count { it.stageId == stage.id }
                            )
                        }
                        bytes = ReportUtils.generateStagesReport(rows = rows, projectName = project.name)
                    }

                    ReportType.ATTACHMENTS -> {
                        val project = state.selectedProject ?: ProjectEntity(
                            id = -1,
                            name = "",
                            description = null,
                            managerId = -1,
                            managerName = null,
                            status = ProjectStatus.DRAFT
                        )
                        val stages = projectStagesRepository.getStagesByProjectId(project.id).getOrDefault(emptyList())
                        val attachments =
                            attachmentsRepository.getAttachmentsByProjectId(project.id).getOrDefault(emptyList())
                                .sortedBy { it.createdDate }
                        val rows = attachments.map { attachment ->
                            AttachmentReportRow(
                                name = attachment.fileName,
                                stageName = stages.find { it.id == attachment.stageId }?.name ?: "",
                                authorFullName = attachment.userFullName,
                                createdDate = attachment.createdDate,
                                sizeString = attachment.fileSizeFormatted
                            )
                        }
                        bytes = ReportUtils.generateAttachmentsReport(rows = rows, projectName = project.name)
                    }

                    ReportType.EMPLOYEES -> {
                        val employees = usersRepository.getAllUsers().getOrDefault(emptyList())
                        val stages = projectStagesRepository.getAllStages().getOrDefault(emptyList())
                        val stageMembers = projectStageMembersRepository.getAllStageMembers().getOrDefault(emptyList())
                        val rows = employees.map { employee ->
                            val employeeStages = stageMembers.filter { it.second == employee.id }
                                .mapNotNull { stageMemberPair -> stages.find { it.id == stageMemberPair.first } }
                            val attachments =
                                attachmentsRepository.getAttachmentsByAuthorId(employee.id).getOrDefault(emptyList())
                            EmployeeReportRow(
                                fullName = employee.fullNameString,
                                assignedStageCount = employeeStages.size,
                                inProgressStageCount = employeeStages.count { it.status == StageStatus.IN_PROGRESS },
                                completedStageCount = employeeStages.count { it.status == StageStatus.COMPLETED },
                                overdueStageCount = employeeStages.count { it.isStartDateOverdue || it.isEndDateOverdue },
                                attachmentCount = attachments.size
                            )
                        }
                        bytes = ReportUtils.generateEmployeesReport(
                            rows = rows,
                            reportPeriod = state.period,
                            startDate = state.startDate,
                            endDate = state.endDate
                        )
                    }
                }

                val destination = if (targetFile.name.endsWith(".xlsx", ignoreCase = true)) {
                    targetFile
                } else {
                    File(targetFile.parentFile, "${targetFile.name}.xlsx")
                }
                destination.writeBytes(bytes)
                destination
            }.onSuccess { savedFile ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isGenerating = false) }
                    onSuccess("Отчёт сохранён: ${savedFile.name}")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isGenerating = false) }
                    onError(err.localizedMessage ?: "Ошибка при формировании отчёта")
                }
            }
        }
    }
}
