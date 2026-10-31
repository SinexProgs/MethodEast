@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package ui.userList

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sick
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.entity.UserEntity
import entity.UserListSortType
import entity.UserStatus
import ui.component.BigErrorMessage
import ui.utils.MvvmScreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault())

class UserListScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            factory = { UserListViewModel() }
        ) { viewModel, uiState ->
            UserListScreenContent(
                viewModel = viewModel,
                uiState = uiState
            )
        }
    }

    @Composable
    private fun UserListScreenContent(
        viewModel: UserListViewModel,
        uiState: UserListUiState
    ) {
        val listState = rememberLazyListState()
        val isLoading = uiState.state == UserListState.LOADING || uiState.state == UserListState.SILENT_LOADING
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                        label = { Text("Поиск") }
                    )
                    ExposedDropdownMenuBox(
                        expanded = uiState.sortMenuExpanded,
                        onExpandedChange = viewModel::onSortMenuExpandedChanged
                    ) {
                        OutlinedTextField(
                            value = uiState.sortType.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.sortMenuExpanded) },
                            label = { Text(text = "Сортировать по") },
                            enabled = !isLoading,
                            modifier = Modifier.menuAnchor().width(160.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = uiState.sortMenuExpanded,
                            onDismissRequest = { viewModel.onSortMenuExpandedChanged(false) }
                        ) {
                            UserListSortType.entries.forEach {
                                DropdownMenuItem(
                                    text = { Text(text = it.displayName) },
                                    enabled = !isLoading,
                                    onClick = { viewModel.onSortTypeChanged(it) })
                            }
                        }
                    }
                    Column {
                        for (status in UserStatus.entries)
                            Button(onClick = { viewModel.testChangeUserStatus(status) }) { Text(status.toString()) }
                    }
                    IconButton(
                        onClick = {
                            viewModel.search(
                                loadSilently = true,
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.state == UserListState.LOADING || (uiState.totalUserCount == 0L && uiState.state == UserListState.SILENT_LOADING) -> {
                        CircularProgressIndicator(
                            strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f,
                            modifier = Modifier.size(96.dp)
                        )
                    }

                    uiState.state == UserListState.ERROR -> {
                        BigErrorMessage(
                            errorMessage = uiState.errorMessage ?: "Не удалось выполнить поиск.",
                            onRetry = { viewModel.search(onSearchEnd = suspend { listState.scrollToItem(0) }) }
                        )
                    }

                    uiState.totalUserCount == 0L && uiState.state == UserListState.BROWSING -> {
                        Text(text = "Ничего не найдено по запросу.", style = MaterialTheme.typography.headlineLarge)
                    }

                    uiState.totalUserCount > 0L && (uiState.state == UserListState.BROWSING || uiState.state == UserListState.SILENT_LOADING) -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = 16.dp),
                            state = listState,
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.users, key = { it.id }) { user ->
                                UserRowCard(
                                    user = user,
                                    enabled = isLoading,
                                    showEditControls = uiState.adminControls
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
            }
        }
    }

    @Composable
    fun UserRowCard(user: UserEntity, enabled: Boolean, showEditControls: Boolean) {
        var actionsMenuExpanded by remember { mutableStateOf(false) }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SelectionContainer {
                Row(modifier = Modifier.padding(16.dp)) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${user.lastName} ${user.firstName}".let {
                                    if (user.middleName == null) it else it + " ${user.middleName}"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                            TooltipArea(tooltip = {
                                Card(
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                ) { Text(text = user.status.displayName, modifier = Modifier.padding(8.dp)) }
                            }) {
                                Box {
                                    when (user.status) {
                                        UserStatus.ON_LEAVE -> Icon(
                                            imageVector = Icons.Filled.WatchLater,
                                            contentDescription = user.status.displayName,
                                            tint = Color(0xFFFFDA03)
                                        )

                                        UserStatus.SICK_LEAVE -> Icon(
                                            imageVector = Icons.Filled.Sick,
                                            contentDescription = user.status.displayName,
                                            tint = Color(0xFF5F6FF5)
                                        )

                                        UserStatus.FIRED -> Icon(
                                            imageVector = Icons.Filled.Dangerous,
                                            contentDescription = user.status.displayName,
                                            tint = Color(0xFFCD5C5C)
                                        )

                                        else -> Unit
                                    }
                                    BasicText(
                                        text = user.status.displayName,
                                        style = TextStyle(color = Color.Transparent, fontSize = 0.sp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = user.roleEntity.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Box(modifier = Modifier.weight(1f))
                    Text(text = "Работает с ${dateFormatter.format(Instant.ofEpochMilli(user.hireDateMillis))}")
                    VerticalDivider()
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        IconButton(onClick = { actionsMenuExpanded = !actionsMenuExpanded }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Действия")
                        }
                        DropdownMenu(
                            expanded = actionsMenuExpanded,
                            onDismissRequest = { actionsMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Option 1") },
                                onClick = { /* Do something... */ }
                            )
                            DropdownMenuItem(
                                text = { Text("Option 2") },
                                onClick = { /* Do something... */ }
                            )
                        }
                    }
                }
            }
        }
    }
}