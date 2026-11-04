@file:OptIn(ExperimentalMaterial3Api::class)

package ui.roles

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.RoleEntity
import data.entity.UserEntity
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.component.BigErrorMessage
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.utils.MvvmScreen

class RolesScreen : Screen {
    private val viewModel = RolesViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            viewModel = viewModel
        ) { vm, uiState ->
            RolesScreenContent(
                uiState = uiState,
                navigator = navigator,
                snackbarHostState = snackbarHostState,
                onRefresh = vm::loadData,
                onBackClick = { vm.onBackClicked { navigator?.pop() } },
                onAddNewRoleClick = vm::onAddNewRoleClicked,
                onRoleClick = vm::onRoleClicked,
                onRoleNameChanged = vm::onRoleNameChanged,
                onIsAdminChanged = vm::onIsAdminChanged,
                onAdminLevelChanged = vm::onAdminLevelChanged,
                onCanViewUsersChanged = vm::onCanViewUsersChanged,
                onCanAddProjectsChanged = vm::onCanAddProjectsChanged,
                onCanEditProjectsChanged = vm::onCanEditProjectsChanged,
                onCanContributeToAssignedProjectsChanged = vm::onCanContributeToAssignedProjectsChanged,
                onCanArchiveProjectsChanged = vm::onCanArchiveProjectsChanged,
                onCanMakeReportsChanged = vm::onCanMakeReportsChanged,
                onSaveRole = {
                    vm.saveRole(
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
                onDeleteRoleClick = vm::openDeleteConfirmDialog,
                onConfirmDeleteRole = {
                    vm.deleteRole(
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
                onDismissDeleteRole = vm::dismissDeleteConfirmDialog,
                onConfirmDiscardChanges = { vm.confirmDiscardChanges { navigator?.pop() } },
                onDismissDiscardChanges = vm::dismissDiscardChanges
            )
        }
    }
}

@Composable
fun RolesScreenContent(
    uiState: RolesUiState,
    navigator: Navigator? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onAddNewRoleClick: () -> Unit = {},
    onRoleClick: (RoleEntity) -> Unit = {},
    onRoleNameChanged: (String) -> Unit = {},
    onIsAdminChanged: (Boolean) -> Unit = {},
    onAdminLevelChanged: (String) -> Unit = {},
    onCanViewUsersChanged: (Boolean) -> Unit = {},
    onCanAddProjectsChanged: (Boolean) -> Unit = {},
    onCanEditProjectsChanged: (Boolean) -> Unit = {},
    onCanContributeToAssignedProjectsChanged: (Boolean) -> Unit = {},
    onCanArchiveProjectsChanged: (Boolean) -> Unit = {},
    onCanMakeReportsChanged: (Boolean) -> Unit = {},
    onSaveRole: () -> Unit = {},
    onDeleteRoleClick: () -> Unit = {},
    onConfirmDeleteRole: () -> Unit = {},
    onDismissDeleteRole: () -> Unit = {},
    onConfirmDiscardChanges: () -> Unit = {},
    onDismissDiscardChanges: () -> Unit = {}
) {
    val isLoading = remember(uiState.state) {
        uiState.state == GeneralScreenState.LOADING || uiState.state == GeneralScreenState.SILENT_LOADING
    }
    val isReadOnly = remember(uiState.isSelectedRoleReadOnly) { uiState.isSelectedRoleReadOnly }
    val isEditMode = uiState.isEditMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!uiState.loggedInUser.roleEntity.isAdmin) {
            BigErrorMessage(
                errorMessage = "Доступ ограничен. Только администраторы имеют право просматривать и редактировать должности.",
                onRetry = onRefresh
            )
            return
        }

        when (uiState.state) {
            GeneralScreenState.LOADING -> {
                CircularProgressIndicator(
                    strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f,
                    modifier = Modifier.size(72.dp).align(Alignment.Center)
                )
            }

            GeneralScreenState.ERROR -> {
                BigErrorMessage(
                    errorMessage = uiState.errorMessage ?: "Произошла ошибка при загрузке данных.",
                    onRetry = onRefresh
                )
            }

            GeneralScreenState.LOADED, GeneralScreenState.SILENT_LOADING -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    RolesSidebar(
                        roles = uiState.roles,
                        selectedRole = uiState.selectedRole,
                        navigator = navigator,
                        onBackClick = onBackClick,
                        onAddNewRoleClick = onAddNewRoleClick,
                        onRoleClick = onRoleClick,
                        modifier = Modifier.width(320.dp).fillMaxHeight()
                    )

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    RoleDetailsEditor(
                        uiState = uiState,
                        isLoading = isLoading,
                        isReadOnly = isReadOnly,
                        isEditMode = isEditMode,
                        onRoleNameChanged = onRoleNameChanged,
                        onIsAdminChanged = onIsAdminChanged,
                        onAdminLevelChanged = onAdminLevelChanged,
                        onCanViewUsersChanged = onCanViewUsersChanged,
                        onCanAddProjectsChanged = onCanAddProjectsChanged,
                        onCanEditProjectsChanged = onCanEditProjectsChanged,
                        onCanContributeToAssignedProjectsChanged = onCanContributeToAssignedProjectsChanged,
                        onCanArchiveProjectsChanged = onCanArchiveProjectsChanged,
                        onCanMakeReportsChanged = onCanMakeReportsChanged,
                        onSaveRole = onSaveRole,
                        onDeleteRoleClick = onDeleteRoleClick,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )

        if (uiState.isUnsavedChangesDialogOpened) {
            SimplerAlertDialog(
                onConfirm = onConfirmDiscardChanges,
                onDismiss = onDismissDiscardChanges,
                icon = Icons.Default.Warning,
                titleText = "Несохранённые изменения",
                text = "У вас есть несохранённые изменения! Вы уверены, что хотите отменить их?",
                confirmButtonText = "Отменить изменения",
                dismissButtonText = "Продолжить редактирование"
            )
        }

        if (uiState.isDeleteConfirmDialogOpened) {
            val roleName = remember(uiState.selectedRole?.name) { uiState.selectedRole?.name ?: "" }
            SimplerAlertDialog(
                onConfirm = onConfirmDeleteRole,
                onDismiss = onDismissDeleteRole,
                icon = Icons.Default.Delete,
                titleText = "Удаление должности",
                text = "Вы уверены, что хотите удалить должность «$roleName»? Это действие необратимо!",
                confirmButtonText = "Удалить",
                dismissButtonText = "Отмена"
            )
        }
    }
}

@Composable
private fun RolesSidebar(
    roles: List<RoleEntity>,
    selectedRole: RoleEntity?,
    navigator: Navigator?,
    onBackClick: () -> Unit,
    onAddNewRoleClick: () -> Unit,
    onRoleClick: (RoleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    Column(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (navigator != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                contentDescription = "Назад"
                            )
                        }
                    }
                    Text(
                        text = "Должности",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = onAddNewRoleClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Добавить +",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(roles, key = { it.id }) { role ->
                    val isSelected = remember(role.id, selectedRole?.id) { role.id == selectedRole?.id }

                    RoleListItem(
                        role = role,
                        isSelected = isSelected,
                        onClick = { onRoleClick(role) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                }
            }

            VerticalScrollbar(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                adapter = rememberScrollbarAdapter(listState)
            )
        }
    }
}

