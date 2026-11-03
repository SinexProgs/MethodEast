package ui.userProfile

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import data.entity.UserEntity
import ui.component.BigErrorMessage
import ui.component.DatePickerModal
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.utils.MvvmScreen
import ui.utils.getDateMillisAsString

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
        var showHireDatePicker by remember { mutableStateOf(false) }
        val hireDateInteractionSource = remember { MutableInteractionSource() }
        val isHireDatePressed by hireDateInteractionSource.collectIsPressedAsState()
        LaunchedEffect(isHireDatePressed) {
            if (isHireDatePressed)
                showHireDatePicker = true
        }
        val isHigherAdmin =
            uiState.user != null && uiState.user.id != uiState.loggedInUser.id && uiState.user.roleEntity.adminLevel >= uiState.loggedInUser.roleEntity.adminLevel
        var isReadOnly =
            uiState.state == GeneralScreenState.LOADING || uiState.state == GeneralScreenState.SILENT_LOADING
                    || !uiState.loggedInUser.roleEntity.isAdmin || isHigherAdmin
        var isEditMode = uiState.user != null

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
                            IconButton(onClick = {
                                if (uiState.hasUnsavedChanges) {
                                    isUnsavedChangesDialogOpened = true
                                } else {
                                    navigator?.pop()
                                }
                            }) {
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
                                onValueChange = viewModel::onLastNameChanged,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = uiState.firstNameText,
                                label = { Text("Имя") },
                                readOnly = isReadOnly,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                onValueChange = viewModel::onFirstNameChanged,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = uiState.middleNameText,
                                label = { Text("Отчество") },
                                readOnly = isReadOnly,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                onValueChange = viewModel::onMiddleNameChanged,
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                onClick = {},
                                modifier = Modifier.height(56.dp).align(Alignment.Bottom)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isEditMode) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Применить"
                                        )
                                        Text("Применить")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Добавить"
                                        )
                                        Text("Добавить")
                                    }
                                }
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)
                    ) {
                        Row() {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                if (!isHigherAdmin) {
                                    OutlinedTextField(
                                        value = uiState.loginText,
                                        label = { Text("Логин") },
                                        readOnly = isReadOnly,
                                        singleLine = true,
                                        onValueChange = viewModel::onLoginChanged
                                    )
                                    OutlinedTextField(
                                        value = uiState.passwordText,
                                        label = { Text("Пароль") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        readOnly = isReadOnly,
                                        singleLine = true,
                                        onValueChange = viewModel::onPasswordChanged
                                    )
                                }
                                OutlinedTextField(
                                    value = if (uiState.hireDateMillis != null) getDateMillisAsString(uiState.hireDateMillis) else "...",
                                    label = { Text("Дата найма") },
                                    trailingIcon = {
                                        Icon(imageVector = Icons.Default.DateRange, contentDescription = "Календарь")
                                    },
                                    readOnly = isReadOnly,
                                    singleLine = true,
                                    onValueChange = {},
                                    interactionSource = hireDateInteractionSource
                                )
                                OutlinedTextField(
                                    value = uiState.passwordText,
                                    label = { Text("Пароль") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    readOnly = isReadOnly,
                                    singleLine = true,
                                    onValueChange = viewModel::onPasswordChanged
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {

                            }
                        }
                    }
                }
            }
        }

        if (showHireDatePicker) {
            DatePickerModal(
                selectedDate = uiState.hireDateMillis,
                onDateSelected = viewModel::onHireDateChanged,
                onDismiss = { showHireDatePicker = false })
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
    }
}