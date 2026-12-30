package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.PaidServer
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.ui.theme.HubTheme

/**
 * Bottom sheet dialog for selecting VPN protocol (OpenVPN or SoftEther)
 */
class VpnProtocolSelectionDialog : BottomSheetDialogFragment() {

    private var listener: ProtocolSelectionListener? = null
    private var isSoftEtherAvailable: Boolean = true

    private var serverName: String = ""
    private var serverCountry: String = ""
    private var tcpPort: Int = 0
    private var udpPort: Int = 0
    private var seTcpPort: Int = 0
    private var seUdpPort: Int = 0
    private var sstpSupport: Boolean = false
    private var isUdpOnly: Boolean = false

    interface ProtocolSelectionListener {
        fun onProtocolSelected(protocol: VpnProtocol)
    }

    enum class VpnProtocol {
        OPENVPN_TCP,
        OPENVPN_UDP,
        SOFTEther_TCP,
        SOFTEther_UDP,
        MS_SSTP
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, com.google.android.material.R.style.Theme_Material3_DayNight_BottomSheetDialog)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val hasSoftEtherTcp = isSoftEtherAvailable && seTcpPort > 0
        val hasSoftEtherUdp = isSoftEtherAvailable && seUdpPort > 0
        val hasTcp = tcpPort > 0
        val hasUdp = udpPort > 0
        val hasSstp = sstpSupport && tcpPort > 0

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    ProtocolSelectionContent(
                        serverName = serverName,
                        serverCountry = serverCountry,
                        hasSoftEtherTcp = hasSoftEtherTcp,
                        seTcpPort = seTcpPort,
                        hasSoftEtherUdp = hasSoftEtherUdp,
                        seUdpPort = seUdpPort,
                        hasTcp = hasTcp,
                        tcpPort = tcpPort,
                        hasUdp = hasUdp,
                        udpPort = udpPort,
                        hasSstp = hasSstp,
                        onSelect = { protocol ->
                            listener?.onProtocolSelected(protocol)
                            dismiss()
                        },
                        onUnavailable = { msgRes ->
                            Toast.makeText(context, msgRes, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet = bottomSheetDialog.findViewById<FrameLayout>(
            com.google.android.material.R.id.design_bottom_sheet
        ) ?: return

        BottomSheetBehavior.from(bottomSheet).apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
        bottomSheet.post {
            val availableHeight = resources.displayMetrics.heightPixels
            if (bottomSheet.height >= availableHeight) {
                bottomSheet.layoutParams = bottomSheet.layoutParams.apply {
                    height = availableHeight
                }
            }
        }
    }

    fun setSoftEtherAvailable(available: Boolean) {
        this.isSoftEtherAvailable = available
    }

    fun setProtocolSelectionListener(listener: ProtocolSelectionListener) {
        this.listener = listener
    }

    companion object {
        const val TAG = "VpnProtocolSelectionDialog"

        fun newInstance(
            connection: VPNGateConnection?,
            isSoftEtherAvailable: Boolean = true
        ): VpnProtocolSelectionDialog {
            return VpnProtocolSelectionDialog().apply {
                serverName = connection?.calculateHostName ?: ""
                serverCountry = connection?.countryLong ?: ""
                tcpPort = connection?.tcpPort ?: 0
                udpPort = connection?.udpPort ?: 0
                seTcpPort = connection?.seTcpPort ?: 0
                seUdpPort = connection?.seUdpPort ?: 0
                sstpSupport = connection?.isSSTPSupport() == true
                isUdpOnly = connection?.isUdpOnly == true
                setSoftEtherAvailable(isSoftEtherAvailable)
            }
        }

        fun newInstance(
            server: PaidServer?,
            isSoftEtherAvailable: Boolean = true
        ): VpnProtocolSelectionDialog {
            return VpnProtocolSelectionDialog().apply {
                serverName = server?.serverDomain ?: ""
                serverCountry = server?.serverLocation ?: ""
                tcpPort = server?.tcpPort ?: 0
                udpPort = server?.udpPort ?: 0
                seTcpPort = server?.tcpPort ?: 0
                seUdpPort = server?.udpPort ?: 0
                sstpSupport = server?.isSSTPSupport() == true
                isUdpOnly = server?.isUdpOnly == true
                setSoftEtherAvailable(isSoftEtherAvailable)
            }
        }
    }
}

@Composable
private fun ProtocolSelectionContent(
    serverName: String,
    serverCountry: String,
    hasSoftEtherTcp: Boolean,
    seTcpPort: Int,
    hasSoftEtherUdp: Boolean,
    seUdpPort: Int,
    hasTcp: Boolean,
    tcpPort: Int,
    hasUdp: Boolean,
    udpPort: Int,
    hasSstp: Boolean,
    onSelect: (VpnProtocolSelectionDialog.VpnProtocol) -> Unit,
    onUnavailable: (Int) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_earth_grey),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(text = serverName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (serverCountry.isNotEmpty()) {
                        Text(text = serverCountry, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(text = stringResource(R.string.connect_use_protocol), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            if (hasSoftEtherTcp) {
                ProtocolCard(
                    title = stringResource(R.string.softether_vpn_tcp),
                    subtitle = stringResource(R.string.protocol_available_port, seTcpPort),
                    onClick = { onSelect(VpnProtocolSelectionDialog.VpnProtocol.SOFTEther_TCP) }
                )
            }
            if (hasSoftEtherUdp) {
                ProtocolCard(
                    title = stringResource(R.string.softether_vpn_udp),
                    subtitle = stringResource(R.string.protocol_available_port, seUdpPort),
                    onClick = { onSelect(VpnProtocolSelectionDialog.VpnProtocol.SOFTEther_UDP) }
                )
            }
            if (hasTcp) {
                ProtocolCard(
                    title = stringResource(R.string.openvpn_tcp),
                    subtitle = stringResource(R.string.protocol_available_port, tcpPort),
                    onClick = { onSelect(VpnProtocolSelectionDialog.VpnProtocol.OPENVPN_TCP) }
                )
            }
            if (hasUdp) {
                ProtocolCard(
                    title = stringResource(R.string.openvpn_udp),
                    subtitle = stringResource(R.string.protocol_available_port, udpPort),
                    onClick = { onSelect(VpnProtocolSelectionDialog.VpnProtocol.OPENVPN_UDP) }
                )
            }
            if (hasSstp) {
                ProtocolCard(
                    title = stringResource(R.string.connect_via_sstp),
                    subtitle = stringResource(R.string.protocol_available_port, tcpPort),
                    onClick = { onSelect(VpnProtocolSelectionDialog.VpnProtocol.MS_SSTP) }
                )
            }
        }
    }
}

@Composable
private fun ProtocolCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.mipmap.ic_launcher),
                contentDescription = null,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Image(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}
