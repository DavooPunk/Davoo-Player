package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.UiCornerStyle
import com.example.model.UiCustomizationConfig
import com.example.model.UiThemeMode

fun buildSonoraShapes(cornerStyle: UiCornerStyle): Shapes = Shapes(
    small = RoundedCornerShape(cornerStyle.smallRadiusDp.dp),
    medium = RoundedCornerShape(cornerStyle.controlRadiusDp.dp),
    large = RoundedCornerShape(cornerStyle.cardRadiusDp.dp),
    extraLarge = RoundedCornerShape(cornerStyle.pillRadiusDp.dp)
)

@Composable
fun SonoraTheme(
    uiCustomization: UiCustomizationConfig,
    content: @Composable () -> Unit
) {
    val cleanConfig = remember(uiCustomization) { uiCustomization.sanitized() }
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val useDark = ThemePalette.resolveDarkFlag(cleanConfig.themeMode, systemDark)
    val isAmoled = cleanConfig.themeMode == UiThemeMode.AMOLED

    val resolvedPalette = remember(cleanConfig, systemDark) {
        ThemePalette.resolve(cleanConfig, systemDark)
    }

    val colorScheme: ColorScheme = remember(cleanConfig, resolvedPalette, useDark, isAmoled) {
        if (cleanConfig.materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dynamicBase = if (useDark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            if (isAmoled) {
                dynamicBase.copy(
                    background = Color.Black,
                    surface = Color(0xFF09090C),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0A0A0D),
                    surfaceContainer = Color(0xFF111116),
                    surfaceContainerHigh = Color(0xFF18181F),
                    surfaceContainerHighest = Color(0xFF202029)
                )
            } else {
                dynamicBase
            }
        } else {
            ThemePalette.buildColorScheme(
                palette = resolvedPalette,
                amoledPureBlack = isAmoled
            )
        }
    }

    val typography = remember(cleanConfig.fontFamily, cleanConfig.textScale) {
        buildSonoraTypography(
            fontFamilyOption = cleanConfig.fontFamily,
            textScale = cleanConfig.textScale
        )
    }

    val shapes = remember(cleanConfig.cornerStyle) {
        buildSonoraShapes(cleanConfig.cornerStyle)
    }

    val isLightBackground = colorScheme.background.luminance() > 0.45f

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = isLightBackground
                insetsController.isAppearanceLightNavigationBars = isLightBackground
            }
        }
    }

    val designTokens = remember(cleanConfig.designPreset, isAmoled) {
        val base = ThemePalette.designPresetTokens(cleanConfig.designPreset)
        if (isAmoled) base.copy(isAmoledSurface = true) else base
    }

    CompositionLocalProvider(
        LocalUiCustomization provides cleanConfig,
        LocalDesignTokens provides designTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

@Composable
fun SonoraTheme(
    appearance: AppearancePreferences = AppearancePreferences(),
    content: @Composable () -> Unit
) {
    val config = remember(appearance) {
        UiCustomizationConfig.fromAppearancePreferences(appearance)
    }
    SonoraTheme(
        uiCustomization = config,
        content = content
    )
}

@Composable
fun SonoraTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val mode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT
    SonoraTheme(
        appearance = AppearancePreferences(themeMode = mode),
        content = content
    )
}
