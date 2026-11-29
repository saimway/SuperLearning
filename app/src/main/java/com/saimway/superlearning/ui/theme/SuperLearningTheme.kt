package com.saimway.superlearning.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.StoreCatalog

@Immutable
data class SuperTokens(
    val bgDeep: Color,
    val bgElevated: Color,
    val surfaceCard: Color,
    val surfaceCardAlt: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val coinGold: Color,
    val fireFlame: Color,
    val dangerCrimson: Color,
    val successMint: Color,
    val shieldCyan: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
)

private val ObsidianPalette = SuperTokens(
    bgDeep = Color(0xFF06080E),
    bgElevated = Color(0xFF0C111D),
    surfaceCard = Color(0xFF121A2B),
    surfaceCardAlt = Color(0xFF172136),
    borderSubtle = Color(0xFF233252),
    accentPrimary = Color(0xFF00E5FF),
    accentSecondary = Color(0xFF7C4DFF),
    coinGold = Color(0xFFFFCA28),
    fireFlame = Color(0xFFFF6D00),
    dangerCrimson = Color(0xFFFF3D5A),
    successMint = Color(0xFF00E676),
    shieldCyan = Color(0xFF40C4FF),
    textPrimary = Color(0xFFF3F7FF),
    textSecondary = Color(0xFFA9B7D0),
    textMuted = Color(0xFF6B7B9C),
)

private val CrimsonPalette = SuperTokens(
    bgDeep = Color(0xFF090508),
    bgElevated = Color(0xFF140910),
    surfaceCard = Color(0xFF1F0F1A),
    surfaceCardAlt = Color(0xFF2A1422),
    borderSubtle = Color(0xFF4A1F38),
    accentPrimary = Color(0xFFFF2E63),
    accentSecondary = Color(0xFFFF9E80),
    coinGold = Color(0xFFFFD54F),
    fireFlame = Color(0xFFFF5252),
    dangerCrimson = Color(0xFFFF1744),
    successMint = Color(0xFF00E676),
    shieldCyan = Color(0xFF80D8FF),
    textPrimary = Color(0xFFFFF4F7),
    textSecondary = Color(0xFFD6B0C2),
    textMuted = Color(0xFF8E6378),
)

private val EmeraldPalette = SuperTokens(
    bgDeep = Color(0xFF040A07),
    bgElevated = Color(0xFF091610),
    surfaceCard = Color(0xFF0F2219),
    surfaceCardAlt = Color(0xFF152E22),
    borderSubtle = Color(0xFF1F4B36),
    accentPrimary = Color(0xFF00FFA3),
    accentSecondary = Color(0xFF18FFFF),
    coinGold = Color(0xFFFFD740),
    fireFlame = Color(0xFFFF9100),
    dangerCrimson = Color(0xFFFF4060),
    successMint = Color(0xFF69F0AE),
    shieldCyan = Color(0xFF40C4FF),
    textPrimary = Color(0xFFF0FFF8),
    textSecondary = Color(0xFFA4D4BF),
    textMuted = Color(0xFF5D8F79),
)

private val SolarPalette = SuperTokens(
    bgDeep = Color(0xFF090806),
    bgElevated = Color(0xFF15120B),
    surfaceCard = Color(0xFF201A0F),
    surfaceCardAlt = Color(0xFF2B2314),
    borderSubtle = Color(0xFF4D3E1E),
    accentPrimary = Color(0xFFFFD740),
    accentSecondary = Color(0xFFFF6D00),
    coinGold = Color(0xFFFFE57F),
    fireFlame = Color(0xFFFF6E40),
    dangerCrimson = Color(0xFFFF3D5A),
    successMint = Color(0xFF00E676),
    shieldCyan = Color(0xFF80D8FF),
    textPrimary = Color(0xFFFFFCF2),
    textSecondary = Color(0xFFD4C5A3),
    textMuted = Color(0xFF8D7D5B),
)

val LocalSuperTokens = staticCompositionLocalOf { ObsidianPalette }

private val SuperTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun SuperLearningTheme(
    equippedThemeId: String,
    content: @Composable () -> Unit,
) {
    val target = when (equippedThemeId) {
        StoreCatalog.THEME_CRIMSON -> CrimsonPalette
        StoreCatalog.THEME_EMERALD -> EmeraldPalette
        StoreCatalog.THEME_SOLAR -> SolarPalette
        else -> ObsidianPalette
    }

    val spec = tween<Color>(durationMillis = 500)
    val animated = SuperTokens(
        bgDeep = animateColorAsState(target.bgDeep, spec, label = "bgDeep").value,
        bgElevated = animateColorAsState(target.bgElevated, spec, label = "bgElev").value,
        surfaceCard = animateColorAsState(target.surfaceCard, spec, label = "card").value,
        surfaceCardAlt = animateColorAsState(target.surfaceCardAlt, spec, label = "cardAlt").value,
        borderSubtle = animateColorAsState(target.borderSubtle, spec, label = "border").value,
        accentPrimary = animateColorAsState(target.accentPrimary, spec, label = "accent1").value,
        accentSecondary = animateColorAsState(target.accentSecondary, spec, label = "accent2").value,
        coinGold = animateColorAsState(target.coinGold, spec, label = "coin").value,
        fireFlame = animateColorAsState(target.fireFlame, spec, label = "fire").value,
        dangerCrimson = animateColorAsState(target.dangerCrimson, spec, label = "danger").value,
        successMint = animateColorAsState(target.successMint, spec, label = "mint").value,
        shieldCyan = animateColorAsState(target.shieldCyan, spec, label = "shield").value,
        textPrimary = animateColorAsState(target.textPrimary, spec, label = "txt1").value,
        textSecondary = animateColorAsState(target.textSecondary, spec, label = "txt2").value,
        textMuted = animateColorAsState(target.textMuted, spec, label = "txt3").value,
    )

    val m3Colors = darkColorScheme(
        primary = animated.accentPrimary,
        onPrimary = animated.bgDeep,
        secondary = animated.accentSecondary,
        onSecondary = animated.bgDeep,
        background = animated.bgDeep,
        onBackground = animated.textPrimary,
        surface = animated.surfaceCard,
        onSurface = animated.textPrimary,
        surfaceVariant = animated.surfaceCardAlt,
        onSurfaceVariant = animated.textSecondary,
        error = animated.dangerCrimson,
        outline = animated.borderSubtle,
    )

    CompositionLocalProvider(LocalSuperTokens provides animated) {
        MaterialTheme(
            colorScheme = m3Colors,
            typography = SuperTypography,
            content = content,
        )
    }
}
