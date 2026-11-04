@file:OptIn(ExperimentalMaterial3Api::class)

package ui.projectStage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.entity.ProjectStageEntity
import domain.ProjectStagesRepository
import entity.StageStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.ServiceLocator
import ui.component.DatePickerModal
import ui.component.SimplerAlertDialog
import utils.getDateMillisAsString
import utils.localDateToMillis
import utils.millisToLocalDate
import java.time.LocalDate

class ProjectStageScreen(
    private val stage: ProjectStageEntity? = null,
    private val projectId: Int,
    private val onStageSaved: (() -> Unit)? = null
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val stagesRepository: ProjectStagesRepository = remember { ServiceLocator.get() }

        var name by remember { mutableStateOf(stage?.name ?: "") }
        var taskDescription by remember { mutableStateOf(stage?.taskDescription ?: "") }
        var plannedStartDate by remember { mutableStateOf(stage?.plannedStartDate ?: LocalDate.now()) }
        var plannedEndDate by remember { mutableStateOf(stage?.plannedEndDate ?: LocalDate.now().plusWeeks(1)) }
        var actualStartDate by remember { mutableStateOf(stage?.actualStartDate) }
        var actualEndDate by remember { mutableStateOf(stage?.actualEndDate) }
        var status by remember { mutableStateOf(stage?.status ?: StageStatus.SCHEDULED) }

        var isPlannedStartDatePickerOpen by remember { mutableStateOf(false) }
        var isPlannedEndDatePickerOpen by remember { mutableStateOf(false) }
        var isActualStartDatePickerOpen by remember { mutableStateOf(false) }
        var isActualEndDatePickerOpen by remember { mutableStateOf(false) }
        var isStatusDropdownExpanded by remember { mutableStateOf(false) }
        var isDeleteDialogOpen by remember { mutableStateOf(false) }
        var isSaving by remember { mutableStateOf(false) }

        val isEditMode = remember(stage) { stage != null }
        val isSaveEnabled = remember(name, isSaving) { name.trim().isNotEmpty() && !isSaving }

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
                        IconButton(onClick = { navigator?.pop() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад"
                            )
                        }

                        Text(
                            text = if (isEditMode) "Редактирование этапа" else "Новый этап",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            enabled = isSaveEnabled,
                            onClick = {
                                isSaving = true
                                coroutineScope.launch(Dispatchers.IO) {
                                    val trimmedName = name.trim()
                                    val desc = taskDescription.trim().ifBlank { null }
                                    if (isEditMode) {
                                        val res = stagesRepository.updateStage(
                                            id = stage!!.id,
                                            name = trimmedName,
                                            taskDescription = desc,
                                            plannedStartDate = plannedStartDate,
                                            plannedEndDate = plannedEndDate,
                                            actualStartDate = actualStartDate,
                                            actualEndDate = actualEndDate,
                                            status = status
                                        )
                                        withContext(Dispatchers.Main) {
                                            isSaving = false
                                            if (res.isSuccess) {
                                                onStageSaved?.invoke()
                                                navigator?.pop()
                                            } else {
                                                snackbarHostState.showSnackbar("Ошибка при сохранении этапа")
                                            }
                                        }
                                    } else {
                                        val res = stagesRepository.insertStage(
                                            projectId = projectId,
                                            name = trimmedName,
                                            taskDescription = desc,
                                            plannedStartDate = plannedStartDate,
                                            plannedEndDate = plannedEndDate,
                                            actualStartDate = actualStartDate,
                                            actualEndDate = actualEndDate,
                                            status = status
                                        )
                                        withContext(Dispatchers.Main) {
                                            isSaving = false
                                            if (res.isSuccess) {
                                                onStageSaved?.invoke()
                                                navigator?.pop()
                                            } else {
                                                snackbarHostState.showSnackbar("Ошибка при создании этапа")
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.height(56.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditMode) Icons.Default.Edit else Icons.Default.Add,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isEditMode) "Применить" else "Создать")
                        }

                        if (isEditMode) {
                            IconButton(onClick = { isDeleteDialogOpen = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Удалить этап",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название этапа") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = taskDescription,
                        onValueChange = { taskDescription = it },
                        label = { Text("Описание задачи") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ExposedDropdownMenuBox(
                        expanded = isStatusDropdownExpanded,
                        onExpandedChange = { isStatusDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = status.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Статус этапа") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isStatusDropdownExpanded)
                            },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = isStatusDropdownExpanded,
                            onDismissRequest = { isStatusDropdownExpanded = false }
                        ) {
                            StageStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.displayName) },
                                    onClick = {
                                        status = st
                                        isStatusDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val plannedStartStr = remember(plannedStartDate) {
                            getDateMillisAsString(localDateToMillis(plannedStartDate))
                        }
                        OutlinedTextField(
                            value = plannedStartStr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Плановое начало") },
                            trailingIcon = {
                                IconButton(onClick = { isPlannedStartDatePickerOpen = true }) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val plannedEndStr = remember(plannedEndDate) {
                            getDateMillisAsString(localDateToMillis(plannedEndDate))
                        }
                        OutlinedTextField(
                            value = plannedEndStr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Плановое окончание") },
                            trailingIcon = {
                                IconButton(onClick = { isPlannedEndDatePickerOpen = true }) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val actualStartStr = remember(actualStartDate) {
                            actualStartDate?.let { getDateMillisAsString(localDateToMillis(it)) } ?: "Не указана"
                        }
                        OutlinedTextField(
                            value = actualStartStr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Фактическое начало") },
                            trailingIcon = {
                                IconButton(onClick = { isActualStartDatePickerOpen = true }) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val actualEndStr = remember(actualEndDate) {
                            actualEndDate?.let { getDateMillisAsString(localDateToMillis(it)) } ?: "Не указана"
                        }
                        OutlinedTextField(
                            value = actualEndStr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Фактическое окончание") },
                            trailingIcon = {
                                IconButton(onClick = { isActualEndDatePickerOpen = true }) {
                                    Icon(Icons.Default.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )

            if (isPlannedStartDatePickerOpen) {
                DatePickerModal(
                    selectedDate = localDateToMillis(plannedStartDate),
                    onDateSelected = { it?.let { millis -> plannedStartDate = millisToLocalDate(millis) } },
                    onDismiss = { isPlannedStartDatePickerOpen = false }
                )
            }
            if (isPlannedEndDatePickerOpen) {
                DatePickerModal(
                    selectedDate = localDateToMillis(plannedEndDate),
                    onDateSelected = { it?.let { millis -> plannedEndDate = millisToLocalDate(millis) } },
                    onDismiss = { isPlannedEndDatePickerOpen = false }
                )
            }
            if (isActualStartDatePickerOpen) {
                DatePickerModal(
                    selectedDate = actualStartDate?.let { localDateToMillis(it) } ?: localDateToMillis(LocalDate.now()),
                    onDateSelected = { it?.let { millis -> actualStartDate = millisToLocalDate(millis) } },
                    onDismiss = { isActualStartDatePickerOpen = false }
                )
            }
            if (isActualEndDatePickerOpen) {
                DatePickerModal(
                    selectedDate = actualEndDate?.let { localDateToMillis(it) } ?: localDateToMillis(LocalDate.now()),
                    onDateSelected = { it?.let { millis -> actualEndDate = millisToLocalDate(millis) } },
                    onDismiss = { isActualEndDatePickerOpen = false }
                )
            }

            if (isDeleteDialogOpen && stage != null) {
                SimplerAlertDialog(
                    onConfirm = {
                        isDeleteDialogOpen = false
                        coroutineScope.launch(Dispatchers.IO) {
                            val res = stagesRepository.deleteStage(stage.id)
                            withContext(Dispatchers.Main) {
                                if (res.isSuccess) {
                                    onStageSaved?.invoke()
                                    navigator?.pop()
                                } else {
                                    snackbarHostState.showSnackbar("Ошибка при удалении этапа")
                                }
                            }
                        }
                    },
                    onDismiss = { isDeleteDialogOpen = false },
                    icon = Icons.Default.Delete,
                    titleText = "Удаление этапа",
                    text = "Вы уверены, что хотите удалить этап «${stage.name}»?",
                    confirmButtonText = "Удалить",
                    dismissButtonText = "Отмена"
                )
            }
        }
    }
}
