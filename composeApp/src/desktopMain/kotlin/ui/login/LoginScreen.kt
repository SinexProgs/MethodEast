package ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import methodeast.composeapp.generated.resources.Res
import methodeast.composeapp.generated.resources.methodeast_logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.HomeScreen
import ui.utils.MvvmScreen

class LoginScreen : Screen {
    private val viewModel = LoginViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            viewModel = viewModel) { viewModel, uiState ->
            LoginScreenContent(
                viewModel = viewModel, uiState = uiState, navigator = navigator
            )
        }
    }

    @Composable
    fun LoginScreenContent(viewModel: LoginViewModel, uiState: LoginUiState, navigator: Navigator?) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                //Text(text = "MethodEast", style = MaterialTheme.typography.displayLarge)
                Image(
                    painter = painterResource(resource = Res.drawable.methodeast_logo),
                    contentDescription = "MethodEast",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(128.dp).aspectRatio(4f)
                )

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
                        onValueChange = viewModel::onLoginChanged,
                        modifier = Modifier.width(OutlinedTextFieldDefaults.MinWidth)
                    )
                    OutlinedTextField(
                        value = uiState.password,
                        label = { Text("Пароль") },
                        visualTransformation = PasswordVisualTransformation(),
                        readOnly = uiState.state == LoginState.LOADING,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            viewModel.tryLogin(onLogin = {
                                navigator?.push(HomeScreen())
                            })
                        }),
                        onValueChange = viewModel::onPasswordChanged,
                        modifier = Modifier.width(OutlinedTextFieldDefaults.MinWidth)
                    )
                    AnimatedVisibility(visible = uiState.state == LoginState.ERROR) {
                        Text(
                            text = uiState.errorMessage ?: "Ошибка",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        enabled = uiState.login.isNotEmpty() && uiState.password.isNotEmpty() && uiState.state != LoginState.LOADING,
                        onClick = {
                            viewModel.tryLogin(onLogin = {
                                navigator?.push(HomeScreen())
                            })
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Войти")
                        AnimatedVisibility(visible = uiState.state == LoginState.LOADING) {
                            CircularProgressIndicator(
                                strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth / 1.5f,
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
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            LoginScreen().Content()
        }
    }
}
