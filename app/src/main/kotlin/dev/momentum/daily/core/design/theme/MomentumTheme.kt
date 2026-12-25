package dev.momentum.daily.core.design.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.data.prefs.AppearanceMode

object MomentumPalette {
    // Light tokens (anchored to §07 palette, enriched with sky depth & tactile lips)
    val LightSurface = Color(0xFFF3F6FC)
    val LightElevated = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF142742)
    val LightSecondaryInk = Color(0xFF4A607D)
    val LightPrimary = Color(0xFF2457C5)
    val LightPrimaryBright = Color(0xFF336BE0)
    val LightPrimaryLip = Color(0xFF163B8E)
    val LightPrimaryContainer = Color(0xFFDCE7FF)
    val LightOnPrimaryContainer = Color(0xFF0E296B)
    val LightBorder = Color(0xFFD5E0F2)
    val LightCardLip = Color(0xFFCFDCEE)
    val LightSubtle = Color(0xFFE8EEF8)
    val LightQuietTint = Color(0xFFDFF2F0)
    val LightQuietLip = Color(0xFF8CC9C5)
    val LightQuietInk = Color(0xFF0F5756)
    val LightQuietAction = Color(0xFF1D8380)
    val LightQuietActionLip = Color(0xFF105A58)

    // Dark tokens
    val DarkSurface = Color(0xFF0B1524)
    val DarkElevated = Color(0xFF15263D)
    val DarkInk = Color(0xFFF0F6FF)
    val DarkSecondaryInk = Color(0xFFB4C7E0)
    val DarkPrimary = Color(0xFF8FB8FF)
    val DarkPrimaryBright = Color(0xFFA9C8FF)
    val DarkPrimaryLip = Color(0xFF4A73C4)
    val DarkPrimaryContainer = Color(0xFF1D3661)
    val DarkOnPrimaryContainer = Color(0xFFE4EEFF)
    val DarkBorder = Color(0xFF253C5C)
    val DarkCardLip = Color(0xFF0E1B2E)
    val DarkSubtle = Color(0xFF122135)
    val DarkQuietTint = Color(0xFF133338)
    val DarkQuietLip = Color(0xFF0A2024)
    val DarkQuietInk = Color(0xFF85E3DE)
    val DarkQuietAction = Color(0xFF279A96)
    val DarkQuietActionLip = Color(0xFF146461)

    // Shared brand accents (always pair warm gold with dark ink!)
    val WarmGold = Color(0xFFFFBD55)
    val WarmGoldBright = Color(0xFFFFD07A)
    val WarmGoldLip = Color(0xFFCC8618)
    val WarmGoldInk = Color(0xFF142742)
    val WarmGoldSoft = Color(0xFFFFEBC2)
    val KiteCobalt = Color(0xFF255BD1)
    val KiteCobaltDark = Color(0xFF163A8A)
    val KiteCobaltLight = Color(0xFF5D90F5)
    val KiteBelly = Color(0xFFE3EEFF)
    val KiteEye = Color(0xFF142742)
    val KiteBlush = Color(0xFFFFB2B8)
    val KiteCloud = Color(0xFFFFFFFF)
    val StatusWarningBg = Color(0xFFFFF2D4)
    val StatusWarningInk = Color(0xFF6B4200)
    val StatusError = Color(0xFFB3261E)
    val StatusErrorDark = Color(0xFFF2B8B5)

    // Lush Sky Gradients
    val MorningSkyBrush = Brush.verticalGradient(
        listOf(Color(0xFF2F6FE4), Color(0xFF669DF2), Color(0xFFD6E6FF)),
    )
    val WinSkyBrush = Brush.verticalGradient(
        listOf(Color(0xFF1E4FB8), Color(0xFF457CE8), Color(0xFFFFE1A8)),
    )
    val EveningSkyBrush = Brush.verticalGradient(
        listOf(Color(0xFF102042), Color(0xFF1D3668), Color(0xFF2E4D85)),
    )
    val GraceSkyBrush = Brush.verticalGradient(
        listOf(Color(0xFF1F6A8C), Color(0xFF4C9BB5), Color(0xFFD8F0F2)),
    )
}

