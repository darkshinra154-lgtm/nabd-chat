package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = SoftTealContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = PulseMint,
    onSecondary = Color.White,
    secondaryContainer = SoftMintContainer,
    onSecondaryContainer = Color(0xFF0A3D2E),
    tertiary = AiIndigo,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = TextPrimaryLight,
    surface = CardWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFECEFED),
    onSurfaceVariant = TextSecondaryLight,
    outline = DividerLight,
    outlineVariant = Color(0xFFE9EDEF),
    error = DangerRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PulseMint,
    onPrimary = Color(0xFF002119),
    primaryContainer = Color(0xFF0A3D31),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = PulseMintBright,
    onSecondary = Color(0xFF002110),
    secondaryContainer = Color(0xFF144D37),
    onSecondaryContainer = Color(0xFFD9FDD3),
    tertiary = Color(0xFFA5B4FC),
    onTertiary = Color(0xFF1E1B4B),
    background = ObsidianBackground,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = DividerDark,
    outlineVariant = Color(0xFF1D2A32),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Immutable
data class NabdhExtendedColors(
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val chatCanvas: Color,
    val readTick: Color,
    val onlineDot: Color,
    val subtleCard: Color,
    val isDark: Boolean
)

val LocalNabdhColors = staticCompositionLocalOf {
    NabdhExtendedColors(
        outgoingBubble = OutgoingBubbleLight,
        incomingBubble = IncomingBubbleLight,
        chatCanvas = ChatWallpaperTint,
        readTick = ReadTickBlue,
        onlineDot = PulseMintBright,
        subtleCard = Color(0xFFF0F4F2),
        isDark = false
    )
}

val NabdhShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NabdhTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extended = if (useDark) {
        NabdhExtendedColors(
            outgoingBubble = OutgoingBubbleDark,
            incomingBubble = IncomingBubbleDark,
            chatCanvas = ObsidianBackground,
            readTick = ReadTickBlue,
            onlineDot = PulseMintBright,
            subtleCard = Color(0xFF182229),
            isDark = true
        )
    } else {
        NabdhExtendedColors(
            outgoingBubble = OutgoingBubbleLight,
            incomingBubble = IncomingBubbleLight,
            chatCanvas = ChatWallpaperTint,
            readTick = ReadTickBlue,
            onlineDot = PulseMintBright,
            subtleCard = Color(0xFFF1F5F3),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalNabdhColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NabdhTypography,
            shapes = NabdhShapes,
            content = content
        )
    }
}
