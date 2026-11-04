package ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch


/**
 * @Author: Abdul Rehman
 */
class APICallScreen : Screen {
    @Composable
    override fun Content() {
        var scope = rememberCoroutineScope()
        var apiResponse by remember { mutableStateOf("waiting...") }
        val navigator = LocalNavigator.currentOrThrow
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = {
                navigator.pop()
            }) {
                Text(text = "Go back")
            }
            Button(onClick = {
                scope.launch {
                    //apiResponse = APIService().fetchData()
                }


            }) {
                Text(text = "Get API Response")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = apiResponse)
        }
    }
}