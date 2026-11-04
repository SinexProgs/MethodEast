@file:OptIn(ExperimentalMaterial3Api::class)

package ui.projectList

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.entity.ProjectEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import entity.ProjectListFilterType
import entity.ProjectListSortType
import entity.ProjectStatus
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.component.BigErrorMessage
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.project.ProjectScreen
import ui.utils.MvvmScreen
import utils.getDateMillisAsString
import utils.localDateToMillis
import java.time.LocalDate

class ProjectListScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            factory = { ProjectListViewModel() }
        ) { viewModel, uiState ->
            LaunchedEffect(Unit) {
                viewModel.loadData()
            }
            ProjectListScreenContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onRefresh = viewModel::loadData,
                onSearchTextChanged = viewModel::onSearchTextChanged,
                onFilterTypeChanged = viewModel::onFilterTypeChanged,
                onSortTypeChanged = viewModel::onSortTypeChanged,
                onFilterMenuExpandedChanged = viewModel::onFilterMenuExpandedChanged,
                onSortMenuExpandedChanged = viewModel::onSortMenuExpandedChanged,
                onAddProjectClick = { navigator?.push(ProjectScreen()) },
                onEditProjectClick = { project -> navigator?.push(ProjectScreen(project)) },
                onDeleteProjectClick = viewModel::openDeleteConfirmDialog,
                onConfirmCreateProject = { name, description, managerId, status ->
                    viewModel.createProject(
                        name = name,
                        description = description,
                        managerId = managerId,
                        status = status,
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { errorMsg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(errorMsg)
                            }
                        }
                    )
                },
                onDismissCreateProject = viewModel::closeCreateProjectDialog,
                onConfirmEditProject = { id, name, description, managerId, status ->
                    viewModel.updateProject(
                        id = id,
                        name = name,
                        description = description,
                        managerId = managerId,
                        status = status,
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { errorMsg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(errorMsg)
                            }
                        }
                    )
                },
                onDismissEditProject = viewModel::closeEditProjectDialog,
                onConfirmDeleteProject = {
                    viewModel.deleteProject(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { errorMsg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(errorMsg)
                            }
                        }
                    )
                },
                onDismissDeleteProject = viewModel::closeDeleteConfirmDialog
            )
        }
    }
}

