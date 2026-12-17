package com.nimavaziri.noto.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.preferences.ThemePreference
// Locally bundled Vazirmatn font (SIL OFL 1.1) — zero runtime font downloads
val VazirmatnFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)
data class ExtendedColors(
    val warning: Color
)
val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(warning = Color(0xFF8A4B08))
}
private val WarmPaperLightColors = lightColorScheme(
    background = Color(0xFFF7F8F5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE4EAE2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFDFB),
    surfaceContainer = Color(0xFFEEF2EC),
    surfaceContainerHigh = Color(0xFFEEF2EC),
    surfaceContainerHighest = Color(0xFFE4EAE2),
    onBackground = Color(0xFF17201B),
    onSurface = Color(0xFF17201B),
    onSurfaceVariant = Color(0xFF48564F),
    primary = Color(0xFF286B5D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3EBE4),
    onPrimaryContainer = Color(0xFF0B372E),
    secondary = Color(0xFF8F4E32),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E0D5),
    onSecondaryContainer = Color(0xFF492110),
    tertiary = Color(0xFF286B5D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3EBE4),
    onTertiaryContainer = Color(0xFF0B372E),
    error = Color(0xFFA63A32),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DFDC),
    onErrorContainer = Color(0xFF511510),
    outline = Color(0xFFD9E0D6),
    outlineVariant = Color(0xFFE6ECE4),
    scrim = Color(0xFF101714)
)
private val ForestNightDarkColors = darkColorScheme(
    background = Color(0xFF101714),
    surface = Color(0xFF16201C),
    surfaceVariant = Color(0xFF24342E),
    surfaceContainerLowest = Color(0xFF101714),
    surfaceContainerLow = Color(0xFF16201C),
    surfaceContainer = Color(0xFF1C2924),
    surfaceContainerHigh = Color(0xFF1B2722),
    surfaceContainerHighest = Color(0xFF24342E),
    onBackground = Color(0xFFEBF1ED),
    onSurface = Color(0xFFEBF1ED),
    onSurfaceVariant = Color(0xFFB1C0B8),
    primary = Color(0xFF91D6BA),
    onPrimary = Color(0xFF072C22),
    primaryContainer = Color(0xFF154538),
    onPrimaryContainer = Color(0xFFC4F0DE),
    secondary = Color(0xFFE8B391),
    onSecondary = Color(0xFF3F1E0E),
    secondaryContainer = Color(0xFF4E2C1B),
    onSecondaryContainer = Color(0xFFFCE4D4),
    tertiary = Color(0xFF91D6BA),
    onTertiary = Color(0xFF072C22),
    tertiaryContainer = Color(0xFF154538),
    onTertiaryContainer = Color(0xFFC4F0DE),
    error = Color(0xFFF09890),
    onError = Color(0xFF4F1F1B),
    errorContainer = Color(0xFF4F1F1B),
    onErrorContainer = Color(0xFFFCDAD7),
    outline = Color(0xFF2A3B34),
    outlineVariant = Color(0xFF202E28),
    scrim = Color(0xFF040806)
)
private val NotoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
private val NotoTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 34.sp
    ),
    titleMedium = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = VazirmatnFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
)
@Composable
fun NotoTheme(
    themePreference: ThemePreference,
    isPersian: Boolean,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val colors = if (darkTheme) ForestNightDarkColors else WarmPaperLightColors
    val extended = ExtendedColors(
        warning = if (darkTheme) Color(0xFFF2C078) else Color(0xFF8A4B08)
    )
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalExtendedColors provides extended
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = NotoTypography,
            shapes = NotoShapes,
            content = content
        )
    }
}