@Immutable
data class MomentumExtendedColors(
    val elevated: Color,
    val secondaryInk: Color,
    val border: Color,
    val cardLip: Color,
    val subtleSurface: Color,
    val primaryButton: Color,
    val primaryLip: Color,
    val primaryButtonText: Color,
    val gold: Color,
    val goldLip: Color,
    val onGold: Color,
    val quietContainer: Color,
    val quietLip: Color,
    val onQuietContainer: Color,
    val quietAction: Color,
    val quietActionLip: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val isDark: Boolean,
)

private val LightExtended = MomentumExtendedColors(
    elevated = MomentumPalette.LightElevated,
    secondaryInk = MomentumPalette.LightSecondaryInk,
    border = MomentumPalette.LightBorder,
    cardLip = MomentumPalette.LightCardLip,
    subtleSurface = MomentumPalette.LightSubtle,
    primaryButton = MomentumPalette.LightPrimaryBright,
    primaryLip = MomentumPalette.LightPrimaryLip,
    primaryButtonText = Color.White,
    gold = MomentumPalette.WarmGold,
    goldLip = MomentumPalette.WarmGoldLip,
    onGold = MomentumPalette.WarmGoldInk,
    quietContainer = MomentumPalette.LightQuietTint,
    quietLip = MomentumPalette.LightQuietLip,
    onQuietContainer = MomentumPalette.LightQuietInk,
    quietAction = MomentumPalette.LightQuietAction,
    quietActionLip = MomentumPalette.LightQuietActionLip,
    warningContainer = MomentumPalette.StatusWarningBg,
    onWarningContainer = MomentumPalette.StatusWarningInk,
    isDark = false,
)

private val DarkExtended = MomentumExtendedColors(
    elevated = MomentumPalette.DarkElevated,
    secondaryInk = MomentumPalette.DarkSecondaryInk,
    border = MomentumPalette.DarkBorder,
    cardLip = MomentumPalette.DarkCardLip,
    subtleSurface = MomentumPalette.DarkSubtle,
    primaryButton = MomentumPalette.DarkPrimaryBright,
    primaryLip = MomentumPalette.DarkPrimaryLip,
    primaryButtonText = Color(0xFF0A224E),
    gold = MomentumPalette.WarmGold,
    goldLip = MomentumPalette.WarmGoldLip,
    onGold = MomentumPalette.WarmGoldInk,
    quietContainer = MomentumPalette.DarkQuietTint,
    quietLip = MomentumPalette.DarkQuietLip,
    onQuietContainer = MomentumPalette.DarkQuietInk,
    quietAction = MomentumPalette.DarkQuietAction,
    quietActionLip = MomentumPalette.DarkQuietActionLip,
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
    secondary = Color(0xFF1D8380),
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
    surfaceContainerLow = Color(0xFFF0F4FC),
    surfaceContainer = MomentumPalette.LightSubtle,
    surfaceContainerHigh = Color(0xFFE2EBF8),
    outline = MomentumPalette.LightBorder,
    outlineVariant = Color(0xFFE4ECF7),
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
    surfaceContainerLowest = Color(0xFF08101C),
    surfaceContainerLow = Color(0xFF112034),
    surfaceContainer = MomentumPalette.DarkElevated,
    surfaceContainerHigh = Color(0xFF1E324C),
    outline = MomentumPalette.DarkBorder,
    outlineVariant = Color(0xFF1C304A),
    error = MomentumPalette.StatusErrorDark,
    onError = Color(0xFF601410),
)

// Expressive, warm, legible typography inspired by modern consumer apps
val MomentumTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 31.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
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
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
    ),
)

val MomentumShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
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
