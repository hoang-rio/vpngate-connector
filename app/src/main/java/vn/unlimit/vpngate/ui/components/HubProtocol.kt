package vn.unlimit.vpngate.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.unlimit.vpngate.models.VPNGateConnection

@Composable
fun HubProtocolPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

fun buildVpnProtocolLabels(
    tcpPort: Int,
    udpPort: Int,
    seTcpPort: Int,
    seUdpPort: Int,
    sstpSupported: Boolean,
    l2tpSupported: Boolean,
    includeUdp: Boolean,
): List<String> {
    fun portSuffix(port: Int, hideDefault443: Boolean = false): String =
        if (hideDefault443 && port == 443) "" else ":$port"

    return buildList {
        val showOvpnTcp = includeUdp && tcpPort > 0
        val showOvpnUdp = includeUdp && udpPort > 0
        if (showOvpnTcp && showOvpnUdp && tcpPort == udpPort) add("OVPN${portSuffix(tcpPort)}")
        else {
            if (showOvpnTcp) add("OVPN TCP${portSuffix(tcpPort)}")
            if (showOvpnUdp) add("OVPN UDP${portSuffix(udpPort)}")
        }

        val showSeTcp = seTcpPort > 0
        val showSeUdp = includeUdp && seUdpPort > 0
        if (showSeTcp && showSeUdp && seTcpPort == seUdpPort) add("SE${portSuffix(seTcpPort, hideDefault443 = true)}")
        else {
            if (showSeTcp) add("SE TCP${portSuffix(seTcpPort, hideDefault443 = true)}")
            if (showSeUdp) add("SE UDP${portSuffix(seUdpPort, hideDefault443 = true)}")
        }

        if (sstpSupported) {
            add(if (tcpPort > 0 && tcpPort != 443) "SSTP:$tcpPort" else "SSTP")
        }
        if (l2tpSupported) add("L2TP")
    }
}

fun buildVpnProtocolLabels(connection: VPNGateConnection, includeUdp: Boolean): List<String> =
    buildVpnProtocolLabels(
        tcpPort = connection.tcpPort,
        udpPort = connection.udpPort,
        seTcpPort = connection.seTcpPort,
        seUdpPort = connection.seUdpPort,
        sstpSupported = connection.isSSTPSupport(),
        l2tpSupported = connection.isL2TPSupport(),
        includeUdp = includeUdp,
    )
