package ui.projectList

import data.entity.ProjectEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import domain.ProjectsRepository
import domain.UsersRepository
import entity.ProjectListFilterType
import entity.ProjectListSortType
import entity.ProjectStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel

data class ProjectListUiState(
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
    val projects: List<ProjectEntity> = emptyList(),
    val availableUsers: List<UserEntity> = emptyList(),
    val searchText: String = "",
    val filterType: ProjectListFilterType = ProjectListFilterType.ALL_EXCEPT_ARCHIVED,
    val sortType: ProjectListSortType = ProjectListSortType.NAME,
    val isFilterMenuExpanded: Boolean = false,
    val isSortMenuExpanded: Boolean = false,
    val isCreateDialogOpen: Boolean = false,
    val projectToEdit: ProjectEntity? = null,
    val projectToDelete: ProjectEntity? = null,
    val isSavingProject: Boolean = false
) {
    val canAddProjects: Boolean
        get() = loggedInUser.roleEntity.canAddProjects || loggedInUser.roleEntity.isAdmin

    val canEditProjects: Boolean
        get() = loggedInUser.roleEntity.canEditProjects || loggedInUser.roleEntity.isAdmin

    val canDeleteProjects: Boolean
        get() = loggedInUser.roleEntity.isAdmin

    val filteredAndSortedProjects: List<ProjectEntity>
        get() {
            var list = projects

            if (searchText.isNotBlank()) {
                val query = searchText.trim().lowercase()
                list = list.filter { it.name.lowercase().contains(query) }
            }

            list = when (filterType) {
                ProjectListFilterType.ALL_EXCEPT_ARCHIVED -> list.filter { !it.isArchived }
                ProjectListFilterType.ARCHIVED -> list.filter { it.isArchived }
                ProjectListFilterType.DRAFT -> list.filter { it.status == ProjectStatus.DRAFT && !it.isArchived }
                ProjectListFilterType.SCHEDULED -> list.filter { it.status == ProjectStatus.SCHEDULED && !it.isArchived }
                ProjectListFilterType.IN_PROGRESS -> list.filter { it.status == ProjectStatus.IN_PROGRESS && !it.isArchived }
                ProjectListFilterType.COMPLETED -> list.filter { it.status == ProjectStatus.COMPLETED && !it.isArchived }
                ProjectListFilterType.CANCELLED -> list.filter { it.status == ProjectStatus.CANCELLED && !it.isArchived }
            }

            return when (sortType) {
                ProjectListSortType.NAME -> list.sortedBy { it.name.lowercase() }
                ProjectListSortType.STATUS -> list.sortedBy { it.status.displayName }
                ProjectListSortType.START_DATE -> list.sortedWith(compareBy(nullsLast()) { it.createdDate })
                ProjectListSortType.END_DATE -> list.sortedWith(compareBy(nullsLast()) { it.finishedDate })
            }
        }
}

