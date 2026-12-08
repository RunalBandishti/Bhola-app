package com.ola.companion.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun from(s: String?) = entries.firstOrNull { it.name == s } ?: SYSTEM
    }
}

enum class ColorSeed(val label: String, val swatch: Color) {
    DYNAMIC("You", Color(0xFF8AB4F8)),
    MINT("Mint", Color(0xFF3BE39E)),
    CORAL("Sunset", Color(0xFFFF7D59)),
    COBALT("Cobalt", Color(0xFF6391FF)),
    VOLT("Volt", Color(0xFFD4DB28));

    companion object {
        fun from(s: String?) = entries.firstOrNull { it.name == s } ?: MINT
    }
}

enum class DriveMode(
    val label: String,
    val darkGradient: Pair<Color, Color>,
    val lightGradient: Pair<Color, Color>,
    val accent: Color,
    val topSpeedLabel: String,
    val regenLabel: String,
) {
    ECO(
        "ECO",
        Color(0xFF093526) to Color(0xFF165B43),
        Color(0xFFB5F8D8) to Color(0xFF74E4B4),
        Color(0xFF6AEFB6),
        "45 km/h",
        "Max",
    ),
    NORMAL(
        "NORMAL",
        Color(0xFF0A372A) to Color(0xFF1B644B),
        Color(0xFFC2F7DF) to Color(0xFF83E5BC),
        Color(0xFF6AEFB6),
        "85 km/h",
        "High",
    ),
    SPORT(
        "SPORT",
        Color(0xFF472508) to Color(0xFF9E4E10),
        Color(0xFFFFE1BC) to Color(0xFFFFB76B),
        Color(0xFFF8C257),
        "105 km/h",
        "Medium",
    ),
    HYPER(
        "HYPER",
        Color(0xFF4B101E) to Color(0xFFA92C3A),
        Color(0xFFFFD8DC) to Color(0xFFFF9AA6),
        Color(0xFFFF7E8E),
        "120 km/h",
        "Low",
    );

    companion object {
        fun from(mode: String?): DriveMode = entries.firstOrNull {
            it.label.equals(mode?.trim(), ignoreCase = true)
        } ?: NORMAL
    }
}

@Immutable
data class OlaExtendedColors(
    val amber: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val isDark: Boolean,
)

private val DarkExtendedDefault = OlaExtendedColors(
    amber = Color(0xFFF8C257),
    amberContainer = Color(0xFF4E3704),
    onAmberContainer = Color(0xFFFFE0A3),
    heroStart = Color(0xFF093526),
    heroEnd = Color(0xFF165B43),
    isDark = true,
)

private val LightExtendedDefault = OlaExtendedColors(
    amber = Color(0xFF875200),
    amberContainer = Color(0xFFFFDEAE),
    onAmberContainer = Color(0xFF2B1700),
    heroStart = Color(0xFFB5F8D8),
    heroEnd = Color(0xFF74E4B4),
    isDark = false,
)

val LocalOlaExtendedColors = staticCompositionLocalOf { DarkExtendedDefault }

object OlaMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> fastSpatialSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> effectsTween(durationMs: Int = 340) = tween<T>(durationMillis = durationMs)
}

// ---- Material 3 Expressive HCT Tonal Schemes ----

private val MintDarkScheme = darkColorScheme(
    primary = Color(0xFF6AEFB6),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF005236),
    onPrimaryContainer = Color(0xFF8DFFCC),
    secondary = Color(0xFFB1CCC0),
    onSecondary = Color(0xFF1D352B),
    secondaryContainer = Color(0xFF334C41),
    onSecondaryContainer = Color(0xFFCDE8DB),
    tertiary = Color(0xFFA4C9FE),
    onTertiary = Color(0xFF00315D),
    tertiaryContainer = Color(0xFF1E4777),
    onTertiaryContainer = Color(0xFFD3E4FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1512),
    onBackground = Color(0xFFDEE5DF),
    surface = Color(0xFF0E1512),
    onSurface = Color(0xFFDEE5DF),
    surfaceVariant = Color(0xFF242E29),
    onSurfaceVariant = Color(0xFFBEC9C2),
    surfaceContainerLowest = Color(0xFF090F0C),
    surfaceContainerLow = Color(0xFF151D19),
    surfaceContainer = Color(0xFF1A231E),
    surfaceContainerHigh = Color(0xFF242E29),
    surfaceContainerHighest = Color(0xFF2F3A34),
    outline = Color(0xFF89938C),
    outlineVariant = Color(0xFF3F4943),
)

