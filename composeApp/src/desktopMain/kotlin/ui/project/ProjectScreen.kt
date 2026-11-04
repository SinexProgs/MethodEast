package ui.project

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.ProjectEntity
import data.entity.ProjectStageEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import entity.ProjectStatus
import entity.StageStatus
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.component.BigErrorMessage
import ui.component.DatePickerModal
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.projectStage.ProjectStageScreen
import ui.userList.UserListScreen
import ui.utils.MvvmScreen
import utils.getDateMillisAsString
import utils.localDateToMillis
import java.time.LocalDate

class ProjectScreen(private val project: ProjectEntity? = null) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            factory = { ProjectViewModel(initialProject = project) }
        ) { viewModel, uiState ->
            ProjectScreenContent(
                uiState = uiState,
                navigator = navigator,
                snackbarHostState = snackbarHostState,
                onRefresh = viewModel::loadData,
                onProjectNameChanged = viewModel::onProjectNameChanged,
                onDescriptionChanged = viewModel::onDescriptionChanged,
                onManagerSelected = viewModel::onManagerSelected,
                onStatusChanged = viewModel::onStatusChanged,
                onCreatedDateChanged = viewModel::onCreatedDateChanged,
                onFinishedDateChanged = viewModel::onFinishedDateChanged,
                onIsCreatedDatePickerOpenedChanged = viewModel::onIsCreatedDatePickerOpenedChanged,
                onIsFinishedDatePickerOpenedChanged = viewModel::onIsFinishedDatePickerOpenedChanged,
                onSaveProject = {
                    viewModel.saveProject(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { err ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(err)
                            }
                        }
                    )
                },
                onToggleArchive = {
                    viewModel.toggleArchive(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { err ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(err)
                            }
                        }
                    )
                },
                onDeleteProject = {
                    viewModel.deleteProject(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                            navigator?.pop()
                        },
                        onError = { err ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(err)
                            }
                        }
                    )
                },
                onOpenDeleteDialog = viewModel::openDeleteConfirmDialog,
                onDismissDeleteDialog = viewModel::closeDeleteConfirmDialog,
                onReloadStages = viewModel::reloadStages
            )
        }
    }
}

