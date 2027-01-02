package com.sidhant.hume.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sidhant.hume.R

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = Color.White,
    onSecondary = Color.Black,
    primaryContainer = Color(0xFF292B31),
    onPrimaryContainer = Color.White,
    secondaryContainer = Color(0xFF18191D),
    onSecondaryContainer = Color.White,
    tertiaryContainer = Color(0xFF292B31),
    onTertiaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0E0F12),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF18191D),
    onSurfaceVariant = Color(0xFF92959E),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF121317),
    surfaceContainer = Color(0xFF18191D),
    surfaceContainerHigh = Color(0xFF212228),
    surfaceContainerHighest = Color(0xFF292B31),
    outline = Color(0xFF292B31),
    outlineVariant = Color(0xFF292B31),
    error = Color(0xFFFF4D4D),
    errorContainer = Color(0x2EFF4D4D),
    onErrorContainer = Color(0xFFFF7A7A),
)

private val LightColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    secondary = Color.Black,
    onSecondary = Color.White,
    primaryContainer = Color(0xFFE0E3E8),
    onPrimaryContainer = Color.Black,
    secondaryContainer = Color(0xFFEFF1F5),
    onSecondaryContainer = Color.Black,
    tertiaryContainer = Color(0xFFE0E3E8),
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF6F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFEFF1F5),
    onSurfaceVariant = Color(0xFF656B75),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F7F9),
    surfaceContainer = Color(0xFFEFF1F5),
    surfaceContainerHigh = Color(0xFFE7EAF0),
    surfaceContainerHighest = Color(0xFFE0E3E8),
    outline = Color(0xFFE0E3E8),
    outlineVariant = Color(0xFFE0E3E8),
    error = Color(0xFFD92D20),
    errorContainer = Color(0x1AD92D20),
    onErrorContainer = Color(0xFFB42318),
)

val InterDisplay = FontFamily(
    Font(R.font.inter_regular, FontWeight.W400),
    Font(R.font.inter_regular, FontWeight.W500),
    Font(R.font.inter_medium, FontWeight.W600),
    Font(R.font.inter_semibold, FontWeight.W700),
    Font(R.font.inter_bold, FontWeight.W800),
)

private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

val HumeTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 33.sp, lineHeight = 38.sp, letterSpacing = (-0.45).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 28.sp, lineHeight = 33.sp, letterSpacing = (-0.35).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 21.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.15).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.15).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.05.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 15.5.sp, lineHeight = 21.sp, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.15.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.W400, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.15.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.25.sp),
).withFamily(InterDisplay)

@Composable
fun HumeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HumeTypography,
        content = content,
    )
}
