package ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PageNavigationBar(
    currentPage: Long,
    pageCount: Long,
    maxPagesFromCurrent: Long = 4,
    ellipsis: @Composable RowScope.(skippedRange: LongRange) -> Unit,
    button: @Composable RowScope.(page: Long, selectedPage: Long) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            pageCount < 1 -> {
                return@Row
            }

            pageCount in 1..3 -> {
                for (i in 0..<pageCount)
                    button(i, currentPage)
            }

            else -> {
                if (currentPage != 0L)
                    button(0, currentPage)

                var lowerPagesBound = currentPage - maxPagesFromCurrent
                var upperPagesBound = currentPage + maxPagesFromCurrent
                var placeEllipsisAtRight = false

                if (lowerPagesBound <= 1)
                    lowerPagesBound = 1
                else {
                    ellipsis(LongRange(1, lowerPagesBound - 1))
                }
                for (i in lowerPagesBound..<currentPage)
                    button(i, currentPage)

                if (upperPagesBound >= pageCount - 2)
                    upperPagesBound = pageCount - 2
                else {
                    placeEllipsisAtRight = true
                }
                for (i in currentPage..upperPagesBound)
                    button(i, currentPage)

                if (placeEllipsisAtRight)
                    ellipsis(LongRange(upperPagesBound + 1, pageCount - 2))

                button(pageCount - 1, currentPage)
            }
        }
    }
}

@Composable
fun SimplePageNavigatorBar(
    enabled: Boolean = true,
    currentPage: Long,
    pageCount: Long,
    maxPagesFromCurrent: Long = 4,
    onPageChange: (Long) -> Unit
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        PageNavigationBar(
            currentPage = currentPage,
            pageCount = pageCount,
            maxPagesFromCurrent = 4,
            ellipsis = {
                Text(text = "...")
            },
            button = { page, selectedPage ->
                FilledIconToggleButton(
                    checked = page == selectedPage,
                    enabled = enabled,
                    onCheckedChange = {
                        if (it)
                            onPageChange(page)
                    }
                ) {
                    Text(text = (page + 1).toString())
                }
            }
        )
    }
}