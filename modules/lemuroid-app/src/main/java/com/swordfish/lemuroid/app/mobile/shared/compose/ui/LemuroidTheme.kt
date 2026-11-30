package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.luminance
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper

private val LightColorScheme =
    lightColorScheme(
        primary = md_theme_light_primary,
        onPrimary = md_theme_light_onPrimary,
        primaryContainer = md_theme_light_primaryContainer,
        onPrimaryContainer = md_theme_light_onPrimaryContainer,
        secondary = md_theme_light_secondary,
        onSecondary = md_theme_light_onSecondary,
        secondaryContainer = md_theme_light_secondaryContainer,
        onSecondaryContainer = md_theme_light_onSecondaryContainer,
        tertiary = md_theme_light_tertiary,
        onTertiary = md_theme_light_onTertiary,
        tertiaryContainer = md_theme_light_tertiaryContainer,
        onTertiaryContainer = md_theme_light_onTertiaryContainer,
        error = md_theme_light_error,
        errorContainer = md_theme_light_errorContainer,
        onError = md_theme_light_onError,
        onErrorContainer = md_theme_light_onErrorContainer,
        background = md_theme_light_background,
        onBackground = md_theme_light_onBackground,
        surface = md_theme_light_surface,
        onSurface = md_theme_light_onSurface,
        surfaceVariant = md_theme_light_surfaceVariant,
        onSurfaceVariant = md_theme_light_onSurfaceVariant,
        outline = md_theme_light_outline,
        inverseOnSurface = md_theme_light_inverseOnSurface,
        inverseSurface = md_theme_light_inverseSurface,
        inversePrimary = md_theme_light_inversePrimary,
        surfaceTint = md_theme_light_surfaceTint,
        outlineVariant = md_theme_light_outlineVariant,
        scrim = md_theme_light_scrim,
        surfaceBright = md_theme_light_surfaceBright,
        surfaceDim = md_theme_light_surfaceDim,
        surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
        surfaceContainerLow = md_theme_light_surfaceContainerLow,
        surfaceContainer = md_theme_light_surfaceContainer,
        surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
        surfaceContainerHighest = md_theme_light_surfaceContainerHighest,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = md_theme_dark_primary,
        onPrimary = md_theme_dark_onPrimary,
        primaryContainer = md_theme_dark_primaryContainer,
        onPrimaryContainer = md_theme_dark_onPrimaryContainer,
        secondary = md_theme_dark_secondary,
        onSecondary = md_theme_dark_onSecondary,
        secondaryContainer = md_theme_dark_secondaryContainer,
        onSecondaryContainer = md_theme_dark_onSecondaryContainer,
        tertiary = md_theme_dark_tertiary,
        onTertiary = md_theme_dark_onTertiary,
        tertiaryContainer = md_theme_dark_tertiaryContainer,
        onTertiaryContainer = md_theme_dark_onTertiaryContainer,
        error = md_theme_dark_error,
        errorContainer = md_theme_dark_errorContainer,
        onError = md_theme_dark_onError,
        onErrorContainer = md_theme_dark_onErrorContainer,
        background = md_theme_dark_background,
        onBackground = md_theme_dark_onBackground,
        surface = md_theme_dark_surface,
        onSurface = md_theme_dark_onSurface,
        surfaceVariant = md_theme_dark_surfaceVariant,
        onSurfaceVariant = md_theme_dark_onSurfaceVariant,
        outline = md_theme_dark_outline,
        inverseOnSurface = md_theme_dark_inverseOnSurface,
        inverseSurface = md_theme_dark_inverseSurface,
        inversePrimary = md_theme_dark_inversePrimary,
        surfaceTint = md_theme_dark_surfaceTint,
        outlineVariant = md_theme_dark_outlineVariant,
        scrim = md_theme_dark_scrim,
        surfaceDim = md_theme_dark_surface,
        surfaceContainerLowest = md_theme_dark_surfaceContainerLowest,
        surfaceContainerLow = md_theme_dark_surfaceContainerLow,
        surfaceContainer = md_theme_dark_surfaceContainer,
        surfaceContainerHigh = md_theme_dark_surfaceContainerHigh,
        surfaceContainerHighest = md_theme_dark_surfaceContainerHighest,
    )

