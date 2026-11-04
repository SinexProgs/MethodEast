@file:OptIn(ExperimentalMaterial3Api::class)

package ui.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.entity.ProjectEntity
import data.entity.RoleEntity
import data.entity.UserEntity
import entity.ProjectListFilterType
import entity.ProjectStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.app.DarkColors
import ui.component.BigErrorMessage
import ui.component.DatePickerModal
import ui.component.OutlinedGroupBox
import ui.entity.GeneralScreenState
import ui.utils.MvvmScreen
import utils.getDateMillisAsString
import utils.localDateToMillis
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDate

class ReportScreen : Screen {

    @Composable
    override fun Content() {
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        MvvmScreen(
            factory = { ReportViewModel() }
        ) { viewModel, uiState ->
            ReportScreenContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onRefresh = viewModel::loadData,
                onPeriodChanged = viewModel::onPeriodChanged,
                onStartDateChanged = viewModel::onStartDateChanged,
                onIsDatePickerOpenChanged = viewModel::onIsDatePickerOpenChanged,
                onFilterTypeChanged = viewModel::onFilterTypeChanged,
                onFilterMenuExpandedChanged = viewModel::onFilterMenuExpandedChanged,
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
    onPeriodChanged: (ReportPeriod) -> Unit = {},
    onStartDateChanged: (Long?) -> Unit = {},
    onIsDatePickerOpenChanged: (Boolean) -> Unit = {},
    onFilterTypeChanged: (ProjectListFilterType) -> Unit = {},
    onFilterMenuExpandedChanged: (Boolean) -> Unit = {},
    onGenerateReport: (File) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()

    val startDateStr = remember(uiState.startDate) {
        getDateMillisAsString(localDateToMillis(uiState.startDate))
    }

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
                            .width(420.dp)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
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
                            modifier = Modifier.fillMaxWidth()
                        )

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

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    val suggestedEnd = uiState.endDate ?: LocalDate.now()
                                    val defaultFileName = "Отчёт_проекты_${uiState.startDate}_${suggestedEnd}.xlsx"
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
                            enabled = !uiState.isGenerating,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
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
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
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

private val previewProjects = listOf(
    ProjectEntity(
        id = 1,
        name = "Внедрение новой методики обучения",
        description = "Комплексный проект",
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.IN_PROGRESS,
        createdDate = LocalDate.of(2025, 1, 15),
        finishedDate = null,
        isArchived = false
    ),
    ProjectEntity(
        id = 2,
        name = "Разработка онлайн-платформы тестирования",
        description = "Сервис срезов знаний",
        managerId = 1,
        managerName = "Иванов Иван Иванович",
        status = ProjectStatus.COMPLETED,
        createdDate = LocalDate.of(2024, 8, 1),
        finishedDate = LocalDate.of(2024, 12, 1),
        isArchived = false
    )
)

@Preview
@Composable
fun ReportScreenPreview() {
    MaterialTheme(colorScheme = DarkColors) {
        ReportScreenContent(
            uiState = ReportUiState(
                state = GeneralScreenState.LOADED,
                allProjects = previewProjects,
                period = ReportPeriod.MONTH,
                startDate = LocalDate.now().withDayOfMonth(1)
            )
        )
    }
}
