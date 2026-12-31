package vn.unlimit.vpngate.fragment.paidserver

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.LoginActivity
import vn.unlimit.vpngate.activities.paid.PaidServerActivity
import vn.unlimit.vpngate.activities.paid.ServerActivity
import vn.unlimit.vpngate.models.PaidServer
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.ui.components.HubProtocolPill
import vn.unlimit.vpngate.ui.components.buildVpnProtocolLabels
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.ServerViewModel

class ServersFragment : Fragment() {

    private var mContext: Context? = null
    private var serverViewModel: ServerViewModel? = null
    private var serversState = mutableStateOf<List<PaidServer>>(emptyList())
    private var loadingState = mutableStateOf(false)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    ServersScreen()
                }
            }
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mContext = context
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    private fun bindViewModel() {
        serverViewModel = ViewModelProvider(this)[ServerViewModel::class.java]
        serverViewModel?.isLoggedIn?.observe(viewLifecycleOwner) { isLoggedIn ->
            if (isLoggedIn == false) {
                val intentLogin = Intent(activity, LoginActivity::class.java)
                startActivity(intentLogin)
                activity?.finish()
            }
        }
        serverViewModel?.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            loadingState.value = isLoading == true
        }
        serverViewModel?.serverList?.observe(viewLifecycleOwner) { listServer ->
            serversState.value = listServer?.toList().orEmpty()
        }
        serverViewModel?.loadServer(activity as PaidServerActivity, true)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ServersScreen() {
        val vm = serverViewModel ?: return
        val isLoading by loadingState
        val servers by serversState
        val listState = rememberLazyListState()
        val shouldLoadMore by remember {
            derivedStateOf {
                val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                servers.isNotEmpty() && last >= servers.size - 3
            }
        }
        LaunchedEffect(shouldLoadMore, isLoading) {
            if (shouldLoadMore && !isLoading) {
                vm.loadServer(activity as PaidServerActivity)
            }
        }

        when {
            isLoading && servers.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = isLoading,
                    onRefresh = { vm.loadServer(activity as PaidServerActivity, true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            servers,
                            key = { _, item -> "${item.serverName}-${item.serverIp}-${item.serverDomain}" }
                        ) { _, server ->
                            PaidServerCard(server = server, onClick = { openServer(server) })
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }

    private fun openServer(server: PaidServer) {
        val intentServer = Intent(context, ServerActivity::class.java)
        intentServer.putExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, server)
        startActivity(intentServer)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaidServerCard(server: PaidServer, onClick: () -> Unit) {
    val statusColor = when (server.serverStatus) {
        "Full" -> MaterialTheme.colorScheme.error
        "Medium" -> MaterialTheme.colorScheme.tertiary
        else -> if (vn.unlimit.vpngate.ui.theme.hubTokens().isDark) vn.unlimit.vpngate.ui.theme.StatusConnectedDark else vn.unlimit.vpngate.ui.theme.StatusConnected
    }
    val statusText = when (server.serverStatus) {
        "Full" -> stringResource(R.string.full)
        "Medium" -> stringResource(R.string.medium)
        else -> stringResource(R.string.good)
    }
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AndroidView(
                    modifier = Modifier.size(44.dp),
                    factory = { ctx -> android.widget.ImageView(ctx) },
                    update = { imageView ->
                        Glide.with(imageView)
                            .load(App.instance!!.dataUtil!!.baseUrl + "/images/flags/" + server.serverCountryCode + ".png")
                            .placeholder(R.color.colorOverlay)
                            .error(R.color.colorOverlay)
                            .into(imageView)
                    }
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(server.serverLocation.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(server.serverIp.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!server.serverDomain.isNullOrEmpty()) {
                        Text(server.serverDomain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(statusText, color = statusColor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("${server.sessionCount}/${server.maxSession}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!server.serverName.isNullOrEmpty()) {
                Text(server.serverName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val protocols = buildVpnProtocolLabels(
                tcpPort = server.tcpPort,
                udpPort = server.udpPort,
                seTcpPort = server.tcpPort,
                seUdpPort = server.udpPort,
                sstpSupported = server.isSSTPSupport(),
                l2tpSupported = server.isL2TPSupport(),
                includeUdp = true,
            )
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                protocols.forEach { HubProtocolPill(it) }
            }
        }
    }
}
