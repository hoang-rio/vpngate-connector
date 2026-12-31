package vn.unlimit.vpngate.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Hub brand (Free/default context)
val HubPrimaryLight = Color(0xFF1B4ED8)
val HubOnPrimaryLight = Color(0xFFFFFFFF)
val HubPrimaryContainerLight = Color(0xFFDCE6FF)
val HubOnPrimaryContainerLight = Color(0xFF082B73)
val HubSecondaryLight = Color(0xFF4A5F8C)
val HubOnSecondaryLight = Color(0xFFFFFFFF)
val HubSecondaryContainerLight = Color(0xFFDCE6FF)
val HubBackgroundLight = Color(0xFFF5F7FC)
val HubOnBackgroundLight = Color(0xFF171C24)
val HubSurfaceVariantLight = Color(0xFFE3E8F4)
val HubOnSurfaceVariantLight = Color(0xFF434A58)
val HubOutlineLight = Color(0xFF747C8C)

val HubPrimaryDark = Color(0xFF7BA2FF)
val HubOnPrimaryDark = Color(0xFF002F74)
val HubPrimaryContainerDark = Color(0xFF123F9E)
val HubOnPrimaryContainerDark = Color(0xFFDCE6FF)
val HubSecondaryDark = Color(0xFFB7C7EA)
val HubOnSecondaryDark = Color(0xFF21314D)
val HubSecondaryContainerDark = Color(0xFF2B3650)
val HubBackgroundDark = Color(0xFF000000) // AMOLED
val HubOnBackgroundDark = Color(0xFFE6EAF2)
val HubSurfaceVariantDark = Color(0xFF161A22)
val HubOnSurfaceVariantDark = Color(0xFFC4CAD6)
val HubOutlineDark = Color(0xFF8C93A2)

// Paid context accent (used for S2/context highlights, not as full M3 primary swap)
val PaidAccentLight = Color(0xFF0B8A5C)
val PaidOnAccentLight = Color(0xFFFFFFFF)
val PaidAccentDark = Color(0xFF5CE0A8)
val PaidOnAccentDark = Color(0xFF003826)
val PaidContainerDark = Color(0xFF0F5A3A)
val PaidOnContainerDark = Color(0xFFD7FBEA)

// Status semantics
val StatusConnected = Color(0xFF1B7F4B)
val StatusConnectedDark = Color(0xFF34D399)
val StatusConnecting = Color(0xFFD97706)
val StatusConnectingDark = Color(0xFFFBBF24)
val StatusError = Color(0xFFBA1A1A)

val HubLightColorScheme = lightColorScheme(
    primary = HubPrimaryLight,
    onPrimary = HubOnPrimaryLight,
    primaryContainer = HubPrimaryContainerLight,
    onPrimaryContainer = HubOnPrimaryContainerLight,
    secondary = HubSecondaryLight,
    onSecondary = HubOnSecondaryLight,
    secondaryContainer = HubSecondaryContainerLight,
    background = HubBackgroundLight,
    onBackground = HubOnBackgroundLight,
    surface = HubBackgroundLight,
    onSurface = HubOnBackgroundLight,
    surfaceVariant = HubSurfaceVariantLight,
    onSurfaceVariant = HubOnSurfaceVariantLight,
    outline = HubOutlineLight,
    tertiary = PaidAccentLight,
    onTertiary = PaidOnAccentLight,
)

val HubDarkColorScheme = darkColorScheme(
    primary = HubPrimaryDark,
    onPrimary = HubOnPrimaryDark,
    primaryContainer = HubPrimaryContainerDark,
    onPrimaryContainer = HubOnPrimaryContainerDark,
    secondary = HubSecondaryDark,
    onSecondary = HubOnSecondaryDark,
    secondaryContainer = HubSecondaryContainerDark,
    background = HubBackgroundDark,
    onBackground = HubOnBackgroundDark,
    surface = HubBackgroundDark,
    onSurface = HubOnBackgroundDark,
    surfaceVariant = HubSurfaceVariantDark,
    onSurfaceVariant = HubOnSurfaceVariantDark,
    outline = HubOutlineDark,
    tertiary = PaidAccentDark,
    onTertiary = PaidOnAccentDark,
)