/**
 * Lemuroid-S theme options (Settings > General): "Wallpaper colors" (Material You, Android 12+, on by
 * default like Lemuroid) and "Pure black" backgrounds for OLED screens. Changes apply right away.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val themeChoice by rememberStringPreference(stringResource(R.string.pref_key_theme), THEME_SYSTEM)
    val systemDark = isSystemInDarkTheme()
    val dark =
        darkTheme ?: when (themeChoice) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> systemDark
        }
    AppColors(dark, content)
}

/** Lemuroid-S: values of the Theme setting (Settings > Interface and the first-launch setup). */
const val THEME_SYSTEM = "system"
const val THEME_DARK = "dark"
const val THEME_LIGHT = "light"

@Composable
private fun AppColors(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val wallpaperColors by rememberBooleanPreference(stringResource(R.string.pref_key_wallpaper_colors), true)
    val pureBlack by rememberBooleanPreference(stringResource(R.string.pref_key_pure_black), false)

    val dynamicColor = wallpaperColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val baseColors =
        when {
            dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
            dynamicColor && !darkTheme -> dynamicLightColorScheme(context)
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }
    val colors =
        when {
            pureBlack && darkTheme -> baseColors.pureBlack()
            dynamicColor -> baseColors.withColorfulTiles()
            else -> baseColors
        }

    // Lemuroid-S: standard Material 3 colours (the main screens add soft light in two corners).
    // Switching theme, wallpaper colors or pure black fades the colours instead of jumping.
    MaterialTheme(colorScheme = animateColorScheme(colors)) {
        CompositionLocalProvider(
            LocalWallpaperColors provides dynamicColor,
            LocalPureBlack provides (pureBlack && darkTheme),
        ) {
            content()
        }
    }
}

/** Lemuroid-S: true when the app's colours come from the wallpaper. */
val LocalWallpaperColors = staticCompositionLocalOf { false }

/** Lemuroid-S: true when the pure black theme is showing. */
val LocalPureBlack = staticCompositionLocalOf { false }

/** Lemuroid-S: every colour of [target], animated when it changes (theme switches). */
@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(THEME_FADE_MS)

    @Composable
    fun Color.animated() = animateColorAsState(this, spec, label = "theme").value
    return target.copy(
        primary = target.primary.animated(),
        onPrimary = target.onPrimary.animated(),
        primaryContainer = target.primaryContainer.animated(),
        onPrimaryContainer = target.onPrimaryContainer.animated(),
        inversePrimary = target.inversePrimary.animated(),
        secondary = target.secondary.animated(),
        onSecondary = target.onSecondary.animated(),
        secondaryContainer = target.secondaryContainer.animated(),
        onSecondaryContainer = target.onSecondaryContainer.animated(),
        tertiary = target.tertiary.animated(),
        onTertiary = target.onTertiary.animated(),
        tertiaryContainer = target.tertiaryContainer.animated(),
        onTertiaryContainer = target.onTertiaryContainer.animated(),
        background = target.background.animated(),
        onBackground = target.onBackground.animated(),
        surface = target.surface.animated(),
        onSurface = target.onSurface.animated(),
        surfaceVariant = target.surfaceVariant.animated(),
        onSurfaceVariant = target.onSurfaceVariant.animated(),
        surfaceTint = target.surfaceTint.animated(),
        inverseSurface = target.inverseSurface.animated(),
        inverseOnSurface = target.inverseOnSurface.animated(),
        error = target.error.animated(),
        onError = target.onError.animated(),
        errorContainer = target.errorContainer.animated(),
        onErrorContainer = target.onErrorContainer.animated(),
        outline = target.outline.animated(),
        outlineVariant = target.outlineVariant.animated(),
        scrim = target.scrim.animated(),
        surfaceBright = target.surfaceBright.animated(),
        surfaceDim = target.surfaceDim.animated(),
        surfaceContainer = target.surfaceContainer.animated(),
        surfaceContainerHigh = target.surfaceContainerHigh.animated(),
        surfaceContainerHighest = target.surfaceContainerHighest.animated(),
        surfaceContainerLow = target.surfaceContainerLow.animated(),
        surfaceContainerLowest = target.surfaceContainerLowest.animated(),
    )
}