@Composable
fun ProjectListScreenContent(
    uiState: ProjectListUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onSearchTextChanged: (String) -> Unit = {},
    onFilterTypeChanged: (ProjectListFilterType) -> Unit = {},
    onSortTypeChanged: (ProjectListSortType) -> Unit = {},
    onFilterMenuExpandedChanged: (Boolean) -> Unit = {},
    onSortMenuExpandedChanged: (Boolean) -> Unit = {},
    onAddProjectClick: () -> Unit = {},
    onEditProjectClick: (ProjectEntity) -> Unit = {},
    onDeleteProjectClick: (ProjectEntity) -> Unit = {},
    onConfirmCreateProject: (name: String, description: String?, managerId: Int, status: ProjectStatus) -> Unit = { _, _, _, _ -> },
    onDismissCreateProject: () -> Unit = {},
    onConfirmEditProject: (id: Int, name: String, description: String?, managerId: Int, status: ProjectStatus) -> Unit = { _, _, _, _, _ -> },
    onDismissEditProject: () -> Unit = {},
    onConfirmDeleteProject: () -> Unit = {},
    onDismissDeleteProject: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val displayProjects = remember(uiState.filteredAndSortedProjects) { uiState.filteredAndSortedProjects }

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
                    if (uiState.canAddProjects) {
                        OutlinedButton(
                            onClick = onAddProjectClick,
                            modifier = Modifier.padding(top = 8.dp).size(56.dp),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Добавить проект"
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.searchText,
                        onValueChange = onSearchTextChanged,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Название проекта") },
                        label = { Text("Название проекта") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onRefresh() })
                    )

                    ExposedDropdownMenuBox(
                        expanded = uiState.isFilterMenuExpanded,
                        onExpandedChange = onFilterMenuExpandedChanged
                    ) {
                        OutlinedTextField(
                            value = uiState.filterType.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Показывать") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.isFilterMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .width(200.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = uiState.isFilterMenuExpanded,
                            onDismissRequest = { onFilterMenuExpandedChanged(false) }
                        ) {
                            ProjectListFilterType.entries.forEach { filter ->
                                DropdownMenuItem(
                                    text = { Text(filter.displayName) },
                                    onClick = {
                                        onFilterTypeChanged(filter)
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = uiState.isSortMenuExpanded,
                        onExpandedChange = onSortMenuExpandedChanged
                    ) {
                        OutlinedTextField(
                            value = uiState.sortType.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Сортировать по") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.isSortMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .width(200.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = uiState.isSortMenuExpanded,
                            onDismissRequest = { onSortMenuExpandedChanged(false) }
                        ) {
                            ProjectListSortType.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.displayName) },
                                    onClick = {
                                        onSortTypeChanged(sort)
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        shape = CircleShape,
                        modifier = Modifier.padding(top = 8.dp).size(56.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Поиск"
                        )
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.state == GeneralScreenState.LOADING || uiState.state == GeneralScreenState.SILENT_LOADING -> {
                        CircularProgressIndicator(
                            strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 1.5f,
                            modifier = Modifier.size(64.dp)
                        )
                    }

                    uiState.state == GeneralScreenState.ERROR -> {
                        BigErrorMessage(
                            errorMessage = uiState.errorMessage ?: "Не удалось загрузить список проектов",
                            onRetry = onRefresh
                        )
                    }

                    displayProjects.isEmpty() -> {
                        Text(
                            text = "Проекты не найдены",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                items(
                                    items = displayProjects,
                                    key = { it.id }
                                ) { project ->
                                    ProjectCard(
                                        project = project,
                                        canEdit = uiState.canEditProjects,
                                        canDelete = uiState.canDeleteProjects,
                                        onEditClick = { onEditProjectClick(project) },
                                        onDeleteClick = { onDeleteProjectClick(project) }
                                    )
                                }
                            }

                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(listState),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp)
                            )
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

        if (uiState.isCreateDialogOpen) {
            ProjectFormDialog(
                title = "Создание проекта",
                confirmButtonText = "Создать",
                initialName = "",
                initialDescription = "",
                initialManagerId = uiState.loggedInUser.id,
                initialStatus = ProjectStatus.DRAFT,
                availableUsers = uiState.availableUsers,
                isSaving = uiState.isSavingProject,
                onDismiss = onDismissCreateProject,
                onConfirm = { name, description, managerId, status ->
                    onConfirmCreateProject(name, description, managerId, status)
                }
            )
        }

        uiState.projectToEdit?.let { project ->
            ProjectFormDialog(
                title = "Редактирование проекта",
                confirmButtonText = "Сохранить",
                initialName = project.name,
                initialDescription = project.description ?: "",
                initialManagerId = project.managerId,
                initialStatus = project.status,
                availableUsers = uiState.availableUsers,
                isSaving = uiState.isSavingProject,
                onDismiss = onDismissEditProject,
                onConfirm = { name, description, managerId, status ->
                    onConfirmEditProject(project.id, name, description, managerId, status)
                }
            )
        }

        if (uiState.projectToDelete != null) {
            val projectName = remember(uiState.projectToDelete.name) { uiState.projectToDelete.name }
            SimplerAlertDialog(
                onConfirm = onConfirmDeleteProject,
                onDismiss = onDismissDeleteProject,
                icon = Icons.Default.Delete,
                titleText = "Удаление проекта",
                text = "Вы уверены, что хотите удалить проект «$projectName»? Это действие необратимо!",
                confirmButtonText = "Удалить",
                dismissButtonText = "Отмена"
            )
        }
    }
}

@Composable
private fun ProjectCard(
    project: ProjectEntity,
    canEdit: Boolean,
    canDelete: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val createdDateText = remember(project.createdDate) {
        getDateMillisAsString(localDateToMillis(project.createdDate))
    }
    val finishedDateText = remember(project.finishedDate) {
        project.finishedDate?.let { getDateMillisAsString(localDateToMillis(it)) }
    }
    val hasActionMenu = remember(canEdit, canDelete) {
        canEdit || canDelete
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = project.status.displayName,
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
                    text = "Дата создания: $createdDateText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (finishedDateText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Дата завершения: $finishedDateText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (hasActionMenu) {
                Spacer(modifier = Modifier.width(8.dp))
                Box {
                    var menuExpanded by remember { mutableStateOf(false) }

                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Действия"
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (canEdit) {
                            DropdownMenuItem(
                                text = { Text("Редактировать") },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditClick()
                                }
                            )
                        }
                        if (canDelete) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Удалить",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectFormDialog(
    title: String,
    confirmButtonText: String,
    initialName: String,
    initialDescription: String,
    initialManagerId: Int,
    initialStatus: ProjectStatus,
    availableUsers: List<UserEntity>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String?, managerId: Int, status: ProjectStatus) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedManagerId by remember {
        mutableStateOf(
            if (availableUsers.any { it.id == initialManagerId }) {
                initialManagerId
            } else {
                availableUsers.firstOrNull()?.id ?: initialManagerId
            }
        )
    }
    var selectedStatus by remember { mutableStateOf(initialStatus) }
    var isManagerMenuExpanded by remember { mutableStateOf(false) }
    var isStatusMenuExpanded by remember { mutableStateOf(false) }

    val selectedManagerName = remember(selectedManagerId, availableUsers) {
        val user = availableUsers.find { it.id == selectedManagerId }
        if (user != null) {
            val middle = if (user.middleName != null) " ${user.middleName}" else ""
            "${user.lastName} ${user.firstName}$middle"
        } else {
            "ID: $selectedManagerId"
        }
    }

    val isConfirmEnabled = remember(name, isSaving) {
        name.isNotBlank() && !isSaving
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .width(480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название проекта") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание (необязательно)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isSaving
                )

                if (availableUsers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = isManagerMenuExpanded,
                        onExpandedChange = { if (!isSaving) isManagerMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedManagerName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Руководитель проекта") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isManagerMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            enabled = !isSaving
                        )
                        ExposedDropdownMenu(
                            expanded = isManagerMenuExpanded,
                            onDismissRequest = { isManagerMenuExpanded = false }
                        ) {
                            availableUsers.forEach { user ->
                                val userDisplayName = remember(user) {
                                    val middle = if (user.middleName != null) " ${user.middleName}" else ""
                                    "${user.lastName} ${user.firstName}$middle (${user.login})"
                                }
                                DropdownMenuItem(
                                    text = { Text(userDisplayName) },
                                    onClick = {
                                        selectedManagerId = user.id
                                        isManagerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = isStatusMenuExpanded,
                    onExpandedChange = { if (!isSaving) isStatusMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedStatus.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Статус проекта") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isStatusMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        enabled = !isSaving
                    )
                    ExposedDropdownMenu(
                        expanded = isStatusMenuExpanded,
                        onDismissRequest = { isStatusMenuExpanded = false }
                    ) {
                        ProjectStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = { Text(status.displayName) },
                                onClick = {
                                    selectedStatus = status
                                    isStatusMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        description.trim().ifBlank { null },
                        selectedManagerId,
                        selectedStatus
                    )
                },
                enabled = isConfirmEnabled
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(confirmButtonText)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Отмена")
            }
        }
    )
}

private val previewAdminUser = UserEntity(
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

private val previewViewerUser = UserEntity(
    id = 2,
    login = "viewer",
    firstName = "Петр",
    lastName = "Петров",
    middleName = null,
    roleEntity = RoleEntity(
        id = 2,
        name = "Наблюдатель",
        adminLevel = 0,
        canViewUsers = false,
        canAddProjects = false,
        canEditProjects = false,
        canContributeToAssignedProjects = true,
        canArchiveProjects = false,
        canMakeReports = false
    )
)

private val previewProjects = listOf(
    ProjectEntity(
        id = 1,
        name = "Внедрение новой методики обучения",
        description = "Проект по обновлению учебных программ и материалов",
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.IN_PROGRESS,
        createdDate = LocalDate.of(2025, 2, 1),
        finishedDate = null
    ),
    ProjectEntity(
        id = 2,
        name = "Разработка онлайн-платформы тестирования",
        description = "Создание сервиса для проведения автоматизированных срезов знаний",
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.SCHEDULED,
        createdDate = LocalDate.of(2025, 5, 15),
        finishedDate = null
    ),
    ProjectEntity(
        id = 3,
        name = "Аттестация преподавательского состава",
        description = "Плановая ежегодная аттестация сотрудников",
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.COMPLETED,
        createdDate = LocalDate.of(2024, 9, 1),
        finishedDate = LocalDate.of(2024, 12, 25)
    ),
    ProjectEntity(
        id = 4,
        name = "Черновой план модернизации курсов",
        description = null,
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.DRAFT,
        createdDate = LocalDate.of(2025, 1, 10),
        finishedDate = null
    )
)

@Preview
@Composable
fun ProjectListScreenPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectListScreenContent(
                uiState = ProjectListUiState(
                    loggedInUser = previewAdminUser,
                    state = GeneralScreenState.LOADED,
                    projects = previewProjects,
                    availableUsers = listOf(previewAdminUser, previewViewerUser)
                )
            )
        }
    }
}

@Preview
@Composable
fun ProjectListScreenViewerPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectListScreenContent(
                uiState = ProjectListUiState(
                    loggedInUser = previewViewerUser,
                    state = GeneralScreenState.LOADED,
                    projects = previewProjects,
                    availableUsers = listOf(previewAdminUser, previewViewerUser)
                )
            )
        }
    }
}

@Preview
@Composable
fun ProjectListScreenLoadingPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectListScreenContent(
                uiState = ProjectListUiState(
                    loggedInUser = previewAdminUser,
                    state = GeneralScreenState.LOADING
                )
            )
        }
    }
}

@Preview
@Composable
fun ProjectListScreenEmptyPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectListScreenContent(
                uiState = ProjectListUiState(
                    loggedInUser = previewAdminUser,
                    state = GeneralScreenState.LOADED,
                    projects = emptyList()
                )
            )
        }
    }
}

@Preview
@Composable
fun ProjectListScreenErrorPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectListScreenContent(
                uiState = ProjectListUiState(
                    loggedInUser = previewAdminUser,
                    state = GeneralScreenState.ERROR,
                    errorMessage = "Не удалось подключиться к базе данных"
                )
            )
        }
    }
}
