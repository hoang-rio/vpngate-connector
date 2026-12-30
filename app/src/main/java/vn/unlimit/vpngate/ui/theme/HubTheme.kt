package vn.unlimit.vpngate.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class HubUiContext { FREE, PAID }

@Immutable
data class HubTokens(
    val context: HubUiContext,
    val isDark: Boolean,
    val cardRadius: Dp = HubDimens.CardRadius,
    val statusButtonSize: Dp = HubDimens.StatusButtonSize,
    val paidAccent: Color,
    val paidOnAccent: Color,
    val paidContainer: Color,
    val paidOnContainer: Color,
)

val LocalHubTokens = staticCompositionLocalOf {
    HubTokens(
        context = HubUiContext.FREE,
        isDark = false,
        paidAccent = PaidAccentLight,
        paidOnAccent = PaidOnAccentLight,
        paidContainer = PaidAccentLight,
        paidOnContainer = PaidOnAccentLight,
    )
}

@Composable
fun HubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    context: HubUiContext = HubUiContext.FREE,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HubDarkColorScheme else HubLightColorScheme
    val paidAccent = if (darkTheme) PaidAccentDark else PaidAccentLight
    val paidOnAccent = if (darkTheme) PaidOnAccentDark else PaidOnAccentLight
    val paidContainer = if (darkTheme) PaidContainerDark else PaidAccentLight
    val paidOnContainer = if (darkTheme) PaidOnContainerDark else PaidOnAccentLight

    val tokens = HubTokens(
        context = context,
        isDark = darkTheme,
        paidAccent = paidAccent,
        paidOnAccent = paidOnAccent,
        paidContainer = paidContainer,
        paidOnContainer = paidOnContainer,
    )

    val shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(tokens.cardRadius),
        large = RoundedCornerShape((tokens.cardRadius.value + 8f).dp),
    )

    CompositionLocalProvider(LocalHubTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HubTypography,
            shapes = shapes,
            content = content,
        )
    }
}

@Composable
fun hubTokens(): HubTokens = LocalHubTokens.current

fun ColorScheme.contextAccent(context: HubUiContext, tokens: HubTokens): Color =
    if (context == HubUiContext.PAID) tokens.paidAccent else primary
