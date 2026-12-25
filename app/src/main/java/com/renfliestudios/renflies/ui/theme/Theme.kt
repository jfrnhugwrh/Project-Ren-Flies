package com.renfliestudios.renflies.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Bold comic-book night-sky palette: deep ink outlines, vibrant cel-shaded accents.
val InkBlack = Color(0xFF0E1019)
val NightBlue = Color(0xFF0B132B)
val DuskIndigo = Color(0xFF1C2541)
val DuskViolet = Color(0xFF3A2D5F)
val HorizonAmber = Color(0xFFD96B43)
val PanelBlue = Color(0xFF1A2542)
val PanelSlate = Color(0xFF243359)
val ComicPaper = Color(0xFFFFF8E1)

val AccentYellow = Color(0xFFFFD43B)
val AccentOrange = Color(0xFFFF7A21)
val AccentCyan = Color(0xFF38BDF8)
val AccentGreen = Color(0xFF4ADE80)
val AccentRed = Color(0xFFFF4D5A)
val AccentPurple = Color(0xFFC084FC)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFFA8B5D1)

private val DarkColors = darkColorScheme(
    primary = AccentYellow,
    onPrimary = InkBlack,
    secondary = AccentCyan,
    onSecondary = InkBlack,
    background = NightBlue,
    onBackground = TextPrimary,
    surface = PanelBlue,
    onSurface = TextPrimary,
    error = AccentRed,
    onError = Color.White
)

@Composable
fun RenFliesTheme(content: @Composable () -> Unit) {
    // Fixed comic night-city aesthetic regardless of system setting.
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
