package vn.unlimit.vpngate.prototype

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

data class ProtoTokens(
    val style: ProtoStyle,
    val isDark: Boolean,
    val isPaidContext: Boolean,
    val cardRadius: Int,
    val useTnum: Boolean,
    val statusButtonSize: Int,
    val paidAccent: Color,
    val paidOnAccent: Color,
    val paidContainer: Color,
    val paidOnContainer: Color,
    val cardContainer: Color,
    val cardOutline: Color,
    val subtleContainer: Color,
)

val LocalProtoTokens = staticCompositionLocalOf {
    ProtoTokens(ProtoStyle.HUB, false, false, 20, false, 150, Color(0xFF0B8A5C), Color.White, Color(0xFF0B8A5C), Color.White, Color.White, Color(0xFFDDDDDD), Color(0xFFF0F0F0))
}

private val PaidLight = Color(0xFF0B8A5C)
private val PaidDark = Color(0xFF5CE0A8)
private val PaidContainerDark = Color(0xFF0F5A3A)
private val PaidOnContainerDark = Color(0xFFD7FBEA)

fun hubLight() = lightColorScheme(
    primary = Color(0xFF1B4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF082B73),
    secondary = Color(0xFF4A5F8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE6FF),
    background = Color(0xFFF5F7FC),
    onBackground = Color(0xFF171C24),
    surface = Color(0xFFF5F7FC),
    onSurface = Color(0xFF171C24),
    surfaceVariant = Color(0xFFE3E8F4),
    onSurfaceVariant = Color(0xFF434A58),
    outline = Color(0xFF747C8C),
    tertiary = Color(0xFF0B8A5C),
    onTertiary = Color.White,
)
fun hubDark() = darkColorScheme(
    primary = Color(0xFF7BA2FF),
    onPrimary = Color(0xFF002F74),
    primaryContainer = Color(0xFF123F9E),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFB7C7EA),
    onSecondary = Color(0xFF21314D),
    secondaryContainer = Color(0xFF2B3650),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF161A22),
    onSurfaceVariant = Color(0xFFC4CAD6),
    outline = Color(0xFF8C93A2),
    tertiary = Color(0xFF5CE0A8),
    onTertiary = Color(0xFF003826),
)

fun cleanLight() = lightColorScheme(
    primary = Color(0xFF124097),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A43),
    secondary = Color(0xFF575E71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBE2F9),
    onSecondaryContainer = Color(0xFF141B2C),
    background = Color(0xFFF8FAFF),
    onBackground = Color(0xFF191C21),
    surface = Color(0xFFF8FAFF),
    onSurface = Color(0xFF191C21),
    surfaceVariant = Color(0xFFE1E6F2),
    onSurfaceVariant = Color(0xFF44474F),
    outline = Color(0xFF74777F),
    tertiary = Color(0xFF0B8A5C),
    onTertiary = Color.White,
)
fun cleanDark() = darkColorScheme(
    primary = Color(0xFF9DBBFF),
    onPrimary = Color(0xFF002D6C),
    primaryContainer = Color(0xFF003F95),
    onPrimaryContainer = Color(0xFFD8E2FF),
    secondary = Color(0xFFBFC6DC),
    onSecondary = Color(0xFF293041),
    secondaryContainer = Color(0xFF3F4759),
    onSecondaryContainer = Color(0xFFDBE2F9),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF1D2027),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    tertiary = Color(0xFF5CE0A8),
    onTertiary = Color(0xFF003826),
)

fun compactLight() = lightColorScheme(
    primary = Color(0xFF2B3A8F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE1FF),
    onPrimaryContainer = Color(0xFF0C154F),
    secondary = Color(0xFF5A5D72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E1F9),
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF1A1C22),
    surface = Color(0xFFEEF2F7),
    onSurface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFFE2E5EE),
    onSurfaceVariant = Color(0xFF454650),
    outline = Color(0xFF757683),
    tertiary = Color(0xFF0B8A5C),
    onTertiary = Color.White,
)
fun compactDark() = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF17215E),
    primaryContainer = Color(0xFF2F3A78),
    onPrimaryContainer = Color(0xFFDFE1FF),
    secondary = Color(0xFFC3C5DD),
    onSecondary = Color(0xFF2C2F42),
    secondaryContainer = Color(0xFF424659),
    background = Color(0xFF0D1420),
    onBackground = Color(0xFFE3E5ED),
    surface = Color(0xFF0D1420),
    onSurface = Color(0xFFE3E5ED),
    surfaceVariant = Color(0xFF182032),
    onSurfaceVariant = Color(0xFFC6C7D4),
    outline = Color(0xFF90919E),
    tertiary = Color(0xFF5CE0A8),
    onTertiary = Color(0xFF003826),
)

fun protoColorScheme(style: ProtoStyle, dark: Boolean): ColorScheme = when (style) {
    ProtoStyle.HUB -> if (dark) hubDark() else hubLight()
    ProtoStyle.CLEAN -> if (dark) cleanDark() else cleanLight()
    ProtoStyle.COMPACT -> if (dark) compactDark() else compactLight()
}

@Composable
fun PrototypeTheme(
    style: ProtoStyle,
    dark: Boolean,
    paidContext: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = protoColorScheme(style, dark)
    val paidAccent = if (dark) PaidDark else PaidLight
    val tokens = ProtoTokens(
        style = style,
        isDark = dark,
        isPaidContext = paidContext,
        cardRadius = when (style) { ProtoStyle.HUB -> 20; ProtoStyle.CLEAN -> 16; ProtoStyle.COMPACT -> 12 },
        useTnum = style == ProtoStyle.COMPACT,
        statusButtonSize = when (style) { ProtoStyle.HUB -> 150; ProtoStyle.CLEAN -> 96; ProtoStyle.COMPACT -> 112 },
        paidAccent = paidAccent,
        paidOnAccent = if (dark) Color(0xFF003826) else Color.White,
        paidContainer = if (dark) PaidContainerDark else PaidLight,
        paidOnContainer = if (dark) PaidOnContainerDark else Color.White,
        cardContainer = scheme.surfaceVariant.copy(alpha = if (dark) 0.65f else 0.55f),
        cardOutline = scheme.outline.copy(alpha = 0.35f),
        subtleContainer = scheme.primaryContainer.copy(alpha = if (dark) 0.35f else 0.55f),
    )
    val shapes = Shapes(
        small = RoundedCornerShape((tokens.cardRadius - 8).coerceAtLeast(8).dp),
        medium = RoundedCornerShape(tokens.cardRadius.dp),
        large = RoundedCornerShape((tokens.cardRadius + 8).dp),
    )
    val base = Typography()
    val tnum = FontFamily.Monospace
    val typo = if (style == ProtoStyle.COMPACT) base.copy(
        bodyMedium = base.bodyMedium.copy(fontFeatureSettings = "tnum"),
        bodySmall = base.bodySmall.copy(fontFeatureSettings = "tnum"),
        labelMedium = base.labelMedium.copy(fontFeatureSettings = "tnum"),
        labelSmall = base.labelSmall.copy(fontFeatureSettings = "tnum"),
        titleMedium = base.titleMedium.copy(fontFeatureSettings = "tnum"),
    ) else base

    CompositionLocalProvider(LocalProtoTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = typo, shapes = shapes, content = content)
    }
}

@Composable
fun protoTokens(): ProtoTokens = LocalProtoTokens.current

fun ColorScheme.accentForContext(paid: Boolean, paidAccent: Color): Color = if (paid) paidAccent else primary
