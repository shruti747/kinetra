package com.kinetra.app.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.kinetra.app.data.AppearanceDto
import com.kinetra.app.data.AppearanceUpdateRequest
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * User-selectable appearance mode across KINETRA.
 */
enum class ThemeMode(val displayName: String, val subtitle: String) {
    LIGHT("Light Mode", "Off-white & crisp cards"),
    DARK("Dark Mode", "Matte black & charcoal"),
    SYSTEM("System Default", "Follows device setting")
}

/**
 * Curated athletic color palettes restored from KINETRA brand history.
 * KINETRA Maroon (#85002B) is the official default brand identity.
 */
enum class AccentPalette(
    val displayName: String,
    val tagline: String,
    val primaryLight: Color,
    val secondaryLight: Color,
    val primaryDark: Color,
    val secondaryDark: Color,
    val onPrimaryLight: Color,
    val onPrimaryDark: Color,
    val tintContainerLight: Color,
    val tintContainerDark: Color,
    val previewSwatches: List<Color>
) {
    KINETRA_MAROON(
        displayName = "KINETRA Maroon (Default)",
        tagline = "Official deep wine & blush",
        primaryLight = Color(0xFF85002B),
        secondaryLight = Color(0xFF26000D),
        primaryDark = Color(0xFF85002B),
        secondaryDark = Color(0xFFD65A75),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFFFFFFFF),
        tintContainerLight = Color(0xFFFFF0F4),
        tintContainerDark = Color(0xFF26000D),
        previewSwatches = listOf(Color(0xFF85002B), Color(0xFF26000D), Color(0xFFFFF0F4))
    ),
    OBSIDIAN_CRIMSON(
        displayName = "Obsidian Dark",
        tagline = "Monochrome charcoal & dark slate",
        primaryLight = Color(0xFF1C1E26),
        secondaryLight = Color(0xFF85002B),
        primaryDark = Color(0xFF85002B),
        secondaryDark = Color(0xFFE07A90),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFFFFFFFF),
        tintContainerLight = Color(0xFFF4F4F6),
        tintContainerDark = Color(0xFF1C1E26),
        previewSwatches = listOf(Color(0xFF1C1E26), Color(0xFF2A2D38), Color(0xFF85002B))
    ),
    DEEP_WINE(
        displayName = "Deep Wine",
        tagline = "Rich burgundy & warm maroon",
        primaryLight = Color(0xFF5E0017),
        secondaryLight = Color(0xFF85002B),
        primaryDark = Color(0xFF85002B),
        secondaryDark = Color(0xFFD65A75),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFFFFFFFF),
        tintContainerLight = Color(0xFFFFF0F4),
        tintContainerDark = Color(0xFF26000D),
        previewSwatches = listOf(Color(0xFF5E0017), Color(0xFF85002B), Color(0xFF26000D))
    ),
    ELECTRIC_CYAN(
        displayName = "Electric Cyan",
        tagline = "Vibrant athletic cyan & ice",
        primaryLight = Color(0xFF0096B4),
        secondaryLight = Color(0xFF0077B6),
        primaryDark = Color(0xFF00E5FF),
        secondaryDark = Color(0xFF00B4D8),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFF0A0A0A),
        tintContainerLight = Color(0xFFE8F8FA),
        tintContainerDark = Color(0xFF04141E),
        previewSwatches = listOf(Color(0xFF00E5FF), Color(0xFF0096B4), Color(0xFF0077B6))
    ),
    OCEAN_BREEZE(
        displayName = "Ocean Breeze",
        tagline = "Deep athletic navy & azure",
        primaryLight = Color(0xFF0284C7),
        secondaryLight = Color(0xFF0369A1),
        primaryDark = Color(0xFF38BDF8),
        secondaryDark = Color(0xFF0284C7),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFF0A0A0A),
        tintContainerLight = Color(0xFFEBF6FD),
        tintContainerDark = Color(0xFF04111E),
        previewSwatches = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF0C4A6E))
    ),
    FRESH_MINT(
        displayName = "Fresh Mint",
        tagline = "Athletic emerald & fresh mint",
        primaryLight = Color(0xFF1B5E3F),
        secondaryLight = Color(0xFF059669),
        primaryDark = Color(0xFF10B981),
        secondaryDark = Color(0xFF34D399),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFF0A0A0A),
        tintContainerLight = Color(0xFFEDF7F2),
        tintContainerDark = Color(0xFF04140D),
        previewSwatches = listOf(Color(0xFF10B981), Color(0xFF1B5E3F), Color(0xFF34D399))
    ),
    SUNSET_GLOW(
        displayName = "Sunset Glow",
        tagline = "Warm athletic bronze & sunset amber",
        primaryLight = Color(0xFFC2410C),
        secondaryLight = Color(0xFF9A3412),
        primaryDark = Color(0xFFFF6B00),
        secondaryDark = Color(0xFFFBBF24),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFF0A0A0A),
        tintContainerLight = Color(0xFFFFF4EC),
        tintContainerDark = Color(0xFF140A06),
        previewSwatches = listOf(Color(0xFFFF6B00), Color(0xFFC2410C), Color(0xFFFBBF24))
    ),
    ATHLETIC_RED(
        displayName = "Athletic Red",
        tagline = "High-energy racing crimson & red",
        primaryLight = Color(0xFFB91C1C),
        secondaryLight = Color(0xFF991B1B),
        primaryDark = Color(0xFFEF4444),
        secondaryDark = Color(0xFFF87171),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFFFFFFFF),
        tintContainerLight = Color(0xFFFEF2F2),
        tintContainerDark = Color(0xFF240A0A),
        previewSwatches = listOf(Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFFF87171))
    ),
    ATHLETIC_PURPLE(
        displayName = "Neon Purple",
        tagline = "Dynamic electric violet & purple",
        primaryLight = Color(0xFF6D28D9),
        secondaryLight = Color(0xFF5B21B6),
        primaryDark = Color(0xFF8B5CF6),
        secondaryDark = Color(0xFFA78BFA),
        onPrimaryLight = Color(0xFFFFFFFF),
        onPrimaryDark = Color(0xFFFFFFFF),
        tintContainerLight = Color(0xFFF5F3FF),
        tintContainerDark = Color(0xFF180A28),
        previewSwatches = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9), Color(0xFFA78BFA))
    )
}

