package ui.projectList

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ui.userList.UserListViewModel
import ui.utils.MvvmScreen


class ProjectListScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            factory = { ProjectListViewModel() }
        ) { viewModel, uiState ->
            ProjectListScreenContent(
                viewModel = viewModel,
                uiState = uiState
            )
        }
    }

    @Composable
    fun ProjectListScreenContent(viewModel: ProjectListViewModel, uiState: ProjectListUiState) {
        TODO("Not yet implemented")
    }

}