class ProjectListViewModel(
    private val projectsRepository: ProjectsRepository = ServiceLocator.get(),
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<ProjectListUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(
        ProjectListUiState(
            loggedInUser = usersRepository.getLoggedInUser() ?: ProjectListUiState().loggedInUser
        )
    )
    override val uiState: StateFlow<ProjectListUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        _uiState.update { it.copy(state = GeneralScreenState.LOADING, errorMessage = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val userRes = usersRepository.refreshLoggedInUser()
            val projectsRes = projectsRepository.getAllProjects()
            val usersRes = usersRepository.getAllUsers()

            val currentUser = userRes.getOrNull() ?: _uiState.value.loggedInUser

            if (projectsRes.isSuccess) {
                val projects = projectsRes.getOrThrow()
                val users = usersRes.getOrDefault(emptyList())

                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = currentUser,
                            projects = projects,
                            availableUsers = users
                        )
                    }
                }
            } else {
                val error = projectsRes.exceptionOrNull()
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.ERROR,
                            errorMessage = error?.localizedMessage ?: "Не удалось загрузить проекты"
                        )
                    }
                }
            }
        }
    }

    fun onSearchTextChanged(query: String) {
        _uiState.update { it.copy(searchText = query) }
    }

    fun onFilterTypeChanged(filterType: ProjectListFilterType) {
        _uiState.update { it.copy(filterType = filterType, isFilterMenuExpanded = false) }
    }

    fun onSortTypeChanged(sortType: ProjectListSortType) {
        _uiState.update { it.copy(sortType = sortType, isSortMenuExpanded = false) }
    }

    fun onFilterMenuExpandedChanged(expanded: Boolean) {
        _uiState.update { it.copy(isFilterMenuExpanded = expanded) }
    }

    fun onSortMenuExpandedChanged(expanded: Boolean) {
        _uiState.update { it.copy(isSortMenuExpanded = expanded) }
    }

    fun openCreateProjectDialog() {
        if (!_uiState.value.canAddProjects) return
        _uiState.update { it.copy(isCreateDialogOpen = true) }
    }

    fun closeCreateProjectDialog() {
        _uiState.update { it.copy(isCreateDialogOpen = false) }
    }

    fun openEditProjectDialog(project: ProjectEntity) {
        if (!_uiState.value.canEditProjects) return
        _uiState.update { it.copy(projectToEdit = project) }
    }

    fun closeEditProjectDialog() {
        _uiState.update { it.copy(projectToEdit = null) }
    }

    fun openDeleteConfirmDialog(project: ProjectEntity) {
        if (!_uiState.value.canDeleteProjects) return
        _uiState.update { it.copy(projectToDelete = project) }
    }

    fun closeDeleteConfirmDialog() {
        _uiState.update { it.copy(projectToDelete = null) }
    }

    fun createProject(
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch { onError("Название проекта не может быть пустым") }
            return
        }

        _uiState.update { it.copy(isSavingProject = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = projectsRepository.insertProject(
                name = trimmed,
                description = description?.trim()?.ifBlank { null },
                managerId = managerId,
                status = status
            )
            result.onSuccess {
                val refreshRes = projectsRepository.getAllProjects()
                val updatedProjects = refreshRes.getOrDefault(_uiState.value.projects)
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isSavingProject = false,
                            isCreateDialogOpen = false,
                            projects = updatedProjects
                        )
                    }
                    onSuccess("Проект \"$trimmed\" успешно создан")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSavingProject = false) }
                    onError(error.localizedMessage ?: "Ошибка при создании проекта")
                }
            }
        }
    }

    fun updateProject(
        id: Int,
        name: String,
        description: String?,
        managerId: Int,
        status: ProjectStatus,
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch { onError("Название проекта не может быть пустым") }
            return
        }

        _uiState.update { it.copy(isSavingProject = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = projectsRepository.updateProject(
                id = id,
                name = trimmed,
                description = description?.trim()?.ifBlank { null },
                managerId = managerId,
                status = status
            )
            result.onSuccess {
                val refreshRes = projectsRepository.getAllProjects()
                val updatedProjects = refreshRes.getOrDefault(_uiState.value.projects)
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isSavingProject = false,
                            projectToEdit = null,
                            projects = updatedProjects
                        )
                    }
                    onSuccess("Проект \"$trimmed\" успешно обновлён")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSavingProject = false) }
                    onError(error.localizedMessage ?: "Ошибка при обновлении проекта")
                }
            }
        }
    }

    fun deleteProject(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val project = _uiState.value.projectToDelete ?: return
        if (!_uiState.value.canDeleteProjects) {
            viewModelScope.launch { onError("Удалять проекты могут только администраторы") }
            return
        }

        _uiState.update { it.copy(isSavingProject = true, projectToDelete = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = projectsRepository.deleteProject(project.id)
            result.onSuccess {
                val refreshRes = projectsRepository.getAllProjects()
                val updatedProjects = refreshRes.getOrDefault(_uiState.value.projects.filter { it.id != project.id })
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isSavingProject = false,
                            projects = updatedProjects
                        )
                    }
                    onSuccess("Проект \"${project.name}\" успешно удалён")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSavingProject = false) }
                    onError(error.localizedMessage ?: "Ошибка при удалении проекта")
                }
            }
        }
    }
}
