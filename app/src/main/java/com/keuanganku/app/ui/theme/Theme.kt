package com.keuanganku.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

const val TabularNumericFeature = "tnum"

// MASTER.md Personal Finance Tracker tokens (Light & Dark)
private val TrustBlueLight = Color(0xFF1E40AF)
private val TrustBlueContainerLight = Color(0xFFDBEAFE)
private val SlateCanvasLight = Color(0xFFF8FAFC)
private val SurfaceCardLight = Color(0xFFFFFFFF)
private val SurfaceVariantLight = Color(0xFFF1F5F9)
private val OnSurfaceLight = Color(0xFF0F172A)
private val OnSurfaceVariantLight = Color(0xFF475569)
private val OutlineLight = Color(0xFFE2E8F0)
private val EmeraldLight = Color(0xFF059669)
private val EmeraldContainerLight = Color(0xFFECFDF5)
private val RedLight = Color(0xFFDC2626)
private val RedContainerLight = Color(0xFFFEF2F2)

private val TrustBlueDark = Color(0xFF60A5FA)
private val TrustBlueContainerDark = Color(0xFF1E3A8A)
private val SlateCanvasDark = Color(0xFF0F172A)
private val SurfaceCardDark = Color(0xFF192134)
private val SurfaceVariantDark = Color(0xFF222D45)
private val OnSurfaceDark = Color(0xFFF8FAFC)
private val OnSurfaceVariantDark = Color(0xFF94A3B8)
private val OutlineDark = Color(0xFF2E3A54)
private val EmeraldDark = Color(0xFF34D399)
private val EmeraldContainerDark = Color(0xFF064E3B)
private val RedDark = Color(0xFFF87171)
private val RedContainerDark = Color(0xFF7F1D1D)

@Immutable
data class KeuangankuSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color
)

private val LightSemanticColors = KeuangankuSemanticColors(
    income = EmeraldLight,
    incomeContainer = EmeraldContainerLight,
    expense = RedLight,
    expenseContainer = RedContainerLight
)

private val DarkSemanticColors = KeuangankuSemanticColors(
    income = EmeraldDark,
    incomeContainer = EmeraldContainerDark,
    expense = RedDark,
    expenseContainer = RedContainerDark
)

val LocalKeuangankuColors = staticCompositionLocalOf { LightSemanticColors }

val KeuangankuColors: KeuangankuSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKeuangankuColors.current

private val LightColorScheme = lightColorScheme(
    primary = TrustBlueLight,
    onPrimary = Color.White,
    primaryContainer = TrustBlueContainerLight,
    onPrimaryContainer = TrustBlueLight,
    secondary = EmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = EmeraldLight,
    background = SlateCanvasLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight,
    error = RedLight,
    onError = Color.White,
    errorContainer = RedContainerLight,
    onErrorContainer = RedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TrustBlueDark,
    onPrimary = SlateCanvasDark,
    primaryContainer = TrustBlueContainerDark,
    onPrimaryContainer = OnSurfaceDark,
    secondary = EmeraldDark,
    onSecondary = SlateCanvasDark,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldDark,
    background = SlateCanvasDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
    error = RedDark,
    onError = SlateCanvasDark,
    errorContainer = RedContainerDark,
    onErrorContainer = RedDark
)

private val KeuangankuTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TabularNumericFeature
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun KeuangankuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalKeuangankuColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KeuangankuTypography,
            content = content
        )
    }
}
