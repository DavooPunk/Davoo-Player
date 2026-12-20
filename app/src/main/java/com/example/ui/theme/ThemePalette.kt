package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.CustomThemeColors
import com.example.model.CustomizableColorSlot
import com.example.model.ThemePreset
import com.example.model.UiCustomizationConfig
import com.example.model.UiDesignPreset
import com.example.model.UiThemeMode
import kotlin.math.max
import kotlin.math.min

@Immutable
data class DesignPresetVisualTokens(
    val isGlassChrome: Boolean = false,
    val isAmoledSurface: Boolean = false,
    val glassSurfaceAlpha: Float = 0.74f,
    val glassBorderAlpha: Float = 0.22f,
    val cardCornerDp: Int = 18,
    val artCornerDp: Int = 10,
    val artistCircular: Boolean = false,
    val denseRows: Boolean = false,
    val flushMiniProgress: Boolean = true,
    val lyricsUseVibrantCard: Boolean = false,
    val lyricsUseCachedGradient: Boolean = false,
    val lyricsBottomControls: Boolean = false,
    val nowPlayingCenterHeader: Boolean = false,
    val nowPlayingInlineActions: Boolean = false,
    val nowPlayingPullUpQueue: Boolean = false
)

@Immutable
data class ResolvedThemePalette(
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val primaryText: Color,
    val isDark: Boolean,
    val isCopperDefaultDark: Boolean = false
)

object ThemePalette {

    private val davooTokens = DesignPresetVisualTokens()
    private val streamGreenTokens = DesignPresetVisualTokens(
        isGlassChrome = false,
        isAmoledSurface = false,
        cardCornerDp = 10,
        artCornerDp = 6,
        artistCircular = true,
        denseRows = true,
        flushMiniProgress = true,
        lyricsUseVibrantCard = true,
        lyricsUseCachedGradient = false,
        lyricsBottomControls = false,
        nowPlayingCenterHeader = false,
        nowPlayingInlineActions = false,
        nowPlayingPullUpQueue = false
    )
    private val liquidGlassTokens = DesignPresetVisualTokens(
        isGlassChrome = true,
        isAmoledSurface = false,
        glassSurfaceAlpha = 0.68f,
        glassBorderAlpha = 0.28f,
        cardCornerDp = 24,
        artCornerDp = 16,
        artistCircular = true,
        denseRows = false,
        flushMiniProgress = false,
        lyricsUseVibrantCard = false,
        lyricsUseCachedGradient = true,
        lyricsBottomControls = false,
        nowPlayingCenterHeader = true,
        nowPlayingInlineActions = false,
        nowPlayingPullUpQueue = false
    )
    private val darkTubeTokens = DesignPresetVisualTokens(
        isGlassChrome = false,
        isAmoledSurface = true,
        cardCornerDp = 10,
        artCornerDp = 4,
        artistCircular = false,
        denseRows = true,
        flushMiniProgress = true,
        lyricsUseVibrantCard = false,
        lyricsUseCachedGradient = false,
        lyricsBottomControls = true,
        nowPlayingCenterHeader = false,
        nowPlayingInlineActions = true,
        nowPlayingPullUpQueue = true
    )

    fun designPresetTokens(preset: UiDesignPreset): DesignPresetVisualTokens = when (preset) {
        UiDesignPreset.DAVOO_ORIGINAL -> davooTokens
        UiDesignPreset.STREAM_GREEN -> streamGreenTokens
        UiDesignPreset.LIQUID_GLASS -> liquidGlassTokens
        UiDesignPreset.DARK_TUBE -> darkTubeTokens
    }

