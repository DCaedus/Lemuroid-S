package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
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
            // Lemuroid-S: Material You's backgrounds are nearly neutral; tint them with the
            // wallpaper's colour so it shows through more than on buttons alone.
            dynamicColor -> baseColors.wallpaperTinted()
            else -> baseColors
        }

    // Lemuroid-S: settings cards are tinted less than game tiles and bars with wallpaper colors.
    val settingsCardColor =
        if (dynamicColor && !(pureBlack && darkTheme)) {
            lerp(baseColors.surfaceContainerLow, baseColors.primaryContainer, SETTINGS_CARD_TINT)
        } else {
            colors.surfaceContainerLow
        }
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalSettingsCardColor provides settingsCardColor) {
            content()
        }
    }
}

/** Lemuroid-S: the background of the cards grouping settings. */
val LocalSettingsCardColor = staticCompositionLocalOf<Color?> { null }

/**
 * Backgrounds and surfaces blended toward the wallpaper's main colour (its container shade, so dark
 * in dark mode and light in light mode): a little for the page itself, more for everything raised
 * on it (game tiles and bars most, dialogs and the search bar, settings cards least), so they
 * stand out and the screen has some depth.
 */
private fun ColorScheme.wallpaperTinted(): ColorScheme {
    val tint = primaryContainer
    fun Color.tinted(amount: Float) = lerp(this, tint, amount)
    return copy(
        background = background.tinted(PAGE_TINT),
        surface = surface.tinted(PAGE_TINT),
        surfaceDim = surfaceDim.tinted(PAGE_TINT),
        surfaceContainerLowest = surfaceContainerLowest.tinted(PAGE_TINT),
        surfaceContainerLow = surfaceContainerLow.tinted(TILES_BARS_TINT),
        surfaceContainer = surfaceContainer.tinted(TILES_BARS_TINT),
        surfaceContainerHigh = surfaceContainerHigh.tinted(RAISED_TINT),
        surfaceContainerHighest = surfaceContainerHighest.tinted(RAISED_TINT),
    )
}

private const val PAGE_TINT = 0.04f
private const val RAISED_TINT = 0.30f

/** Game tiles and the top and bottom bars. */
private const val TILES_BARS_TINT = 0.38f
private const val SETTINGS_CARD_TINT = 0.20f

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
