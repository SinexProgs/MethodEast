package ui.app

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Sage = Color(0xFFA8D5BA)
private val SageDark = Color(0xFF86BC9C)
private val Peach = Color(0xFFF6C9A8)
private val PeachDark = Color(0xFFE8AE85)
private val MistGreen = Color(0xFFF4FAF5)
private val Rose = Color(0xFFF2A0AC)
private val Ink = Color(0xFF2F3E36)
private val InkOnPastel = Color(0xFF1F3A2B)

val LightColors = lightColorScheme(
    primary = Sage,
    primaryContainer = SageDark,
    secondary = Peach,
    secondaryContainer = PeachDark,
    background = MistGreen,
    surface = Color.White,
    error = Rose,
    onPrimary = InkOnPastel,
    onSecondary = InkOnPastel,
    onBackground = Ink,
    onSurface = Ink,
    onError = InkOnPastel
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFB5E2C6),
    primaryContainer = Sage,
    secondary = Color(0xFFF6C9A8),
    secondaryContainer = PeachDark,
    background = Color(0xFF1B2420),
    surface = Color(0xFF25312B),
    error = Rose,
    onPrimary = InkOnPastel,
    onSecondary = InkOnPastel,
    onBackground = Color(0xFFE6F2EA),
    onSurface = Color(0xFFE6F2EA),
    onError = InkOnPastel
)