@Composable
private fun RoleListItem(
    role: RoleEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        Color.Transparent
    }

    Surface(
        color = backgroundColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = role.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            if (role.isAdmin) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Ур. ${role.adminLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleDetailsEditor(
    uiState: RolesUiState,
    isLoading: Boolean,
    isReadOnly: Boolean,
    isEditMode: Boolean,
    onRoleNameChanged: (String) -> Unit,
    onIsAdminChanged: (Boolean) -> Unit,
    onAdminLevelChanged: (String) -> Unit,
    onCanViewUsersChanged: (Boolean) -> Unit,
    onCanAddProjectsChanged: (Boolean) -> Unit,
    onCanEditProjectsChanged: (Boolean) -> Unit,
    onCanContributeToAssignedProjectsChanged: (Boolean) -> Unit,
    onCanArchiveProjectsChanged: (Boolean) -> Unit,
    onCanMakeReportsChanged: (Boolean) -> Unit,
    onSaveRole: () -> Unit,
    onDeleteRoleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val actionButtonText = remember(isEditMode) { if (isEditMode) "Применить" else "Добавить" }

    Column(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.roleNameText,
                    onValueChange = onRoleNameChanged,
                    label = { Text("Название должности") },
                    placeholder = { Text("Введите название должности") },
                    readOnly = isReadOnly,
                    enabled = !isLoading,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )

                if (!isReadOnly) {
                    Button(
                        onClick = onSaveRole,
                        enabled = !isLoading && (uiState.hasUnsavedChanges || !isEditMode),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.height(56.dp).padding(top = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditMode) Icons.Default.Edit else Icons.Default.Add,
                                contentDescription = actionButtonText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = actionButtonText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isEditMode) {
                        IconButton(
                            onClick = onDeleteRoleClick,
                            enabled = !isLoading,
                            modifier = Modifier.size(56.dp).padding(top = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить должность",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isReadOnly && uiState.selectedRole != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "Просмотр в режиме только для чтения: уровень этой должности (${uiState.selectedRole.adminLevel}) выше или равен вашему (${uiState.loggedInUser.roleEntity.adminLevel})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(
                        enabled = !isReadOnly && !isLoading && uiState.canMakeAdmin,
                        onClick = { onIsAdminChanged(!uiState.isAdmin) }
                    )
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(
                    checked = uiState.isAdmin,
                    onCheckedChange = null,
                    enabled = !isReadOnly && !isLoading && uiState.canMakeAdmin
                )
                Text(
                    text = "Администратор",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (!isReadOnly && uiState.canMakeAdmin) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 28.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "└",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Уровень администратора",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (uiState.isAdmin) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                )
                OutlinedTextField(
                    value = uiState.adminLevelText,
                    onValueChange = onAdminLevelChanged,
                    readOnly = isReadOnly,
                    enabled = !isLoading && uiState.isAdmin,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.width(84.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = "Разрешения:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PermissionCheckboxRow(
                    label = "Просмотр списка сотрудников",
                    checked = uiState.effectiveCanViewUsers,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanViewUsersChanged
                )
                PermissionCheckboxRow(
                    label = "Создание проектов",
                    checked = uiState.effectiveCanAddProjects,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanAddProjectsChanged
                )
                PermissionCheckboxRow(
                    label = "Редактирование проектов",
                    checked = uiState.effectiveCanEditProjects,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanEditProjectsChanged
                )
                PermissionCheckboxRow(
                    label = "Участие в назначенных проектах",
                    checked = uiState.effectiveCanContributeToAssignedProjects,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanContributeToAssignedProjectsChanged
                )
                PermissionCheckboxRow(
                    label = "Архивирование проектов",
                    checked = uiState.effectiveCanArchiveProjects,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanArchiveProjectsChanged
                )
                PermissionCheckboxRow(
                    label = "Формирование отчётов",
                    checked = uiState.effectiveCanMakeReports,
                    isLockedByAdmin = uiState.isAdmin,
                    isReadOnly = isReadOnly,
                    isLoading = isLoading,
                    onCheckedChange = onCanMakeReportsChanged
                )
            }
        }
    }
}

@Composable
private fun PermissionCheckboxRow(
    label: String,
    checked: Boolean,
    isLockedByAdmin: Boolean,
    isReadOnly: Boolean,
    isLoading: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isInteractive = !isReadOnly && !isLoading && !isLockedByAdmin

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .clickable(
                enabled = isInteractive,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = isInteractive
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isInteractive || isLockedByAdmin) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    }
}

private val previewAdminUser = UserEntity(
    id = 1,
    login = "alex_admin",
    firstName = "Александр",
    lastName = "Смирнов",
    middleName = "Сергеевич",
    roleEntity = RoleEntity(
        id = 1,
        name = "Главный админ",
        adminLevel = 100,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = true
    )
)

private val previewRoles = listOf(
    RoleEntity(
        id = 1,
        name = "Главный админ",
        adminLevel = 100,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = true
    ),
    RoleEntity(
        id = 2,
        name = "Админ",
        adminLevel = 67,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = true
    ),
    RoleEntity(
        id = 3,
        name = "Проектный менеджер",
        adminLevel = -1,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = false
    ),
    RoleEntity(
        id = 4,
        name = "Спец. по отчётам",
        adminLevel = -1,
        canViewUsers = false,
        canAddProjects = false,
        canEditProjects = false,
        canContributeToAssignedProjects = false,
        canArchiveProjects = false,
        canMakeReports = true
    ),
    RoleEntity(
        id = 5,
        name = "Методист",
        adminLevel = -1,
        canViewUsers = false,
        canAddProjects = false,
        canEditProjects = false,
        canContributeToAssignedProjects = true,
        canArchiveProjects = false,
        canMakeReports = false
    )
)

@Preview
@Composable
fun RolesScreenPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            RolesScreenContent(
                uiState = RolesUiState.fromRole(
                    role = previewRoles[1],
                    loggedInUser = previewAdminUser,
                    roles = previewRoles
                )
            )
        }
    }
}

@Preview
@Composable
fun RolesScreenRegularRolePreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            RolesScreenContent(
                uiState = RolesUiState.fromRole(
                    role = previewRoles[2],
                    loggedInUser = previewAdminUser,
                    roles = previewRoles
                )
            )
        }
    }
}

@Preview
@Composable
fun RolesScreenCreateNewRolePreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            RolesScreenContent(
                uiState = RolesUiState(
                    loggedInUser = previewAdminUser,
                    state = GeneralScreenState.LOADED,
                    roles = previewRoles,
                    selectedRole = null,
                    roleNameText = "",
                    isAdmin = false,
                    adminLevelText = "0"
                )
            )
        }
    }
}

@Preview
@Composable
fun RolesScreenReadOnlyPreview() {
    val regularAdmin = UserEntity(
        id = 2,
        login = "admin2",
        firstName = "Иван",
        lastName = "Петров",
        middleName = null,
        roleEntity = previewRoles[1]
    )
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            RolesScreenContent(
                uiState = RolesUiState.fromRole(
                    role = previewRoles[0],
                    loggedInUser = regularAdmin,
                    roles = previewRoles
                )
            )
        }
    }
}

@Preview
@Composable
fun RolesScreenDarkPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            RolesScreenContent(
                uiState = RolesUiState.fromRole(
                    role = previewRoles[1],
                    loggedInUser = previewAdminUser,
                    roles = previewRoles
                )
            )
        }
    }
}
