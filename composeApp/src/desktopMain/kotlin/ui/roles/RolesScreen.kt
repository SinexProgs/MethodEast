package ui.roles

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.RoleEntity
import data.entity.UserEntity
import entity.UserStatus
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.component.BigErrorMessage
import ui.entity.GeneralScreenState
import ui.utils.MvvmScreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault())

class RolesScreen : Screen {
    private val viewModel = RolesViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            RolesScreenContent(
                uiState = uiState,
                navigator = navigator,
                snackbarHostState = snackbarHostState,
                onTabSelected = viewModel::onTabSelected,
                onRefresh = viewModel::loadData,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onRoleFilterChanged = viewModel::onRoleFilterChanged,
                onShowUsersForRole = viewModel::filterByRoleAndSwitchToUsers,
                onChangeRoleClick = viewModel::openChangeRoleDialog,
                onRoleSelected = viewModel::onNewRoleSelected,
                onConfirmChangeRole = {
                    viewModel.confirmChangeRole(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onError = { errorMsg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Ошибка: $errorMsg")
                            }
                        }
                    )
                },
                onDismissChangeRole = viewModel::closeChangeRoleDialog
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RolesScreenContent(
    uiState: RolesUiState,
    navigator: Navigator? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onTabSelected: (RolesScreenTab) -> Unit = {},
    onRefresh: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {},
    onRoleFilterChanged: (Int?) -> Unit = {},
    onShowUsersForRole: (Int) -> Unit = {},
    onChangeRoleClick: (UserEntity) -> Unit = {},
    onRoleSelected: (Int) -> Unit = {},
    onConfirmChangeRole: () -> Unit = {},
    onDismissChangeRole: () -> Unit = {}
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (navigator != null) {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                contentDescription = "Назад"
                            )
                        }
                    }

                    if (uiState.loggedInUser.roleEntity.isAdmin) {
                        val rolesTabTitle = remember(uiState.roles.size) { "Должности (${uiState.roles.size})" }
                        val usersTabTitle = remember(uiState.users.size) { "Сотрудники и роли (${uiState.users.size})" }

                        PrimaryTabRow(
                            selectedTabIndex = uiState.selectedTab.ordinal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Tab(
                                selected = uiState.selectedTab == RolesScreenTab.ROLES,
                                onClick = { onTabSelected(RolesScreenTab.ROLES) },
                                text = { Text(rolesTabTitle) },
                                icon = { Icon(Icons.Outlined.WorkOutline, contentDescription = null) }
                            )
                            Tab(
                                selected = uiState.selectedTab == RolesScreenTab.USERS,
                                onClick = { onTabSelected(RolesScreenTab.USERS) },
                                text = { Text(usersTabTitle) },
                                icon = { Icon(Icons.Outlined.People, contentDescription = null) }
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = uiState.state != GeneralScreenState.LOADING
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить"
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!uiState.loggedInUser.roleEntity.isAdmin) {
                BigErrorMessage(
                    errorMessage = "Доступ ограничен. Только администраторы имеют право просматривать и редактировать должности.",
                    onRetry = onRefresh
                )
                return@Box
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
                    when (uiState.selectedTab) {
                        RolesScreenTab.ROLES -> {
                            RolesTabContent(
                                uiState = uiState,
                                onShowUsersForRole = onShowUsersForRole
                            )
                        }

                        RolesScreenTab.USERS -> {
                            UsersTabContent(
                                uiState = uiState,
                                onSearchQueryChanged = onSearchQueryChanged,
                                onRoleFilterChanged = onRoleFilterChanged,
                                onChangeRoleClick = onChangeRoleClick
                            )
                        }
                    }
                }
            }

            if (uiState.userToEditRole != null) {
                ChangeRoleDialog(
                    user = uiState.userToEditRole,
                    loggedInUser = uiState.loggedInUser,
                    assignableRoles = uiState.assignableRoles,
                    selectedRoleId = uiState.selectedNewRoleId,
                    isUpdating = uiState.isUpdatingRole,
                    onRoleSelected = onRoleSelected,
                    onConfirm = onConfirmChangeRole,
                    onDismiss = onDismissChangeRole
                )
            }
        }
    }
}