private const val THEME_FADE_MS = 400

/**
 * Lemuroid-S: with wallpaper colors, game tiles (surfaceContainerLow) are blended toward the
 * wallpaper's main colour (its container shade: dark in dark mode, light in light mode).
 */
private fun ColorScheme.withColorfulTiles(): ColorScheme =
    copy(surfaceContainerLow = lerp(surfaceContainerLow, primaryContainer, TILES_TINT))

private const val TILES_TINT = 0.5f

/** Black background and surfaces; cards and bars stay slightly lighter so they remain visible. */
private fun ColorScheme.pureBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0B),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1A1A1A),
        surfaceContainerHighest = Color(0xFF222222),
        // Main text (game, console and setting names) pure white; secondary text keeps its colour.
        onBackground = Color.White,
        onSurface = Color.White,
    )

/** A string preference that recomposes when it changes (e.g. from the Settings screen). */
@Composable
fun rememberStringPreference(
    key: String,
    default: String,
): State<String> {
    val context = LocalContext.current
    val preferences = remember { SharedPreferencesHelper.getSharedPreferences(context.applicationContext) }
    val state = remember(key) { mutableStateOf(preferences.getString(key, default) ?: default) }
    DisposableEffect(key) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { prefs, changedKey ->
                if (changedKey == key) state.value = prefs.getString(key, default) ?: default
            }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

/** A boolean preference that recomposes when it changes (e.g. from the Settings screen). */
@Composable
fun rememberBooleanPreference(
    key: String,
    default: Boolean,
): State<Boolean> {
    val context = LocalContext.current
    val preferences = remember { SharedPreferencesHelper.getSharedPreferences(context.applicationContext) }
    val state = remember(key) { mutableStateOf(preferences.getBoolean(key, default)) }
    DisposableEffect(key) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { prefs, changedKey ->
                if (changedKey == key) state.value = prefs.getBoolean(key, default)
            }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

/** Lemuroid-S: dark status and navigation bar icons on the light theme, light ones on the dark theme. */
@Composable
fun ThemedSystemBars() {
    val view = androidx.compose.ui.platform.LocalView.current
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    if (view.isInEditMode) return
    androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}

/**
 * Lemuroid-S: tells Android 12+ the Theme setting, so the window shown while the app opens (before
 * any of its own drawing) is already light or dark as chosen, instead of following the phone.
 */
object AppNightMode {
    private const val PREF_APPLIED = "app_theme_night_mode_applied"

    fun apply(context: android.content.Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val preferences = SharedPreferencesHelper.getSharedPreferences(context)
        val choice = preferences.getString(context.getString(R.string.pref_key_theme), THEME_SYSTEM)
        val mode =
            when (choice) {
                THEME_DARK -> android.app.UiModeManager.MODE_NIGHT_YES
                THEME_LIGHT -> android.app.UiModeManager.MODE_NIGHT_NO
                else -> android.app.UiModeManager.MODE_NIGHT_AUTO
            }
        // Only when it changes: setting it again would restart the screen for nothing.
        if (preferences.getInt(PREF_APPLIED, -1) == mode) return
        runCatching {
            context.getSystemService(android.app.UiModeManager::class.java)?.setApplicationNightMode(mode)
            preferences.edit().putInt(PREF_APPLIED, mode).apply()
        }
    }
}
