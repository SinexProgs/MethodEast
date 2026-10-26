package ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ui.utils.MvvmScreen
import ui.connection.ConnectionUiState
import ui.connection.ConnectionViewModel
import ui.login.LoginScreen

class ConnectionScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            factory = { ConnectionViewModel(onConnected = { navigator?.push(LoginScreen()) }) }
        ) { viewModel, uiState ->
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (uiState.isError) {
                    Text(text = "ОШИБКА", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = uiState.errorMessage ?: "Не удалось подключиться к базе данных.",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.padding(8.dp))
                    Button(onClick = viewModel::startConnection) {
                        Text(text = "Повторить")
                    }
                } else {
                    CircularProgressIndicator(strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth * 2f, modifier = Modifier.size(96.dp))
                    Text(text = "Подключение...", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}