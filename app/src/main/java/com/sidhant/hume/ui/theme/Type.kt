@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sidhant.hume.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sidhant.hume.R

val BebasNeue = FontFamily(
    Font(R.font.bebas_neue, FontWeight.Normal),
    Font(R.font.bebas_neue, FontWeight.Medium),
    Font(R.font.bebas_neue, FontWeight.SemiBold),
    Font(R.font.bebas_neue, FontWeight.Bold),
)

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

private fun TextStyle.display() = copy(
    fontFamily = BebasNeue,
    letterSpacing = 0.6.sp,
)

private fun TextStyle.body() = copy(
    fontFamily = SpaceGrotesk,
)

val HumeTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.display(),
        displayMedium = displayMedium.display(),
        displaySmall = displaySmall.display(),
        headlineLarge = headlineLarge.display(),
        headlineMedium = headlineMedium.display(),
        headlineSmall = headlineSmall.display().copy(fontSize = 28.sp, lineHeight = 32.sp),
        titleLarge = titleLarge.display().copy(fontSize = 24.sp, lineHeight = 28.sp),
        titleMedium = titleMedium.body(),
        titleSmall = titleSmall.body(),
        bodyLarge = bodyLarge.body(),
        bodyMedium = bodyMedium.body(),
        bodySmall = bodySmall.body(),
        labelLarge = labelLarge.body(),
        labelMedium = labelMedium.body(),
        labelSmall = labelSmall.body(),
        displayLargeEmphasized = displayLargeEmphasized.display(),
        displayMediumEmphasized = displayMediumEmphasized.display(),
        displaySmallEmphasized = displaySmallEmphasized.display(),
        headlineLargeEmphasized = headlineLargeEmphasized.display(),
        headlineMediumEmphasized = headlineMediumEmphasized.display(),
        headlineSmallEmphasized = headlineSmallEmphasized.display().copy(fontSize = 30.sp, lineHeight = 34.sp),
        titleLargeEmphasized = titleLargeEmphasized.display().copy(fontSize = 26.sp, lineHeight = 30.sp),
        titleMediumEmphasized = titleMediumEmphasized.body(),
        titleSmallEmphasized = titleSmallEmphasized.body(),
        bodyLargeEmphasized = bodyLargeEmphasized.body(),
        bodyMediumEmphasized = bodyMediumEmphasized.body(),
        bodySmallEmphasized = bodySmallEmphasized.body(),
        labelLargeEmphasized = labelLargeEmphasized.body(),
        labelMediumEmphasized = labelMediumEmphasized.body(),
        labelSmallEmphasized = labelSmallEmphasized.body(),
    )
}
