package ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.People
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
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
import ui.component.HideableText
import ui.postgres.PostgresDBScreen
import ui.login.LoginScreen
import ui.tests.TestsScreen
import ui.userList.UserListScreen

@Composable
@Preview
fun App() {
    val isDefaultDarkTheme = isSystemInDarkTheme()
    MvvmScreen(factory = { AppViewModel(isDefaultDarkTheme) }) { viewModel, uiState ->
        AppContent(
            viewModel = viewModel, uiState = uiState
        )
    }
}

@Composable
private fun AppContent(
    viewModel: AppViewModel, uiState: AppUiState
) {
    MaterialTheme(colorScheme = if (uiState.isDarkTheme) DarkColors else LightColors) {
        Navigator(ConnectionScreen()) { navigator: Navigator ->
            Scaffold(topBar = {
                AnimatedVisibility(
                    visible = uiState.isLoggedIn, enter = expandVertically(), exit = shrinkVertically()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(64.dp).fillMaxWidth().shadow(8.dp)
                            .background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Image(
                                bitmap = imageResource(resource = Res.drawable.methodeast),
                                contentDescription = "MethodEast",
                                filterQuality = FilterQuality.High
                            )
                            /*Text( //TODO logo
                                text = "MethodEast",
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )*/
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerticalDivider()
                            HeaderTabButton(
                                name = "Проекты",
                                icon = Icons.AutoMirrored.Outlined.ListAlt,
                                screenFactory = { APICallScreen() },
                                navigator = navigator
                            )
                            VerticalDivider()
                            HeaderTabButton(
                                name = "Сотрудники",
                                icon = Icons.Outlined.People,
                                screenFactory = { UserListScreen() },
                                navigator = navigator
                            )
                            VerticalDivider()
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

                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            IconToggleButton(
                                checked = uiState.isDarkTheme, onCheckedChange = viewModel::onIsDarkThemeChanged
                            ) {
                                Icon(
                                    imageVector = if (uiState.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Переключить тему",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = { viewModel.logout(onLogout = { navigator.push(LoginScreen()) }) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Default.Logout,
                                        contentDescription = "Выйти из аккаунта",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    HideableText(
                                        text = "Выйти",
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }) { paddingValues ->
                SlideTransition(
                    modifier = Modifier.padding(paddingValues), navigator = navigator
                )
            }
        }
    }
}

@Composable
private inline fun <reified T : Screen> HeaderTabButton(
    name: String,
    icon: ImageVector,
    crossinline screenFactory: () -> T,
    navigator: Navigator
) {
    Box(modifier = Modifier.width(IntrinsicSize.Min).fillMaxHeight()) {
        AnimatedVisibility(
            visible = navigator.lastItem is T,
            enter = expandVertically(),
            exit = shrinkVertically(),
            modifier = Modifier.alpha(0.5f)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary))
        }
        TextButton(
            onClick = {
                navigator.push(screenFactory())
            },
            enabled = navigator.lastItem !is T,
            shape = RectangleShape,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxHeight()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = name,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}