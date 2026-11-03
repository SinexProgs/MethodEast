package ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ui.component.BigErrorMessage
import ui.utils.MvvmScreen
import ui.connection.ConnectionUiState
import ui.connection.ConnectionViewModel
import ui.login.LoginScreen
import ui.login.LoginViewModel

class ConnectionScreen : Screen {
    private val viewModel = ConnectionViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            LaunchedEffect(uiState.isConnected) {
                if (uiState.isConnected) {
                    navigator?.replace(LoginScreen())
                }
            }

            ConnectionScreenContent(
                viewModel = viewModel,
                uiState = uiState
            )
        }
    }

    @Composable
    private fun ConnectionScreenContent(
        viewModel: ConnectionViewModel,
        uiState: ConnectionUiState
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (uiState.isError) {
                BigErrorMessage(
                    errorMessage = uiState.errorMessage ?: "Не удалось подключиться к базе данных.",
                    onRetry = viewModel::startConnection
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f,
                        modifier = Modifier.size(96.dp)
                    )
                    Text(text = "Подключение...", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}
