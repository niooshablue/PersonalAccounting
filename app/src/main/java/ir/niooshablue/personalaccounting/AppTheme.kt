package ir.niooshablue.personalaccounting

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val AppTeal = Color(0xFF006C60)
val AppTealDark = Color(0xFF75D9C7)
val AppMint = Color(0xFFD8F3ED)
val AppBackground = Color(0xFFF6F8F7)
val AppSurface = Color(0xFFFFFFFF)
val AppInk = Color(0xFF17211F)
val AppMuted = Color(0xFF60706B)
val IncomeGreen = Color(0xFF16734A)
val ExpenseRed = Color(0xFFB3261E)
val WarningAmber = Color(0xFF8A5B00)

private val LightColors = lightColorScheme(
    primary = AppTeal,
    onPrimary = Color.White,
    primaryContainer = AppMint,
    onPrimaryContainer = Color(0xFF004D44),
    secondary = Color(0xFF52645F),
    background = AppBackground,
    onBackground = AppInk,
    surface = AppSurface,
    onSurface = AppInk,
    surfaceVariant = Color(0xFFE8EFEC),
    onSurfaceVariant = AppMuted,
    error = ExpenseRed,
    outline = Color(0xFFB7C7C2),
    outlineVariant = Color(0xFFD8E2DF)
)

private val DarkColors = darkColorScheme(
    primary = AppTealDark,
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF155046),
    onPrimaryContainer = Color(0xFFB7F1E4),
    secondary = Color(0xFFB7CBC5),
    background = Color(0xFF0F1715),
    onBackground = Color(0xFFE6EFEC),
    surface = Color(0xFF17211F),
    onSurface = Color(0xFFE6EFEC),
    surfaceVariant = Color(0xFF26332F),
    onSurfaceVariant = Color(0xFFBBC9C5),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF899994),
    outlineVariant = Color(0xFF3C4A46)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 42.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp)
)

@Composable
fun PersonalAccountingTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
