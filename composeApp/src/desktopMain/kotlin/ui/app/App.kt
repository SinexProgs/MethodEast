package ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import methodeast.composeapp.generated.resources.Res
import methodeast.composeapp.generated.resources.methodeast
import methodeast.composeapp.generated.resources.methodeast_icon
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.vectorResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.APICallScreen
import ui.ConnectionScreen
import ui.HomeScreen
import ui.component.HideableText
import ui.component.SimplerAlertDialog
import ui.login.LoginScreen
import ui.postgres.PostgresDBScreen
import ui.projectList.ProjectListScreen
import ui.roles.RolesScreen
import ui.userList.UserListScreen
import ui.utils.MvvmScreen

@Composable
@Preview
fun App() {
    val isDefaultDarkTheme = isSystemInDarkTheme()
    Navigator(ConnectionScreen()) { navigator: Navigator ->
        MvvmScreen(factory = {
            AppViewModel(
                isDefaultDarkTheme,
                onLogout = { if (navigator.lastItem !is LoginScreen) navigator.push(LoginScreen()) })
        }) { viewModel, uiState ->
            AppContent(
                viewModel = viewModel, uiState = uiState, navigator = navigator
            )
        }
    }
}

@Composable
private fun AppContent(viewModel: AppViewModel, uiState: AppUiState, navigator: Navigator) {
    var isLogoutDialogOpened by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = if (uiState.isDarkTheme) DarkColors else LightColors) {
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
                            painter = painterResource(resource = Res.drawable.methodeast_icon),
                            contentDescription = "MethodEast",
                            modifier = Modifier.size(64.dp)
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
                            screenFactory = { ProjectListScreen() },
                            navigator = navigator
                        )
                        if (uiState.loggedInUser?.roleEntity?.canViewUsers ?: false) {
                            VerticalDivider()
                            HeaderTabButton(
                                name = "Сотрудники",
                                icon = Icons.Outlined.People,
                                screenFactory = { UserListScreen() },
                                navigator = navigator
                            )
                        }
                        if (uiState.loggedInUser?.roleEntity?.isAdmin ?: false) {
                            VerticalDivider()
                            HeaderTabButton(
                                name = "Должности",
                                icon = Icons.Outlined.WorkOutline,
                                screenFactory = { RolesScreen() },
                                navigator = navigator
                            )
                        }
                        if (uiState.loggedInUser?.roleEntity?.canMakeReports ?: false) {
                            VerticalDivider()
                            HeaderTabButton(
                                name = "Отчёт",
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                screenFactory = { HomeScreen() },
                                navigator = navigator
                            )
                        }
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
                        TextButton(onClick = { isLogoutDialogOpened = true }) {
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

                if (isLogoutDialogOpened) {
                    SimplerAlertDialog(
                        onConfirm = {
                            viewModel.logout()
                            isLogoutDialogOpened = false
                        },
                        onDismiss = { isLogoutDialogOpened = false },
                        icon = Icons.AutoMirrored.Default.Logout,
                        titleText = "Выход из аккаунта",
                        text = "Вы уверены, что хотите выйти из аккаунта?",
                        confirmButtonText = "Выйти"
                    )
                }
            }
        }) { paddingValues ->
            SlideTransition(
                modifier = Modifier.padding(paddingValues), navigator = navigator
            )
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