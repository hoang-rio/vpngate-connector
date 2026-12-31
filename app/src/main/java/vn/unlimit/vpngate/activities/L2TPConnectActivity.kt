package vn.unlimit.vpngate.activities

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RelativeLayout
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.PaidServer
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.utils.DataUtil

class L2TPConnectActivity : AppCompatActivity() {
    private var dataUtil: DataUtil = App.instance!!.dataUtil!!
    private var adView: AdView? = null
    private var adInitRunnable: Runnable? = null
    private var adContainer: android.widget.FrameLayout? = null
    private val showAd = mutableStateOf(false)

    companion object {
        const val TYPE_FREE = 0
        const val TYPE_PAID = 1
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        val typeServer = intent.getIntExtra(BaseProvider.L2TP_SERVER_TYPE, TYPE_FREE)
        val isPaid = typeServer == TYPE_PAID
        val paidServerUtil = App.instance!!.paidServerUtil
        val freeConnection = if (!isPaid) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, VPNGateConnection::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION)
            }
        } else null
        val paidServer = if (isPaid) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, PaidServer::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION)
            }
        } else null

        val serverName = if (isPaid) paidServer?.serverName else freeConnection?.hostName
        val title = getString(R.string.l2tp_connect_title, serverName)
        val hint = getString(R.string.l2tp_connect_hint, serverName)
        val endpoint = if (isPaid) {
            if (dataUtil.getBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, false)) paidServer?.serverDomain else paidServer?.serverIp
        } else {
            if (dataUtil.getBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, false)) freeConnection?.hostName?.plus(".opengw.net") else freeConnection?.ip
        } ?: ""
        val username = if (isPaid) paidServerUtil?.getUserInfo()?.username.orEmpty() else "vpn"
        val password = if (isPaid) getString(R.string.vpn_pw_hint) else "vpn"
        val sharedSecret = if (isPaid) getString(R.string.vpn_paid_shared_secret) else "vpn"
        showAd.value = !isPaid && dataUtil.hasAds()

        setContent {
            HubTheme(context = if (isPaid) HubUiContext.PAID else HubUiContext.FREE) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(title, maxLines = 1) },
                            navigationIcon = {
                                IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close))
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (showAd.value) {
                            AndroidView(
                                modifier = Modifier.fillMaxWidth(),
                                factory = { context ->
                                    android.widget.FrameLayout(context).also { container ->
                                        adContainer = container
                                        loadBannerAds(container)
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    L2tpContent(
                        hint = hint,
                        endpoint = endpoint,
                        sharedSecret = sharedSecret,
                        username = username,
                        password = password,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }

    private fun loadBannerAds(container: android.widget.FrameLayout) {
        if (!dataUtil.hasAds()) return
        val runnable = Runnable {
            if (isFinishing || isDestroyed) return@Runnable
            try {
                adView = AdView(applicationContext)
                val params = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.WRAP_CONTENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    addRule(RelativeLayout.CENTER_HORIZONTAL, RelativeLayout.TRUE)
                    addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, RelativeLayout.TRUE)
                }
                adView!!.layoutParams = params
                container.addView(adView)
                val bannerAdRequest = com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest.Builder(
                    resources.getString(R.string.admob_banner_bottom_l2tp),
                    com.google.android.libraries.ads.mobile.sdk.banner.AdSize.LARGE_BANNER
                ).build()
                adView!!.loadAd(
                    bannerAdRequest,
                    object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.banner.BannerAd> {
                        override fun onAdLoaded(ad: com.google.android.libraries.ads.mobile.sdk.banner.BannerAd) {
                            Log.d("L2TPConnect", "Banner ad loaded")
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            runOnUiThread {
                                showAd.value = false
                                container.visibility = View.GONE
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        adInitRunnable = runnable
        App.runWhenInitialized(runnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        adInitRunnable?.let { App.cancelPendingCallbacks(it) }
    }
}

@Composable
private fun L2tpContent(
    hint: String,
    endpoint: String,
    sharedSecret: String,
    username: String,
    password: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.l2tp_connect_add), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Image(
                    painter = painterResource(R.drawable.add_vpn_connection),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    contentScale = ContentScale.Fit
                )
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        L2tpField(label = "Endpoint", value = endpoint)
                        L2tpField(label = "IPSec pre-shared key", value = sharedSecret)
                        L2tpField(label = "Username", value = username)
                        L2tpField(label = "Password", value = password)
                    }
                }
            }
        }

        OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.l2tp_tap_to_connect), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Image(
                    painter = painterResource(R.drawable.connected_vpn),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun L2tpField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.55f)
        )
    }
}
