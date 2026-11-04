@file:OptIn(ExperimentalMaterial3Api::class)

package ui.projectStage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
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
import data.entity.ProjectStageEntity
import data.entity.RoleEntity
import data.entity.StageAttachmentEntity
import data.entity.UserEntity
import entity.StageStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.app.LightColors
import ui.component.BigErrorMessage
import ui.component.DatePickerModal
import ui.component.SimplerAlertDialog
import ui.entity.GeneralScreenState
import ui.userList.UserListScreen
import ui.utils.MvvmScreen
import utils.getDateMillisAsString
import utils.localDateToMillis
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDate

class ProjectStageScreen(
    private val stage: ProjectStageEntity? = null,
    private val projectId: Int,
    private val isProjectArchived: Boolean = false,
    private val onStageSaved: (() -> Unit)? = null
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            factory = { ProjectStageViewModel(initialStage = stage, projectId = projectId, isProjectArchived = isProjectArchived) }
        ) { viewModel, uiState ->
            ProjectStageScreenContent(
                uiState = uiState,
                navigator = navigator,
                snackbarHostState = snackbarHostState,
                onRefresh = viewModel::loadData,
                onNameChanged = viewModel::onNameChanged,
                onTaskDescriptionChanged = viewModel::onTaskDescriptionChanged,
                onStatusChanged = viewModel::onStatusChanged,
                onPlannedStartDateChanged = viewModel::onPlannedStartDateChanged,
                onPlannedEndDateChanged = viewModel::onPlannedEndDateChanged,
                onIsPlannedStartDatePickerOpenChanged = viewModel::onIsPlannedStartDatePickerOpenChanged,
                onIsPlannedEndDatePickerOpenChanged = viewModel::onIsPlannedEndDatePickerOpenChanged,
                onSaveStage = {
                    viewModel.saveStage(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                            onStageSaved?.invoke()
                        },
                        onError = { err ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(err)
                            }
                        }
                    )
                },
                onDeleteStage = {
                    viewModel.deleteStage(
                        onSuccess = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                            onStageSaved?.invoke()
                            navigator?.pop()
                        },
                        onError = { err ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(err)
                            }
                        }
                    )
                },
                onOpenDeleteDialog = viewModel::openDeleteDialog,
                onDismissDeleteDialog = viewModel::closeDeleteDialog,
                onAddMember = { user ->
                    viewModel.addMember(
                        user = user,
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
                onRemoveMember = { user ->
                    viewModel.removeMember(
                        user = user,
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
                onAddAttachment = { file, displayName ->
                    viewModel.addAttachment(
                        file = file,
                        displayName = displayName,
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
                onOpenDeleteAttachmentDialog = viewModel::openDeleteAttachmentDialog,
                onDismissDeleteAttachmentDialog = viewModel::closeDeleteAttachmentDialog,
                onConfirmDeleteAttachment = {
                    viewModel.deleteAttachment(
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
                onDownloadAttachment = { attachment, targetFile ->
                    viewModel.downloadAttachment(
                        attachment = attachment,
                        targetFile = targetFile,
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
                }
            )
        }
    }
}

@Composable
fun ProjectStageScreenContent(
    uiState: ProjectStageUiState,
    navigator: Navigator? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onNameChanged: (String) -> Unit = {},
    onTaskDescriptionChanged: (String) -> Unit = {},
    onStatusChanged: (StageStatus) -> Unit = {},
    onPlannedStartDateChanged: (Long?) -> Unit = {},
    onPlannedEndDateChanged: (Long?) -> Unit = {},
    onIsPlannedStartDatePickerOpenChanged: (Boolean) -> Unit = {},
    onIsPlannedEndDatePickerOpenChanged: (Boolean) -> Unit = {},
    onSaveStage: () -> Unit = {},
    onDeleteStage: () -> Unit = {},
    onOpenDeleteDialog: () -> Unit = {},
    onDismissDeleteDialog: () -> Unit = {},
    onAddMember: (UserEntity) -> Unit = {},
    onRemoveMember: (UserEntity) -> Unit = {},
    onAddAttachment: (File, String) -> Unit = { _, _ -> },
    onOpenDeleteAttachmentDialog: (StageAttachmentEntity) -> Unit = {},
    onDismissDeleteAttachmentDialog: () -> Unit = {},
    onConfirmDeleteAttachment: () -> Unit = {},
    onDownloadAttachment: (StageAttachmentEntity, File) -> Unit = { _, _ -> }
) {
    val coroutineScope = rememberCoroutineScope()
    var isUnsavedChangesDialogOpened by remember { mutableStateOf(false) }
    var selectedFileForUpload by remember { mutableStateOf<File?>(null) }
    var attachmentCustomName by remember { mutableStateOf("") }
    var isAttachmentNameDialogOpen by remember { mutableStateOf(false) }

    val onDownloadClick: (StageAttachmentEntity) -> Unit = remember(onDownloadAttachment, coroutineScope) {
        { attachment ->
            coroutineScope.launch(Dispatchers.IO) {
                val saveDialog = FileDialog(null as Frame?, "Сохранить документ", FileDialog.SAVE)
                saveDialog.file = attachment.fileName
                saveDialog.isVisible = true
                val dir = saveDialog.directory
                val file = saveDialog.file
                if (dir != null && file != null) {
                    onDownloadAttachment(attachment, File(dir, file))
                }
            }
        }
    }

    val plannedStartDateStr = remember(uiState.plannedStartDate) {
        getDateMillisAsString(localDateToMillis(uiState.plannedStartDate))
    }
    val plannedEndDateStr = remember(uiState.plannedEndDate) {
        getDateMillisAsString(localDateToMillis(uiState.plannedEndDate))
    }
    val actualStartDateStr = remember(uiState.actualStartDate) {
        uiState.actualStartDate?.let { getDateMillisAsString(localDateToMillis(it)) } ?: "Не указана"
    }
    val actualEndDateStr = remember(uiState.actualEndDate) {
        uiState.actualEndDate?.let { getDateMillisAsString(localDateToMillis(it)) } ?: "Не указана"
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
                    IconButton(onClick = {
                        if (uiState.hasUnsavedChanges) {
                            isUnsavedChangesDialogOpened = true
                        } else {
                            navigator?.pop()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }

                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = onNameChanged,
                        label = { Text("Название этапа") },
                        singleLine = true,
                        readOnly = uiState.isReadOnly,
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        enabled = uiState.canSave,
                        onClick = onSaveStage,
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

                    if (uiState.isEditMode && uiState.canEditStage) {
                        IconButton(
                            modifier = Modifier.padding(top = 8.dp),
                            onClick = onOpenDeleteDialog
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить этап",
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
                            errorMessage = uiState.errorMessage ?: "Не удалось загрузить данные этапа",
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
                                    value = uiState.taskDescription,
                                    onValueChange = onTaskDescriptionChanged,
                                    label = { Text("Описание задач") },
                                    readOnly = uiState.isReadOnly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp, max = 160.dp),
                                    minLines = 4,
                                    maxLines = 6
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    OutlinedTextField(
                                        value = plannedStartDateStr,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Дата начала") },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { onIsPlannedStartDatePickerOpenChanged(true) },
                                                enabled = !uiState.isReadOnly
                                            ) {
                                                Icon(Icons.Default.DateRange, contentDescription = null)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    OutlinedTextField(
                                        value = plannedEndDateStr,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Дата окончания") },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { onIsPlannedEndDatePickerOpenChanged(true) },
                                                enabled = !uiState.isReadOnly
                                            ) {
                                                Icon(Icons.Default.DateRange, contentDescription = null)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Прикреплённые документы",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (uiState.canAddAttachments) {
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    val dialog = FileDialog(null as Frame?, "Выберите файл для прикрепления", FileDialog.LOAD)
                                                    dialog.isVisible = true
                                                    val dir = dialog.directory
                                                    val file = dialog.file
                                                    if (dir != null && file != null) {
                                                        val chosenFile = File(dir, file)
                                                        withContext(Dispatchers.Main) {
                                                            selectedFileForUpload = chosenFile
                                                            attachmentCustomName = chosenFile.name
                                                            isAttachmentNameDialogOpen = true
                                                        }
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                        }
                                    }
                                }

                                if (uiState.attachments.isEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        Text(
                                            text = if (!uiState.isEditMode) {
                                                "Сначала создайте этап, чтобы прикреплять документы"
                                            } else {
                                                "Нет прикреплённых документов"
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(
                                            items = uiState.attachments,
                                            key = { it.id }
                                        ) { attachment ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onDownloadClick(attachment) },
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
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = attachment.fileName,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = "Прикрепил(-а): ${attachment.userFullName} (${attachment.createdDateFormatted})",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.width(16.dp))

                                                    Text(
                                                        text = attachment.fileSizeFormatted,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    IconButton(onClick = { onDownloadClick(attachment) }) {
                                                        Icon(
                                                            imageVector = Icons.Default.Download,
                                                            contentDescription = "Скачать документ"
                                                        )
                                                    }

                                                    if (uiState.canDeleteAttachment(attachment)) {
                                                        IconButton(onClick = { onOpenDeleteAttachmentDialog(attachment) }) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Удалить документ",
                                                                tint = MaterialTheme.colorScheme.error
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .width(300.dp)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Статус",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            StageStatus.entries.forEach { statusOption ->
                                                val isSelected = uiState.status == statusOption
                                                val isOptionEnabled = !uiState.isReadOnly && uiState.canEditStage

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

                                        Spacer(modifier = Modifier.height(4.dp))

                                        OutlinedTextField(
                                            value = actualStartDateStr,
                                            onValueChange = {},
                                            readOnly = true,
                                            enabled = false,
                                            label = { Text("Фактическая дата начала") },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = null
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        OutlinedTextField(
                                            value = actualEndDateStr,
                                            onValueChange = {},
                                            readOnly = true,
                                            enabled = false,
                                            label = { Text("Фактическая дата окончания") },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = null
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Команда сотрудников",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )

                                            if (uiState.canManageTeam) {
                                                OutlinedButton(
                                                    onClick = {
                                                        navigator?.push(
                                                            UserListScreen(
                                                                isSelectMode = true,
                                                                onSelect = { selectedUser ->
                                                                    onAddMember(selectedUser)
                                                                    navigator.pop()
                                                                }
                                                            )
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(4.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null)
                                                }
                                            }
                                        }

                                        if (uiState.members.isEmpty()) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                            ) {
                                                Text(
                                                    text = if (!uiState.isEditMode) {
                                                        "Сначала создайте этап"
                                                    } else {
                                                        "В команде пока нет сотрудников"
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(
                                                    items = uiState.members,
                                                    key = { it.id }
                                                ) { member ->
                                                    Card(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(6.dp),
                                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                val fullName = buildString {
                                                                    append(member.lastName)
                                                                    append(" ")
                                                                    append(member.firstName)
                                                                    member.middleName?.let { append(" ").append(it) }
                                                                }
                                                                Text(
                                                                    text = fullName,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    text = member.roleEntity.name,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                                )
                                                            }

                                                            if (uiState.canManageTeam) {
                                                                IconButton(onClick = { onRemoveMember(member) }) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Удалить сотрудника",
                                                                        tint = MaterialTheme.colorScheme.error
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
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

        if (uiState.isPlannedStartDatePickerOpen) {
            DatePickerModal(
                selectedDate = localDateToMillis(uiState.plannedStartDate),
                onDateSelected = onPlannedStartDateChanged,
                onDismiss = { onIsPlannedStartDatePickerOpenChanged(false) }
            )
        }

        if (uiState.isPlannedEndDatePickerOpen) {
            DatePickerModal(
                selectedDate = localDateToMillis(uiState.plannedEndDate),
                onDateSelected = onPlannedEndDateChanged,
                onDismiss = { onIsPlannedEndDatePickerOpenChanged(false) }
            )
        }

        if (isAttachmentNameDialogOpen && selectedFileForUpload != null) {
            AlertDialog(
                onDismissRequest = { isAttachmentNameDialogOpen = false },
                title = { Text("Прикрепление документа") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Укажите название документа для отображения в системе:")
                        OutlinedTextField(
                            value = attachmentCustomName,
                            onValueChange = { attachmentCustomName = it },
                            label = { Text("Название файла") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isAttachmentNameDialogOpen = false
                            selectedFileForUpload?.let { file ->
                                onAddAttachment(file, attachmentCustomName)
                            }
                        },
                        enabled = attachmentCustomName.isNotBlank()
                    ) {
                        Text("Прикрепить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isAttachmentNameDialogOpen = false }) {
                        Text("Отмена")
                    }
                }
            )
        }

        if (uiState.attachmentToDelete != null) {
            SimplerAlertDialog(
                onConfirm = onConfirmDeleteAttachment,
                onDismiss = onDismissDeleteAttachmentDialog,
                icon = Icons.Default.Delete,
                titleText = "Удаление документа",
                text = "Вы уверены, что хотите удалить документ «${uiState.attachmentToDelete.fileName}»?",
                confirmButtonText = "Удалить",
                dismissButtonText = "Отмена"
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

        if (uiState.isDeleteDialogOpen) {
            SimplerAlertDialog(
                onConfirm = onDeleteStage,
                onDismiss = onDismissDeleteDialog,
                icon = Icons.Default.Delete,
                titleText = "Удаление этапа",
                text = "Вы уверены, что хотите удалить этап «${uiState.name}»? Это действие необратимо!",
                confirmButtonText = "Удалить",
                dismissButtonText = "Отмена"
            )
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

private val previewStage = ProjectStageEntity(
    id = 1,
    projectId = 1,
    name = "Сбор требований и аналитика",
    taskDescription = "Анализ существующих учебных планов и программ.",
    plannedStartDate = LocalDate.of(2025, 2, 1),
    plannedEndDate = LocalDate.of(2025, 3, 1),
    actualStartDate = LocalDate.of(2025, 2, 5),
    actualEndDate = null,
    status = StageStatus.IN_PROGRESS
)

private val previewAttachments = listOf(
    StageAttachmentEntity(
        id = 1,
        stageId = 1,
        fileName = "Техническое задание.docx",
        createdDate = LocalDate.of(2025, 2, 6),
        userId = 1,
        userFullName = "Иванов Иван Иванович",
        fileSizeBytes = 245760L
    ),
    StageAttachmentEntity(
        id = 2,
        stageId = 1,
        fileName = "Аналитическая записка.pdf",
        createdDate = LocalDate.of(2025, 2, 10),
        userId = 1,
        userFullName = "Иванов Иван Иванович",
        fileSizeBytes = 1048576L
    )
)

@Preview
@Composable
fun ProjectStageScreenPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            ProjectStageScreenContent(
                uiState = ProjectStageUiState(
                    loggedInUser = previewAdmin,
                    state = GeneralScreenState.LOADED,
                    stage = previewStage,
                    projectId = 1,
                    name = previewStage.name,
                    taskDescription = previewStage.taskDescription ?: "",
                    plannedStartDate = previewStage.plannedStartDate,
                    plannedEndDate = previewStage.plannedEndDate,
                    actualStartDate = previewStage.actualStartDate,
                    actualEndDate = previewStage.actualEndDate,
                    status = previewStage.status,
                    attachments = previewAttachments,
                    members = listOf(previewAdmin)
                )
            )
        }
    }
}
