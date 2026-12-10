package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.l10n.AppLanguage

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AccentPalette { MINT, INDIGO, TEAL, AMBER, ROSE }
enum class DisplayDensity { COMFORTABLE, COMPACT }

data class RoozchinSpacing(
    val cardPadding: Dp = 16.dp,
    val itemGap: Dp = 12.dp,
    val sectionGap: Dp = 20.dp,
    val screenHorizontal: Dp = 16.dp,
)

val LocalRoozchinSpacing = staticCompositionLocalOf { RoozchinSpacing() }
val LocalReduceMotion = staticCompositionLocalOf { false }

private val RoozchinShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private data class AccentTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
)

private fun buildColorScheme(darkTheme: Boolean, accent: AccentPalette): ColorScheme {
    val tokens = when (accent) {
        AccentPalette.MINT -> if (darkTheme) {
            AccentTokens(
                primary = MintDarkPrimary,
                onPrimary = Color(0xFF053324),
                primaryContainer = MintDarkPrimaryContainer,
                onPrimaryContainer = MintDarkOnPrimaryContainer,
                secondary = TealDarkSecondary,
                onSecondary = Color(0xFF00201C),
                secondaryContainer = TealDarkSecondaryContainer,
                onSecondaryContainer = TealDarkOnSecondaryContainer,
            )
        } else {
            AccentTokens(
                primary = MintPrimary,
                onPrimary = Color.White,
                primaryContainer = MintPrimaryContainer,
                onPrimaryContainer = MintOnPrimaryContainer,
                secondary = TealSecondary,
                onSecondary = Color.White,
                secondaryContainer = TealSecondaryContainer,
                onSecondaryContainer = TealOnSecondaryContainer,
            )
        }
        AccentPalette.INDIGO -> if (darkTheme) {
            AccentTokens(
                primary = IndigoDarkPrimary,
                onPrimary = Color(0xFF0A1864),
                primaryContainer = IndigoDarkPrimaryContainer,
                onPrimaryContainer = IndigoDarkOnPrimaryContainer,
                secondary = Color(0xFF9FA8DA),
                onSecondary = Color(0xFF0E1B5E),
                secondaryContainer = Color(0xFF283593),
                onSecondaryContainer = IndigoDarkOnPrimaryContainer,
            )
        } else {
            AccentTokens(
                primary = IndigoPrimary,
                onPrimary = Color.White,
                primaryContainer = IndigoPrimaryContainer,
                onPrimaryContainer = IndigoOnPrimaryContainer,
                secondary = IndigoSecondary,
                onSecondary = Color.White,
                secondaryContainer = IndigoSecondaryContainer,
                onSecondaryContainer = IndigoOnPrimaryContainer,
            )
        }
        AccentPalette.TEAL -> if (darkTheme) {
            AccentTokens(
                primary = TealDarkSecondary,
                onPrimary = Color(0xFF00201C),
                primaryContainer = TealDarkSecondaryContainer,
                onPrimaryContainer = TealDarkOnSecondaryContainer,
                secondary = MintDarkPrimary,
                onSecondary = Color(0xFF053324),
                secondaryContainer = MintDarkPrimaryContainer,
                onSecondaryContainer = MintDarkOnPrimaryContainer,
            )
        } else {
            AccentTokens(
                primary = TealSecondary,
                onPrimary = Color.White,
                primaryContainer = TealSecondaryContainer,
                onPrimaryContainer = TealOnSecondaryContainer,
                secondary = Color(0xFF00695C),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFB2DFDB),
                onSecondaryContainer = TealOnSecondaryContainer,
            )
        }
        AccentPalette.AMBER -> if (darkTheme) {
            AccentTokens(
                primary = AmberDarkTertiary,
                onPrimary = Color(0xFF3A1E00),
                primaryContainer = AmberDarkTertiaryContainer,
                onPrimaryContainer = AmberDarkOnTertiaryContainer,
                secondary = Color(0xFFFFB74D),
                onSecondary = Color(0xFF3A1E00),
                secondaryContainer = Color(0xFF663C00),
                onSecondaryContainer = AmberDarkOnTertiaryContainer,
            )
        } else {
            AccentTokens(
                primary = AmberTertiary,
                onPrimary = Color.White,
                primaryContainer = AmberTertiaryContainer,
                onPrimaryContainer = AmberOnTertiaryContainer,
                secondary = AmberSecondary,
                onSecondary = Color.White,
                secondaryContainer = AmberSecondaryContainer,
                onSecondaryContainer = AmberOnTertiaryContainer,
            )
        }
        AccentPalette.ROSE -> if (darkTheme) {
            AccentTokens(
                primary = RoseDarkAccent,
                onPrimary = Color(0xFF3E001C),
                primaryContainer = RoseDarkAccentContainer,
                onPrimaryContainer = RoseAccentContainer,
                secondary = Color(0xFFF48FB1),
                onSecondary = Color(0xFF3E001C),
                secondaryContainer = Color(0xFF7B0D3B),
                onSecondaryContainer = RoseAccentContainer,
            )
        } else {
            AccentTokens(
                primary = RoseAccent,
                onPrimary = Color.White,
                primaryContainer = RoseAccentContainer,
                onPrimaryContainer = RoseOnAccentContainer,
                secondary = RoseSecondary,
                onSecondary = Color.White,
                secondaryContainer = RoseSecondaryContainer,
                onSecondaryContainer = RoseOnAccentContainer,
            )
        }
    }

    return if (darkTheme) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = tokens.onSecondary,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiary = AmberDarkTertiary,
            onTertiary = Color(0xFF3A1E00),
            tertiaryContainer = AmberDarkTertiaryContainer,
            onTertiaryContainer = AmberDarkOnTertiaryContainer,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceContainerLowest = Color(0xFF0A0F0E),
            surfaceContainerLow = Color(0xFF121A19),
            surfaceContainer = Color(0xFF1A2523),
            surfaceContainerHigh = DarkSurfaceVariant,
            surfaceContainerHighest = Color(0xFF2B3836),
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant,
            error = SemanticDarkError,
            onError = Color(0xFF450A0A),
            errorContainer = CoralDarkContainer,
            onErrorContainer = CoralDarkOnContainer,
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.secondary,
            onSecondary = tokens.onSecondary,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            tertiary = AmberTertiary,
            onTertiary = Color.White,
            tertiaryContainer = AmberTertiaryContainer,
            onTertiaryContainer = AmberOnTertiaryContainer,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF3F7F5),
            surfaceContainer = Color(0xFFE7EFEC),
            surfaceContainerHigh = LightSurfaceVariant,
            surfaceContainerHighest = Color(0xFFD0DDD8),
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = SemanticError,
            onError = Color.White,
            errorContainer = CoralContainer,
            onErrorContainer = CoralOnContainer,
        )
    }
}

@Composable
fun RoozchinTheme(
    language: AppLanguage = AppLanguage.FA,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.MINT,
    density: DisplayDensity = DisplayDensity.COMFORTABLE,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = buildColorScheme(darkTheme = isDark, accent = accentPalette)
    val fontFamily = if (language == AppLanguage.FA) VazirmatnFontFamily else InterFontFamily
    val layoutDirection = if (language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
    val spacing = if (density == DisplayDensity.COMPACT) {
        RoozchinSpacing(cardPadding = 12.dp, itemGap = 8.dp, sectionGap = 14.dp, screenHorizontal = 12.dp)
    } else {
        RoozchinSpacing()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalRoozchinSpacing provides spacing,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = roozchinTypography(fontFamily),
            shapes = RoozchinShapes,
            content = content,
        )
    }
}