/**
 * Visual style presets that adjust corner roundness, border weight, and surface depth.
 */
enum class VisualStyle(
    val displayName: String,
    val subtitle: String,
    val cardCornerDp: Float,
    val buttonCornerDp: Float,
    val chipCornerDp: Float,
    val borderWidthDp: Float,
    val cardElevationDp: Float,
    val accentTintAlpha: Float
) {
    CLEAN_MINIMAL(
        displayName = "Clean & Minimal",
        subtitle = "Crisp geometry & quiet borders",
        cardCornerDp = 16f,
        buttonCornerDp = 26f,
        chipCornerDp = 12f,
        borderWidthDp = 1.0f,
        cardElevationDp = 0f,
        accentTintAlpha = 0.05f
    ),
    ROUNDED_SOFT(
        displayName = "Rounded & Soft",
        subtitle = "Smooth curves & gentle depth",
        cardCornerDp = 20f,
        buttonCornerDp = 28f,
        chipCornerDp = 16f,
        borderWidthDp = 1.0f,
        cardElevationDp = 2f,
        accentTintAlpha = 0.08f
    ),
    ENERGETIC_VIBRANT(
        displayName = "Bold & Sporty",
        subtitle = "Pronounced frames & rich accents",
        cardCornerDp = 14f,
        buttonCornerDp = 22f,
        chipCornerDp = 10f,
        borderWidthDp = 1.4f,
        cardElevationDp = 3f,
        accentTintAlpha = 0.12f
    )
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.KINETRA_MAROON,
    val visualStyle: VisualStyle = VisualStyle.CLEAN_MINIMAL
)

/**
 * Persistent preference manager for KINETRA appearance settings.
 * Restores synchronously on app startup so every screen matches immediately.
 * Synchronizes appearance preferences bidirectionally per user account.
 */
object AppearanceManager {
    private const val TAG = "KinetraAppearance"
    private const val PREFS_NAME = "kinetra_appearance_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_PALETTE = "accent_palette"
    private const val KEY_VISUAL_STYLE = "visual_style"
    private const val KEY_UPDATED_AT = "updated_at"