private val MintLightScheme = lightColorScheme(
    primary = Color(0xFF006C49),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8CF7C4),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4B6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9DA),
    onSecondaryContainer = Color(0xFF082017),
    tertiary = Color(0xFF36618E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1E4FF),
    onTertiaryContainer = Color(0xFF001D36),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4FBF6),
    onBackground = Color(0xFF161D19),
    surface = Color(0xFFF4FBF6),
    onSurface = Color(0xFF161D19),
    surfaceVariant = Color(0xFFE2EAE4),
    onSurfaceVariant = Color(0xFF404943),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF5F0),
    surfaceContainer = Color(0xFFE8EFEA),
    surfaceContainerHigh = Color(0xFFE2EAE4),
    surfaceContainerHighest = Color(0xFFDCE4DF),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFBFC9C2),
)

private val CoralDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB59E),
    onPrimary = Color(0xFF5D1803),
    primaryContainer = Color(0xFF7E2B11),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D4036),
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = Color(0xFFD6C78E),
    onTertiary = Color(0xFF393006),
    tertiaryContainer = Color(0xFF51471A),
    onTertiaryContainer = Color(0xFFF3E3A8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A110F),
    onBackground = Color(0xFFF1DFDA),
    surface = Color(0xFF1A110F),
    onSurface = Color(0xFFF1DFDA),
    surfaceVariant = Color(0xFF332724),
    onSurfaceVariant = Color(0xFFD8C2BC),
    surfaceContainerLowest = Color(0xFF120B09),
    surfaceContainerLow = Color(0xFF231917),
    surfaceContainer = Color(0xFF281D1B),
    surfaceContainerHigh = Color(0xFF332724),
    surfaceContainerHighest = Color(0xFF3E322F),
    outline = Color(0xFFA08D87),
    outlineVariant = Color(0xFF53433F),
)

private val CoralLightScheme = lightColorScheme(
    primary = Color(0xFFA63C1D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF390B00),
    secondary = Color(0xFF77574D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBD0),
    onSecondaryContainer = Color(0xFF2C150E),
    tertiary = Color(0xFF6A5E2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E3A8),
    onTertiaryContainer = Color(0xFF221B00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF231917),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF231917),
    surfaceVariant = Color(0xFFF6E4DF),
    onSurfaceVariant = Color(0xFF53433F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1EC),
    surfaceContainer = Color(0xFFFCEAE4),
    surfaceContainerHigh = Color(0xFFF6E4DF),
    surfaceContainerHighest = Color(0xFFF1DFDA),
    outline = Color(0xFF85736E),
    outlineVariant = Color(0xFFD8C2BC),
)

private val CobaltDarkScheme = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF0B2A6F),
    primaryContainer = Color(0xFF24438F),
    onPrimaryContainer = Color(0xFFDBE1FF),
    secondary = Color(0xFFC1C6DD),
    onSecondary = Color(0xFF2B3042),
    secondaryContainer = Color(0xFF414659),
    onSecondaryContainer = Color(0xFFDDE2F9),
    tertiary = Color(0xFF7BE8BC),
    onTertiary = Color(0xFF003825),
    tertiaryContainer = Color(0xFF005138),
    onTertiaryContainer = Color(0xFF98FFD4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF10131C),
    onBackground = Color(0xFFE1E2ED),
    surface = Color(0xFF10131C),
    onSurface = Color(0xFFE1E2ED),
    surfaceVariant = Color(0xFF272C38),
    onSurfaceVariant = Color(0xFFC4C6D4),
    surfaceContainerLowest = Color(0xFF0B0E16),
    surfaceContainerLow = Color(0xFF181C26),
    surfaceContainer = Color(0xFF1D212C),
    surfaceContainerHigh = Color(0xFF272C38),
    surfaceContainerHighest = Color(0xFF323745),
    outline = Color(0xFF8E909E),
    outlineVariant = Color(0xFF444754),
)

