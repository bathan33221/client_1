package com.safi.business.ui.theme

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ============================================================================
// PERSISTENT THEME MODE MANAGEMENT (LIGHT / DARK / SYSTEM DEFAULT)
// ============================================================================

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode");

    companion object {
        fun fromStorage(raw: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
        }
    }
}

object ThemePreferences {
    private const val PREFS_NAME = "safi_theme_prefs"
    private const val KEY_THEME_MODE = "selected_theme_mode"

    @Volatile
    private var modeFlow: MutableStateFlow<ThemeMode>? = null

    private fun ensureFlow(context: Context): MutableStateFlow<ThemeMode> {
        return modeFlow ?: synchronized(this) {
            modeFlow ?: run {
                val appCtx = context.applicationContext
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val saved = ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name))
                MutableStateFlow(saved).also { modeFlow = it }
            }
        }
    }

    fun getThemeMode(context: Context): ThemeMode = ensureFlow(context).value

    fun observeThemeMode(context: Context): StateFlow<ThemeMode> = ensureFlow(context).asStateFlow()

    fun setThemeMode(context: Context, mode: ThemeMode) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
        ensureFlow(appCtx).value = mode
    }

    fun toggleLightDark(context: Context, currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(context, next)
    }
}

// ============================================================================
// GUJJAR BUSINESS SIGNATURE PALETTE (RED + ROYAL BLUE + NAVY DARK / CRISP LIGHT)
// ============================================================================

@Immutable
data class SafiExtendedColors(
    val bgCanvas: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val borderSubtle: Color,
    val emerald: Color,          // Primary Brand Red (#E11D2E)
    val emeraldContainer: Color,
    val cyan: Color,             // Secondary Royal Blue (#1E40AF / #2563EB)
    val cyanContainer: Color,
    val gold: Color,
    val goldContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean
)

private val LightExtendedColors = SafiExtendedColors(
    bgCanvas = Color(0xFFF4F7FC),
    bgCard = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFEFF3FA),
    borderSubtle = Color(0xFFD5DFEE),
    emerald = Color(0xFFE11D2E),          // Brand Red
    emeraldContainer = Color(0xFFFEE2E2),
    cyan = Color(0xFF1E40AF),             // Brand Royal Blue
    cyanContainer = Color(0xFFDBEAFE),
    gold = Color(0xFFD97706),
    goldContainer = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEE2E2),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    isDark = false
)

private val DarkExtendedColors = SafiExtendedColors(
    bgCanvas = Color(0xFF0B132B),          // Deep Navy Canvas
    bgCard = Color(0xFF151F38),            // Navy Slate Card
    bgElevated = Color(0xFF1C2948),        // Elevated Navy Input / Tile
    borderSubtle = Color(0xFF283A63),
    emerald = Color(0xFFE11D2E),           // Brand Red
    emeraldContainer = Color(0xFF4C0D16),
    cyan = Color(0xFF2563EB),              // Brand Royal Blue
    cyanContainer = Color(0xFF172554),
    gold = Color(0xFFF59E0B),
    goldContainer = Color(0xFF78350F),
    danger = Color(0xFFEF4444),
    dangerContainer = Color(0xFF7F1D1D),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFF78350F),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA5B4CE),
    textMuted = Color(0xFF6E82A3),
    isDark = true
)

private val SafiLightColorScheme = lightColorScheme(
    primary = Color(0xFFE11D2E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEE2E2),
    onPrimaryContainer = Color(0xFF7F1D1D),
    secondary = Color(0xFF1E40AF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEFF3FA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD5DFEE),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val SafiDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE11D2E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4C0D16),
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = Color(0xFFDBEAFE),
    background = Color(0xFF0B132B),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF151F38),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1C2948),
    onSurfaceVariant = Color(0xFFA5B4CE),
    outline = Color(0xFF283A63),
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF)
)

val LocalSafiColors = staticCompositionLocalOf { DarkExtendedColors }

object SafiThemeTokens {
    val colors: SafiExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSafiColors.current
}

private val SafiTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.3.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun SafiTheme(
    themeMode: ThemeMode? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val persistedMode by ThemePreferences.observeThemeMode(context).collectAsState()
    val activeMode = themeMode ?: persistedMode

    val useDark = when (activeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val targetExtended = if (useDark) DarkExtendedColors else LightExtendedColors
    val animSpec = tween<Color>(durationMillis = 200)

    val animatedBgCanvas by animateColorAsState(targetExtended.bgCanvas, animSpec, label = "bgCanvas")
    val animatedBgCard by animateColorAsState(targetExtended.bgCard, animSpec, label = "bgCard")
    val animatedBgElevated by animateColorAsState(targetExtended.bgElevated, animSpec, label = "bgElevated")
    val animatedBorder by animateColorAsState(targetExtended.borderSubtle, animSpec, label = "border")
    val animatedTextPrimary by animateColorAsState(targetExtended.textPrimary, animSpec, label = "textPrimary")
    val animatedTextSecondary by animateColorAsState(targetExtended.textSecondary, animSpec, label = "textSecondary")

    val resolvedExtended = targetExtended.copy(
        bgCanvas = animatedBgCanvas,
        bgCard = animatedBgCard,
        bgElevated = animatedBgElevated,
        borderSubtle = animatedBorder,
        textPrimary = animatedTextPrimary,
        textSecondary = animatedTextSecondary
    )

    val baseScheme = if (useDark) SafiDarkColorScheme else SafiLightColorScheme
    val animatedScheme = baseScheme.copy(
        background = animatedBgCanvas,
        surface = animatedBgCard,
        surfaceVariant = animatedBgElevated,
        outline = animatedBorder,
        onBackground = animatedTextPrimary,
        onSurface = animatedTextPrimary,
        onSurfaceVariant = animatedTextSecondary
    )

    CompositionLocalProvider(LocalSafiColors provides resolvedExtended) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = SafiTypography,
            content = content
        )
    }
}

// ============================================================================
// BACKWARD-COMPATIBLE CONSTANTS & HELPERS (PRESERVED FOR EXISTING SCREENS)
// ============================================================================

val ObsidianBg = Color(0xFF0B132B)
val SlateCard = Color(0xFF151F38)
val SlateElevated = Color(0xFF1C2948)
val BorderStrokeDark = Color(0xFF283A63)
val EmeraldPrimary = Color(0xFFE11D2E)
val EmeraldDeep = Color(0xFF991B1B)
val CyanAccent = Color(0xFF2563EB)
val AdminGold = Color(0xFFF59E0B)
val DangerRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFA5B4CE)

fun countryFlagForPrefix(prefix: String): String {
    val clean = prefix.filter { it.isDigit() }
    return when {
        clean.startsWith("213") -> "🇩🇿"
        clean.startsWith("92") -> "🇵🇰"
        clean.startsWith("94") -> "🇱🇰"
        clean.startsWith("254") -> "🇰🇪"
        clean.startsWith("60") -> "🇲🇾"
        clean.startsWith("216") -> "🇹🇳"
        clean.startsWith("263") -> "🇿🇼"
        clean.startsWith("255") -> "🇹🇿"
        clean.startsWith("269") -> "🇰🇲"
        clean.startsWith("972") -> "🇮🇱"
        clean.startsWith("977") -> "🇳🇵"
        clean.startsWith("44") -> "🇬🇧"
        clean.startsWith("1") -> "🇺🇸"
        clean.startsWith("91") -> "🇮🇳"
        clean.startsWith("880") -> "🇧🇩"
        else -> "🌐"
    }
}