    private var prefs: SharedPreferences? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _settings = MutableStateFlow(AppearanceSettings())
    val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    fun initialize(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        val themeMode = sp.getString(KEY_THEME_MODE, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.LIGHT

        val accentPalette = sp.getString(KEY_ACCENT_PALETTE, null)
            ?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
            ?: AccentPalette.KINETRA_MAROON

        val visualStyle = sp.getString(KEY_VISUAL_STYLE, null)
            ?.let { runCatching { VisualStyle.valueOf(it) }.getOrNull() }
            ?: VisualStyle.CLEAN_MINIMAL

        val restored = AppearanceSettings(
            themeMode = themeMode,
            accentPalette = accentPalette,
            visualStyle = visualStyle
        )
        _settings.value = restored
        KinetraDynamicTokens.update(restored, KinetraDynamicTokens.isSystemDark)

        val userId = SessionManager.getCurrentUserId()
        if (userId > 0) {
            scope.launch {
                syncWithBackend(userId)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val updated = _settings.value.copy(themeMode = mode)
        _settings.value = updated
        prefs?.edit()?.putString(KEY_THEME_MODE, mode.name)?.apply()
        KinetraDynamicTokens.update(updated, KinetraDynamicTokens.isSystemDark)
        pushToBackendIfLoggedIn(updated)
    }

    fun setAccentPalette(palette: AccentPalette) {
        val updated = _settings.value.copy(accentPalette = palette)
        _settings.value = updated
        prefs?.edit()?.putString(KEY_ACCENT_PALETTE, palette.name)?.apply()
        KinetraDynamicTokens.update(updated, KinetraDynamicTokens.isSystemDark)
        pushToBackendIfLoggedIn(updated)
    }

    fun setVisualStyle(style: VisualStyle) {
        val updated = _settings.value.copy(visualStyle = style)
        _settings.value = updated
        prefs?.edit()?.putString(KEY_VISUAL_STYLE, style.name)?.apply()
        KinetraDynamicTokens.update(updated, KinetraDynamicTokens.isSystemDark)
        pushToBackendIfLoggedIn(updated)
    }

    /**
     * Synchronizes user's saved appearance from the backend when logging in.
     */
    suspend fun syncOnLogin(context: Context, userId: Int): AppearanceSettings = withContext(Dispatchers.IO) {
        if (userId <= 0) return@withContext _settings.value
        try {
            Log.d(TAG, "Fetching appearance preferences on login for userId=$userId")
            val response = RetrofitClient.kinetraApi.getAppearance(userId)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()?.appearance
                if (dto != null) {
                    val mode = runCatching { ThemeMode.valueOf(dto.theme_mode) }.getOrDefault(ThemeMode.LIGHT)
                    val palette = parsePalette(dto.accent_color)
                    val style = runCatching { VisualStyle.valueOf(dto.visual_style) }.getOrDefault(VisualStyle.CLEAN_MINIMAL)

                    val cloudSettings = AppearanceSettings(
                        themeMode = mode,
                        accentPalette = palette,
                        visualStyle = style
                    )

                    withContext(Dispatchers.Main) {
                        _settings.value = cloudSettings
                        KinetraDynamicTokens.update(cloudSettings, KinetraDynamicTokens.isSystemDark)
                    }

                    prefs?.edit()
                        ?.putString(KEY_THEME_MODE, mode.name)
                        ?.putString(KEY_ACCENT_PALETTE, palette.name)
                        ?.putString(KEY_VISUAL_STYLE, style.name)
                        ?.putString(KEY_UPDATED_AT, dto.updated_at.orEmpty())
                        ?.apply()

                    Log.d(TAG, "Appearance synchronized from backend for user $userId: mode=${mode.name}, palette=${palette.name}")
                    return@withContext cloudSettings
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync appearance from backend on login: ${e.message}")
        }
        return@withContext _settings.value
    }

    /**
     * Clears cached user appearance upon logout, reverting safely to official brand default.
     */
    fun onLogout(context: Context) {
        val defaultSettings = AppearanceSettings(
            themeMode = ThemeMode.LIGHT,
            accentPalette = AccentPalette.KINETRA_MAROON,
            visualStyle = VisualStyle.CLEAN_MINIMAL
        )
        _settings.value = defaultSettings
        prefs?.edit()
            ?.putString(KEY_THEME_MODE, defaultSettings.themeMode.name)
            ?.putString(KEY_ACCENT_PALETTE, defaultSettings.accentPalette.name)
            ?.putString(KEY_VISUAL_STYLE, defaultSettings.visualStyle.name)
            ?.apply()
        KinetraDynamicTokens.update(defaultSettings, KinetraDynamicTokens.isSystemDark)
        Log.d(TAG, "Appearance reset to default upon logout.")
    }

    private fun pushToBackendIfLoggedIn(settings: AppearanceSettings) {
        val userId = SessionManager.getCurrentUserId()
        if (userId <= 0) return
        scope.launch {
            try {
                val request = AppearanceUpdateRequest(
                    user_id = userId,
                    theme_mode = settings.themeMode.name,
                    accent_color = settings.accentPalette.name,
                    visual_style = settings.visualStyle.name,
                    theme_palette = settings.accentPalette.name
                )
                val response = RetrofitClient.kinetraApi.updateAppearance(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()?.appearance
                    prefs?.edit()?.putString(KEY_UPDATED_AT, dto?.updated_at.orEmpty())?.apply()
                    Log.d(TAG, "Appearance preference pushed to backend for user $userId: palette=${settings.accentPalette.name}")
                } else {
                    Log.w(TAG, "Backend appearance update unsuccessful: code=${response.code()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Network error updating appearance on backend: ${e.message}")
            }
        }
    }

    private suspend fun syncWithBackend(userId: Int) {
        try {
            val response = RetrofitClient.kinetraApi.getAppearance(userId)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()?.appearance
                if (dto != null) {
                    val mode = runCatching { ThemeMode.valueOf(dto.theme_mode) }.getOrDefault(_settings.value.themeMode)
                    val palette = parsePalette(dto.accent_color)
                    val style = runCatching { VisualStyle.valueOf(dto.visual_style) }.getOrDefault(_settings.value.visualStyle)

                    val updated = AppearanceSettings(
                        themeMode = mode,
                        accentPalette = palette,
                        visualStyle = style
                    )

                    withContext(Dispatchers.Main) {
                        _settings.value = updated
                        KinetraDynamicTokens.update(updated, KinetraDynamicTokens.isSystemDark)
                    }

                    prefs?.edit()
                        ?.putString(KEY_THEME_MODE, mode.name)
                        ?.putString(KEY_ACCENT_PALETTE, palette.name)
                        ?.putString(KEY_VISUAL_STYLE, style.name)
                        ?.putString(KEY_UPDATED_AT, dto.updated_at.orEmpty())
                        ?.apply()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Background appearance fetch failed: ${e.message}")
        }
    }

    private fun parsePalette(raw: String?): AccentPalette {
        if (raw.isNullOrBlank()) return AccentPalette.KINETRA_MAROON
        return when (raw.uppercase()) {
            "KINETRA_MAROON", "BURGUNDY", "MAROON" -> AccentPalette.KINETRA_MAROON
            "OBSIDIAN_CRIMSON", "OBSIDIAN_GRAPHITE", "OBSIDIAN" -> AccentPalette.OBSIDIAN_CRIMSON
            "DEEP_WINE" -> AccentPalette.DEEP_WINE
            "ELECTRIC_CYAN" -> AccentPalette.ELECTRIC_CYAN
            "OCEAN_BREEZE" -> AccentPalette.OCEAN_BREEZE
            "FRESH_MINT", "FOREST_ENDURANCE", "EMERALD_FOREST" -> AccentPalette.FRESH_MINT
            "SUNSET_GLOW", "WARM_BRONZE" -> AccentPalette.SUNSET_GLOW
            "ATHLETIC_RED" -> AccentPalette.ATHLETIC_RED
            "ATHLETIC_PURPLE", "NEON_PURPLE" -> AccentPalette.ATHLETIC_PURPLE
            else -> runCatching { AccentPalette.valueOf(raw) }.getOrDefault(AccentPalette.KINETRA_MAROON)
        }
    }
}
