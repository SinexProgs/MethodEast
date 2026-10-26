package ui.tests

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import cafe.adriel.voyager.core.screen.Screen
import ui.components.DatePickerModal


class TestsScreen : Screen {

    @Composable
    override fun Content() {
        var showDatePicker by remember { mutableStateOf(false) }
        var selectedDate by remember { mutableStateOf<Long?>(null) }
        Button(onClick = { showDatePicker = !showDatePicker }) {
            Text("Toggle bih")
        }
        if (showDatePicker) {
            DatePickerModal(
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                onDismiss = { showDatePicker = false })
        }
    }


}