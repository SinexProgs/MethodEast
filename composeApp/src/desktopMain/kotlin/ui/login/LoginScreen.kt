package ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ui.utils.MvvmScreen
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.HomeScreen
import ui.PostgresDBScreen

class LoginScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            factory = { LoginViewModel(onLogin = { navigator?.push(HomeScreen()) }) }) { viewModel, uiState ->
            LoginScreenContent(
                viewModel = viewModel, uiState = uiState
            )
        }
    }

    @Composable
    fun LoginScreenContent(
        viewModel: LoginViewModel, uiState: LoginUiState
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "MethodEast", style = MaterialTheme.typography.h1)

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(IntrinsicSize.Max)
                ) {
                    OutlinedTextField(
                        value = uiState.login,
                        label = { Text("Логин") },
                        readOnly = uiState.state == LoginState.LOADING,
                        singleLine = true,
                        onValueChange = viewModel::onLoginChanged
                    )
                    OutlinedTextField(
                        value = uiState.password,
                        label = { Text("Пароль") },
                        visualTransformation = PasswordVisualTransformation(),
                        readOnly = uiState.state == LoginState.LOADING,
                        singleLine = true,
                        keyboardActions = KeyboardActions(onDone = { viewModel.tryLogin() }),
                        onValueChange = viewModel::onPasswordChanged
                    )
                    if (uiState.state == LoginState.ERROR) {
                        Text(text = uiState.errorMessage?: "Ошибка", style = MaterialTheme.typography.caption)
                    }
                    Button(
                        enabled = uiState.login.isNotEmpty() && uiState.password.isNotEmpty() && uiState.state != LoginState.LOADING,
                        onClick = viewModel::tryLogin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Войти")
                        AnimatedVisibility(visible = uiState.state == LoginState.LOADING) {
                            CircularProgressIndicator(
                                strokeWidth = ProgressIndicatorDefaults.StrokeWidth / 1.5f,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

}

@Preview
@Composable
fun LoginScreenPreview() {
    MaterialTheme {
        Box(modifier = Modifier.background(Color.White)) {
            LoginScreen().Content()
        }
    }
}
