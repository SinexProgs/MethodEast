@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package ui.report

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.entity.ProjectEntity
import entity.ProjectListFilterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ui.component.BigErrorMessage
import ui.component.ClickableInteractionSource
import ui.component.DatePickerModal
import ui.component.OutlinedGroupBox
import ui.entity.GeneralScreenState
import ui.projectList.ProjectListScreen
import ui.utils.MvvmScreen
import utils.ReportUtils
import utils.getDateMillisAsString
import utils.localDateToMillis
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDate

private val invalidFileNameChars = setOf('"', '<', '>', '|', ':', '*', '?', '\\', '/')

class ReportScreen(private val viewModel: ReportViewModel = ReportViewModel()) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            ReportScreenContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onRefresh = viewModel::loadData,
                onReportTypeChanged = viewModel::onReportTypeChanged,
                onPeriodChanged = viewModel::onPeriodChanged,
                onStartDateChanged = viewModel::onStartDateChanged,
                onReportTypeExpandedChanged = viewModel::onReportTypeExpandedChanged,
                onIsDatePickerOpenChanged = viewModel::onIsDatePickerOpenChanged,
                onFilterTypeChanged = viewModel::onFilterTypeChanged,
                onFilterMenuExpandedChanged = viewModel::onFilterMenuExpandedChanged,
                onProjectSelected = viewModel::onProjectSelected,
                onProjectSelectorOpen = {
                    navigator?.push(
                        ProjectListScreen(
                            isSelectMode = true,
                            onSelect = { selectedProject ->
                                viewModel.onProjectSelected(selectedProject)
                                navigator.pop()
                            }
                        )
                    )
                },
                onGenerateReport = { targetFile ->
                    viewModel.generateReport(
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
fun ReportScreenContent(
    uiState: ReportUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onReportTypeChanged: (ReportType) -> Unit = {},
    onPeriodChanged: (ReportPeriod) -> Unit = {},
    onStartDateChanged: (Long?) -> Unit = {},
    onReportTypeExpandedChanged: (Boolean) -> Unit = {},
    onIsDatePickerOpenChanged: (Boolean) -> Unit = {},
    onFilterTypeChanged: (ProjectListFilterType) -> Unit = {},
    onFilterMenuExpandedChanged: (Boolean) -> Unit = {},
    onProjectSelected: (ProjectEntity) -> Unit = {},
    onProjectSelectorOpen: () -> Unit = {},
    onGenerateReport: (File) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()

    val startDateStr = remember(uiState.startDate) {
        getDateMillisAsString(localDateToMillis(uiState.startDate))
    }
    val projectNameStr = remember(uiState.selectedProject) {
        uiState.selectedProject?.name ?: ""
    }

    val projectInteractionSource = ClickableInteractionSource(
        enabled = true,
        onClick = { onProjectSelectorOpen() })
    val startDateInteractionSource = ClickableInteractionSource(
        enabled = true,
        onClick = { onIsDatePickerOpenChanged(true) })

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.state == GeneralScreenState.LOADING -> {
                    CircularProgressIndicator(
                        strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 1.5f,
                        modifier = Modifier.size(64.dp)
                    )
                }

                uiState.state == GeneralScreenState.ERROR -> {
                    BigErrorMessage(
                        errorMessage = uiState.errorMessage ?: "Не удалось загрузить данные для отчёта",
                        onRetry = onRefresh
                    )
                }

                !uiState.canMakeReports -> {
                    BigErrorMessage(
                        errorMessage = "Доступ ограничен. Только пользователи с правом формирования отчётов могут просматривать этот экран.",
                        onRetry = onRefresh
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .width(640.dp)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = uiState.isReportTypeExpanded,
                            onExpandedChange = onReportTypeExpandedChanged,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = uiState.reportType.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Тип отчёта") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.isReportTypeExpanded)
                                },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = uiState.isReportTypeExpanded,
                                onDismissRequest = { onReportTypeExpandedChanged(false) }
                            ) {
                                ReportType.entries.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type.displayName) },
                                        onClick = {
                                            onReportTypeChanged(type)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        if (uiState.reportType == ReportType.STAGES || uiState.reportType == ReportType.ATTACHMENTS) {
                            OutlinedTextField(
                                value = projectNameStr,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Проект") },
                                trailingIcon = {
                                    IconButton(onClick = onProjectSelectorOpen) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Default.Assignment,
                                            contentDescription = "Выбрать проект"
                                        )
                                    }
                                },
                                interactionSource = projectInteractionSource,
                                modifier = Modifier.fillMaxWidth()
                                    .combinedClickable(onClick = {}, onDoubleClick = onProjectSelectorOpen)
                            )
                        }

                        if (uiState.reportType == ReportType.PROJECTS || uiState.reportType == ReportType.EMPLOYEES) {
                            OutlinedGroupBox(
                                title = "Период",
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReportPeriod.entries.forEach { option ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable { onPeriodChanged(option) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            RadioButton(
                                                selected = uiState.period == option,
                                                onClick = { onPeriodChanged(option) },
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = option.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = startDateStr,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Начиная с") },
                                trailingIcon = {
                                    IconButton(onClick = { onIsDatePickerOpenChanged(true) }) {
                                        Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = "Выбрать дату"
                                        )
                                    }
                                },
                                interactionSource = startDateInteractionSource,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (uiState.reportType == ReportType.PROJECTS) {
                            ExposedDropdownMenuBox(
                                expanded = uiState.isFilterMenuExpanded,
                                onExpandedChange = onFilterMenuExpandedChanged,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = uiState.filterType.displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Фильтр проектов") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = uiState.isFilterMenuExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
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
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    val suggestedEnd = uiState.endDate ?: LocalDate.now()
                                    val defaultFileName = "${
                                        ReportUtils.getReportName(
                                            reportType = uiState.reportType,
                                            projectFilter = uiState.filterType,
                                            reportPeriod = uiState.period,
                                            startDate = uiState.startDate,
                                            endDate = suggestedEnd,
                                            projectName = uiState.selectedProject?.name ?: ""
                                        ).replace(' ', '_').filterNot { it in invalidFileNameChars }
                                    }.xlsx"
                                    val saveDialog = FileDialog(null as Frame?, "Сохранить отчёт", FileDialog.SAVE)
                                    saveDialog.file = defaultFileName
                                    saveDialog.isVisible = true
                                    val dir = saveDialog.directory
                                    val file = saveDialog.file
                                    if (dir != null && file != null) {
                                        onGenerateReport(File(dir, file))
                                    }
                                }
                            },
                            enabled = !uiState.isGenerating && ((uiState.reportType != ReportType.STAGES && uiState.reportType != ReportType.ATTACHMENTS) || uiState.selectedProject != null),
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            if (uiState.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Составить отчёт",
                                    style = MaterialTheme.typography.titleMedium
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
        }

        if (uiState.isDatePickerOpen) {
            DatePickerModal(
                selectedDate = localDateToMillis(uiState.startDate),
                onDateSelected = onStartDateChanged,
                onDismiss = { onIsDatePickerOpenChanged(false) }
            )
        }
    }
}