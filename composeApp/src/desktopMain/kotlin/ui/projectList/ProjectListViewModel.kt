package ui.projectList

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ui.entity.GeneralScreenState
import ui.utils.BaseViewModel

data class ProjectListUiState(
    val state: GeneralScreenState = GeneralScreenState.LOADING,
)

class ProjectListViewModel : BaseViewModel<ProjectListUiState> {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(ProjectListUiState())
    override val uiState: StateFlow<ProjectListUiState> = _uiState.asStateFlow()


}