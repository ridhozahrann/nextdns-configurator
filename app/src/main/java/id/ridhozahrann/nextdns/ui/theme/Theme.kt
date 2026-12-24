package id.ridhozahrann.nextdns.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.storage.AppThemeMode

@Immutable
data class NextDnsSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val offContainer: Color,
    val onOffContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val LightSemanticColors = NextDnsSemanticColors(
    success = Color(0xFF1B7A2B),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD7F5DB),
    onSuccessContainer = Color(0xFF103B18),
    offContainer = Color(0xFFFFF0B3),
    onOffContainer = Color(0xFF604800),
    warning = Color(0xFFB84A00),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFE4CE),
    onWarningContainer = Color(0xFF542100),
)

private val DarkSemanticColors = NextDnsSemanticColors(
    success = Color(0xFF81C784),
    onSuccess = Color(0xFF003910),
    successContainer = Color(0xFF0F4D1E),
    onSuccessContainer = Color(0xFFD7F5DB),
    offContainer = Color(0xFF4F3A00),
    onOffContainer = Color(0xFFFFE18A),
    warning = Color(0xFFFFB74D),
    onWarning = Color(0xFF472100),
    warningContainer = Color(0xFF5D2D00),
    onWarningContainer = Color(0xFFFFE4CE),
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }
val LocalIsAmoled = staticCompositionLocalOf { false }

object NextDnsThemeTokens {
    val screenHorizontal = 16.dp
    val screenVertical = 12.dp
    val sectionGap = 16.dp
    val sheetBottom = 28.dp
    const val tabularNumbersFeature = "tnum"

    val semantic: NextDnsSemanticColors
        @Composable get() = LocalSemanticColors.current

    val isAmoled: Boolean
        @Composable get() = LocalIsAmoled.current
}

private val DefaultTypography = Typography()
private val AppTypography = DefaultTypography.copy(
    titleLarge = DefaultTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = DefaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = DefaultTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodySmall = DefaultTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = DefaultTypography.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
)

private val AppShapes = Shapes(extraLarge = RoundedCornerShape(24.dp))

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FD),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FD),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    outlineVariant = Color(0xFFC3C7CF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3F8),
    surfaceContainer = Color(0xFFECEEF3),
    surfaceContainerHigh = Color(0xFFE6E8ED),
    surfaceContainerHighest = Color(0xFFE1E2E8),
)

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C7CF),
    outlineVariant = Color(0xFF43474E),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
)

@Composable
fun NextDnsTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == AppThemeMode.AMOLED

    val context = LocalContext.current
    val baseColorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) FallbackDarkColorScheme else FallbackLightColorScheme
    }
    val colorScheme = if (isAmoled) {
        baseColorScheme.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceDim = Color(0xFF000000),
            surfaceBright = Color(0xFF14161A),
            surfaceTint = Color.Transparent,
            surfaceVariant = Color(0xFF121418),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF08090C),
            surfaceContainer = Color(0xFF0E1014),
            surfaceContainerHigh = Color(0xFF15181E),
            surfaceContainerHighest = Color(0xFF1E222B),
            outlineVariant = Color(0xFF282D37),
        )
    } else {
        baseColorScheme
    }
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsAmoled provides isAmoled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
