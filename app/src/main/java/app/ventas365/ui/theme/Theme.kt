package app.ventas365.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Siempre claro y con los colores de la marca (sin color dinámico ni modo
// oscuro): el sitio que se muestra adentro tampoco los tiene.
private val Ventas365Colors = lightColorScheme(
    primary = BrandViolet,
    onPrimary = Color.White,
    secondary = BrandOrange,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
)

@Composable
fun Ventas365Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Ventas365Colors, typography = Typography, content = content)
}
