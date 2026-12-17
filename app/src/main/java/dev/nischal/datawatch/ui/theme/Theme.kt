package dev.nischal.datawatch.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette taken from the supplied "Aura Analytics" reference: near-black canvas, violet accent,
// mint secondary, soft cards with a hairline border.
val Bg = Color(0xFF08080C)
val Card = Color(0xFF12121A)
val CardHi = Color(0xFF181822)
val Border = Color(0xFF242433)
val Violet = Color(0xFFA78BFA)
val VioletDeep = Color(0xFF7C5CFF)
val Lilac = Color(0xFFC4B5FD)
val Mint = Color(0xFF5EEAD4)
val Pink = Color(0xFFF472B6)
val Amber = Color(0xFFFBBF24)
val Green = Color(0xFF4ADE80)
val Red = Color(0xFFF87171)
val Blue = Color(0xFF60A5FA)
val Orange = Color(0xFFFB923C)
val TextHi = Color(0xFFF3F3F8)
val TextMid = Color(0xFF9C9CB0)
val TextLow = Color(0xFF65657C)

val ChartPalette = listOf(Violet, Mint, Pink, Amber, Blue, Orange)

private val Scheme = darkColorScheme(
    primary = Violet,
    onPrimary = Color(0xFF160B2E),
    secondary = Mint,
    onSecondary = Color(0xFF04201B),
    background = Bg,
    onBackground = TextHi,
    surface = Card,
    onSurface = TextHi,
    surfaceVariant = CardHi,
    onSurfaceVariant = TextMid,
    outline = Border,
    error = Red
)

@Composable
fun DataWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
