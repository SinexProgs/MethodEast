@file:OptIn(ExperimentalMaterial3Api::class)

package ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val DatePickerTitlePadding = PaddingValues(start = 24.dp, end = 12.dp, top = 16.dp)

@Composable
fun DatePickerModal(
    selectedDate: Long?,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit,
    title: String? = null
) {
    val datePickerState = rememberDatePickerState(selectedDate)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Отмена", color = MaterialTheme.colorScheme.onSurface)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(datePickerState.selectedDateMillis)
                onDismiss()
            }) {
                Text(text = "ОК", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    ) {
        if (title.isNullOrEmpty()) {
            DatePicker(state = datePickerState)
        } else {
            DatePicker(state = datePickerState, title = {
                Text(
                    text = title,
                    color = DatePickerDefaults.colors().titleContentColor,
                    modifier = Modifier.padding(DatePickerTitlePadding)
                )
            })
        }
    }
}