@file:OptIn(ExperimentalMaterial3Api::class)

package ui.userProfile

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.UserEntity
import entity.UserStatus
import kotlinx.coroutines.launch
import ui.component.BigErrorMessage
import ui.component.DatePickerModal
import ui.component.OutlinedGroupBox
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.utils.MvvmScreen
import utils.getDateMillisAsString

class UserProfileScreen(private val user: UserEntity? = null) : Screen {
    private val viewModel = UserProfileViewModel(user = user)

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            UserProfileScreenContent(
                viewModel = viewModel,
                uiState = uiState,
                navigator = navigator
            )
        }
    }

    @Composable
    fun UserProfileScreenContent(viewModel: UserProfileViewModel, uiState: UserProfileUiState, navigator: Navigator?) {
        var isUnsavedChangesDialogOpened by remember { mutableStateOf(false) }
        var isDeleteConfirmDialogOpened by remember { mutableStateOf(false) }
        val hireDateInteractionSource = remember { MutableInteractionSource() }
        val isHireDatePressed by hireDateInteractionSource.collectIsPressedAsState()
        val snackbarState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()

        val isLoading =
            uiState.state == GeneralScreenState.LOADING || uiState.state == GeneralScreenState.SILENT_LOADING
        val isUserSelf = uiState.user != null && uiState.user.id == uiState.loggedInUser.id
        val isHigherAdmin =
            !isUserSelf && uiState.user != null && uiState.user.roleEntity.adminLevel >= uiState.loggedInUser.roleEntity.adminLevel
        val isReadOnly = !uiState.loggedInUser.roleEntity.isAdmin || isHigherAdmin
        val isEditMode = uiState.user != null
        val canEditRole = !isReadOnly && !isUserSelf
        LaunchedEffect(isHireDatePressed, isReadOnly) {
            if (isHireDatePressed && !isReadOnly)
                viewModel.onIsHireDatePickerOpenedChanged(true)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.state == GeneralScreenState.LOADING -> {
                    CircularProgressIndicator(
                        strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f,
                        modifier = Modifier.size(96.dp)
                    )
                }

                uiState.state == GeneralScreenState.ERROR -> {
                    BigErrorMessage(
                        errorMessage = uiState.errorMessage ?: "Не удалось открыть пользователя.",
                        onRetry = { viewModel.refreshUser() }
                    )
                }

                uiState.state == GeneralScreenState.SILENT_LOADING || uiState.state == GeneralScreenState.LOADED -> {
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
                                    imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                    contentDescription = "Вернуться"
                                )
                            }

                            OutlinedTextField(
                                value = uiState.lastNameText,
                                label = { Text("Фамилия") },
                                readOnly = isReadOnly,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                enabled = !isLoading,
                                onValueChange = viewModel::onLastNameChanged,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = uiState.firstNameText,
                                label = { Text("Имя") },
                                readOnly = isReadOnly,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                enabled = !isLoading,
                                onValueChange = viewModel::onFirstNameChanged,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = uiState.middleNameText,
                                label = { Text("Отчество") },
                                readOnly = isReadOnly,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                enabled = !isLoading,
                                onValueChange = viewModel::onMiddleNameChanged,
                                modifier = Modifier.weight(1f)
                            )

                            if (!isReadOnly) {
                                Button(
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    enabled = !isLoading && uiState.hasUnsavedChanges,
                                    onClick = {
                                        snackbarState.currentSnackbarData?.dismiss()
                                        if (isEditMode) {
                                            viewModel.updateUser(onSuccess = {
                                                coroutineScope.launch {
                                                    snackbarState.showSnackbar(
                                                        message = "Пользователь был успешно изменён",
                                                        duration = SnackbarDuration.Short
                                                    )
                                                }
                                            }, onError = { error ->
                                                coroutineScope.launch {
                                                    snackbarState.showSnackbar(
                                                        message = error,
                                                        duration = SnackbarDuration.Long
                                                    )
                                                }
                                            })
                                        } else {
                                            viewModel.createUser(onSuccess = {
                                                coroutineScope.launch {
                                                    snackbarState.showSnackbar(
                                                        message = "Пользователь был успешно создан",
                                                        duration = SnackbarDuration.Short
                                                    )
                                                }
                                            }, onError = { error ->
                                                coroutineScope.launch {
                                                    snackbarState.showSnackbar(
                                                        message = error,
                                                        duration = SnackbarDuration.Long
                                                    )
                                                }
                                            })
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .height(56.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isEditMode) Icons.Default.Edit else Icons.Default.Add,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isEditMode) "Применить" else "Создать")
                                }
                                if (uiState.userId != null) {
                                    IconButton(
                                        modifier = Modifier.padding(top = 8.dp),
                                        enabled = !isLoading,
                                        onClick = { isDeleteConfirmDialogOpened = true }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Удалить",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.widthIn(max = 1024.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                if (!isHigherAdmin) {
                                    OutlinedTextField(
                                        value = uiState.loginText,
                                        label = { Text("Логин") },
                                        readOnly = isReadOnly,
                                        singleLine = true,
                                        enabled = !isLoading,
                                        onValueChange = viewModel::onLoginChanged,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = uiState.passwordText,
                                        label = { Text("Пароль") },
                                        visualTransformation = if (!uiState.isPasswordShowed) PasswordVisualTransformation() else VisualTransformation.None,
                                        trailingIcon = { if (!isReadOnly) {
                                            IconToggleButton(
                                                checked = uiState.isPasswordShowed,
                                                onCheckedChange = viewModel::onIsPasswordShowedChanged
                                            ) {
                                                Icon(
                                                    imageVector = if (uiState.isPasswordShowed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "Показать/скрыть пароль"
                                                )
                                            }
                                        } },
                                        readOnly = isReadOnly,
                                        singleLine = true,
                                        enabled = !isLoading,
                                        onValueChange = viewModel::onPasswordChanged,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                                OutlinedTextField(
                                    value = if (uiState.hireDateMillis != null) getDateMillisAsString(uiState.hireDateMillis) else "",
                                    label = { Text("Дата найма") },
                                    trailingIcon = {
                                        if (!isReadOnly) {
                                            IconButton(
                                                onClick = { viewModel.onIsHireDatePickerOpenedChanged(true) },
                                                enabled = !isLoading
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = "Календарь"
                                                )
                                            }
                                        }
                                    },
                                    readOnly = true,
                                    singleLine = true,
                                    enabled = !isLoading,
                                    onValueChange = {},
                                    interactionSource = hireDateInteractionSource,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ExposedDropdownMenuBox(
                                    expanded = uiState.isRolesDropdownExpanded && canEditRole,
                                    onExpandedChange = viewModel::onIsRolesDropdownExpandedChanged,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = uiState.selectedRole?.name ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            if (canEditRole) ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = uiState.isRolesDropdownExpanded
                                            ) else if (!isReadOnly)
                                                Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                                        },
                                        label = { Text(text = "Должность") },
                                        enabled = !isLoading,
                                        modifier = Modifier.menuAnchor().fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = uiState.isRolesDropdownExpanded && canEditRole,
                                        onDismissRequest = { viewModel.onIsRolesDropdownExpandedChanged(false) }
                                    ) {
                                        uiState.availableRoles?.forEach {
                                            DropdownMenuItem(
                                                text = { Text(text = it.name) },
                                                enabled = !isLoading && !isReadOnly && it.adminLevel < uiState.loggedInUser.roleEntity.adminLevel,
                                                onClick = {
                                                    viewModel.onRoleChanged(it)
                                                    viewModel.onIsRolesDropdownExpandedChanged(false)
                                                })
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                OutlinedGroupBox(
                                    title = "Статус",
                                    enabled = !isLoading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        UserStatus.entries.forEach { status ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.selectable(
                                                    selected = uiState.selectedStatus == status,
                                                    enabled = !isLoading && !isReadOnly,
                                                    onClick = { viewModel.onStatusChanged(status) },
                                                    role = Role.RadioButton
                                                ).height(32.dp)
                                            ) {
                                                RadioButton(
                                                    selected = uiState.selectedStatus == status,
                                                    enabled = !isLoading && !isReadOnly,
                                                    onClick = null
                                                )
                                                Text(
                                                    text = status.displayName,
                                                    modifier = Modifier.weight(1f).alpha(if (!isLoading) 1f else 0.5f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SnackbarHost(
                        hostState = snackbarState,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp),
                        snackbar = { data ->
                            Snackbar(snackbarData = data)
                        }
                    )
                }
            }
        }

        if (uiState.isHireDatePickerOpened) {
            DatePickerModal(
                selectedDate = uiState.hireDateMillis,
                onDateSelected = viewModel::onHireDateChanged,
                onDismiss = { viewModel.onIsHireDatePickerOpenedChanged(false) })
        }
        if (isUnsavedChangesDialogOpened) {
            SimplerAlertDialog(
                onConfirm = {
                    navigator?.pop()
                    isUnsavedChangesDialogOpened = false
                },
                onDismiss = { isUnsavedChangesDialogOpened = false },
                icon = Icons.AutoMirrored.Default.ArrowBack,
                titleText = "Вернуться",
                text = "У вас есть несохранённые изменения! Вы уверены, что хотите выйти?",
                confirmButtonText = "Выйти"
            )
        }
        if (isDeleteConfirmDialogOpened) {
            SimplerAlertDialog(
                onConfirm = {
                    viewModel.deleteUser(
                        uiState.userId ?: -1,
                        onSuccess = {
                            coroutineScope.launch {
                                snackbarState.showSnackbar(message = "Пользователь был успешно удалён")
                            }
                            navigator?.pop()
                        },
                        onError = { errorText ->
                            coroutineScope.launch {
                                snackbarState.showSnackbar(message = errorText)
                            }
                        })
                    isDeleteConfirmDialogOpened = false
                },
                onDismiss = { isDeleteConfirmDialogOpened = false },
                icon = Icons.Default.Delete,
                titleText = "Удаление пользователя",
                text = "Вы уверены, что хотите удалить пользователя из системы? Это действие необратимо!",
                confirmButtonText = "Удалить"
            )
        }
    }
}