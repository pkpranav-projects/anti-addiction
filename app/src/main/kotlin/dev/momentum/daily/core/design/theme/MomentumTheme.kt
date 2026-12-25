package dev.momentum.daily.core.design.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.data.prefs.AppearanceMode

// Exact palette tokens from Section 07
object MomentumPalette {
    // Light tokens
    val LightSurface = Color(0xFFF6F8FD)
    val LightElevated = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF152942)
    val LightSecondaryInk = Color(0xFF485D77)
    val LightPrimary = Color(0xFF2457C5)
    val LightPrimaryContainer = Color(0xFFDFE9FF)
    val LightOnPrimaryContainer = Color(0xFF0E296B)
    val LightBorder = Color(0xFFDCE4F2)
    val LightSubtle = Color(0xFFEBF0FA)
    val LightQuietTint = Color(0xFFE2F1F0)
    val LightQuietInk = Color(0xFF135958)

    // Dark tokens
    val DarkSurface = Color(0xFF0E192A)
    val DarkElevated = Color(0xFF192B42)
    val DarkInk = Color(0xFFEFF5FF)
    val DarkSecondaryInk = Color(0xFFB7C8DF)
    val DarkPrimary = Color(0xFFA9C8FF)
    val DarkPrimaryContainer = Color(0xFF203A66)
    val DarkOnPrimaryContainer = Color(0xFFE1ECFF)
    val DarkBorder = Color(0xFF293F5E)
    val DarkSubtle = Color(0xFF142338)
    val DarkQuietTint = Color(0xFF17363A)
    val DarkQuietInk = Color(0xFF8BE0DC)

    // Brand / Kite accent tokens (always pair gold with dark ink!)
    val WarmGold = Color(0xFFFFBD55)
    val WarmGoldInk = Color(0xFF152942)
    val WarmGoldSoft = Color(0xFFFFE5B5)
    val KiteCobalt = Color(0xFF2457C5)
    val KiteCobaltDark = Color(0xFF1B4196)
    val KiteCobaltLight = Color(0xFF5384E8)
    val KiteBelly = Color(0xFFDCE8FF)
    val KiteEye = Color(0xFF152942)
    val KiteCloud = Color(0xFFE3ECFA)
    val StatusWarningBg = Color(0xFFFFF3DC)
    val StatusWarningInk = Color(0xFF6B4200)
    val StatusError = Color(0xFFB3261E)
    val StatusErrorDark = Color(0xFFF2B8B5)
}

@Immutable
data class MomentumExtendedColors(
    val elevated: Color,
    val secondaryInk: Color,
    val border: Color,
    val subtleSurface: Color,
    val gold: Color,
    val onGold: Color,
    val quietContainer: Color,
    val onQuietContainer: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val isDark: Boolean,
)

private val LightExtended = MomentumExtendedColors(
    elevated = MomentumPalette.LightElevated,
    secondaryInk = MomentumPalette.LightSecondaryInk,
    border = MomentumPalette.LightBorder,
    subtleSurface = MomentumPalette.LightSubtle,
    gold = MomentumPalette.WarmGold,
    onGold = MomentumPalette.WarmGoldInk,
    quietContainer = MomentumPalette.LightQuietTint,
    onQuietContainer = MomentumPalette.LightQuietInk,
    warningContainer = MomentumPalette.StatusWarningBg,
    onWarningContainer = MomentumPalette.StatusWarningInk,
    isDark = false,
)

private val DarkExtended = MomentumExtendedColors(
    elevated = MomentumPalette.DarkElevated,
    secondaryInk = MomentumPalette.DarkSecondaryInk,
    border = MomentumPalette.DarkBorder,
    subtleSurface = MomentumPalette.DarkSubtle,
    gold = MomentumPalette.WarmGold,
    onGold = MomentumPalette.WarmGoldInk,
    quietContainer = MomentumPalette.DarkQuietTint,
    onQuietContainer = MomentumPalette.DarkQuietInk,
    warningContainer = Color(0xFF423111),
    onWarningContainer = Color(0xFFFFDF9B),
    isDark = true,
)

val LocalMomentumColors = staticCompositionLocalOf { LightExtended }
val LocalReduceMotion = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = MomentumPalette.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = MomentumPalette.LightPrimaryContainer,
    onPrimaryContainer = MomentumPalette.LightOnPrimaryContainer,
    secondary = Color(0xFF1E7A78),
    onSecondary = Color.White,
    secondaryContainer = MomentumPalette.LightQuietTint,
    onSecondaryContainer = MomentumPalette.LightQuietInk,
    tertiary = MomentumPalette.WarmGold,
    onTertiary = MomentumPalette.WarmGoldInk,
    background = MomentumPalette.LightSurface,
    onBackground = MomentumPalette.LightInk,
    surface = MomentumPalette.LightSurface,
    onSurface = MomentumPalette.LightInk,
    surfaceVariant = MomentumPalette.LightSubtle,
    onSurfaceVariant = MomentumPalette.LightSecondaryInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F5FC),
    surfaceContainer = MomentumPalette.LightSubtle,
    surfaceContainerHigh = Color(0xFFE4ECF8),
    outline = MomentumPalette.LightBorder,
    outlineVariant = Color(0xFFE6ECF7),
    error = MomentumPalette.StatusError,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = MomentumPalette.DarkPrimary,
    onPrimary = Color(0xFF0A2457),
    primaryContainer = MomentumPalette.DarkPrimaryContainer,
    onPrimaryContainer = MomentumPalette.DarkOnPrimaryContainer,
    secondary = Color(0xFF6FD1CC),
    onSecondary = Color(0xFF073130),
    secondaryContainer = MomentumPalette.DarkQuietTint,
    onSecondaryContainer = MomentumPalette.DarkQuietInk,
    tertiary = MomentumPalette.WarmGold,
    onTertiary = MomentumPalette.WarmGoldInk,
    background = MomentumPalette.DarkSurface,
    onBackground = MomentumPalette.DarkInk,
    surface = MomentumPalette.DarkSurface,
    onSurface = MomentumPalette.DarkInk,
    surfaceVariant = MomentumPalette.DarkSubtle,
    onSurfaceVariant = MomentumPalette.DarkSecondaryInk,
    surfaceContainerLowest = Color(0xFF0A1320),
    surfaceContainerLow = Color(0xFF132237),
    surfaceContainer = MomentumPalette.DarkElevated,
    surfaceContainerHigh = Color(0xFF213651),
    outline = MomentumPalette.DarkBorder,
    outlineVariant = Color(0xFF1E324D),
    error = MomentumPalette.StatusErrorDark,
    onError = Color(0xFF601410),
)

// Section 07 type scale: 32 sp heading, 22 sp section, 16 sp body, 14 sp secondary
val MomentumTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

val MomentumShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val TabularNumberStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontFeatureSettings = "tnum",
)

@Composable
fun MomentumTheme(
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    reduceMotionPref: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appearanceMode) {
        AppearanceMode.SYSTEM -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
    val context = LocalContext.current
    val systemAnimDisabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extended = if (useDark) DarkExtended else LightExtended

    CompositionLocalProvider(
        LocalMomentumColors provides extended,
        LocalReduceMotion provides (reduceMotionPref || systemAnimDisabled),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MomentumTypography,
            shapes = MomentumShapes,
            content = content,
        )
    }
}

object MomentumThemeAccess {
    val colors: MomentumExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMomentumColors.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current
}
