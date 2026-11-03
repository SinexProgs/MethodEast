package ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties

@Composable
fun SimplerAlertDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    iconContentDescription: String? = null,
    titleText: String? = null,
    text: String? = null,
    confirmButtonText: String = "ОК",
    dismissButtonText: String? = "Отмена",
    iconColor: Color = AlertDialogDefaults.titleContentColor,
    confirmButtonTextColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    dismissButtonTextColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    SimpleAlertDialog(
        onConfirmClicked = onConfirm,
        onDismissClicked = onDismiss,
        onDismissRequest = onDismiss,
        icon = { if (icon != null) Icon(imageVector = icon, contentDescription = iconContentDescription) },
        iconContentColor = iconColor,
        titleText = titleText,
        text = text,
        confirmButtonText = confirmButtonText,
        dismissButtonText = dismissButtonText,
        confirmButtonTextColor = confirmButtonTextColor,
        dismissButtonTextColor = dismissButtonTextColor
    )
}

@Composable
fun SimpleAlertDialog(
    onConfirmClicked: () -> Unit,
    onDismissClicked: (() -> Unit)?,
    onDismissRequest: () -> Unit,
    icon: @Composable (() -> Unit)? = null,
    titleText: String? = null,
    text: String? = null,
    confirmButtonText: String = "ОК",
    dismissButtonText: String? = "Отмена",
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleColor: Color = AlertDialogDefaults.titleContentColor,
    textColor: Color = AlertDialogDefaults.textContentColor,
    confirmButtonTextColor: Color = ButtonDefaults.textButtonColors().contentColor,
    dismissButtonTextColor: Color = ButtonDefaults.textButtonColors().contentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = icon,
        title = {
            if (!titleText.isNullOrEmpty())
                Text(text = titleText, color = titleColor)
        },
        confirmButton = {
            TextButton(onClick = onConfirmClicked) {
                Text(text = confirmButtonText, color = confirmButtonTextColor)
            }
        },
        dismissButton = {
            if (!dismissButtonText.isNullOrEmpty())
                TextButton(onClick = onDismissClicked ?: {}) {
                    Text(text = dismissButtonText, color = dismissButtonTextColor)
                }
        },
        text = {
            if (!text.isNullOrEmpty())
                Text(text = text, color = textColor)
        },
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleColor,
        textContentColor = textColor,
        tonalElevation = tonalElevation,
        properties = properties,
        modifier = modifier
    )
}