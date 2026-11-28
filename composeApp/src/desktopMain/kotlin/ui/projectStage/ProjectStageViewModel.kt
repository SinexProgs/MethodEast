package ui.projectStage

import data.entity.ProjectStageEntity
import data.entity.RoleEntity
import data.entity.StageAttachmentEntity
import data.entity.UserEntity
import domain.AttachmentsRepository
import domain.ProjectStageMembersRepository
import domain.ProjectStagesRepository
import domain.UsersRepository
import entity.StageStatus
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import service.ServiceLocator
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel
import utils.millisToLocalDate
import java.io.File
import java.time.LocalDate

data class ProjectStageUiState(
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
    val stage: ProjectStageEntity? = null,
    val projectId: Int = -1,
    val name: String = "",
    val taskDescription: String = "",
    val plannedStartDate: LocalDate = LocalDate.now(),
    val plannedEndDate: LocalDate = LocalDate.now().plusWeeks(1),
    val actualStartDate: LocalDate? = null,
    val actualEndDate: LocalDate? = null,
    val status: StageStatus = StageStatus.SCHEDULED,
    val attachments: List<StageAttachmentEntity> = emptyList(),
    val members: List<UserEntity> = emptyList(),
    val isPlannedStartDatePickerOpen: Boolean = false,
    val isPlannedEndDatePickerOpen: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val attachmentToDelete: StageAttachmentEntity? = null,
    val isSaving: Boolean = false,
    val isProjectArchived: Boolean = false,
    val projectManagerId: Int = -1
) {
    val isEditMode: Boolean
        get() = stage != null

    val isUserInTeam: Boolean
        get() = members.any { it.id == loggedInUser.id }

    val canEditStage: Boolean
        get() = !isProjectArchived && (loggedInUser.roleEntity.isAdmin || loggedInUser.roleEntity.canEditProjects)

    val isReadOnly: Boolean
        get() = !canEditStage

    val canAddAttachments: Boolean
        get() = !isProjectArchived && isEditMode && (canEditStage || (loggedInUser.roleEntity.canContributeToAssignedProjects && isUserInTeam))

    val canManageTeam: Boolean
        get() = !isProjectArchived && isEditMode && canEditStage && (loggedInUser.roleEntity.isAdmin || loggedInUser.roleEntity.id == projectManagerId)

    fun canDeleteAttachment(attachment: StageAttachmentEntity): Boolean {
        return !isProjectArchived && (canEditStage || attachment.userId == loggedInUser.id)
    }

    val hasUnsavedChanges: Boolean
        get() = if (stage == null) {
            name.isNotBlank() || taskDescription.isNotBlank() || status != StageStatus.SCHEDULED
        } else {
            name != stage.name ||
            taskDescription != (stage.taskDescription ?: "") ||
            plannedStartDate != stage.plannedStartDate ||
            plannedEndDate != stage.plannedEndDate ||
            actualStartDate != stage.actualStartDate ||
            actualEndDate != stage.actualEndDate ||
            status != stage.status
        }

    val canSave: Boolean
        get() = name.isNotBlank() && !isSaving && (!isEditMode || hasUnsavedChanges) && canEditStage
}

