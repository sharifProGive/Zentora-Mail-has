package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ZentoraColors(
    val authCanvas: Color = AuthCanvasBlack,
    val mailCanvas: Color = MailCanvasCharcoal,
    val searchSurface: Color = MailSearchBarSurface,
    val drawerSurface: Color = MailDrawerSurface,
    val elevatedSurface: Color = MailElevatedSurface,
    val divider: Color = MailDividerHairline,
    val outlineResting: Color = AuthOutlineResting,
    val accentBlue: Color = GoogleBlue,
    val accentBlueOn: Color = GoogleBlueOnContainer,
    val accentBlueTint: Color = GoogleBlueTint,
    val fabContainer: Color = ComposeFabContainer,
    val fabContent: Color = ComposeFabContent,
    val textPrimary: Color = TextPrimaryLight,
    val textSecondary: Color = TextSecondaryLight,
    val textMuted: Color = TextMutedLight,
    val verified: Color = StatusVerifiedGreen,
    val verifiedBg: Color = StatusVerifiedBg,
    val error: Color = StatusErrorRed,
    val errorBg: Color = StatusErrorBg,
    val avatarInk: Color = AvatarInkDark
)

val LocalZentoraColors = staticCompositionLocalOf { ZentoraColors() }

private val ZentoraDarkColorScheme = darkColorScheme(
    primary = GoogleBlue,
    onPrimary = GoogleBlueOnContainer,
    primaryContainer = ComposeFabContainer,
    onPrimaryContainer = ComposeFabContent,
    secondary = StatusVerifiedGreen,
    onSecondary = AvatarInkDark,
    background = MailCanvasCharcoal,
    onBackground = TextPrimaryLight,
    surface = MailSearchBarSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = MailElevatedSurface,
    onSurfaceVariant = TextSecondaryLight,
    outline = AuthOutlineResting,
    outlineVariant = MailDividerHairline,
    error = StatusErrorRed,
    onError = AuthCanvasBlack,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusErrorRed
)

private val ZentoraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object ZentoraThemeTokens {
    val colors: ZentoraColors
        @Composable
        get() = LocalZentoraColors.current
}

@Composable
fun ZentoraTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalZentoraColors provides ZentoraColors()) {
        MaterialTheme(
            colorScheme = ZentoraDarkColorScheme,
            typography = ZentoraTypography,
            shapes = ZentoraShapes,
            content = content
        )
    }
}
