package ui.project

import data.entity.ProjectEntity
import data.entity.ProjectStageEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import domain.ProjectStagesRepository
import domain.ProjectsRepository
import domain.UsersRepository
import entity.ProjectStatus
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel
import utils.millisToLocalDate
import java.time.LocalDate

data class ProjectUiState(
    val loggedInUser: UserEntity = UserEntity(
        id = -1,
        login = "",
        firstName = "",
        lastName = "",
        middleName = null,
        roleEntity = RoleEntity(
            id = -1,
            name = "",
            adminLevel = -1,
            canViewUsers = false,
            canAddProjects = false,
            canEditProjects = false,
            canContributeToAssignedProjects = false,
            canArchiveProjects = false,
            canMakeReports = false
        )
    ),
    val state: GeneralScreenState = GeneralScreenState.LOADING,
    val errorMessage: String? = null,
    val project: ProjectEntity? = null,
    val stages: List<ProjectStageEntity> = emptyList(),
    val nameText: String = "",
    val descriptionText: String = "",
    val manager: UserEntity? = null,
    val status: ProjectStatus = ProjectStatus.DRAFT,
    val createdDate: LocalDate = LocalDate.now(),
    val finishedDate: LocalDate? = null,
    val isArchived: Boolean = false,
    val isCreatedDatePickerOpened: Boolean = false,
    val isFinishedDatePickerOpened: Boolean = false,
    val isDeleteConfirmDialogOpened: Boolean = false,
    val isSaving: Boolean = false
) {
    val isEditMode: Boolean
        get() = project != null

    val isReadOnly: Boolean
        get() = if (isArchived) {
            true
        } else if (isEditMode) {
            !loggedInUser.roleEntity.isAdmin && !loggedInUser.roleEntity.canEditProjects
        } else {
            !loggedInUser.roleEntity.isAdmin && !loggedInUser.roleEntity.canAddProjects
        }

    val canArchiveProject: Boolean
        get() = isEditMode && (loggedInUser.roleEntity.isAdmin || loggedInUser.roleEntity.canArchiveProjects)

    val canDeleteProject: Boolean
        get() = isEditMode && loggedInUser.roleEntity.isAdmin

    val canAddStages: Boolean
        get() = isEditMode && !isArchived && (loggedInUser.roleEntity.isAdmin || loggedInUser.roleEntity.canEditProjects)

    val isStatusLockedToDraft: Boolean
        get() = stages.isEmpty()

    val isFinishedDateEnabled: Boolean
        get() = !isReadOnly && (status == ProjectStatus.COMPLETED || status == ProjectStatus.CANCELLED)

    val hasUnsavedChanges: Boolean
        get() = if (project == null) {
            nameText.isNotBlank() || descriptionText.isNotBlank() || status != ProjectStatus.DRAFT
        } else {
            nameText != project.name ||
            descriptionText != (project.description ?: "") ||
            (manager != null && manager.id != project.managerId) ||
            status != project.status ||
            createdDate != project.createdDate ||
            finishedDate != project.finishedDate ||
            isArchived != project.isArchived
        }

    val canSave: Boolean
        get() = !isArchived && !isReadOnly && nameText.isNotBlank() && manager != null && !isSaving && (!isEditMode || hasUnsavedChanges)
}