@Composable
fun ProjectScreenContent(
    uiState: ProjectUiState,
    navigator: Navigator? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onProjectNameChanged: (String) -> Unit = {},
    onDescriptionChanged: (String) -> Unit = {},
    onManagerSelected: (UserEntity) -> Unit = {},
    onStatusChanged: (ProjectStatus) -> Unit = {},
    onCreatedDateChanged: (Long?) -> Unit = {},
    onFinishedDateChanged: (Long?) -> Unit = {},
    onIsCreatedDatePickerOpenedChanged: (Boolean) -> Unit = {},
    onIsFinishedDatePickerOpenedChanged: (Boolean) -> Unit = {},
    onSaveProject: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onDeleteProject: () -> Unit = {},
    onOpenDeleteDialog: () -> Unit = {},
    onDismissDeleteDialog: () -> Unit = {},
    onReloadStages: () -> Unit = {}
) {
    var isUnsavedChangesDialogOpened by remember { mutableStateOf(false) }
    val stagesListState = rememberLazyListState()

    val managerFullName = remember(uiState.manager) {
        val mgr = uiState.manager
        if (mgr != null) {
            val middle = if (mgr.middleName != null) " ${mgr.middleName}" else ""
            "${mgr.lastName} ${mgr.firstName}$middle"
        } else {
            "Не выбран"
        }
    }

    val createdDateStr = remember(uiState.createdDate) {
        getDateMillisAsString(localDateToMillis(uiState.createdDate))
    }

    val finishedDateStr = remember(uiState.finishedDate) {
        uiState.finishedDate?.let { getDateMillisAsString(localDateToMillis(it)) } ?: "Не указана"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    IconButton(
                        modifier = Modifier.padding(top = 8.dp),
                        onClick = {
                            if (uiState.hasUnsavedChanges) {
                                isUnsavedChangesDialogOpened = true
                            } else {
                                navigator?.pop()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }

                    OutlinedTextField(
                        value = uiState.nameText,
                        onValueChange = onProjectNameChanged,
                        label = { Text("Название проекта") },
                        singleLine = true,
                        readOnly = uiState.isReadOnly,
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        enabled = uiState.canSave,
                        onClick = onSaveProject,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isEditMode) Icons.Default.Edit else Icons.Default.Add,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (uiState.isEditMode) "Применить" else "Создать")
                    }

                    if (uiState.canArchiveProject) {
                        IconButton(
                            modifier = Modifier.padding(top = 8.dp),
                            onClick = onToggleArchive
                        ) {
                            Icon(
                                imageVector = Icons.Default.Archive,
                                contentDescription = if (uiState.isArchived) "Разархивировать" else "Архивировать",
                                tint = if (uiState.isArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (uiState.canDeleteProject) {
                        IconButton(
                            modifier = Modifier.padding(top = 8.dp),
                            onClick = onOpenDeleteDialog
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить проект",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (uiState.state) {
                    GeneralScreenState.LOADING -> {
                        CircularProgressIndicator(
                            strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 1.5f,
                            modifier = Modifier.size(64.dp)
                        )
                    }

                    GeneralScreenState.ERROR -> {
                        BigErrorMessage(
                            errorMessage = uiState.errorMessage ?: "Не удалось загрузить данные проекта",
                            onRetry = onRefresh
                        )
                    }

                    else -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.descriptionText,
                                    onValueChange = onDescriptionChanged,
                                    label = { Text("Описание") },
                                    readOnly = uiState.isReadOnly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp, max = 180.dp),
                                    minLines = 4,
                                    maxLines = 6
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Руководитель проекта",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = managerFullName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                if (!uiState.isReadOnly) {
                                                    navigator?.push(
                                                        UserListScreen(
                                                            isSelectMode = true,
                                                            onSelect = { selectedUser ->
                                                                onManagerSelected(selectedUser)
                                                                navigator.pop()
                                                            }
                                                        )
                                                    )
                                                }
                                            },
                                            enabled = !uiState.isReadOnly
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = "Выбрать руководителя"
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Этапы",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (uiState.canAddStages) {
                                        OutlinedButton(
                                            onClick = {
                                                navigator?.push(
                                                    ProjectStageScreen(
                                                        projectId = uiState.project!!.id,
                                                        onStageSaved = onReloadStages
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Добавить этап")
                                        }
                                    }
                                }

                                if (uiState.stages.isEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        Text(
                                            text = if (!uiState.isEditMode) {
                                                "Сначала создайте проект, чтобы добавлять этапы"
                                            } else {
                                                "У проекта пока нет этапов"
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = stagesListState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(
                                            items = uiState.stages,
                                            key = { it.id }
                                        ) { stage ->
                                            StageRowCard(
                                                stage = stage,
                                                onClick = {
                                                    navigator?.push(
                                                        ProjectStageScreen(
                                                            stage = stage,
                                                            projectId = stage.projectId,
                                                            onStageSaved = onReloadStages
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .width(300.dp)
                                    .fillMaxHeight(),
                                shape = RoundedCornerShape(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Статус",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        ProjectStatus.entries.forEach { statusOption ->
                                            val isSelected = uiState.status == statusOption
                                            val isOptionEnabled = !uiState.isReadOnly &&
                                                    (!uiState.isStatusLockedToDraft || statusOption == ProjectStatus.DRAFT)

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .clickable(enabled = isOptionEnabled) {
                                                        onStatusChanged(statusOption)
                                                    }
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = null,
                                                    enabled = isOptionEnabled,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = statusOption.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isOptionEnabled) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = createdDateStr,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Дата создания") },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { onIsCreatedDatePickerOpenedChanged(true) },
                                                enabled = !uiState.isReadOnly
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = "Выбрать дату создания"
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = finishedDateStr,
                                        onValueChange = {},
                                        readOnly = true,
                                        enabled = uiState.isFinishedDateEnabled,
                                        label = { Text("Дата завершения") },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { onIsFinishedDatePickerOpenedChanged(true) },
                                                enabled = uiState.isFinishedDateEnabled
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = "Выбрать дату завершения"
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )

        if (uiState.isCreatedDatePickerOpened) {
            DatePickerModal(
                selectedDate = localDateToMillis(uiState.createdDate),
                onDateSelected = onCreatedDateChanged,
                onDismiss = { onIsCreatedDatePickerOpenedChanged(false) }
            )
        }

        if (uiState.isFinishedDatePickerOpened) {
            val initialDate = uiState.finishedDate?.let { localDateToMillis(it) } ?: localDateToMillis(LocalDate.now())
            DatePickerModal(
                selectedDate = initialDate,
                onDateSelected = onFinishedDateChanged,
                onDismiss = { onIsFinishedDatePickerOpenedChanged(false) }
            )
        }

        if (isUnsavedChangesDialogOpened) {
            SimplerAlertDialog(
                onConfirm = {
                    isUnsavedChangesDialogOpened = false
                    navigator?.pop()
                },
                onDismiss = { isUnsavedChangesDialogOpened = false },
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                titleText = "Вернуться",
                text = "У вас есть несохранённые изменения! Вы уверены, что хотите выйти?",
                confirmButtonText = "Выйти"
            )
        }

        if (uiState.isDeleteConfirmDialogOpened) {
            SimplerAlertDialog(
                onConfirm = onDeleteProject,
                onDismiss = onDismissDeleteDialog,
                icon = Icons.Default.Delete,
                titleText = "Удаление проекта",
                text = "Вы уверены, что хотите удалить проект «${uiState.nameText}»? Это действие необратимо!",
                confirmButtonText = "Удалить",
                dismissButtonText = "Отмена"
            )
        }
    }
}

@Composable
private fun StageRowCard(
    stage: ProjectStageEntity,
    onClick: () -> Unit
) {
    val today = remember { LocalDate.now() }

    val startDate = remember(stage.actualStartDate, stage.plannedStartDate) {
        stage.actualStartDate ?: stage.plannedStartDate
    }
    val isStartDateOverdue = remember(stage, today) {
        if (stage.actualStartDate != null) {
            stage.actualStartDate > stage.plannedStartDate
        } else {
            today > stage.plannedStartDate && stage.status == StageStatus.SCHEDULED
        }
    }
    val startDateStr = remember(startDate) {
        getDateMillisAsString(localDateToMillis(startDate))
    }

    val endDate = remember(stage.actualEndDate, stage.plannedEndDate) {
        stage.actualEndDate ?: stage.plannedEndDate
    }
    val isEndDateOverdue = remember(stage, today) {
        if (stage.actualEndDate != null) {
            stage.actualEndDate > stage.plannedEndDate
        } else {
            today > stage.plannedEndDate && stage.status != StageStatus.COMPLETED && stage.status != StageStatus.CANCELLED
        }
    }
    val endDateStr = remember(endDate) {
        getDateMillisAsString(localDateToMillis(endDate))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stage.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stage.status.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Дата начала: $startDateStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isStartDateOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Дата окончания: $endDateStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isEndDateOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private val previewAdmin = UserEntity(
    id = 1,
    login = "admin",
    firstName = "Иван",
    lastName = "Иванов",
    middleName = "Иванович",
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
)

private val previewStages = listOf(
    ProjectStageEntity(
        id = 1,
        projectId = 1,
        name = "Сбор требований и аналитика",
        taskDescription = "Анализ существующих учебных планов",
        plannedStartDate = LocalDate.of(2025, 2, 1),
        plannedEndDate = LocalDate.of(2025, 3, 1),
        actualStartDate = LocalDate.of(2025, 2, 5),
        actualEndDate = LocalDate.of(2025, 3, 5),
        status = StageStatus.COMPLETED
    ),
    ProjectStageEntity(
        id = 2,
        projectId = 1,
        name = "Разработка методических указаний",
        taskDescription = "Формирование структуры новых курсов",
        plannedStartDate = LocalDate.of(2025, 3, 10),
        plannedEndDate = LocalDate.of(2025, 5, 20),
        actualStartDate = null,
        actualEndDate = null,
        status = StageStatus.IN_PROGRESS
    )
)

private val previewProject = ProjectEntity(
    id = 1,
    name = "Внедрение новой методики обучения",
    description = "Комплексный проект модернизации системы образования и учебных планов.",
    managerId = 1,
    managerName = "Иванов Иван Иванович",
    status = ProjectStatus.IN_PROGRESS,
    createdDate = LocalDate.of(2025, 2, 1),
    finishedDate = null,
    isArchived = false
)

@Preview
@Composable
fun ProjectScreenEditPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectScreenContent(
                uiState = ProjectUiState(
                    loggedInUser = previewAdmin,
                    state = GeneralScreenState.LOADED,
                    project = previewProject,
                    nameText = previewProject.name,
                    descriptionText = previewProject.description ?: "",
                    manager = previewAdmin,
                    status = previewProject.status,
                    createdDate = previewProject.createdDate,
                    finishedDate = previewProject.finishedDate,
                    isArchived = previewProject.isArchived,
                    stages = previewStages
                )
            )
        }
    }
}

@Preview
@Composable
fun ProjectScreenCreatePreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectScreenContent(
                uiState = ProjectUiState(
                    loggedInUser = previewAdmin,
                    state = GeneralScreenState.LOADED,
                    project = null,
                    nameText = "",
                    descriptionText = "",
                    manager = previewAdmin,
                    status = ProjectStatus.DRAFT,
                    createdDate = LocalDate.now(),
                    finishedDate = null,
                    isArchived = false,
                    stages = emptyList()
                )
            )
        }
    }
}