private val CobaltLightScheme = lightColorScheme(
    primary = Color(0xFF3558B3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE1FF),
    onPrimaryContainer = Color(0xFF00184A),
    secondary = Color(0xFF585E72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE2F9),
    onSecondaryContainer = Color(0xFF151B2C),
    tertiary = Color(0xFF006C4C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF8CF7C8),
    onTertiaryContainer = Color(0xFF002115),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191B23),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191B23),
    surfaceVariant = Color(0xFFE6E7F1),
    onSurfaceVariant = Color(0xFF444754),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3FC),
    surfaceContainer = Color(0xFFECEDF7),
    surfaceContainerHigh = Color(0xFFE6E7F1),
    surfaceContainerHighest = Color(0xFFE0E2EC),
    outline = Color(0xFF757785),
    outlineVariant = Color(0xFFC4C6D4),
)

private val VoltDarkScheme = darkColorScheme(
    primary = Color(0xFFD8E24B),
    onPrimary = Color(0xFF303300),
    primaryContainer = Color(0xFF464B00),
    onPrimaryContainer = Color(0xFFF4FF65),
    secondary = Color(0xFFC8C9A6),
    onSecondary = Color(0xFF303219),
    secondaryContainer = Color(0xFF47492E),
    onSecondaryContainer = Color(0xFFE4E5C0),
    tertiary = Color(0xFF84E4CE),
    onTertiary = Color(0xFF00372E),
    tertiaryContainer = Color(0xFF005044),
    onTertiaryContainer = Color(0xFFA4FFEB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF13140D),
    onBackground = Color(0xFFE4E3D5),
    surface = Color(0xFF13140D),
    onSurface = Color(0xFFE4E3D5),
    surfaceVariant = Color(0xFF2A2C22),
    onSurfaceVariant = Color(0xFFC6C7B7),
    surfaceContainerLowest = Color(0xFF0C0D08),
    surfaceContainerLow = Color(0xFF1B1C14),
    surfaceContainer = Color(0xFF202119),
    surfaceContainerHigh = Color(0xFF2A2C22),
    surfaceContainerHighest = Color(0xFF35372D),
    outline = Color(0xFF909282),
    outlineVariant = Color(0xFF46483B),
)

private val VoltLightScheme = lightColorScheme(
    primary = Color(0xFF5D6300),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3EE53),
    onPrimaryContainer = Color(0xFF1B1D00),
    secondary = Color(0xFF5E6044),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E5C0),
    onSecondaryContainer = Color(0xFF1B1D07),
    tertiary = Color(0xFF196B5B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA6F2DF),
    onTertiaryContainer = Color(0xFF00201A),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFCFCEB),
    onBackground = Color(0xFF1B1C14),
    surface = Color(0xFFFCFCEB),
    onSurface = Color(0xFF1B1C14),
    surfaceVariant = Color(0xFFEAEAD9),
    onSurfaceVariant = Color(0xFF46483B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F6E5),
    surfaceContainer = Color(0xFFF0F0DF),
    surfaceContainerHigh = Color(0xFFEAEAD9),
    surfaceContainerHighest = Color(0xFFE4E4D4),
    outline = Color(0xFF777869),
    outlineVariant = Color(0xFFC6C7B7),
)

/** Compatibility bridge for any unmigrated references; prefer MaterialTheme.colorScheme. */
object OlaColors {
    var activeScheme: ColorScheme = MintDarkScheme

    val Bg get() = activeScheme.surface
    val Panel get() = activeScheme.surfaceContainer
    val Panel2 get() = activeScheme.surfaceContainerHigh
    val Line get() = activeScheme.outlineVariant
    val TextPrimary get() = activeScheme.onSurface
    val TextSecondary get() = activeScheme.onSurfaceVariant
    val TextMuted get() = activeScheme.outline
    val NavBar get() = activeScheme.surfaceContainerHigh

    val Mint get() = activeScheme.primary
    val Cyan get() = activeScheme.tertiary
    val Amber = Color(0xFFF8C257)
    val Coral get() = activeScheme.error
    val Blue get() = activeScheme.tertiary
    val Ink get() = activeScheme.onPrimary

    val Lime get() = activeScheme.primary
    val LimeSoft get() = activeScheme.primary
    val Green get() = activeScheme.primary
    val Red get() = activeScheme.error
    val Ink800 get() = activeScheme.surface
    val Ink600 get() = activeScheme.surfaceContainerHigh
    val Ink500 get() = activeScheme.surfaceContainerHighest
    val Stroke get() = activeScheme.outlineVariant
}

val OlaTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        letterSpacing = 0.6.sp,
    ),
)