@Composable
private fun RolesTabContent(
    uiState: RolesUiState,
    onShowUsersForRole: (Int) -> Unit
) {
    val listState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(end = 16.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.roles, key = { it.id }) { role ->
                RoleCard(
                    role = role,
                    userCount = remember(role.id) {
                        uiState.getUserCountForRole(role.id)
                    },
                    onShowUsers = { onShowUsersForRole(role.id) }
                )
            }
        }

        VerticalScrollbar(
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            adapter = rememberScrollbarAdapter(listState)
        )
    }
}

@Composable
private fun RoleCard(
    role: RoleEntity,
    userCount: Int,
    onShowUsers: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val adminBadgeText = remember(role.adminLevel) { "Админ (Уровень ${role.adminLevel})" }
    val userCountText = remember(userCount) { "$userCount сотр." }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = role.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (role.isAdmin) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = adminBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable(
                        interactionSource = interactionSource,
                        onClick = onShowUsers,
                        indication = rememberRipple()
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.People,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSecondary,
                        )
                        Text(
                            text = userCountText,
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.onSecondary,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.background)

            Text(
                text = "Права доступа:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PermissionRow(label = "Просмотр списка сотрудников", granted = role.canViewUsers)
                    PermissionRow(label = "Создание проектов", granted = role.canAddProjects)
                    PermissionRow(label = "Редактирование проектов", granted = role.canEditProjects)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PermissionRow(
                        label = "Участие в назначенных проектах",
                        granted = role.canContributeToAssignedProjects
                    )
                    PermissionRow(label = "Архивирование проектов", granted = role.canArchiveProjects)
                    PermissionRow(label = "Формирование отчётов", granted = role.canMakeReports)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = if (granted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (granted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UsersTabContent(
    uiState: RolesUiState,
    onSearchQueryChanged: (String) -> Unit,
    onRoleFilterChanged: (Int?) -> Unit,
    onChangeRoleClick: (UserEntity) -> Unit
) {
    val listState = rememberLazyListState()
    var isFilterMenuExpanded by remember { mutableStateOf(false) }

    val currentFilterName = remember(uiState.roles, uiState.selectedRoleIdFilter) {
        uiState.roles.find { it.id == uiState.selectedRoleIdFilter }?.name ?: "Все должности"
    }
    val allRolesDropdownText = remember(uiState.users.size) {
        "Все должности (${uiState.users.size})"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Введите ФИО или логин...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Очистить")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f).padding(top = 8.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = isFilterMenuExpanded,
                    onExpandedChange = { isFilterMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = currentFilterName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Должность") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isFilterMenuExpanded) },
                        modifier = Modifier.menuAnchor().width(220.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = isFilterMenuExpanded,
                        onDismissRequest = { isFilterMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(allRolesDropdownText) },
                            onClick = {
                                onRoleFilterChanged(null)
                                isFilterMenuExpanded = false
                            }
                        )
                        uiState.roles.forEach { role ->
                            val count = uiState.getUserCountForRole(role.id)
                            val roleItemText = remember(role.name, count) { "${role.name} ($count)" }
                            DropdownMenuItem(
                                text = { Text(roleItemText) },
                                onClick = {
                                    onRoleFilterChanged(role.id)
                                    isFilterMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.filteredUsers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Сотрудники не найдены",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(end = 16.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.filteredUsers, key = { it.id }) { user ->
                        UserRoleRowCard(
                            user = user,
                            loggedInUser = uiState.loggedInUser,
                            canEdit = uiState.canEditUserRole(user),
                            onChangeRole = { onChangeRoleClick(user) }
                        )
                    }
                }

                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(listState)
                )
            }
        }
    }
}

@Composable
private fun UserRoleRowCard(
    user: UserEntity,
    loggedInUser: UserEntity,
    canEdit: Boolean,
    onChangeRole: () -> Unit
) {
    val fullName = remember(user.lastName, user.firstName, user.middleName) {
        "${user.lastName} ${user.firstName}${if (user.middleName != null) " ${user.middleName}" else ""}"
    }
    val loginText = remember(user.login) { "(${user.login})" }
    val roleBadgeText = remember(user.roleEntity.name, user.roleEntity.isAdmin, user.roleEntity.adminLevel) {
        user.roleEntity.name + if (user.roleEntity.isAdmin) " (Уровень: ${user.roleEntity.adminLevel})" else ""
    }
    val hireDateText = remember(user.hireDateMillis) {
        "Работает с ${dateFormatter.format(Instant.ofEpochMilli(user.hireDateMillis))}"
    }
    val disabledButtonText = remember(user.id, loggedInUser.id) {
        if (user.id == loggedInUser.id) "Ваш аккаунт" else "Недоступно"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = loginText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )

                    when (user.status) {
                        UserStatus.ON_LEAVE -> Icon(
                            imageVector = Icons.Filled.WatchLater,
                            contentDescription = user.status.displayName,
                            tint = Color(0xFFFFD323),
                            modifier = Modifier.size(16.dp)
                        )

                        UserStatus.SICK_LEAVE -> Icon(
                            imageVector = Icons.Filled.Sick,
                            contentDescription = user.status.displayName,
                            tint = Color(0xFF5C8AFF),
                            modifier = Modifier.size(16.dp)
                        )

                        UserStatus.FIRED -> Icon(
                            imageVector = Icons.Filled.Dangerous,
                            contentDescription = user.status.displayName,
                            tint = Color(0xFFF85467),
                            modifier = Modifier.size(16.dp)
                        )

                        else -> Unit
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (user.roleEntity.isAdmin) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = roleBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.roleEntity.isAdmin) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = hireDateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 2
                    )
                }
            }
            Button(
                enabled = canEdit,
                modifier = Modifier.widthIn(min = 120.dp),
                onClick = onChangeRole,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (canEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Изменить")
                } else {
                    Text(text = disabledButtonText)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeRoleDialog(
    user: UserEntity,
    loggedInUser: UserEntity,
    assignableRoles: List<RoleEntity>,
    selectedRoleId: Int?,
    isUpdating: Boolean,
    onRoleSelected: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val fullName = remember(user.lastName, user.firstName, user.middleName) {
        "${user.lastName} ${user.firstName}${if (user.middleName != null) " ${user.middleName}" else ""}"
    }
    val employeeInfoText = remember(fullName, user.login) {
        "Сотрудник: $fullName (${user.login})"
    }
    val currentRoleText = remember(user.roleEntity.name, user.roleEntity.isAdmin, user.roleEntity.adminLevel) {
        "Текущая должность: ${user.roleEntity.name}" +
                if (user.roleEntity.isAdmin) " (Уровень: ${user.roleEntity.adminLevel})" else ""
    }
    val assignableRolesEmptyText = remember(loggedInUser.roleEntity.adminLevel) {
        "Нет доступных должностей с уровнем доступа ниже вашего (Уровень ${loggedInUser.roleEntity.adminLevel})."
    }

    var isDropdownExpanded by remember { mutableStateOf(false) }
    val currentSelectedRole = remember(assignableRoles, selectedRoleId) {
        assignableRoles.find { it.id == selectedRoleId }
    }
    val selectedRoleDisplayText = remember(currentSelectedRole) {
        currentSelectedRole?.let {
            it.name + if (it.isAdmin) " (Админ, Уровень ${it.adminLevel})" else ""
        } ?: "Выберите должность..."
    }
    val permsSummaryText = remember(currentSelectedRole) {
        if (currentSelectedRole == null) ""
        else {
            val perms = buildList {
                if (currentSelectedRole.canViewUsers) add("Просмотр сотрудников")
                if (currentSelectedRole.canAddProjects) add("Создание проектов")
                if (currentSelectedRole.canEditProjects) add("Редактирование проектов")
                if (currentSelectedRole.canContributeToAssignedProjects) add("Участие в проектах")
                if (currentSelectedRole.canArchiveProjects) add("Архивирование проектов")
                if (currentSelectedRole.canMakeReports) add("Формирование отчётов")
            }
            if (perms.isEmpty()) "Нет специальных прав" else perms.joinToString(", ")
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = {
            Text(
                text = "Изменение должности",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = employeeInfoText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = currentRoleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.background)

                Text(
                    text = "Выберите новую должность:",
                    style = MaterialTheme.typography.labelLarge
                )

                if (assignableRoles.isEmpty()) {
                    Text(
                        text = assignableRolesEmptyText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = isDropdownExpanded,
                        onExpandedChange = { if (!isUpdating) isDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedRoleDisplayText,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            enabled = !isUpdating
                        )

                        ExposedDropdownMenu(
                            expanded = isDropdownExpanded,
                            onDismissRequest = { isDropdownExpanded = false }
                        ) {
                            assignableRoles.forEach { role ->
                                val adminLevelText = remember(role.adminLevel) { "Уровень: ${role.adminLevel}" }
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(role.name)
                                            if (role.isAdmin) {
                                                Text(
                                                    text = adminLevelText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onRoleSelected(role.id)
                                        isDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (currentSelectedRole != null && currentSelectedRole.id != user.roleEntity.id) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Права выбранной должности:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(permsSummaryText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isUpdating && selectedRoleId != null &&
                        selectedRoleId != user.roleEntity.id && assignableRoles.isNotEmpty()
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUpdating
            ) {
                Text("Отмена")
            }
        }
    )
}

private val previewAdminUser = UserEntity(
    id = 1,
    login = "alex_admin",
    firstName = "Александр",
    lastName = "Смирнов",
    middleName = "Сергеевич",
    roleEntity = RoleEntity(
        id = 1,
        name = "Главный администратор",
        adminLevel = 4,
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
        name = "Главный администратор",
        adminLevel = 4,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = true
    ),
    RoleEntity(
        id = 2,
        name = "Администратор",
        adminLevel = 2,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = false,
        canMakeReports = true
    ),
    RoleEntity(
        id = 3,
        name = "Руководитель проектов",
        adminLevel = -1,
        canViewUsers = true,
        canAddProjects = true,
        canEditProjects = true,
        canContributeToAssignedProjects = true,
        canArchiveProjects = true,
        canMakeReports = true
    ),
    RoleEntity(
        id = 4,
        name = "Сотрудник",
        adminLevel = -1,
        canViewUsers = false,
        canAddProjects = false,
        canEditProjects = false,
        canContributeToAssignedProjects = true,
        canArchiveProjects = false,
        canMakeReports = false
    )
)

private val previewUsers = listOf(
    previewAdminUser,
    UserEntity(
        id = 2,
        login = "ivanov",
        firstName = "Иван",
        lastName = "Иванов",
        middleName = "Иванович",
        status = UserStatus.ACTIVE,
        roleEntity = previewRoles[1]
    ),
    UserEntity(
        id = 3,
        login = "petrova",
        firstName = "Анна",
        lastName = "Петрова",
        middleName = "Николаевна",
        status = UserStatus.ON_LEAVE,
        roleEntity = previewRoles[2]
    ),
    UserEntity(
        id = 4,
        login = "kuznetsov",
        firstName = "Дмитрий",
        lastName = "Кузнецов",
        middleName = "Алексеевич",
        status = UserStatus.ACTIVE,
        roleEntity = previewRoles[3]
    ),
    UserEntity(
        id = 5,
        login = "super_boss",
        firstName = "Михаил",
        lastName = "Васильев",
        middleName = "Викторович",
        status = UserStatus.ACTIVE,
        roleEntity = RoleEntity(
            id = 5,
            name = "Владелец системы",
            adminLevel = 4,
            canViewUsers = true,
            canAddProjects = true,
            canEditProjects = true,
            canContributeToAssignedProjects = true,
            canArchiveProjects = true,
            canMakeReports = true
        )
    )
)

@Preview
@Composable
fun RolesScreenRolesTabPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        RolesScreenContent(
            uiState = RolesUiState(
                loggedInUser = previewAdminUser,
                state = GeneralScreenState.LOADED,
                roles = previewRoles,
                users = previewUsers,
                selectedTab = RolesScreenTab.ROLES
            )
        )
    }
}

@Preview
@Composable
fun RolesScreenUsersTabPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        RolesScreenContent(
            uiState = RolesUiState(
                loggedInUser = previewAdminUser,
                state = GeneralScreenState.LOADED,
                roles = previewRoles,
                users = previewUsers,
                selectedTab = RolesScreenTab.USERS
            )
        )
    }
}

@Preview
@Composable
fun RolesScreenChangeRoleDialogPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(1024.dp)
        ) {
            var selectedRoleId by remember { mutableStateOf<Int?>(3) }
            ChangeRoleDialog(
                user = previewUsers[3],
                loggedInUser = previewAdminUser,
                assignableRoles = previewRoles.filter { !it.isAdmin || it.adminLevel < previewAdminUser.roleEntity.adminLevel },
                selectedRoleId = selectedRoleId,
                isUpdating = false,
                onRoleSelected = { selectedRoleId = it },
                onConfirm = {},
                onDismiss = {}
            )
        }
    }
}
