package dev.lelonio.square.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Whether Material 3 Expressive mode is active (single live switch in Settings).
 * Off preserves Square's full Liquid Glass design untouched.
 */
val LocalExpressiveUi = staticCompositionLocalOf { false }

@Composable
fun isExpressiveUi(): Boolean = LocalExpressiveUi.current

/**
 * Material 3 Expressive tonal palette.
 *
 * Hybrid color source:
 * - When a track is playing ([seed] != null), derives a full expressive tonal
 *   hierarchy from the cover's hue/chroma (vivid primary, harmonious secondary,
 *   shifted tertiary, and hue-tinted surfaceContainer levels).
 * - When idle ([seed] == null), pulls Android's live Material You wallpaper
 *   palette via [dynamicDarkColorScheme] / [dynamicLightColorScheme] on API 31+,
 *   falling back to a rich expressive lilac palette on older devices.
 */
@Immutable
data class ExpressivePalette(
    val dark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
) {
    fun toColorScheme(): ColorScheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            // Transparent so AmbientArtworkBackground glows softly behind pages.
            background = Color.Transparent,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            outline = outline,
            outlineVariant = outlineVariant,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = Color.Transparent,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            outline = outline,
            outlineVariant = outlineVariant,
        )
    }
}

private val FallbackExpressiveSeed = Color(0xFF7C5CE6)

val LocalExpressivePalette = staticCompositionLocalOf<State<ExpressivePalette>> {
    mutableStateOf(expressivePaletteFromSeed(FallbackExpressiveSeed, dark = true))
}

val Expressive: ExpressivePalette
    @Composable get() = LocalExpressivePalette.current.value

/** Smoothly crossfading expressive primary accent for persistent chrome. */
val SlidingExpressivePrimary: Color
    @Composable get() = animateColorAsState(Expressive.primary, tween(550), label = "expPrimary").value

/** Smoothly crossfading expressive secondary container for pills & active tabs. */
val SlidingExpressiveSecondaryContainer: Color
    @Composable get() = animateColorAsState(Expressive.secondaryContainer, tween(550), label = "expSecCont").value

/** Smoothly crossfading expressive surfaceContainerHigh for floating bars & cards. */
val SlidingExpressiveSurfaceHigh: Color
    @Composable get() = animateColorAsState(Expressive.surfaceContainerHigh, tween(550), label = "expSurfHigh").value

/** Material 3 Expressive spatial & effects motion curves. */
object ExpressiveMotion {
    fun <T> spatialSpring() = spring<T>(dampingRatio = 0.68f, stiffness = 420f)
    fun <T> fastSpatialSpring() = spring<T>(dampingRatio = 0.72f, stiffness = 680f)
    fun <T> gentleSpring() = spring<T>(dampingRatio = 0.78f, stiffness = 280f)
    fun <T> effectsSpring() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f)
}

/**
 * Builds the hybrid Material 3 Expressive palette:
 * - [seed] present -> expressive tonal scheme derived from the cover art.
 * - [seed] null -> system Material You wallpaper dynamic colors on Android 12+,
 *   or expressive lilac fallback on older versions.
 */
