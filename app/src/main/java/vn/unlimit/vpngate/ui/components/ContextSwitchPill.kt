package vn.unlimit.vpngate.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.unlimit.vpngate.ui.theme.HubDimens

/**
 * S2 context switcher: pill action placed at TopAppBar end.
 * - Free context: label "Paid Server"
 * - Paid context: label "Free Server"
 */
@Composable
fun ContextSwitchPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White.copy(alpha = 0.20f),
    contentColor: Color = Color.White,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.padding(end = HubDimens.TopBarActionEndPadding),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