class ProjectStageViewModel(
    initialStage: ProjectStageEntity? = null,
    projectId: Int,
    isProjectArchived: Boolean = false,
    projectManagerId: Int,
    private val stagesRepository: ProjectStagesRepository = ServiceLocator.get(),
    private val attachmentsRepository: AttachmentsRepository = ServiceLocator.get(),
    private val membersRepository: ProjectStageMembersRepository = ServiceLocator.get(),
    private val usersRepository: UsersRepository = ServiceLocator.get()
) : BaseViewModel<ProjectStageUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(
        ProjectStageUiState(
            stage = initialStage,
            projectId = projectId,
            isProjectArchived = isProjectArchived,
            projectManagerId = projectManagerId,
            name = initialStage?.name ?: "",
            taskDescription = initialStage?.taskDescription ?: "",
            plannedStartDate = initialStage?.plannedStartDate ?: LocalDate.now(),
            plannedEndDate = initialStage?.plannedEndDate ?: LocalDate.now().plusWeeks(1),
            actualStartDate = initialStage?.actualStartDate,
            actualEndDate = initialStage?.actualEndDate,
            status = initialStage?.status ?: StageStatus.SCHEDULED,
            loggedInUser = usersRepository.getLoggedInUser() ?: ProjectStageUiState().loggedInUser
        )
    )
    override val uiState: StateFlow<ProjectStageUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        _uiState.update { it.copy(state = GeneralScreenState.LOADING, errorMessage = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val userRes = usersRepository.refreshLoggedInUser()
            val currentUser = userRes.getOrNull() ?: _uiState.value.loggedInUser

            val stage = _uiState.value.stage
            if (stage != null) {
                val attachmentsRes = attachmentsRepository.getAttachmentsByStageId(stage.id)
                val attachments = attachmentsRes.getOrDefault(emptyList())

                val membersRes = membersRepository.getMembersByStageId(stage.id)
                val members = membersRes.getOrDefault(emptyList())

                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = currentUser,
                            attachments = attachments,
                            members = members
                        )
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            state = GeneralScreenState.LOADED,
                            loggedInUser = currentUser,
                            attachments = emptyList(),
                            members = emptyList()
                        )
                    }
                }
            }
        }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun onTaskDescriptionChanged(description: String) {
        _uiState.update { it.copy(taskDescription = description) }
    }

    fun onStatusChanged(newStatus: StageStatus) {
        if (!_uiState.value.canEditStage) return

        var newActualStart = _uiState.value.actualStartDate
        var newActualEnd = _uiState.value.actualEndDate

        if (newStatus != StageStatus.SCHEDULED) {
            if (newActualStart == null) {
                newActualStart = LocalDate.now()
            }
        } else {
            newActualStart = null
        }

        if (newStatus == StageStatus.COMPLETED || newStatus == StageStatus.CANCELLED) {
            if (newActualEnd == null) {
                newActualEnd = LocalDate.now()
            }
        } else {
            newActualEnd = null
        }

        _uiState.update {
            it.copy(
                status = newStatus,
                actualStartDate = newActualStart,
                actualEndDate = newActualEnd
            )
        }
    }

    fun onPlannedStartDateChanged(millis: Long?) {
        if (millis == null) return
        val date = millisToLocalDate(millis)
        _uiState.update { it.copy(plannedStartDate = date, isPlannedStartDatePickerOpen = false) }
    }

    fun onPlannedEndDateChanged(millis: Long?) {
        if (millis == null) return
        val date = millisToLocalDate(millis)
        _uiState.update { it.copy(plannedEndDate = date, isPlannedEndDatePickerOpen = false) }
    }

    fun onIsPlannedStartDatePickerOpenChanged(opened: Boolean) {
        if (_uiState.value.isReadOnly && opened) return
        _uiState.update { it.copy(isPlannedStartDatePickerOpen = opened) }
    }

    fun onIsPlannedEndDatePickerOpenChanged(opened: Boolean) {
        if (_uiState.value.isReadOnly && opened) return
        _uiState.update { it.copy(isPlannedEndDatePickerOpen = opened) }
    }

    fun openDeleteDialog() {
        if (!_uiState.value.canEditStage) return
        _uiState.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun closeDeleteDialog() {
        _uiState.update { it.copy(isDeleteDialogOpen = false) }
    }

    fun openDeleteAttachmentDialog(attachment: StageAttachmentEntity) {
        if (!_uiState.value.canDeleteAttachment(attachment)) return
        _uiState.update { it.copy(attachmentToDelete = attachment) }
    }

    fun closeDeleteAttachmentDialog() {
        _uiState.update { it.copy(attachmentToDelete = null) }
    }

    fun addMember(user: UserEntity, onSuccess: suspend (String) -> Unit, onError: suspend (String) -> Unit) {
        val stage = _uiState.value.stage ?: return
        if (!_uiState.value.canManageTeam) {
            viewModelScope.launch { onError("Недостаточно прав для добавления сотрудников") }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val res = membersRepository.addMember(stage.id, user.id)
            res.onSuccess {
                val refresh = membersRepository.getMembersByStageId(stage.id)
                val updatedMembers = refresh.getOrDefault(_uiState.value.members + user)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(members = updatedMembers) }
                    onSuccess("Сотрудник ${user.firstName} ${user.lastName} добавлен в команду")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    onError(err.localizedMessage ?: "Ошибка при добавлении сотрудника")
                }
            }
        }
    }

    fun removeMember(user: UserEntity, onSuccess: suspend (String) -> Unit, onError: suspend (String) -> Unit) {
        val stage = _uiState.value.stage ?: return
        if (!_uiState.value.canManageTeam) {
            viewModelScope.launch { onError("Недостаточно прав для удаления сотрудников") }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val res = membersRepository.removeMember(stage.id, user.id)
            res.onSuccess {
                val refresh = membersRepository.getMembersByStageId(stage.id)
                val updatedMembers = refresh.getOrDefault(_uiState.value.members.filter { it.id != user.id })
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(members = updatedMembers) }
                    onSuccess("Сотрудник ${user.firstName} ${user.lastName} удалён из команды")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    onError(err.localizedMessage ?: "Ошибка при удалении сотрудника")
                }
            }
        }
    }

    fun addAttachment(
        file: File,
        displayName: String,
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val stage = _uiState.value.stage ?: return
        if (!_uiState.value.canAddAttachments) {
            viewModelScope.launch { onError("Недостаточно прав для прикрепления документов") }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            if (bytes == null) {
                withContext(Dispatchers.Main) { onError("Не удалось прочитать файл") }
                return@launch
            }

            val res = attachmentsRepository.insertAttachment(
                stageId = stage.id,
                fileName = displayName.trim().ifBlank { file.name },
                content = bytes,
                userId = _uiState.value.loggedInUser.id,
                createdDate = LocalDate.now()
            )

            res.onSuccess {
                val refresh = attachmentsRepository.getAttachmentsByStageId(stage.id)
                val updatedAttachments = refresh.getOrDefault(_uiState.value.attachments)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(attachments = updatedAttachments) }
                    onSuccess("Документ успешно прикреплён")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    onError(err.localizedMessage ?: "Ошибка при прикреплении документа")
                }
            }
        }
    }

    fun deleteAttachment(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val attachment = _uiState.value.attachmentToDelete ?: return
        val stage = _uiState.value.stage ?: return

        _uiState.update { it.copy(attachmentToDelete = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val res = attachmentsRepository.deleteAttachment(attachment.id)
            res.onSuccess {
                val refresh = attachmentsRepository.getAttachmentsByStageId(stage.id)
                val updated = refresh.getOrDefault(_uiState.value.attachments.filter { it.id != attachment.id })
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(attachments = updated) }
                    onSuccess("Документ «${attachment.fileName}» удалён")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    onError(err.localizedMessage ?: "Ошибка при удалении документа")
                }
            }
        }
    }

    fun downloadAttachment(
        attachment: StageAttachmentEntity,
        targetFile: File,
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = attachmentsRepository.getAttachmentContent(attachment.id)
            res.onSuccess { (_, content) ->
                runCatching {
                    targetFile.writeBytes(content)
                }.onSuccess {
                    withContext(Dispatchers.Main) {
                        onSuccess("Файл сохранён в ${targetFile.absolutePath}")
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) {
                        onError("Ошибка при сохранении файла: ${err.localizedMessage}")
                    }
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    onError(err.localizedMessage ?: "Ошибка при получении содержимого файла")
                }
            }
        }
    }

    fun saveStage(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val s = _uiState.value
        val trimmedName = s.name.trim()
        if (trimmedName.isEmpty()) {
            viewModelScope.launch { onError("Название этапа не может быть пустым") }
            return
        }

        val desc = s.taskDescription.trim().ifBlank { null }
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            if (s.isEditMode) {
                val stageId = s.stage!!.id
                val res = stagesRepository.updateStage(
                    id = stageId,
                    name = trimmedName,
                    taskDescription = desc,
                    plannedStartDate = s.plannedStartDate,
                    plannedEndDate = s.plannedEndDate,
                    actualStartDate = s.actualStartDate,
                    actualEndDate = s.actualEndDate,
                    status = s.status
                )
                res.onSuccess {
                    val updatedStage = s.stage.copy(
                        name = trimmedName,
                        taskDescription = desc,
                        plannedStartDate = s.plannedStartDate,
                        plannedEndDate = s.plannedEndDate,
                        actualStartDate = s.actualStartDate,
                        actualEndDate = s.actualEndDate,
                        status = s.status
                    )
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false, stage = updatedStage) }
                        onSuccess("Изменения сохранены")
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false) }
                        onError(err.localizedMessage ?: "Ошибка при обновлении этапа")
                    }
                }
            } else {
                val res = stagesRepository.insertStage(
                    projectId = s.projectId,
                    name = trimmedName,
                    taskDescription = desc,
                    plannedStartDate = s.plannedStartDate,
                    plannedEndDate = s.plannedEndDate,
                    actualStartDate = s.actualStartDate,
                    actualEndDate = s.actualEndDate,
                    status = s.status
                )
                res.onSuccess { newId ->
                    val createdStage = ProjectStageEntity(
                        id = newId,
                        projectId = s.projectId,
                        name = trimmedName,
                        taskDescription = desc,
                        plannedStartDate = s.plannedStartDate,
                        plannedEndDate = s.plannedEndDate,
                        actualStartDate = s.actualStartDate,
                        actualEndDate = s.actualEndDate,
                        status = s.status
                    )
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false, stage = createdStage) }
                        onSuccess("Этап успешно создан")
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(isSaving = false) }
                        onError(err.localizedMessage ?: "Ошибка при создании этапа")
                    }
                }
            }
        }
    }

    fun deleteStage(
        onSuccess: suspend (String) -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val stage = _uiState.value.stage ?: return
        if (!_uiState.value.canEditStage) {
            viewModelScope.launch { onError("Недостаточно прав для удаления этапа") }
            return
        }

        _uiState.update { it.copy(isSaving = true, isDeleteDialogOpen = false) }

        viewModelScope.launch(Dispatchers.IO) {
            val res = stagesRepository.deleteStage(stage.id)
            res.onSuccess {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false) }
                    onSuccess("Этап «${stage.name}» удалён")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isSaving = false) }
                    onError(err.localizedMessage ?: "Ошибка при удалении этапа")
                }
            }
        }
    }
}