class ProjectViewModel(
    initialProject: ProjectEntity? = null,
    private val projectsRepository: ProjectsRepository = ServiceLocator.get(),
    private val projectStagesRepository: ProjectStagesRepository = ServiceLocator.get(),
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<ProjectUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(
        ProjectUiState(
            project = initialProject,
            nameText = initialProject?.name ?: "",
            descriptionText = initialProject?.description ?: "",
            status = initialProject?.status ?: ProjectStatus.DRAFT,
            createdDate = initialProject?.createdDate ?: LocalDate.now(),
            finishedDate = initialProject?.finishedDate,
            isArchived = initialProject?.isArchived ?: false,
            loggedInUser = usersRepository.getLoggedInUser() ?: ProjectUiState().loggedInUser
        )
    )
    override val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        _uiState.update { it.copy(state = GeneralScreenState.LOADING, errorMessage = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val userRes = usersRepository.refreshLoggedInUser()
            val currentUser = userRes.getOrNull() ?: _uiState.value.loggedInUser

            val proj = _uiState.value.project
            if (proj != null) {
                val freshProjectRes = projectsRepository.getProjectById(proj.id)
                val currentProject = freshProjectRes.getOrDefault(proj)

                val stagesRes = projectStagesRepository.getStagesByProjectId(currentProject.id)
                val stages = stagesRes.getOrDefault(emptyList()).sortedBy { it.plannedStartDate }

                val managerRes = usersRepository.getUserAndPasswordById(currentProject.managerId).map { it.first }
                val manager = managerRes.getOrNull()

                val resolvedStatus = if (stages.isEmpty()) ProjectStatus.DRAFT else currentProject.status

                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = currentUser,
                            project = currentProject,
                            stages = stages,
                            nameText = currentProject.name,
                            descriptionText = currentProject.description ?: "",
                            manager = manager,
                            status = resolvedStatus,
                            createdDate = currentProject.createdDate,
                            finishedDate = currentProject.finishedDate,
                            isArchived = currentProject.isArchived
                        )
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = currentUser,
                            manager = currentUser,
                            status = ProjectStatus.DRAFT,
                            createdDate = LocalDate.now(),
                            finishedDate = null,
                            isArchived = false,
                            stages = emptyList()
                        )
                    }
                }
            }
        }
    }

    fun onProjectNameChanged(name: String) {
        if (_uiState.value.isReadOnly) return
        _uiState.update { it.copy(nameText = name) }
    }

    fun onDescriptionChanged(description: String) {
        if (_uiState.value.isReadOnly) return
        _uiState.update { it.copy(descriptionText = description) }
    }

    fun onManagerSelected(user: UserEntity) {
        if (_uiState.value.isReadOnly) return
        _uiState.update { it.copy(manager = user) }
    }

    fun onStatusChanged(newStatus: ProjectStatus) {
        if (_uiState.value.isReadOnly) return
        if (_uiState.value.isStatusLockedToDraft && newStatus != ProjectStatus.DRAFT) {
            return
        }

        val updatedFinishedDate = when {
            newStatus == ProjectStatus.COMPLETED || newStatus == ProjectStatus.CANCELLED -> {
                _uiState.value.finishedDate ?: LocalDate.now()
            }
            else -> null
        }

        _uiState.update {
            it.copy(
                status = newStatus,
                finishedDate = updatedFinishedDate
            )
        }
    }

    fun onCreatedDateChanged(dateMillis: Long?) {
        if (_uiState.value.isReadOnly || dateMillis == null) return
        val localDate = millisToLocalDate(dateMillis)
        _uiState.update { it.copy(createdDate = localDate, isCreatedDatePickerOpened = false) }
    }

    fun onFinishedDateChanged(dateMillis: Long?) {
        if (_uiState.value.isReadOnly || dateMillis == null) return
        val localDate = millisToLocalDate(dateMillis)
        _uiState.update { it.copy(finishedDate = localDate, isFinishedDatePickerOpened = false) }
    }

    fun onIsCreatedDatePickerOpenedChanged(opened: Boolean) {
        if (_uiState.value.isReadOnly && opened) return
        _uiState.update { it.copy(isCreatedDatePickerOpened = opened) }
    }

    fun onIsFinishedDatePickerOpenedChanged(opened: Boolean) {
        if (!_uiState.value.isFinishedDateEnabled && opened) return
        _uiState.update { it.copy(isFinishedDatePickerOpened = opened) }
    }

    fun openDeleteConfirmDialog() {
        if (!_uiState.value.canDeleteProject) return
        _uiState.update { it.copy(isDeleteConfirmDialogOpened = true) }
    }

    fun closeDeleteConfirmDialog() {
        _uiState.update { it.copy(isDeleteConfirmDialogOpened = false) }
    }

    fun reloadStages() {
        val projId = _uiState.value.project?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val stagesRes = projectStagesRepository.getStagesByProjectId(projId)
            if (stagesRes.isSuccess) {
                val stages = stagesRes.getOrThrow().sortedBy { it.plannedStartDate }
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        val newStatus = if (stages.isEmpty()) ProjectStatus.DRAFT else it.status
                        it.copy(stages = stages, status = newStatus)
                    }
                }
            }
        }
    }

    fun toggleArchive(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val proj = _uiState.value.project ?: return
        if (!_uiState.value.canArchiveProject) {
            viewModelScope.launch { onError("Недостаточно прав для архивации проекта") }
            return
        }

        val targetArchived = !_uiState.value.isArchived
        if (targetArchived && _uiState.value.status != ProjectStatus.COMPLETED && _uiState.value.status != ProjectStatus.CANCELLED) {
            viewModelScope.launch { onError("Проект должен быть завершён или отменён чтобы архивировать его") }
            return
        }
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = projectsRepository.archiveProject(proj.id, targetArchived)
            result.onSuccess {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false, isArchived = targetArchived) }
                    val msg = if (targetArchived) "Проект заархивирован" else "Проект разархивирован"
                    onSuccess(msg)
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false) }
                    onError(error.localizedMessage ?: "Ошибка при изменении статуса архивации")
                }
            }
        }
    }

    fun saveProject(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val state = _uiState.value
        if (state.isArchived) {
            viewModelScope.launch { onError("Заархивированный проект нельзя редактировать") }
            return
        }
        val nameTrimmed = state.nameText.trim()
        if (nameTrimmed.isEmpty()) {
            viewModelScope.launch { onError("Название проекта не может быть пустым") }
            return
        }
        val mgr = state.manager
        if (mgr == null) {
            viewModelScope.launch { onError("Выберите руководителя проекта") }
            return
        }

        val finalStatus = if (state.stages.isEmpty()) ProjectStatus.DRAFT else state.status
        val desc = state.descriptionText.trim().ifBlank { null }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            if (state.isEditMode) {
                val projId = state.project!!.id
                val result = projectsRepository.updateProject(
                    id = projId,
                    name = nameTrimmed,
                    description = desc,
                    managerId = mgr.id,
                    status = finalStatus,
                    createdDate = state.createdDate,
                    finishedDate = state.finishedDate,
                    isArchived = state.isArchived
                )
                result.onSuccess {
                    val freshRes = projectsRepository.getProjectById(projId)
                    val freshProj = freshRes.getOrNull()
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                project = freshProj ?: it.project?.copy(
                                    name = nameTrimmed,
                                    description = desc,
                                    managerId = mgr.id,
                                    status = finalStatus,
                                    createdDate = state.createdDate,
                                    finishedDate = state.finishedDate,
                                    isArchived = state.isArchived
                                ),
                                status = finalStatus
                            )
                        }
                        onSuccess("Изменения сохранены")
                    }
                }.onFailure { error ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false) }
                        onError(error.localizedMessage ?: "Ошибка при обновлении проекта")
                    }
                }
            } else {
                val result = projectsRepository.insertProject(
                    name = nameTrimmed,
                    description = desc,
                    managerId = mgr.id,
                    status = finalStatus,
                    createdDate = state.createdDate,
                    finishedDate = state.finishedDate,
                    isArchived = state.isArchived
                )
                result.onSuccess { newId ->
                    val freshRes = projectsRepository.getProjectById(newId)
                    val createdProj = freshRes.getOrNull()
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                project = createdProj,
                                status = finalStatus
                            )
                        }
                        onSuccess("Проект успешно создан")
                    }
                }.onFailure { error ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false) }
                        onError(error.localizedMessage ?: "Ошибка при создании проекта")
                    }
                }
            }
        }
    }

    fun deleteProject(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val proj = _uiState.value.project ?: return
        if (!_uiState.value.canDeleteProject) {
            viewModelScope.launch { onError("Удалять проекты могут только администраторы") }
            return
        }

        _uiState.update { it.copy(isSaving = true, isDeleteConfirmDialogOpened = false) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = projectsRepository.deleteProject(proj.id)
            result.onSuccess {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false) }
                    onSuccess("Проект «${proj.name}» успешно удалён")
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false) }
                    onError(error.localizedMessage ?: "Ошибка при удалении проекта")
                }
            }
        }
    }
}
