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
    success = Color(0xFF22C55E),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF0F3D22),
    onSuccessContainer = Color(0xFFDCFCE7),
    offContainer = Color(0xFF4F3A00),
    onOffContainer = Color(0xFFFFE18A),
    warning = Color(0xFFF59E0B),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF4A2504),
    onWarningContainer = Color(0xFFFEF3C7),
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }
val LocalIsAmoled = staticCompositionLocalOf { false }

object NextDnsThemeTokens {
    val screenHorizontal = 16.dp
    val screenVertical = 12.dp
    val sectionGap = 16.dp
    val sheetBottom = 28.dp
    val cardRadius = 20.dp
    val innerRadius = 6.dp
    val rowGap = 2.dp
    val hairlineBorder = 0.5.dp
    const val tabularNumbersFeature = "tnum"

    val semantic: NextDnsSemanticColors
        @Composable get() = LocalSemanticColors.current

    val isAmoled: Boolean
        @Composable get() = LocalIsAmoled.current
}

private val DefaultTypography = Typography()
private val AppTypography = DefaultTypography.copy(
    titleLarge = DefaultTypography.titleLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = DefaultTypography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp,
    ),
    titleSmall = DefaultTypography.titleSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    bodySmall = DefaultTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = DefaultTypography.labelMedium.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.25.sp,
    ),
    labelSmall = DefaultTypography.labelSmall.copy(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val AppShapes = Shapes(extraLarge = RoundedCornerShape(24.dp))

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF09090B),
    secondary = Color(0xFF3F3F46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8ECF0),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFE4E4E7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF4F4F5),
    surfaceContainerHigh = Color(0xFFECEEF1),
    surfaceContainerHighest = Color(0xFFE4E4E7),
)

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF0F3D22),
    onTertiaryContainer = Color(0xFFDCFCE7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF451214),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF273449),
    surfaceContainerLowest = Color(0xFF0B1120),
    surfaceContainerLow = Color(0xFF162032),
    surfaceContainer = Color(0xFF192134),
    surfaceContainerHigh = Color(0xFF222D42),
    surfaceContainerHighest = Color(0xFF2B3850),
)

private val AmoledMonochromeColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF262626),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF1A1A1A),
    secondary = Color(0xFFD4D4D4),
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = Color(0xFF1F1F1F),
    onSecondaryContainer = Color(0xFFF2F2F2),
    tertiary = Color(0xFFBDBDBD),
    onTertiary = Color(0xFF0A0A0A),
    tertiaryContainer = Color(0xFF1C1C1C),
    onTertiaryContainer = Color(0xFFE5E5E5),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0004),
    errorContainer = Color(0xFF3A1214),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F5F5),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF181818),
    surfaceTint = Color.Transparent,
    surfaceVariant = Color(0xFF161616),
    onSurfaceVariant = Color(0xFFA3A3A3),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF2B2B2B),
    inverseSurface = Color(0xFFF5F5F5),
    inverseOnSurface = Color(0xFF0A0A0A),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF242424),
)

@Composable
fun NextDnsTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.SHIELD_DARK, AppThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == AppThemeMode.AMOLED
    val isShieldDark = themeMode == AppThemeMode.SHIELD_DARK

    val context = LocalContext.current
    val colorScheme = when {
        isAmoled -> AmoledMonochromeColorScheme
        isShieldDark -> FallbackDarkColorScheme
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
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
