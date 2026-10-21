import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import org.jetbrains.compose.ui.tooling.preview.Preview
import screen.APICallScreen

import screen.HomeScreen
import screen.PostgresDBScreen
import screen.testlogin.TestLoginScreen

@Composable
@Preview
fun App() {
    MaterialTheme {
        Navigator(HomeScreen()) { navigator: Navigator ->
            Scaffold(topBar = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .height(64.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colors.onBackground)
                        .padding(horizontal = 16.dp),
                ) {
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
                        navigator.push(TestLoginScreen())
                    }, enabled = navigator.lastItem !is TestLoginScreen) {
                        Text(text = "Huynya")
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