@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = OlaMotion.effectsTween<Color>(340)
    return copy(
        primary = animateColorAsState(primary, spec, label = "p").value,
        onPrimary = animateColorAsState(onPrimary, spec, label = "op").value,
        primaryContainer = animateColorAsState(primaryContainer, spec, label = "pc").value,
        onPrimaryContainer = animateColorAsState(onPrimaryContainer, spec, label = "opc").value,
        secondary = animateColorAsState(secondary, spec, label = "s").value,
        onSecondary = animateColorAsState(onSecondary, spec, label = "os").value,
        secondaryContainer = animateColorAsState(secondaryContainer, spec, label = "sc").value,
        onSecondaryContainer = animateColorAsState(onSecondaryContainer, spec, label = "osc").value,
        tertiary = animateColorAsState(tertiary, spec, label = "t").value,
        onTertiary = animateColorAsState(onTertiary, spec, label = "ot").value,
        tertiaryContainer = animateColorAsState(tertiaryContainer, spec, label = "tc").value,
        onTertiaryContainer = animateColorAsState(onTertiaryContainer, spec, label = "otc").value,
        background = animateColorAsState(background, spec, label = "bg").value,
        onBackground = animateColorAsState(onBackground, spec, label = "obg").value,
        surface = animateColorAsState(surface, spec, label = "sf").value,
        onSurface = animateColorAsState(onSurface, spec, label = "osf").value,
        surfaceVariant = animateColorAsState(surfaceVariant, spec, label = "sfv").value,
        onSurfaceVariant = animateColorAsState(onSurfaceVariant, spec, label = "osfv").value,
        surfaceContainerLowest = animateColorAsState(surfaceContainerLowest, spec, label = "scl0").value,
        surfaceContainerLow = animateColorAsState(surfaceContainerLow, spec, label = "scl").value,
        surfaceContainer = animateColorAsState(surfaceContainer, spec, label = "scc").value,
        surfaceContainerHigh = animateColorAsState(surfaceContainerHigh, spec, label = "sch").value,
        surfaceContainerHighest = animateColorAsState(surfaceContainerHighest, spec, label = "schi").value,
        outline = animateColorAsState(outline, spec, label = "ol").value,
        outlineVariant = animateColorAsState(outlineVariant, spec, label = "olv").value,
    )
}

@Composable
fun OlaCompanionTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    seed: ColorSeed = ColorSeed.MINT,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val targetScheme = when {
        seed == ColorSeed.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        seed == ColorSeed.CORAL -> if (dark) CoralDarkScheme else CoralLightScheme
        seed == ColorSeed.COBALT -> if (dark) CobaltDarkScheme else CobaltLightScheme
        seed == ColorSeed.VOLT -> if (dark) VoltDarkScheme else VoltLightScheme
        else -> if (dark) MintDarkScheme else MintLightScheme
    }
    val animatedScheme = targetScheme.animated()
    OlaColors.activeScheme = animatedScheme

    val (heroStart, heroEnd) = when (seed) {
        ColorSeed.CORAL -> if (dark) Color(0xFF4A190C) to Color(0xFF8E371B) else Color(0xFFFFD3C4) to Color(0xFFFFA78B)
        ColorSeed.COBALT -> if (dark) Color(0xFF132556) to Color(0xFF2A499A) else Color(0xFFCFDCFF) to Color(0xFF9CB6FF)
        ColorSeed.VOLT -> if (dark) Color(0xFF333703) to Color(0xFF5C630A) else Color(0xFFEBF588) to Color(0xFFD5E246)
        ColorSeed.DYNAMIC -> if (dark) {
            animatedScheme.primaryContainer to animatedScheme.secondaryContainer
        } else {
            animatedScheme.primaryContainer to animatedScheme.tertiaryContainer
        }
        ColorSeed.MINT -> if (dark) Color(0xFF093526) to Color(0xFF165B43) else Color(0xFFB5F8D8) to Color(0xFF74E4B4)
    }

    val extended = (if (dark) DarkExtendedDefault else LightExtendedDefault).copy(
        heroStart = animateColorAsState(heroStart, OlaMotion.effectsTween(380), label = "hs").value,
        heroEnd = animateColorAsState(heroEnd, OlaMotion.effectsTween(380), label = "he").value,
        isDark = dark,
    )

    CompositionLocalProvider(LocalOlaExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = OlaTypography,
            content = content,
        )
    }
}
