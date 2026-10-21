package screen.testlogin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import common.MvvmScreen
import methodeast.composeapp.generated.resources.Res
import methodeast.composeapp.generated.resources.go_back_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import screen.PostgresDBScreen

class TestLoginScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            factory = { TestLoginViewModel() }
        ) { viewModel, uiState ->
            TestLoginScreenContent(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { navigator?.pop() },
                onLogin = { navigator?.push(PostgresDBScreen()) }
            )
        }
    }

    @Composable
    fun TestLoginScreenContent(
        viewModel: TestLoginViewModel,
        uiState: TestLoginUiState,
        onBack: () -> Unit,
        onLogin: () -> Unit
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    modifier = Modifier.align(Alignment.Start),
                    onClick = onBack
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                        contentDescription = "ASS",
                        modifier = Modifier.size(24.dp)
                    )
                }
                OutlinedTextField(
                    value = uiState.login,
                    label = { Text("Логин") },
                    placeholder = { Text("Логин", fontStyle = FontStyle.Italic, modifier = Modifier.alpha(0.5f)) },
                    onValueChange = viewModel::onLoginChanged
                )
                OutlinedTextField(
                    value = uiState.password,
                    label = { Text("Пароль") },
                    placeholder = { Text("Пароль", fontStyle = FontStyle.Italic, modifier = Modifier.alpha(0.5f)) },
                    visualTransformation = PasswordVisualTransformation(),
                    onValueChange = viewModel::onPasswordChanged
                )
                AnimatedVisibility(uiState.login.isNotEmpty() && uiState.password.isNotEmpty()) {
                    Button(onClick = onLogin) {
                        Text("Идти нахуй")
                    }
                }
                CircularProgressIndicator()
                /*Slider(value = uiState.testSlider, onValueChange = viewModel::onTestSliderChanged)
                Row {
                    Box(modifier = Modifier.weight(uiState.testSlider).background(Color.Red).fillMaxHeight())
                    Box(modifier = Modifier.weight(uiState.testSlider).background(Color.Blue).fillMaxHeight())
                }*/
            }
        }
    }

}

@Preview
@Composable
fun TestLoginScreenPreview() {
    MaterialTheme {
        Box(modifier = Modifier.background(Color.White)) {
            TestLoginScreen().Content()
        }
    }
}
