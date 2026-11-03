package ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun OutlinedBox(
    title: String,
    modifier: Modifier = Modifier,
    titleTextStyle: TextStyle = MaterialTheme.typography.bodySmall,
    titleColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 12.dp,
    titleStartPadding: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val resolvedTextStyle = remember(titleTextStyle, titleColor) {
        if (titleTextStyle.color == Color.Unspecified)
            titleTextStyle.copy(color = titleColor)
        else
            titleTextStyle
    }
    val textLayoutResult = remember(title, resolvedTextStyle) {
        textMeasurer.measure(
            text = title,
            style = resolvedTextStyle
        )
    }
    val halfTitleHeightDp = with(density) {
        (textLayoutResult.size.height / 2f).toDp()
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = halfTitleHeightDp)
                .border(
                    width = borderWidth,
                    color = borderColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(contentPadding),
            content = content
        )
        Text(
            text = title,
            style = resolvedTextStyle,
            modifier = Modifier
                .padding(start = titleStartPadding)
                .background(backgroundColor)
                .padding(horizontal = 4.dp)
        )
    }
}