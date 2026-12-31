package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.PaidServer
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.ui.theme.HubTheme

class ConnectionUseProtocol : BottomSheetDialogFragment() {
    private var mVpnGateConnection: VPNGateConnection? = null
    private var paidServer: PaidServer? = null
    private var clickResult: ClickResult? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireActivity())
        dialog.setOnShowListener { dialog1: DialogInterface ->
            try {
                val d = dialog1 as BottomSheetDialog
                val bottomSheet = d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
                if (bottomSheet != null) BottomSheetBehavior.from(bottomSheet).state = BottomSheetBehavior.STATE_EXPANDED
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        fun portLabel(prefix: String, port: Int?): String =
            if (port != null && port > 0) "$prefix:$port" else prefix
        val tcpText = when {
            mVpnGateConnection != null -> portLabel("OVPN TCP", mVpnGateConnection!!.tcpPort)
            paidServer != null -> portLabel("OVPN TCP", paidServer!!.tcpPort)
            else -> "OVPN TCP"
        }
        val udpText = when {
            mVpnGateConnection != null -> portLabel("OVPN UDP", mVpnGateConnection!!.udpPort)
            paidServer != null -> portLabel("OVPN UDP", paidServer!!.udpPort)
            else -> "OVPN UDP"
        }
        val isPaid = paidServer != null
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        ProtocolChoiceContent(
                        tcpText = tcpText,
                        udpText = udpText,
                        isPaid = isPaid,
                        onSelect = { useUdp ->
                            clickResult?.onResult(useUdp)
                            try {
                                dismiss()
                            } catch (e: IllegalStateException) {
                                Log.e(TAG, "Got exception when handle on click ", e)
                            }
                        }
                        )
                    }
                }
            }
        }
    }

    interface ClickResult {
        fun onResult(useUdp: Boolean)
    }

    companion object {
        const val TAG = "ConnectionUseProtocol"
        fun newInstance(
            vpnGateConnection: VPNGateConnection?,
            clickResult: ClickResult?
        ): ConnectionUseProtocol {
            val connectionUseProtocol = ConnectionUseProtocol()
            connectionUseProtocol.mVpnGateConnection = vpnGateConnection
            connectionUseProtocol.clickResult = clickResult
            return connectionUseProtocol
        }

        fun newInstance(paidServer: PaidServer?, clickResult: ClickResult?): ConnectionUseProtocol {
            val connectionUseProtocol = ConnectionUseProtocol()
            connectionUseProtocol.paidServer = paidServer
            connectionUseProtocol.clickResult = clickResult
            return connectionUseProtocol
        }
    }
}

@Composable
private fun ProtocolChoiceContent(
    tcpText: String,
    udpText: String,
    isPaid: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = stringResource(R.string.connect_use_protocol), style = MaterialTheme.typography.titleLarge)
        androidx.compose.material3.OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = stringResource(R.string.protocol), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { onSelect(false) },
                        modifier = Modifier.weight(1f),
                        colors = if (isPaid) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary) else ButtonDefaults.buttonColors()
                    ) {
                        Text(tcpText)
                    }
                    Button(
                        onClick = { onSelect(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(udpText)
                    }
                }
            }
        }
    }
}
