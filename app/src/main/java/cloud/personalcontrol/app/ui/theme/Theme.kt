package cloud.personalcontrol.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PcColors {
    val Background = Color(0xFF0B0A12)
    val Surface = Color(0xFF141221)
    val SurfaceElevated = Color(0xFF1D1A30)
    val Border = Color(0xFF2B2645)
    val Primary = Color(0xFFA78BFA)
    val PrimaryStrong = Color(0xFF7C3AED)
    val OnPrimary = Color(0xFF0B0A12)
    val TextPrimary = Color(0xFFF5F3FF)
    val TextSecondary = Color(0xFFA39EC0)
    val Income = Color(0xFF34D399)
    val Expense = Color(0xFFF87171)
    val Warning = Color(0xFFFBBF24)
}

private val DarkColorScheme = darkColorScheme(
    primary = PcColors.Primary,
    onPrimary = PcColors.OnPrimary,
    primaryContainer = PcColors.PrimaryStrong,
    onPrimaryContainer = PcColors.TextPrimary,
    secondary = PcColors.Income,
    onSecondary = PcColors.OnPrimary,
    background = PcColors.Background,
    onBackground = PcColors.TextPrimary,
    surface = PcColors.Surface,
    onSurface = PcColors.TextPrimary,
    surfaceVariant = PcColors.SurfaceElevated,
    onSurfaceVariant = PcColors.TextSecondary,
    outline = PcColors.Border,
    error = PcColors.Expense,
    onError = PcColors.OnPrimary,
)

@Composable
fun PersonalControlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content,
    )
}
