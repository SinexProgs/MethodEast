@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalVoyagerApi::class)

package ui.userList

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.annotation.ExperimentalVoyagerApi
import cafe.adriel.voyager.core.lifecycle.LifecycleEffect
import cafe.adriel.voyager.core.lifecycle.LifecycleEffectOnce
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.UserEntity
import entity.UserListSortType
import entity.UserStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ui.component.BigErrorMessage
import ui.component.PageNavigationBar
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.userProfile.UserProfileScreen
import ui.utils.MvvmScreen
import utils.getDateMillisAsString

class UserListScreen(val isSelectMode: Boolean = false, val onSelect: ((UserEntity) -> Unit)? = null) : Screen {
    private val viewModel = UserListViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            UserListScreenContent(
                viewModel = viewModel,
                uiState = uiState,
                navigator = navigator
            )
        }

        LaunchedEffect(Unit) {
            viewModel.search(loadSilently = false, onSearchEnd = null, updateSearchParams = false, resetPage = false)
        }
    }

    @Composable
    private fun UserListScreenContent(
        viewModel: UserListViewModel, uiState: UserListUiState, navigator: Navigator?
    ) {
        val listState = rememberLazyListState()
        val actionsSnackbarState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        val isLoading =
            uiState.state == GeneralScreenState.LOADING || uiState.state == GeneralScreenState.SILENT_LOADING
        val displayPageNav = uiState.pageCount > 1

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (uiState.loggedInUser.roleEntity.isAdmin && !isSelectMode) {
                        Button(
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            onClick = { navigator?.push(UserProfileScreen()) },
                            modifier = Modifier.height(56.dp).align(Alignment.Bottom)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Добавить"
                                )
                                Text("Добавить")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = uiState.searchText,
                        onValueChange = viewModel::onSearchTextChanged,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Введите ФИО...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            viewModel.search(
                                loadSilently = true,
                                onSearchEnd = suspend { listState.scrollToItem(0) })
                        }),
                        enabled = !isLoading,
                        label = { Text("Поиск") },
                        isError = true
                    )
                    ExposedDropdownMenuBox(
                        expanded = uiState.isSortMenuExpanded,
                        onExpandedChange = viewModel::onSortMenuExpandedChanged
                    ) {
                        OutlinedTextField(
                            value = uiState.sortType.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.isSortMenuExpanded) },
                            label = { Text(text = "Сортировать по") },
                            enabled = !isLoading,
                            modifier = Modifier.menuAnchor().width(160.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = uiState.isSortMenuExpanded,
                            onDismissRequest = { viewModel.onSortMenuExpandedChanged(false) }
                        ) {
                            UserListSortType.entries.forEach {
                                DropdownMenuItem(
                                    text = { Text(text = it.displayName) },
                                    enabled = !isLoading,
                                    onClick = {
                                        viewModel.onSortTypeChanged(it)
                                        viewModel.onSortMenuExpandedChanged(false)
                                    })
                            }
                        }
                    }
                    /*Column {
                        for (status in UserStatus.entries)
                            Button(onClick = { viewModel.testChangeUserStatus(status) }) { Text(status.toString()) }
                    }*/
                    IconButton(
                        onClick = {
                            viewModel.search(
                                loadSilently = false,
                                onSearchEnd = suspend { listState.scrollToItem(0) })
                        },
                        enabled = !isLoading,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Поиск"
                            )
                        }
                    }
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)
            ) {
                when {
                    uiState.state == GeneralScreenState.LOADING || (uiState.totalUserCount == 0L && uiState.state == GeneralScreenState.SILENT_LOADING) -> {
                        CircularProgressIndicator(
                            strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f,
                            modifier = Modifier.size(96.dp)
                        )
                    }

                    uiState.state == GeneralScreenState.ERROR -> {
                        BigErrorMessage(
                            errorMessage = uiState.errorMessage ?: "Не удалось выполнить поиск.",
                            onRetry = { viewModel.search(onSearchEnd = suspend { listState.scrollToItem(0) }) }
                        )
                    }

                    uiState.totalUserCount == 0L && uiState.state == GeneralScreenState.LOADED -> {
                        Text(text = "Ничего не найдено по запросу.", style = MaterialTheme.typography.headlineLarge)
                    }

                    uiState.totalUserCount > 0L && (uiState.state == GeneralScreenState.LOADED || uiState.state == GeneralScreenState.SILENT_LOADING) -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = 16.dp),
                            state = listState,
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.users, key = { it.id }) { user ->
                                UserRowCard(
                                    user = user,
                                    enabled = !isLoading,
                                    showLogin = uiState.loggedInUser.roleEntity.isAdmin,
                                    showEditControls = uiState.loggedInUser.roleEntity.isAdmin
                                            && (uiState.loggedInUser.roleEntity.adminLevel > user.roleEntity.adminLevel
                                            || uiState.loggedInUser.id == user.id) && !isSelectMode,
                                    onOpenUser = { navigator?.push(UserProfileScreen(it)) },
                                    viewModel = viewModel,
                                    actionsSnackbarState = actionsSnackbarState,
                                    coroutineScope = coroutineScope
                                )
                            }
                        }

                        VerticalScrollbar(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight(),
                            adapter = rememberScrollbarAdapter(listState)
                        )
                    }
                }
                SnackbarHost(
                    hostState = actionsSnackbarState,
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp),
                    snackbar = { data ->
                        Snackbar(snackbarData = data)
                    }
                )
            }
            if (displayPageNav) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    PageNavigationBar(
                        currentPage = uiState.currentPage,
                        pageCount = uiState.pageCount,
                        maxPagesFromCurrent = 4,
                        ellipsis = {
                            Text(text = "...")
                        },
                        button = { page, selectedPage ->
                            FilledIconToggleButton(
                                checked = page == selectedPage,
                                enabled = !isLoading,
                                onCheckedChange = {
                                    if (it)
                                        viewModel.switchToPage(
                                            page = page,
                                            onSwitch = suspend { listState.scrollToItem(0) })
                                }
                            ) {
                                Text(text = (page + 1).toString())
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun UserRowCard(
        user: UserEntity,
        enabled: Boolean,
        showLogin: Boolean,
        showEditControls: Boolean,
        onOpenUser: (UserEntity) -> Unit,
        viewModel: UserListViewModel,
        actionsSnackbarState: SnackbarHostState,
        coroutineScope: CoroutineScope
    ) {
        var isActionsMenuExpanded by remember { mutableStateOf(false) }
        var isDeleteConfirmDialogOpened by remember { mutableStateOf(false) }
        val fullNameString = "${user.lastName} ${user.firstName}".let {
            if (user.middleName == null) it else it + " ${user.middleName}"
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth().clickable(
                enabled = enabled,
                onClick = { if (isSelectMode) onSelect?.invoke(user) else onOpenUser(user) })
        ) {
            Row(modifier = Modifier.padding(16.dp)) {
                Column {
                    SelectionContainer {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = fullNameString,
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (showLogin) {
                                Text(
                                    text = "(${user.login})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            TooltipArea(tooltip = {
                                Card(
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                ) { Text(text = user.status.displayName, modifier = Modifier.padding(8.dp)) }
                            }) {
                                when (user.status) {
                                    UserStatus.ON_LEAVE -> Icon(
                                        imageVector = Icons.Filled.WatchLater,
                                        contentDescription = user.status.displayName,
                                        tint = Color(0xFFFFD323)
                                    )

                                    UserStatus.SICK_LEAVE -> Icon(
                                        imageVector = Icons.Filled.Sick,
                                        contentDescription = user.status.displayName,
                                        tint = Color(0xFF5C8AFF)
                                    )

                                    UserStatus.FIRED -> Icon(
                                        imageVector = Icons.Filled.Dangerous,
                                        contentDescription = user.status.displayName,
                                        tint = Color(0xFFF85467)
                                    )

                                    else -> Unit
                                }
                            }
                        }
                    }
                    Text(
                        text = user.roleEntity.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Box(modifier = Modifier.weight(1f))
                Text(text = "Работает с ${getDateMillisAsString(user.hireDateMillis)}")
                if (showEditControls) {
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        IconButton(enabled = enabled, onClick = { isActionsMenuExpanded = !isActionsMenuExpanded }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Действия")
                        }
                        DropdownMenu(
                            expanded = isActionsMenuExpanded,
                            onDismissRequest = { isActionsMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Изменить", color = MaterialTheme.colorScheme.onSurface) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        contentDescription = "Изменить"
                                    )
                                },
                                enabled = enabled,
                                onClick = { onOpenUser(user) }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        tint = MaterialTheme.colorScheme.error,
                                        contentDescription = "Удалить"
                                    )
                                },
                                enabled = enabled,
                                onClick = { isDeleteConfirmDialogOpened = true }
                            )
                        }
                    }
                }
            }
        }
        if (isDeleteConfirmDialogOpened) {
            SimplerAlertDialog(
                onConfirm = {
                    viewModel.deleteUser(
                        user.id,
                        onSuccess = {
                            coroutineScope.launch {
                                actionsSnackbarState.showSnackbar(message = "Пользователь ${fullNameString} (${user.login}) был успешно удалён")
                            }
                        },
                        onError = { errorText ->
                            coroutineScope.launch {
                                actionsSnackbarState.showSnackbar(message = "Ошибка: ${errorText}")
                            }
                        })
                    isDeleteConfirmDialogOpened = false
                },
                onDismiss = { isDeleteConfirmDialogOpened = false },
                icon = Icons.Default.Delete,
                titleText = "Удаление пользователя",
                text = "Вы уверены, что хотите удалить пользователя ${fullNameString} (${user.login}) из системы? Это действие необратимо!",
                confirmButtonText = "Удалить"
            )
        }
    }
}