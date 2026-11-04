package ui.report

import data.entity.ProjectEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import domain.ProjectStagesRepository
import domain.ProjectsRepository
import domain.UsersRepository
import entity.ProjectListFilterType
import entity.ProjectStatus
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel
import utils.ExcelReportGenerator
import utils.ProjectReportRow
import utils.millisToLocalDate
import java.io.File
import java.time.LocalDate
import java.time.temporal.IsoFields

enum class ReportPeriod(val displayName: String) {
    MONTH("Месяц"),
    QUARTER("Квартал"),
    YEAR("Год"),
    ALL_TIME("Всё время")
}

data class ReportUiState(
    val loggedInUser: UserEntity = UserEntity(
        id = -1,
        login = "admin",
        firstName = "Администратор",
        lastName = "Системы",
        middleName = null,
        roleEntity = RoleEntity(
            id = 1,
            name = "Администратор",
            adminLevel = 100,
            canViewUsers = true,
            canAddProjects = true,
            canEditProjects = true,
            canContributeToAssignedProjects = true,
            canArchiveProjects = true,
            canMakeReports = true
        )
    ),
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val allProjects: List<ProjectEntity> = emptyList(),
    val period: ReportPeriod = ReportPeriod.MONTH,
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val filterType: ProjectListFilterType = ProjectListFilterType.ALL_EXCEPT_ARCHIVED,
    val isDatePickerOpen: Boolean = false,
    val isFilterMenuExpanded: Boolean = false,
    val isGenerating: Boolean = false
) {
    val canMakeReports: Boolean
        get() = loggedInUser.roleEntity.isAdmin || loggedInUser.roleEntity.canMakeReports

    val earliestProjectDate: LocalDate
        get() = allProjects.minOfOrNull { it.createdDate } ?: LocalDate.now()

    val endDate: LocalDate?
        get() = when (period) {
            ReportPeriod.MONTH -> startDate.withDayOfMonth(startDate.lengthOfMonth())
            ReportPeriod.QUARTER -> startDate.with(IsoFields.DAY_OF_QUARTER, startDate.range(IsoFields.DAY_OF_QUARTER).maximum)
            ReportPeriod.YEAR -> startDate.withDayOfYear(startDate.lengthOfYear())
            ReportPeriod.ALL_TIME -> null
        }
}

class ReportViewModel(
    private val projectsRepository: ProjectsRepository = ServiceLocator.get(),
    private val projectStagesRepository: ProjectStagesRepository = ServiceLocator.get(),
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

    fun onIsDatePickerOpenChanged(open: Boolean) {
        _uiState.update { it.copy(isDatePickerOpen = open) }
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
            val projects = freshProjectsRes.getOrDefault(_uiState.value.allProjects)

            val currentStartDate = _uiState.value.startDate
            val currentEndDate = _uiState.value.endDate
            val currentFilter = _uiState.value.filterType

            val filtered = projects.filter { proj ->
                proj.createdDate >= currentStartDate &&
                (currentEndDate == null || proj.createdDate <= currentEndDate) &&
                when (currentFilter) {
                    ProjectListFilterType.ALL_EXCEPT_ARCHIVED -> !proj.isArchived
                    ProjectListFilterType.DRAFT -> proj.status == ProjectStatus.DRAFT && !proj.isArchived
                    ProjectListFilterType.SCHEDULED -> proj.status == ProjectStatus.SCHEDULED && !proj.isArchived
                    ProjectListFilterType.IN_PROGRESS -> proj.status == ProjectStatus.IN_PROGRESS && !proj.isArchived
                    ProjectListFilterType.COMPLETED -> proj.status == ProjectStatus.COMPLETED && !proj.isArchived
                    ProjectListFilterType.CANCELLED -> proj.status == ProjectStatus.CANCELLED && !proj.isArchived
                    ProjectListFilterType.ARCHIVED -> proj.isArchived
                }
            }.sortedBy { it.createdDate }

            runCatching {
                val rows = filtered.map { proj ->
                    val stages = projectStagesRepository.getStagesByProjectId(proj.id).getOrDefault(emptyList())
                    ProjectReportRow(
                        name = proj.name,
                        status = proj.status,
                        createdDate = proj.createdDate,
                        finishedDate = proj.finishedDate,
                        stageCount = stages.size
                    )
                }

                val bytes = ExcelReportGenerator.generateProjectReport(rows)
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
