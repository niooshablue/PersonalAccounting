package ir.niooshablue.personalaccounting

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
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
    primaryContainer = Color(0xFF16463E),
    onPrimaryContainer = Color(0xFFD8F3ED),
    background = Color(0xFF111816),
    onBackground = Color(0xFFE7EFEC),
    surface = Color(0xFF18211F),
    onSurface = Color(0xFFE7EFEC),
    surfaceVariant = Color(0xFF202B28),
    onSurfaceVariant = Color(0xFFB5C4BE),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF899691),
    outlineVariant = Color(0xFF394640)
)

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 42.sp),
    headlineLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 26.sp),
    titleSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 25.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 17.sp)
)

@Composable
fun PersonalAccountingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
