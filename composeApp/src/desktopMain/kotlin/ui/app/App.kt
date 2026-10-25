import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import ui.utils.MvvmScreen
import methodeast.composeapp.generated.resources.Res
import methodeast.composeapp.generated.resources.methodeast
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.APICallScreen
import ui.ConnectionScreen
import ui.HomeScreen
import ui.PostgresDBScreen
import ui.login.LoginScreen

@Composable
@Preview
fun App() {
    val isDefaultDarkTheme = isSystemInDarkTheme()
    MvvmScreen(factory = { AppViewModel(isDefaultDarkTheme) })
    { viewModel, uiState ->
        AppContent(
            viewModel = viewModel,
            uiState = uiState
        )
    }
}

@Composable
private fun AppContent(
    viewModel: AppViewModel,
    uiState: AppUiState
) {
    MaterialTheme(colors = if (uiState.isDarkTheme) DarkColors else LightColors) {
        Navigator(ConnectionScreen()) { navigator: Navigator ->
            Scaffold(topBar = {
                AnimatedVisibility(
                    visible = uiState.isLoggedIn,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .height(64.dp)
                            .fillMaxWidth()
                            .shadow(4.dp)
                            .background(MaterialTheme.colors.surface)
                            .padding(horizontal = 16.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Image(
                                bitmap = imageResource(resource = Res.drawable.methodeast),
                                contentDescription = "MethodEast",
                                filterQuality = FilterQuality.High
                            )
                            /*Text( //TODO logo
                                text = "MethodEast",
                                color = MaterialTheme.colors.onSurface,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )*/
                        }

                        Button(onClick = {
                            navigator.push(APICallScreen())
                        }, enabled = navigator.lastItem !is APICallScreen) {
                            Text(text = "API Call Screen")
                        }
                        Button(onClick = {
                            navigator.push(PostgresDBScreen())
                        }, enabled = navigator.lastItem !is PostgresDBScreen) {
                            Text(text = "Postgress")
                        }
                        Button(onClick = {
                            navigator.push(HomeScreen())
                        }, enabled = navigator.lastItem !is HomeScreen) {
                            Text(text = "Home")
                        }
                        Button(onClick = {
                            navigator.push(LoginScreen())
                        }, enabled = navigator.lastItem !is LoginScreen) {
                            Text(text = "Login")
                        }

                        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.weight(1f).fillMaxHeight()) {
                            IconToggleButton(
                                checked = uiState.isDarkTheme,
                                onCheckedChange = viewModel::onIsDarkThemeChanged
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Переключить тему",
                                    tint = MaterialTheme.colors.onSurface
                                )
                            }
                        }
                    }
                }
            }) { paddingValues ->
                SlideTransition(
                    modifier = Modifier.padding(paddingValues),
                    navigator = navigator
                )
            }
        }
    }
}