package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

val SonoraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

fun buildSonoraTypography(
    fontFamilyOption: com.example.model.UiFontFamily,
    textScale: Float
): Typography {
    val scale = if (textScale.isFinite()) {
        textScale.coerceIn(
            com.example.model.UiCustomizationConfig.MIN_TEXT_SCALE,
            com.example.model.UiCustomizationConfig.MAX_TEXT_SCALE
        )
    } else {
        1.0f
    }

    fun TextStyle.adapted(overrideFamily: FontFamily?): TextStyle {
        val nextFamily = overrideFamily ?: this.fontFamily
        return copy(
            fontFamily = nextFamily,
            fontSize = (fontSize.value * scale).sp,
            lineHeight = (lineHeight.value * scale).sp
        )
    }

    val familyOverride: FontFamily? = when (fontFamilyOption) {
        com.example.model.UiFontFamily.SYSTEM -> null
        com.example.model.UiFontFamily.ROUNDED_SANS -> OutfitFontFamily
        com.example.model.UiFontFamily.SERIF -> FontFamily.Serif
        com.example.model.UiFontFamily.MONOSPACE -> JetBrainsMonoFontFamily
    }

    return Typography(
        displaySmall = SonoraTypography.displaySmall.adapted(familyOverride),
        headlineMedium = SonoraTypography.headlineMedium.adapted(familyOverride),
        headlineSmall = SonoraTypography.headlineSmall.adapted(familyOverride),
        titleLarge = SonoraTypography.titleLarge.adapted(familyOverride),
        titleMedium = SonoraTypography.titleMedium.adapted(familyOverride),
        titleSmall = SonoraTypography.titleSmall.adapted(familyOverride),
        bodyLarge = SonoraTypography.bodyLarge.adapted(familyOverride),
        bodyMedium = SonoraTypography.bodyMedium.adapted(familyOverride),
        bodySmall = SonoraTypography.bodySmall.adapted(familyOverride),
        labelLarge = SonoraTypography.labelLarge.adapted(familyOverride),
        labelMedium = SonoraTypography.labelMedium.adapted(
            if (fontFamilyOption == com.example.model.UiFontFamily.SYSTEM) null else familyOverride
        ),
        labelSmall = SonoraTypography.labelSmall.adapted(
            if (fontFamilyOption == com.example.model.UiFontFamily.SYSTEM) null else familyOverride
        )
    )
}
