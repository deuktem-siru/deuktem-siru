package com.deuktemsiru.common.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.R

@Immutable
data class SiruPalette(
    val brandOrange: Color = Color(0xFFED6C00),
    val primary: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val primaryFixed: Color = Color(0xFFB64E00),
    val siruGreen: Color,
    val siruGreenFixed: Color = Color(0xFF16704A),
    val success: Color,
    val successLight: Color,
    val warning: Color,
    val warningLight: Color,
    val danger: Color,
    val dangerLight: Color,
    val dangerFixed: Color = Color(0xFFD32F3D),
    val gold: Color = Color(0xFFB57A00),
    val background: Color,
    val card: Color,
    val text: Color,
    val textSub: Color,
    val textMuted: Color,
    val border: Color,
    val borderLight: Color,
    val navSurfaceTop: Color,
    val navSurfaceBottom: Color,
    val navEdge: Color,
    val chartColors: List<Color> = listOf(
        Color(0xFFB64E00),
        Color(0xFF16704A),
        Color(0xFF2E4A8A),
        Color(0xFF8A5D00),
        Color(0xFF7A4E9E),
    ),
)

private val LightSiruPalette = SiruPalette(
    primary = Color(0xFFB64E00),
    primaryLight = Color(0xFFFFF0E3),
    primaryDark = Color(0xFF843B00),
    siruGreen = Color(0xFF16704A),
    success = Color(0xFF16704A),
    successLight = Color(0xFFB0F1D2),
    warning = Color(0xFFA65400),
    warningLight = Color(0xFFFFF3E0),
    danger = Color(0xFFD32F3D),
    dangerLight = Color(0xFFFFDAD4),
    background = Color(0xFFFAF6F0),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF191F28),
    textSub = Color(0xFF333D4B),
    textMuted = Color(0xFF596579),
    border = Color(0xFFE1D5C9),
    borderLight = Color(0xFFEFE5D9),
    navSurfaceTop = Color(0xFFFFFFFF),
    navSurfaceBottom = Color(0xFFFFF9F2),
    navEdge = Color(0xFFFFFFFF),
)

private val DarkSiruPalette = SiruPalette(
    primary = Color(0xFFFFB77D),
    primaryLight = Color(0xFF843B00),
    primaryDark = Color(0xFFFFF0E3),
    siruGreen = Color(0xFF6AD4A4),
    success = Color(0xFF6AD4A4),
    successLight = Color(0xFF005237),
    warning = Color(0xFFFDBC00),
    warningLight = Color(0xFF584500),
    danger = Color(0xFFFFB4AB),
    dangerLight = Color(0xFF93000A),
    background = Color(0xFF17171C),
    card = Color(0xFF22242A),
    text = Color(0xFFE5E8EB),
    textSub = Color(0xFFB0B8C1),
    textMuted = Color(0xFF8B95A1),
    border = Color(0xFF333D4B),
    borderLight = Color(0xFF2A2E36),
    navSurfaceTop = Color(0xFF303640),
    navSurfaceBottom = Color(0xFF22242A),
    navEdge = Color(0xFF454C58),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFB64E00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFF0E3),
    onPrimaryContainer = Color(0xFF351500),
    secondary = Color(0xFF16704A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB0F1D2),
    onSecondaryContainer = Color(0xFF002116),
    tertiary = Color(0xFF8A5D00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE08A),
    onTertiaryContainer = Color(0xFF251A00),
    error = Color(0xFFD32F3D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF191F28),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191F28),
    surfaceVariant = Color(0xFFFAF6F0),
    onSurfaceVariant = Color(0xFF596579),
    outline = Color(0xFF6B6B6B),
    outlineVariant = Color(0xFFEFE5D9),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB77D),
    onPrimary = Color(0xFF4D2200),
    primaryContainer = Color(0xFF843B00),
    onPrimaryContainer = Color(0xFFFFF0E3),
    secondary = Color(0xFF6AD4A4),
    onSecondary = Color(0xFF003825),
    secondaryContainer = Color(0xFF005237),
    onSecondaryContainer = Color(0xFFB0F1D2),
    tertiary = Color(0xFFFDBC00),
    onTertiary = Color(0xFF3D2E00),
    tertiaryContainer = Color(0xFF584500),
    onTertiaryContainer = Color(0xFFFFE08A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF17171C),
    onBackground = Color(0xFFE5E8EB),
    surface = Color(0xFF22242A),
    onSurface = Color(0xFFE5E8EB),
    surfaceVariant = Color(0xFF333D4B),
    onSurfaceVariant = Color(0xFFB0B8C1),
    outline = Color(0xFF6B7684),
    outlineVariant = Color(0xFF333D4B),
)

val SiruShapes = Shapes(
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

private val defaultType = Typography()
private val NanumSquareNeo = FontFamily(
    Font(R.font.nanum_square_neo_regular, FontWeight.Normal),
    Font(R.font.nanum_square_neo_bold, FontWeight.Bold),
    Font(R.font.nanum_square_neo_extra_bold, FontWeight.ExtraBold),
)

val SiruTypography = Typography(
    displayLarge = defaultType.displayLarge.copy(fontFamily = NanumSquareNeo),
    displayMedium = defaultType.displayMedium.copy(fontFamily = NanumSquareNeo),
    headlineLarge = defaultType.headlineLarge.copy(fontFamily = NanumSquareNeo),
    headlineMedium = defaultType.headlineMedium.copy(fontFamily = NanumSquareNeo),
    titleSmall = defaultType.titleSmall.copy(fontFamily = NanumSquareNeo),
    displaySmall = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodySmall = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NanumSquareNeo,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

val LocalSiruPalette = staticCompositionLocalOf { LightSiruPalette }

object SiruTheme {
    val palette: SiruPalette
        @Composable get() = LocalSiruPalette.current
}

@Composable
fun DeuktemsiruTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkSiruPalette else LightSiruPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalSiruPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SiruTypography,
            shapes = SiruShapes,
            content = content,
        )
    }
}