fun expressivePaletteFor(
    seed: Color?,
    dark: Boolean,
    context: Context,
): ExpressivePalette {
    if (seed != null) {
        return expressivePaletteFromSeed(seed, dark)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = runCatching {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrNull()
        if (dyn != null) {
            return ExpressivePalette(
                dark = dark,
                primary = dyn.primary,
                onPrimary = dyn.onPrimary,
                primaryContainer = dyn.primaryContainer,
                onPrimaryContainer = dyn.onPrimaryContainer,
                secondary = dyn.secondary,
                onSecondary = dyn.onSecondary,
                secondaryContainer = dyn.secondaryContainer,
                onSecondaryContainer = dyn.onSecondaryContainer,
                tertiary = dyn.tertiary,
                onTertiary = dyn.onTertiary,
                tertiaryContainer = dyn.tertiaryContainer,
                onTertiaryContainer = dyn.onTertiaryContainer,
                surface = dyn.surface,
                onSurface = dyn.onSurface,
                onSurfaceVariant = dyn.onSurfaceVariant,
                surfaceContainerLowest = dyn.surfaceContainerLowest,
                surfaceContainerLow = dyn.surfaceContainerLow,
                surfaceContainer = dyn.surfaceContainer,
                surfaceContainerHigh = dyn.surfaceContainerHigh,
                surfaceContainerHighest = dyn.surfaceContainerHighest,
                outline = dyn.outline,
                outlineVariant = dyn.outlineVariant,
            )
        }
    }
    return expressivePaletteFromSeed(FallbackExpressiveSeed, dark)
}

/**
 * Generates an expressive Material 3 tonal palette from any artwork [seed].
 * Uses HSL tonal stops calibrated for strong contrast, lively chroma on
 * primary/tertiary containers, and subtle hue-infused neutral containers.
 */
fun expressivePaletteFromSeed(seed: Color, dark: Boolean): ExpressivePalette {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val baseHue = hsl[0]
    val rawSat = hsl[1]
    // Preserve monochrome covers as cool slate-neutral while giving colorful art expressive punch.
    val vividSat = if (rawSat < 0.08f) 0.14f else rawSat.coerceIn(0.46f, 0.88f)
    val secSat = if (rawSat < 0.08f) 0.10f else (rawSat * 0.42f).coerceIn(0.18f, 0.38f)
    val tertHue = (baseHue + 54f) % 360f
    val tertSat = if (rawSat < 0.08f) 0.24f else rawSat.coerceIn(0.48f, 0.82f)
    val neutralSat = if (rawSat < 0.08f) 0.06f else (rawSat * 0.20f).coerceIn(0.08f, 0.18f)

    fun tone(h: Float, s: Float, l: Float): Color =
        Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

    return if (dark) {
        ExpressivePalette(
            dark = true,
            primary = tone(baseHue, vividSat, 0.78f),
            onPrimary = tone(baseHue, vividSat * 0.85f, 0.14f),
            primaryContainer = tone(baseHue, vividSat * 0.80f, 0.27f),
            onPrimaryContainer = tone(baseHue, vividSat * 0.70f, 0.92f),
            secondary = tone(baseHue, secSat, 0.76f),
            onSecondary = tone(baseHue, secSat, 0.16f),
            secondaryContainer = tone(baseHue, secSat * 1.15f, 0.26f),
            onSecondaryContainer = tone(baseHue, secSat * 0.7f, 0.91f),
            tertiary = tone(tertHue, tertSat, 0.78f),
            onTertiary = tone(tertHue, tertSat * 0.85f, 0.15f),
            tertiaryContainer = tone(tertHue, tertSat * 0.75f, 0.28f),
            onTertiaryContainer = tone(tertHue, tertSat * 0.7f, 0.92f),
            surface = tone(baseHue, neutralSat, 0.09f),
            onSurface = tone(baseHue, neutralSat * 0.4f, 0.93f),
            onSurfaceVariant = tone(baseHue, neutralSat * 0.75f, 0.76f),
            surfaceContainerLowest = tone(baseHue, neutralSat, 0.06f),
            surfaceContainerLow = tone(baseHue, neutralSat, 0.115f),
            surfaceContainer = tone(baseHue, neutralSat * 1.05f, 0.145f),
            surfaceContainerHigh = tone(baseHue, neutralSat * 1.15f, 0.185f),
            surfaceContainerHighest = tone(baseHue, neutralSat * 1.25f, 0.23f),
            outline = tone(baseHue, neutralSat * 1.1f, 0.56f),
            outlineVariant = tone(baseHue, neutralSat * 1.1f, 0.29f),
        )
    } else {
        ExpressivePalette(
            dark = false,
            primary = tone(baseHue, vividSat, 0.37f),
            onPrimary = Color.White,
            primaryContainer = tone(baseHue, vividSat * 0.75f, 0.87f),
            onPrimaryContainer = tone(baseHue, vividSat * 0.9f, 0.14f),
            secondary = tone(baseHue, secSat * 1.1f, 0.39f),
            onSecondary = Color.White,
            secondaryContainer = tone(baseHue, secSat * 0.95f, 0.88f),
            onSecondaryContainer = tone(baseHue, secSat * 1.0f, 0.16f),
            tertiary = tone(tertHue, tertSat, 0.39f),
            onTertiary = Color.White,
            tertiaryContainer = tone(tertHue, tertSat * 0.72f, 0.88f),
            onTertiaryContainer = tone(tertHue, tertSat * 0.9f, 0.15f),
            surface = tone(baseHue, neutralSat * 0.65f, 0.965f),
            onSurface = tone(baseHue, neutralSat * 0.8f, 0.11f),
            onSurfaceVariant = tone(baseHue, neutralSat * 0.9f, 0.33f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tone(baseHue, neutralSat * 0.75f, 0.95f),
            surfaceContainer = tone(baseHue, neutralSat * 0.85f, 0.925f),
            surfaceContainerHigh = tone(baseHue, neutralSat * 0.95f, 0.895f),
            surfaceContainerHighest = tone(baseHue, neutralSat * 1.05f, 0.86f),
            outline = tone(baseHue, neutralSat, 0.48f),
            outlineVariant = tone(baseHue, neutralSat, 0.78f),
        )
    }
}

/** Expressive typography: bolder display & title weights with crisp hierarchy. */
internal fun expressiveTypography(family: FontFamily, tracking: Float) = Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.1 * tracking).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = family,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.7 * tracking).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3 * tracking).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1 * tracking).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = family,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontFamily = family,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
    ),
)

/**
 * Signature Material 3 Expressive scalloped "cookie / sunny" organic shape.
 * Ideal for expressive badges, active indicators, and icon medallions.
 */
class ScallopedCookieShape(
    private val lobes: Int = 8,
    private val amplitude: Float = 0.085f,
    private val phaseRad: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy)
        val baseR = maxR * (1f - amplitude)
        val steps = (lobes * 14).coerceAtLeast(48)
        val path = Path()
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2.0 * PI)
            val r = baseR + maxR * amplitude * cos(lobes * theta + phaseRad).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Blends an expressive tonal container slightly with alpha so Ambient M3
 * backgrounds softly tint the page while cards remain crisp and legible.
 */
fun ExpressivePalette.ambientCardColor(elevated: Boolean = false): Color {
    val base = if (elevated) surfaceContainerHigh else surfaceContainer
    return base.copy(alpha = if (dark) 0.84f else 0.90f)
}

/** Translucent tonal wash for floating pills, toolbars, and mini-player. */
fun ExpressivePalette.floatingChromeColor(): Color =
    surfaceContainerHigh.copy(alpha = if (dark) 0.93f else 0.96f)

/** Harmonizes a button/chip surface toward primaryContainer when active. */
fun ExpressivePalette.activeChipColor(): Color =
    lerp(secondaryContainer, primaryContainer, 0.35f)