    /** Returns [primary, secondary, background, surface] preview swatches for Settings preset cards. */
    fun designPresetPreviewColors(preset: UiDesignPreset): List<Color> = when (preset) {
        UiDesignPreset.DAVOO_ORIGINAL -> listOf(CopperAmber, LosslessCyan, ObsidianBg, ObsidianSurface)
        UiDesignPreset.STREAM_GREEN -> listOf(Color(0xFF1DB954), Color(0xFF1ED760), Color(0xFF121212), Color(0xFF282828))
        UiDesignPreset.LIQUID_GLASS -> listOf(Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF1B1530), Color(0xFF282C42))
        UiDesignPreset.DARK_TUBE -> listOf(Color(0xFFFF0033), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF181818))
    }

    fun wcagContrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun bestContrastingTextColor(
        background: Color,
        preferDark: Color = InkCharcoal,
        preferLight: Color = CreamWhite
    ): Color {
        val darkRatio = wcagContrastRatio(preferDark, background)
        val lightRatio = wcagContrastRatio(preferLight, background)
        return if (darkRatio >= lightRatio) preferDark else preferLight
    }

    fun ensureMinimumContrast(
        desiredFg: Color,
        background: Color,
        minRatio: Float = 4.5f
    ): Color {
        if (wcagContrastRatio(desiredFg, background) >= minRatio) return desiredFg
        val targetInk = bestContrastingTextColor(background)
        var step = 0.15f
        while (step <= 1f) {
            val candidate = lerp(desiredFg, targetInk, step)
            if (wcagContrastRatio(candidate, background) >= minRatio) {
                return candidate
            }
            step += 0.15f
        }
        return targetInk
    }

    fun resolveDarkFlag(mode: AppThemeMode, isSystemDark: Boolean): Boolean {
        return when (mode) {
            AppThemeMode.DARK -> true
            AppThemeMode.LIGHT -> false
            AppThemeMode.SYSTEM -> isSystemDark
        }
    }

    fun resolveDarkFlag(mode: UiThemeMode, isSystemDark: Boolean): Boolean {
        return when (mode) {
            UiThemeMode.DARK, UiThemeMode.AMOLED -> true
            UiThemeMode.LIGHT -> false
            UiThemeMode.SYSTEM -> isSystemDark
        }
    }

    fun presetPalette(preset: ThemePreset, isDark: Boolean): ResolvedThemePalette {
        return when (preset) {
            ThemePreset.COPPER_AMBER -> if (isDark) {
                ResolvedThemePalette(
                    primary = CopperAmber,
                    secondary = LosslessCyan,
                    background = ObsidianBg,
                    surface = ObsidianSurface,
                    primaryText = CreamWhite,
                    isDark = true,
                    isCopperDefaultDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = DeepBronze,
                    secondary = Color(0xFF0284C7),
                    background = WarmIvoryBg,
                    surface = WarmIvorySurface,
                    primaryText = InkCharcoal,
                    isDark = false
                )
            }

            ThemePreset.LOSSLESS_CYAN -> if (isDark) {
                ResolvedThemePalette(
                    primary = LosslessCyan,
                    secondary = CopperAmber,
                    background = Color(0xFF091118),
                    surface = Color(0xFF101C26),
                    primaryText = Color(0xFFF1F5F9),
                    isDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = Color(0xFF0284C7),
                    secondary = Color(0xFFD97706),
                    background = Color(0xFFF3F8FC),
                    surface = Color(0xFFFFFFFF),
                    primaryText = Color(0xFF0F172A),
                    isDark = false
                )
            }

            ThemePreset.EMERALD -> if (isDark) {
                ResolvedThemePalette(
                    primary = Color(0xFF10B981),
                    secondary = Color(0xFF38BDF8),
                    background = Color(0xFF091310),
                    surface = Color(0xFF101F1A),
                    primaryText = Color(0xFFECFDF5),
                    isDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = Color(0xFF047857),
                    secondary = Color(0xFF0284C7),
                    background = Color(0xFFF3FAF7),
                    surface = Color(0xFFFFFFFF),
                    primaryText = Color(0xFF0D211A),
                    isDark = false
                )
            }

            ThemePreset.NEON_VIOLET -> if (isDark) {
                ResolvedThemePalette(
                    primary = Color(0xFFA855F7),
                    secondary = Color(0xFF22D3EE),
                    background = Color(0xFF100C18),
                    surface = Color(0xFF191326),
                    primaryText = Color(0xFFF5F3FF),
                    isDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = Color(0xFF7C3AED),
                    secondary = Color(0xFF0891B2),
                    background = Color(0xFFF7F5FC),
                    surface = Color(0xFFFFFFFF),
                    primaryText = Color(0xFF1C142B),
                    isDark = false
                )
            }

            ThemePreset.CRIMSON -> if (isDark) {
                ResolvedThemePalette(
                    primary = Color(0xFFF43F5E),
                    secondary = Color(0xFFFB923C),
                    background = Color(0xFF150B0F),
                    surface = Color(0xFF211218),
                    primaryText = Color(0xFFFFF1F2),
                    isDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = Color(0xFFBE123C),
                    secondary = Color(0xFFC2410C),
                    background = Color(0xFFFCF5F6),
                    surface = Color(0xFFFFFFFF),
                    primaryText = Color(0xFF271017),
                    isDark = false
                )
            }

            ThemePreset.MONOCHROME -> if (isDark) {
                ResolvedThemePalette(
                    primary = Color(0xFFE5E7EB),
                    secondary = Color(0xFF9CA3AF),
                    background = Color(0xFF0A0A0C),
                    surface = Color(0xFF141418),
                    primaryText = Color(0xFFF9FAFB),
                    isDark = true
                )
            } else {
                ResolvedThemePalette(
                    primary = Color(0xFF1F2937),
                    secondary = Color(0xFF4B5563),
                    background = Color(0xFFF5F5F6),
                    surface = Color(0xFFFFFFFF),
                    primaryText = Color(0xFF111827),
                    isDark = false
                )
            }

            ThemePreset.CUSTOM -> presetPalette(ThemePreset.COPPER_AMBER, isDark)
        }
    }

    fun resolve(
        appearance: AppearancePreferences,
        isSystemDark: Boolean
    ): ResolvedThemePalette {
        val requestedDark = resolveDarkFlag(appearance.themeMode, isSystemDark)
        if (appearance.preset != ThemePreset.CUSTOM) {
            return presetPalette(appearance.preset, requestedDark)
        }
        val bg = Color(appearance.customColors.backgroundArgb.toInt())
        val surface = Color(appearance.customColors.surfaceArgb.toInt())
        val primary = Color(appearance.customColors.primaryArgb.toInt())
        val secondary = Color(appearance.customColors.secondaryArgb.toInt())
        val isBgDark = bg.luminance() <= 0.45f
        val textColor = appearance.customColors.textArgb?.let { Color(it.toInt()) }
            ?: bestContrastingTextColor(bg)
        return ResolvedThemePalette(
            primary = primary,
            secondary = secondary,
            background = bg,
            surface = surface,
            primaryText = textColor,
            isDark = isBgDark,
            isCopperDefaultDark = false
        )
    }

    fun resolve(
        config: UiCustomizationConfig,
        isSystemDark: Boolean
    ): ResolvedThemePalette {
        val base = resolve(config.toAppearancePreferences(), isSystemDark)
        if (config.themeMode != UiThemeMode.AMOLED) {
            return base
        }
        return base.copy(
            background = Color.Black,
            surface = if (config.preset == ThemePreset.CUSTOM) {
                lerp(Color.Black, base.surface, 0.45f)
            } else {
                Color(0xFF0A0A0D)
            },
            primaryText = if (config.preset == ThemePreset.CUSTOM && config.customColors.textArgb != null) {
                Color(config.customColors.textArgb.toInt())
            } else {
                bestContrastingTextColor(Color.Black)
            },
            isDark = true
        )
    }

    fun seedCustomColorsFromPreset(
        preset: ThemePreset,
        isDark: Boolean
    ): CustomThemeColors {
        val base = presetPalette(
            preset = if (preset == ThemePreset.CUSTOM) ThemePreset.COPPER_AMBER else preset,
            isDark = isDark
        )
        return CustomThemeColors(
            primaryArgb = base.primary.toArgb().toLong() and 0xFFFFFFFFL,
            secondaryArgb = base.secondary.toArgb().toLong() and 0xFFFFFFFFL,
            backgroundArgb = base.background.toArgb().toLong() and 0xFFFFFFFFL,
            surfaceArgb = base.surface.toArgb().toLong() and 0xFFFFFFFFL,
            textArgb = null
        )
    }

    fun adaptCustomSurfacesToMode(
        current: CustomThemeColors,
        targetDark: Boolean
    ): CustomThemeColors {
        val currentBgDark = Color(current.backgroundArgb.toInt()).luminance() <= 0.45f
        if (currentBgDark == targetDark) return current
        val base = presetPalette(ThemePreset.COPPER_AMBER, targetDark)
        return current.copy(
            backgroundArgb = base.background.toArgb().toLong() and 0xFFFFFFFFL,
            surfaceArgb = base.surface.toArgb().toLong() and 0xFFFFFFFFL,
            textArgb = null
        )
    }

    fun slotValueArgb(
        colors: CustomThemeColors,
        slot: CustomizableColorSlot,
        resolvedFallbackTextColor: Color
    ): Long {
        return when (slot) {
            CustomizableColorSlot.PRIMARY -> colors.primaryArgb
            CustomizableColorSlot.SECONDARY -> colors.secondaryArgb
            CustomizableColorSlot.BACKGROUND -> colors.backgroundArgb
            CustomizableColorSlot.SURFACE -> colors.surfaceArgb
            CustomizableColorSlot.TEXT -> colors.textArgb ?: (resolvedFallbackTextColor.toArgb().toLong() and 0xFFFFFFFFL)
        }
    }

    fun updateSlot(
        colors: CustomThemeColors,
        slot: CustomizableColorSlot,
        newArgb: Long?
    ): CustomThemeColors {
        val safeArgb = newArgb?.let { (it and 0x00FFFFFFL) or 0xFF000000L }
        return when (slot) {
            CustomizableColorSlot.PRIMARY -> colors.copy(primaryArgb = safeArgb ?: colors.primaryArgb)
            CustomizableColorSlot.SECONDARY -> colors.copy(secondaryArgb = safeArgb ?: colors.secondaryArgb)
            CustomizableColorSlot.BACKGROUND -> colors.copy(backgroundArgb = safeArgb ?: colors.backgroundArgb)
            CustomizableColorSlot.SURFACE -> colors.copy(surfaceArgb = safeArgb ?: colors.surfaceArgb)
            CustomizableColorSlot.TEXT -> colors.copy(textArgb = safeArgb)
        }
    }

    fun buildColorScheme(
        palette: ResolvedThemePalette,
        amoledPureBlack: Boolean = false
    ): ColorScheme {
        if (palette.isCopperDefaultDark) {
            val bg = if (amoledPureBlack) Color.Black else ObsidianBg
            val surf = if (amoledPureBlack) Color(0xFF09090C) else ObsidianSurface
            val surfElev = if (amoledPureBlack) Color(0xFF111116) else ObsidianSurfaceElevated
            val surfHigh = if (amoledPureBlack) Color(0xFF18181F) else ObsidianSurfaceHighest
            return darkColorScheme(
                primary = CopperAmber,
                onPrimary = OnCopperAmber,
                primaryContainer = CopperAmberContainer,
                onPrimaryContainer = CopperAmberBright,
                secondary = LosslessCyan,
                onSecondary = bg,
                secondaryContainer = LosslessCyanContainer,
                onSecondaryContainer = LosslessCyan,
                tertiary = CopperAmberBright,
                background = bg,
                onBackground = CreamWhite,
                surface = surf,
                onSurface = CreamWhite,
                surfaceVariant = surfElev,
                onSurfaceVariant = SlateMuted,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surf,
                surfaceContainer = surfElev,
                surfaceContainerHigh = surfHigh,
                surfaceContainerHighest = surfHigh,
                outline = ObsidianBorder,
                outlineVariant = ObsidianBorder.copy(alpha = 0.6f),
                error = CoralError,
                onError = bg
            )
        }

        val bg = palette.background
        val surface = palette.surface
        val primary = palette.primary
        val secondary = palette.secondary
        val textOnBg = ensureMinimumContrast(palette.primaryText, bg, minRatio = 4.5f)
        val textOnSurface = ensureMinimumContrast(palette.primaryText, surface, minRatio = 4.5f)
        val mutedText = ensureMinimumContrast(
            desiredFg = lerp(textOnSurface, surface, 0.36f),
            background = surface,
            minRatio = 4.5f
        )
        val onPrimary = bestContrastingTextColor(primary)
        val onSecondary = bestContrastingTextColor(secondary)

        val primaryContainer = if (palette.isDark) {
            lerp(surface, primary, 0.24f)
        } else {
            lerp(Color.White, primary, 0.16f)
        }
        val onPrimaryContainer = ensureMinimumContrast(
            desiredFg = if (palette.isDark) lerp(primary, Color.White, 0.32f) else lerp(primary, InkCharcoal, 0.45f),
            background = primaryContainer,
            minRatio = 4.5f
        )

        val secondaryContainer = if (palette.isDark) {
            lerp(surface, secondary, 0.22f)
        } else {
            lerp(Color.White, secondary, 0.16f)
        }
        val onSecondaryContainer = ensureMinimumContrast(
            desiredFg = if (palette.isDark) lerp(secondary, Color.White, 0.28f) else lerp(secondary, InkCharcoal, 0.45f),
            background = secondaryContainer,
            minRatio = 4.5f
        )

        val elevated = if (palette.isDark) {
            lerp(surface, Color.White, 0.055f)
        } else {
            lerp(surface, bg, 0.45f)
        }
        val highest = if (palette.isDark) {
            lerp(surface, Color.White, 0.11f)
        } else {
            lerp(surface, bg, 0.72f)
        }
        val outline = ensureMinimumContrast(
            desiredFg = if (palette.isDark) {
                lerp(surface, Color.White, 0.18f)
            } else {
                lerp(bg, InkCharcoal, 0.18f)
            },
            background = surface,
            minRatio = 3.0f
        )

        return if (palette.isDark) {
            val resolvedBg = if (amoledPureBlack) Color.Black else bg
            val resolvedSurface = if (amoledPureBlack) Color(0xFF09090C) else surface
            val resolvedElevated = if (amoledPureBlack) Color(0xFF111116) else elevated
            val resolvedHighest = if (amoledPureBlack) Color(0xFF1A1A21) else highest
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = lerp(primary, Color.White, 0.22f),
                background = resolvedBg,
                onBackground = textOnBg,
                surface = resolvedSurface,
                onSurface = textOnSurface,
                surfaceVariant = resolvedElevated,
                onSurfaceVariant = mutedText,
                surfaceContainerLowest = resolvedBg,
                surfaceContainerLow = resolvedSurface,
                surfaceContainer = resolvedElevated,
                surfaceContainerHigh = resolvedHighest,
                surfaceContainerHighest = resolvedHighest,
                outline = outline,
                outlineVariant = outline,
                error = CoralError,
                onError = resolvedBg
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
                tertiary = lerp(primary, InkCharcoal, 0.18f),
                background = bg,
                onBackground = textOnBg,
                surface = surface,
                onSurface = textOnSurface,
                surfaceVariant = elevated,
                onSurfaceVariant = mutedText,
                surfaceContainerLowest = surface,
                surfaceContainerLow = lerp(surface, bg, 0.25f),
                surfaceContainer = elevated,
                surfaceContainerHigh = highest,
                surfaceContainerHighest = highest,
                outline = outline,
                outlineVariant = outline,
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        }
    }

    fun argbToHexString(argb: Long): String {
        val rgb = (argb and 0x00FFFFFFL).toInt()
        return String.format("#%06X", rgb)
    }

    fun hexStringToArgb(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        val rgbHex = when (cleaned.length) {
            6 -> cleaned
            8 -> cleaned.substring(2)
            else -> return null
        }
        val parsed = rgbHex.toLongOrNull(16) ?: return null
        return 0xFF000000L or parsed
    }

    fun colorToHsv(color: Color): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        return hsv
    }

    fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
        val argb = android.graphics.Color.HSVToColor(
            floatArrayOf(
                hue.coerceIn(0f, 360f),
                saturation.coerceIn(0f, 1f),
                value.coerceIn(0f, 1f)
            )
        )
        return Color(argb)
    }
}
