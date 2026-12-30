package vn.unlimit.vpngate.ui.components

import android.app.Activity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.view.WindowCompat
import vn.unlimit.vpngate.ui.theme.HubTokens
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.ui.theme.hubTokens

data class HubTopBarColors(
    val containerColor: Color,
    val contentColor: Color,
)

@Composable
fun hubTopBarColors(
    context: HubUiContext = hubTokens().context,
    tokens: HubTokens = hubTokens(),
): HubTopBarColors {
    val scheme = MaterialTheme.colorScheme
    return when {
        context == HubUiContext.PAID -> HubTopBarColors(
            containerColor = tokens.paidContainer,
            contentColor = tokens.paidOnContainer,
        )

        tokens.isDark -> HubTopBarColors(
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
        )

        else -> HubTopBarColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    context: HubUiContext = hubTokens().context,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    updateStatusBar: Boolean = false,
) {
    val colors = hubTopBarColors(context = context)

    if (updateStatusBar) {
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colors.containerColor.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    TopAppBar(
        modifier = modifier,
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = navigationIcon,
        actions = { actions() },
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.containerColor,
            titleContentColor = colors.contentColor,
            navigationIconContentColor = colors.contentColor,
            actionIconContentColor = colors.contentColor,
        ),
    )
}
