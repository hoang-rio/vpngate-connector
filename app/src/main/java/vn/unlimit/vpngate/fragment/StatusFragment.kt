package vn.unlimit.vpngate.fragment

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import de.blinkt.openvpn.VpnProfile
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConfigParser.ConfigParseError
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.OpenVPNManagement
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import de.blinkt.openvpn.core.VpnStatus.ByteCountListener
import de.blinkt.openvpn.utils.TotalTraffic
import kittoku.osc.preference.OscPrefKey
import kittoku.osc.service.SstpTrafficSnapshot
import kittoku.osc.service.SstpVpnService
import vn.unlimit.softether.SoftEtherTrafficSnapshot
import vn.unlimit.softether.SoftEtherVpnService
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.App.Companion.instance
import vn.unlimit.vpngate.BuildConfig
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.DetailActivity
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.utils.DataUtil
import vn.unlimit.vpngate.utils.NotificationUtil
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStreamReader

/**
 * Created by hoangnd on 2/9/2018.
 */
class StatusFragment : Fragment(), View.OnClickListener, VpnStatus.StateListener,
    ByteCountListener, SoftEtherVpnService.StateListener, SoftEtherVpnService.TrafficListener,
    SstpVpnService.TrafficListener {
    companion object {
        private const val TAG = "StatusFragment"
        const val START_VPN_SSTP: Int = 80
        const val ACTION_VPN_CONNECT: String = "kittoku.osc.connect"
        const val ACTION_VPN_DISCONNECT: String = "kittoku.osc.disconnect"
    }

    private var mVPNService: IOpenVPNServiceInternal? = null
    private val mConnection: ServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(
            className: ComponentName,
            service: IBinder
        ) {
            mVPNService = IOpenVPNServiceInternal.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            mVPNService = null
        }
    }
    private var dataUtil: DataUtil? = null
    private var mVpnGateConnection: VPNGateConnection? = null
    private var isConnecting = false
    private var isAuthFailed = false
    private var isDetached = false
    private var mInterstitialAd: InterstitialAd? = null
    private var vpnProfile: VpnProfile? = null
    private var mContext: Context? = null
    private var isFullScreenAdsLoaded = false
    private lateinit var excludeAppsManager: vn.unlimit.vpngate.utils.ExcludeAppsManager
    private lateinit var prefs: SharedPreferences
    private var adInitRunnable: Runnable? = null
    private lateinit var listener: SharedPreferences.OnSharedPreferenceChangeListener
    private var isSSTPConnected = false
    private var isSSTPConnectOrDisconnecting = false
    private var isSoftEtherConnected = false
    private var lastOpenVpnInBytes = 0L
    private var lastOpenVpnOutBytes = 0L
    private var lastOpenVpnDiffInBytes = 0L
    private var lastOpenVpnDiffOutBytes = 0L

    // Compose UI state
    private var uiStatusText by mutableStateOf("")
    private var uiOnOffActivated by mutableStateOf(false)
    private var uiOnOffEnabled by mutableStateOf(true)
    private var uiCheckIpVisible by mutableStateOf(false)
    private var uiExcludeAppsText by mutableStateOf("")
    private var uiUploadSession by mutableStateOf("0 B")
    private var uiUploadSpeed by mutableStateOf("0 B/s")
    private var uiDownloadSession by mutableStateOf("0 B")
    private var uiDownloadSpeed by mutableStateOf("0 B/s")
    private var uiTotalUpload by mutableStateOf("0 B")
    private var uiTotalDownload by mutableStateOf("0 B")

    private val isFreeConnected: Boolean
        get() = (checkStatus() || isSoftEtherConnected || isSSTPConnected) && !dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)

    private val isAnyConnected: Boolean
        get() = checkStatus() || isSSTPConnected || isSoftEtherConnected

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Initialize exclude apps manager
        excludeAppsManager = vn.unlimit.vpngate.utils.ExcludeAppsManager(requireContext())
        excludeAppsManager.setCallback(object : vn.unlimit.vpngate.utils.ExcludeAppsManager.ExcludeAppsCallback {
            override fun updateButtonText(count: Int) {
                uiExcludeAppsText = context?.getString(R.string.exclude_apps_text, count) ?: "Excluding $count app(s) from VPN"
            }

            override fun restartVpnIfRunning() {
                var vpnRestarted = false
                // Check if OpenVPN is currently running and restart it
                if (checkStatus()) {
                    // Disconnect first
                    stopVpn()
                    // Wait a bit then reconnect
                    Handler(Looper.getMainLooper()).postDelayed({
                        prepareVpn()
                    }, 500)
                    vpnRestarted = true
                }
                // Check if SoftEther is running and restart it
                else if (isSoftEtherConnected && mVpnGateConnection != null) {
                    stopVpn()
                    Handler(Looper.getMainLooper()).postDelayed({
                        val useTcp = !dataUtil!!.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
                        startSoftEtherConnection(useTcp)
                    }, 500)
                    vpnRestarted = true
                }
                // Check if SSTP is currently running and restart it
                else if (isSSTPConnected && mVpnGateConnection != null) {
                    // Disconnect SSTP first
                    startVpnSSTPService(ACTION_VPN_DISCONNECT)
                    // Wait a bit then reconnect
                    Handler(Looper.getMainLooper()).postDelayed({
                        connectSSTPVPN()
                    }, 500)
                    vpnRestarted = true
                }
                if (vpnRestarted) {
                    Toast.makeText(context, getString(R.string.vpn_restarted_for_settings), Toast.LENGTH_LONG).show()
                }
            }
        })

        loadAdMob()
        bindData()
        excludeAppsManager.updateExcludeAppsButtonText { text ->
            uiExcludeAppsText = text
        }
        initSSTP()
        onHiddenChanged(true)
        VpnStatus.addStateListener(this)
        VpnStatus.addByteCountListener(this)
        SoftEtherVpnService.addStateListener(this)
        SoftEtherVpnService.addTrafficListener(this)
        SstpVpnService.addTrafficListener(this)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                vn.unlimit.vpngate.ui.theme.HubTheme {
                    StatusScreenContent(
                        statusText = uiStatusText,
                        isActivated = uiOnOffActivated,
                        isEnabled = uiOnOffEnabled,
                        checkIpVisible = uiCheckIpVisible,
                        excludeAppsText = uiExcludeAppsText,
                        uploadSession = uiUploadSession,
                        uploadSpeed = uiUploadSpeed,
                        downloadSession = uiDownloadSession,
                        downloadSpeed = uiDownloadSpeed,
                        totalUpload = uiTotalUpload,
                        totalDownload = uiTotalDownload,
                        onOnOffClick = { handleOnOffClick() },
                        onExcludeAppsClick = { handleExcludeAppsClick() },
                        onClearStatisticsClick = { handleClearStatisticsClick() },
                        onCheckIpClick = { handleCheckIpClick() }
                    )
                }
            }
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        if (!hidden) {
            bindData()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            dataUtil = instance!!.dataUtil
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAttach(context: Context) {
        mContext = context
        isDetached = false
        super.onAttach(context)
    }

    private fun bindData() {
        try {
            mVpnGateConnection = dataUtil!!.lastVPNConnection
            if (isFreeConnected) {
                uiOnOffActivated = true
                uiStatusText = String.format(resources.getString(R.string.tap_to_disconnect), connectionName)
            } else if (mVpnGateConnection != null) {
                uiStatusText = String.format(resources.getString(R.string.tap_to_connect_last), connectionName)
            } else {
                uiOnOffActivated = false
                uiOnOffEnabled = false
                uiStatusText = getString(R.string.no_last_vpn_server)
            }
            refreshTrafficMonitor()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopVpn() {
        //prepareStopVPN();
        ProfileManager.setConnectedVpnProfileDisconnected(context)
        if (mVPNService != null) {
            try {
                mVPNService!!.stopVPN(false)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
        if (isSoftEtherConnected) {
            val intent = Intent(context, SoftEtherVpnService::class.java)
            intent.action = SoftEtherVpnService.ACTION_DISCONNECT
            context?.startService(intent)
        }
    }

    private fun loadAdMob() {
        if (dataUtil!!.hasAds() && dataUtil!!.getBooleanSetting(DataUtil.USER_ALLOWED_VPN, false)) {
            val runnable = Runnable {
                if (!isAdded) return@Runnable
                val adRequest = AdRequest.Builder(getString(R.string.admob_full_screen_status)).build()
                InterstitialAd.load(
                    adRequest,
                    object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<InterstitialAd> {
                        override fun onAdLoaded(interstitialAd: InterstitialAd) {
                            mInterstitialAd = interstitialAd
                            isFullScreenAdsLoaded = true
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            mInterstitialAd = null
                        }
                    })
            }
            adInitRunnable = runnable
            App.runWhenInitialized(runnable)
        }
    }

    private fun showAds() {
        if (dataUtil!!.hasAds() && App.isMobileAdsInitialized && isFullScreenAdsLoaded && mInterstitialAd != null) {
            isFullScreenAdsLoaded = false
            mInterstitialAd!!.adEventCallback = object : com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback {
                override fun onAdDismissedFullScreenContent() {
                    mInterstitialAd = null
                    isFullScreenAdsLoaded = false
                }
                override fun onAdFailedToShowFullScreenContent(error: com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError) {
                    mInterstitialAd = null
                    isFullScreenAdsLoaded = false
                }
            }
            mInterstitialAd!!.show(requireActivity())
        }
    }



    override fun onClick(view: View) {
        // Compose handles clicks via dedicated handlers
    }

    private fun handleExcludeAppsClick() {
        excludeAppsManager.openExcludeAppsManager(parentFragmentManager)
    }

    private fun handleClearStatisticsClick() {
        TotalTraffic.clearTotal(mContext)
        Toast.makeText(context, "Statistics clear completed", Toast.LENGTH_SHORT).show()
        uiTotalUpload = OpenVPNService.humanReadableByteCount(0, false, resources)
        uiTotalDownload = OpenVPNService.humanReadableByteCount(0, false, resources)
    }

    private fun handleCheckIpClick() {
        val params = Bundle()
        params.putString("type", "check ip click")
        params.putString("hostname", mVpnGateConnection?.calculateHostName ?: "")
        params.putString("ip", mVpnGateConnection?.ip ?: "")
        params.putString("country", mVpnGateConnection?.countryLong ?: "")
        mContext?.let { FirebaseAnalytics.getInstance(it).logEvent("Click_Check_IP", params) }
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            FirebaseRemoteConfig.getInstance().getString("vpn_check_ip_url").toUri()
        )
        startActivity(browserIntent)
    }

    private fun handleOnOffClick() {
            if (mVpnGateConnection == null) {
                return
            }

            if (isAnyConnected) {
                if (isFreeConnected) {
                    // Free connected: just disconnect
                    val params = Bundle()
                    params.putString("type", "disconnect current")
                    params.putString("ip", mVpnGateConnection!!.ip)
                    params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                    params.putString("country", mVpnGateConnection!!.countryLong)
                    FirebaseAnalytics.getInstance(mContext!!).logEvent("Disconnect_VPN", params)

                    if (checkStatus() || isSoftEtherConnected) {
                        stopVpn()
                        isConnecting = false
                        uiOnOffActivated = false
                        uiStatusText = getString(R.string.disconnecting)
                    } else {
                        startVpnSSTPService(ACTION_VPN_DISCONNECT)
                        uiOnOffActivated = false
                        uiStatusText = getString(R.string.sstp_disconnecting)
                    }
                } else {
                    // Paid connected: disconnect paid and connect free
                    val params = Bundle()
                    params.putString("type", "disconnect paid and connect free")
                    params.putString("ip", mVpnGateConnection!!.ip)
                    params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                    params.putString("country", mVpnGateConnection!!.countryLong)
                    FirebaseAnalytics.getInstance(mContext!!).logEvent("Disconnect_Paid_Connect_Free", params)

                    // Determine current connection type and disconnect
                    val currentMethod = if (checkStatus()) "openvpn" else if (isSoftEtherConnected) "softether" else "sstp"
                    if (currentMethod == "openvpn" || currentMethod == "softether") {
                        stopVpn()
                    } else {
                        startVpnSSTPService(ACTION_VPN_DISCONNECT)
                    }

                    // Determine target connection method and connect
                    val targetMethod = dataUtil!!.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
                    dataUtil!!.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (targetMethod == "sstp") {
                            connectSSTPVPN()
                        } else if (targetMethod == "softether") {
                            showAds()
                            val useTcp = !dataUtil!!.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
                            startSoftEtherConnection(useTcp)
                        } else {
                            showAds()
                            prepareVpn()
                        }
                        uiStatusText = getString(R.string.connecting) + " " + connectionName
                        uiOnOffActivated = true
                        isConnecting = true
                    }, 1000) // Wait 1 second for disconnection to complete
                }
            } else {
                if (isConnecting) {
                    // Cancel a connecting VPN (SoftEther/OpenVPN/SSTP)
                    val method = dataUtil!!.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
                    when (method) {
                        "softether" -> {
                            val intent = Intent(context, SoftEtherVpnService::class.java)
                            intent.action = SoftEtherVpnService.ACTION_DISCONNECT
                            context?.startService(intent)
                        }
                        "sstp" -> startVpnSSTPService(ACTION_VPN_DISCONNECT)
                        else -> stopVpn()
                    }
                    isConnecting = false
                    uiOnOffActivated = false
                    uiStatusText = getString(R.string.disconnecting)
                } else {
                // No connected: create a new connect
                val method = dataUtil!!.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
                if (method == "sstp") {
                    handleSSTPBtn()
                } else if (method == "softether") {
                    if (!isConnecting) {
                        dataUtil!!.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                        showAds()
                        val params = Bundle()
                        params.putString("type", "connect softether from status")
                        params.putString("ip", mVpnGateConnection!!.ip)
                        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                        params.putString("country", mVpnGateConnection!!.countryLong)
                        FirebaseAnalytics.getInstance(mContext!!).logEvent("Connect_VPN", params)
                        
                        val useTcp = !dataUtil!!.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
                        startSoftEtherConnection(useTcp)
                        
                        uiStatusText = getString(R.string.connecting) + " " + connectionName
                        uiOnOffActivated = true
                        isConnecting = true
                    }
                } else {
                    if (!isConnecting) {
                        dataUtil!!.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                        showAds()
                        val params = Bundle()
                        params.putString("type", "connect from status")
                        params.putString("ip", mVpnGateConnection!!.ip)
                        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                        params.putString("country", mVpnGateConnection!!.countryLong)
                        FirebaseAnalytics.getInstance(mContext!!).logEvent("Connect_VPN", params)
                        prepareVpn()
                        uiStatusText = getString(R.string.connecting) + " " + connectionName
                        uiOnOffActivated = true
                        isConnecting = true
                    }
                }
                }
            }
    }

    private fun prepareVpn() {
        if (loadVpnProfile()) {
            startVpn()
        } else {
            Toast.makeText(context, getString(R.string.error_load_profile), Toast.LENGTH_SHORT)
                .show()
        }
    }

    /**
     * Resolves the primary DNS to use based on user settings:
     * 1. Block Ads → AdGuard primary DNS (from Firebase Remote Config)
     * 2. Custom DNS → user-defined primary DNS (if set)
     * 3. Fallback → 8.8.8.8
     */
    private fun resolvePrimaryDns(): String {
        return when {
            dataUtil!!.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ->
                FirebaseRemoteConfig.getInstance()
                    .getString(getString(R.string.dns_block_ads_primary_cfg_key))
                    .ifEmpty { "8.8.8.8" }
            dataUtil!!.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false) ->
                dataUtil!!.getStringSetting(DataUtil.CUSTOM_DNS_IP_1, "8.8.8.8") ?: "8.8.8.8"
            else -> "8.8.8.8"
        }
    }

    /**
     * Resolves the secondary DNS to use based on user settings:
     * 1. Block Ads → AdGuard secondary DNS (from Firebase Remote Config)
     * 2. Custom DNS → user-defined secondary DNS (if set)
     * 3. Fallback → 8.8.4.4
     */
    private fun resolveSecondaryDns(): String {
        return when {
            dataUtil!!.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ->
                FirebaseRemoteConfig.getInstance()
                    .getString(getString(R.string.dns_block_ads_alternative_cfg_key))
                    .ifEmpty { "8.8.4.4" }
            dataUtil!!.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false) ->
                dataUtil!!.getStringSetting(DataUtil.CUSTOM_DNS_IP_2, "8.8.4.4")
                    ?.takeIf { it.isNotEmpty() } ?: "8.8.4.4"
            else -> "8.8.4.4"
        }
    }

    private fun loadVpnProfile(): Boolean {
        try {
            val useUdp = dataUtil!!.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
            dataUtil!!.setBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, useUdp)
            val data = if (useUdp) {
                mVpnGateConnection!!.openVpnConfigDataUdp!!.toByteArray()
            } else {
                mVpnGateConnection!!.openVpnConfigData!!.toByteArray()
            }
            val cp = ConfigParser()
            val isr = InputStreamReader(ByteArrayInputStream(data))
            cp.parseConfig(isr)
            vpnProfile = cp.convertProfile()
            vpnProfile!!.mName = mVpnGateConnection!!.getName(useUdp)
            vpnProfile?.mCompatMode = App.VPN_PROFILE_COMPAT_MODE_24X

            // Configure split tunneling - exclude apps from VPN
            excludeAppsManager.configureSplitTunneling(vpnProfile)
            if (dataUtil!!.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ||
                dataUtil!!.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false)) {
                vpnProfile!!.mOverrideDNS = true
                vpnProfile!!.mDNS1 = resolvePrimaryDns()
                vpnProfile!!.mDNS2 = resolveSecondaryDns()
            }
            ProfileManager.setTemporaryProfile(activity, vpnProfile)
        } catch (e: IOException) {
            e.printStackTrace()
            return false
        } catch (e: ConfigParseError) {
            e.printStackTrace()
            return false
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }

        return true
    }

    private val startActivityIntentOpenVPN: ActivityResultLauncher<Intent> =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (it.resultCode == Activity.RESULT_OK) {
                VPNLaunchHelper.startOpenVpn(vpnProfile, mContext, null, true)
            }
        }

    private fun requestNotificationPermission() {
        (activity as? AppCompatActivity)?.let {
            NotificationUtil(it).requestPermission()
        }
    }

    private fun startVpn() {
        requestNotificationPermission()
        val intent = VpnService.prepare(context)

        if (intent != null) {
            VpnStatus.updateStateString(
                "USER_VPN_PERMISSION", "", R.string.state_user_vpn_permission,
                ConnectionStatus.LEVEL_WAITING_FOR_USER_INPUT
            )
            // Start the query
            try {
                startActivityIntentOpenVPN.launch(intent)
            } catch (ane: ActivityNotFoundException) {
                // Shame on you Sony! At least one user reported that
                // an official Sony Xperia Arc S image triggers this exception
                VpnStatus.logError(de.blinkt.openvpn.R.string.no_vpn_support_image)
            }
        } else {
            VPNLaunchHelper.startOpenVpn(vpnProfile, mContext, null, true)
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val intent = Intent(context, OpenVPNService::class.java)
            OpenVPNService.mDisplaySpeed =
                dataUtil!!.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
            SoftEtherVpnService.mDisplaySpeed =
                dataUtil!!.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
            SstpVpnService.mDisplaySpeed =
                dataUtil!!.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
            intent.setAction(OpenVPNService.START_SERVICE)
            requireActivity().bindService(intent, mConnection, Context.BIND_AUTO_CREATE)
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            TotalTraffic.saveTotal(mContext)
            requireActivity().unbindService(mConnection)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        adInitRunnable?.let { App.cancelPendingCallbacks(it) }
        try {
            VpnStatus.removeStateListener(this)
            VpnStatus.removeByteCountListener(this)
            SoftEtherVpnService.removeStateListener(this)
            SoftEtherVpnService.removeTrafficListener(this)
            SstpVpnService.removeTrafficListener(this)
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun setConnectedVPN(uuid: String) {
        // Do nothing
    }

    override fun updateByteCount(`in`: Long, out: Long, diffIn: Long, diffOut: Long) {
        if (isDetached()) {
            return
        }
        lastOpenVpnInBytes = `in`
        lastOpenVpnOutBytes = out
        lastOpenVpnDiffInBytes = diffIn
        lastOpenVpnDiffOutBytes = diffOut
        activity?.runOnUiThread {
            if (isFreeConnected && !isDetached && !isSoftEtherConnected && !isSSTPConnected) {
                uiDownloadSession =
                    OpenVPNService.humanReadableByteCount(`in`, false, resources)
                uiDownloadSpeed = OpenVPNService.humanReadableByteCount(
                    diffIn / OpenVPNManagement.mBytecountInterval,
                    true,
                    resources
                )
                uiUploadSession =
                    OpenVPNService.humanReadableByteCount(out, false, resources)
                uiUploadSpeed = OpenVPNService.humanReadableByteCount(
                    diffOut / OpenVPNManagement.mBytecountInterval,
                    true,
                    resources
                )
                uiTotalDownload =
                    OpenVPNService.humanReadableByteCount(TotalTraffic.inTotal, false, resources)
                uiTotalUpload =
                    OpenVPNService.humanReadableByteCount(TotalTraffic.outTotal, false, resources)
            }
        }
    }

    override fun onSoftEtherTrafficUpdated(snapshot: SoftEtherTrafficSnapshot) {
        if (isDetached() || !isSoftEtherConnected || dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
            return
        }
        activity?.runOnUiThread {
            if (!isDetached && isSoftEtherConnected) {
                renderSoftEtherTrafficSnapshot(snapshot)
            }
        }
    }

    override fun onSstpTrafficUpdated(snapshot: SstpTrafficSnapshot) {
        if (isDetached() || !isSSTPConnected || dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
            return
        }
        activity?.runOnUiThread {
            if (!isDetached && isSSTPConnected) {
                renderSstpTrafficSnapshot(snapshot)
            }
        }
    }

    private fun renderSoftEtherTrafficSnapshot(snapshot: SoftEtherTrafficSnapshot) {
        TotalTraffic.getTotalTraffic(requireContext())
        uiDownloadSession =
            OpenVPNService.humanReadableByteCount(snapshot.inBytes, false, resources)
        uiDownloadSpeed =
            OpenVPNService.humanReadableByteCount(snapshot.inBytesPerSecond(), true, resources)
        uiUploadSession =
            OpenVPNService.humanReadableByteCount(snapshot.outBytes, false, resources)
        uiUploadSpeed =
            OpenVPNService.humanReadableByteCount(snapshot.outBytesPerSecond(), true, resources)
        uiTotalDownload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.inTotal, false, resources)
        uiTotalUpload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.outTotal, false, resources)
    }

    private fun renderSstpTrafficSnapshot(snapshot: SstpTrafficSnapshot) {
        TotalTraffic.getTotalTraffic(requireContext())
        uiDownloadSession =
            OpenVPNService.humanReadableByteCount(snapshot.inBytes, false, resources)
        uiDownloadSpeed =
            OpenVPNService.humanReadableByteCount(snapshot.inBytesPerSecond(), true, resources)
        uiUploadSession =
            OpenVPNService.humanReadableByteCount(snapshot.outBytes, false, resources)
        uiUploadSpeed =
            OpenVPNService.humanReadableByteCount(snapshot.outBytesPerSecond(), true, resources)
        uiTotalDownload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.inTotal, false, resources)
        uiTotalUpload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.outTotal, false, resources)
    }

    private fun resetSoftEtherTrafficViews() {
        uiDownloadSession = OpenVPNService.humanReadableByteCount(0, false, resources)
        uiDownloadSpeed = OpenVPNService.humanReadableByteCount(0, true, resources)
        uiUploadSession = OpenVPNService.humanReadableByteCount(0, false, resources)
        uiUploadSpeed = OpenVPNService.humanReadableByteCount(0, true, resources)
        uiTotalDownload = OpenVPNService.humanReadableByteCount(0, false, resources)
        uiTotalUpload = OpenVPNService.humanReadableByteCount(0, false, resources)
    }

    private fun refreshTrafficMonitor() {
        if (isDetached) return
        val isPaidSession = dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
        val lastConnectMethod = dataUtil!!.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
        when {
            isSoftEtherConnected && !isPaidSession -> {
                onSoftEtherTrafficUpdated(SoftEtherVpnService.currentTrafficSnapshot)
            }
            isSSTPConnected && !isPaidSession -> {
                onSstpTrafficUpdated(SstpVpnService.currentTrafficSnapshot)
            }
            checkStatus() && !isPaidSession -> {
                renderOpenVpnTrafficSnapshot()
            }
            lastConnectMethod == "softether" && !isPaidSession &&
                SoftEtherVpnService.lastTrafficSnapshot != SoftEtherTrafficSnapshot.EMPTY -> {
                renderSoftEtherTrafficSnapshot(SoftEtherVpnService.lastTrafficSnapshot)
            }
            lastConnectMethod == "sstp" && !isPaidSession &&
                SstpVpnService.lastTrafficSnapshot != SstpTrafficSnapshot.EMPTY -> {
                renderSstpTrafficSnapshot(SstpVpnService.lastTrafficSnapshot)
            }
            else -> resetSoftEtherTrafficViews()
        }
    }

    private fun renderOpenVpnTrafficSnapshot() {
        uiDownloadSession =
            OpenVPNService.humanReadableByteCount(lastOpenVpnInBytes, false, resources)
        uiDownloadSpeed =
            OpenVPNService.humanReadableByteCount(
                lastOpenVpnDiffInBytes / OpenVPNManagement.mBytecountInterval,
                true,
                resources
            )
        uiUploadSession =
            OpenVPNService.humanReadableByteCount(lastOpenVpnOutBytes, false, resources)
        uiUploadSpeed =
            OpenVPNService.humanReadableByteCount(
                lastOpenVpnDiffOutBytes / OpenVPNManagement.mBytecountInterval,
                true,
                resources
            )
        uiTotalDownload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.inTotal, false, resources)
        uiTotalUpload =
            OpenVPNService.humanReadableByteCount(TotalTraffic.outTotal, false, resources)
    }

    override fun onDetach() {
        isDetached = true
        super.onDetach()
    }

    private fun checkStatus(): Boolean {
        try {
            return VpnStatus.isVPNActive()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return false
    }

    private val connectionName: String
        get() {
            val method = dataUtil!!.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
            val useUdp = if (method == "sstp") {
                false
            } else {
                dataUtil!!.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
            }
            val baseName = mVpnGateConnection!!.getName(useUdp, method == "softether")
            return if (method == "sstp") {
                "MS-SSTP:$baseName"
            } else if (method == "softether") {
                "SoftEther:$baseName"
            } else {
                "OpenVPN:$baseName"
            }
        }

    override fun updateState(
        state: String,
        logmessage: String,
        localizedResId: Int,
        status: ConnectionStatus,
        intent: Intent?
    ) {
        activity?.runOnUiThread {
            try {
                // Don't override status text if SSTP is connected or if it's a paid connection
                if (!isSSTPConnected && !isSoftEtherConnected && !dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
                    uiStatusText = VpnStatus.getLastCleanLogMessage(mContext)
                }
                dataUtil!!.setBooleanSetting(DataUtil.USER_ALLOWED_VPN, true)
                when (status) {
                    ConnectionStatus.LEVEL_CONNECTED -> {
                        if (dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
                            // Connected via paid server, treat as disconnected state
                            uiOnOffActivated = false
                            uiStatusText =
                                String.format(getString(R.string.tap_to_connect_last), connectionName)
                            uiCheckIpVisible = false
                        } else {
                            uiOnOffActivated = true
                            isConnecting = false
                            isAuthFailed = false
                            uiStatusText = getString(R.string.connected_to, connectionName)
                            uiCheckIpVisible = true
                            val isStartUpDetail =
                                dataUtil!!.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
                            OpenVPNService.setNotificationActivityClass(if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java)
                        }
                    }

                    ConnectionStatus.LEVEL_WAITING_FOR_USER_INPUT -> dataUtil!!.setBooleanSetting(
                        DataUtil.USER_ALLOWED_VPN,
                        false
                    )

                    ConnectionStatus.LEVEL_NOTCONNECTED -> if (!isConnecting && !isAuthFailed && !isSSTPConnected && !isSoftEtherConnected) {
                        uiOnOffActivated = false
                        uiStatusText =
                            String.format(getString(R.string.tap_to_connect_last), connectionName)
                        uiCheckIpVisible = false
                    }

                    ConnectionStatus.LEVEL_AUTH_FAILED -> {
                        isAuthFailed = true
                        uiOnOffActivated = false
                        val params = Bundle()
                        params.putString("ip", mVpnGateConnection!!.ip)
                        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                        params.putString("country", mVpnGateConnection!!.countryLong)
                        FirebaseAnalytics.getInstance(mContext!!).logEvent("Connect_Error", params)
                        uiStatusText = resources.getString(R.string.vpn_auth_failure)
                        uiCheckIpVisible = false
                        isConnecting = false
                    }

                    else -> uiCheckIpVisible = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "Status update error", e)
            }
        }
    }

    private val startSoftEtherConnectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                Log.d(TAG, "SoftEther VPN permission granted")
                // Start the service
                Handler(Looper.getMainLooper()).postDelayed({
                    startSoftEtherConnection()
                }, 500)
            } else {
                Log.d(TAG, "SoftEther VPN permission denied")
                Toast.makeText(context, R.string.error_unknown, Toast.LENGTH_SHORT).show()
            }
        }

    private fun startSoftEtherConnection(useTcp: Boolean = true) {
        requestNotificationPermission()
        if (mVpnGateConnection == null) {
            Toast.makeText(context, R.string.error_load_profile, Toast.LENGTH_SHORT).show()
            return
        }

        val vpnIntent = VpnService.prepare(context)
        if (vpnIntent != null) {
            try {
                startSoftEtherConnectionLauncher.launch(vpnIntent)
            } catch (e: ActivityNotFoundException) {
                Log.e(TAG, "OS does not support VPN", e)
            }
            return
        }

        // Create connection config
        val serverName = mVpnGateConnection!!.getName(!useTcp, true)
        val useDomainToConnect = dataUtil!!.getBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, false)
        val serverHost = if (useDomainToConnect) {
            mVpnGateConnection!!.calculateHostName
        } else {
            mVpnGateConnection!!.ip!!
        }

        val isUdpOnly = mVpnGateConnection!!.isUdpOnly
        if (isUdpOnly) {
            Log.i(TAG, "UDP-only server (no SoftEther TCP port): NAT-T path implied")
        }
        // For a UDP-only server the transport targets the server IP and reaches
        // it via NAT-T, so the port is a placeholder for the config.
        val serverPort = when {
            isUdpOnly -> mVpnGateConnection!!.seUdpPort
            useTcp -> mVpnGateConnection!!.seTcpPort
            else -> mVpnGateConnection!!.seUdpPort
        }

        val config = vn.unlimit.softether.model.ConnectionConfig(
            serverHost = serverHost,
            serverPort = serverPort,
            username = "vpn",
            password = "vpn",
            virtualHub = "vpngate",
            sessionName = serverName,
            localAddress = "10.21.0.2",
            prefixLength = 19,
            dnsServer = resolvePrimaryDns(),
            secondaryDnsServer = resolveSecondaryDns(),
            routes = listOf(vn.unlimit.softether.model.Route("0.0.0.0", 0)),
            mtu = 1500,
            useTcp = useTcp,
            udpPort = mVpnGateConnection!!.seUdpPort,
            udpOnly = isUdpOnly,
            clientProductName = if (BuildConfig.FLAVOR == "pro") "VPN Gate Connector Pro" else "VPN Gate Connector",
            clientVersion = BuildConfig.VERSION_NAME,
            clientBuild = BuildConfig.VERSION_CODE
        )

        // Set notification target activity
        val isStartUpDetail = dataUtil!!.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
        SoftEtherVpnService.notificationTargetActivity = if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java

        val intent = Intent(context, SoftEtherVpnService::class.java).apply {
            action = SoftEtherVpnService.ACTION_CONNECT
            putExtra(SoftEtherVpnService.EXTRA_CONFIG, config)
            // Use reflection to get TYPE_START if needed, but here we can just pass a flag if DetailActivity handles it
        }
        
        // We rely on SoftEtherVpnService to handle the connection logic
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context?.startForegroundService(intent)
        } else {
            context?.startService(intent)
        }

        dataUtil?.setBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, !useTcp)
        dataUtil?.setBooleanSetting(DataUtil.LAST_CONNECT_SOFTETHER_USE_UDP, !useTcp)
        dataUtil?.setStringSetting(DataUtil.LAST_CONNECT_METHOD, "softether")
    }

    override fun onSoftEtherStateChanged(state: String, assignedIp: String) {
        activity?.runOnUiThread {
            when (state) {
                SoftEtherVpnService.STATE_CONNECTED -> {
                    isSoftEtherConnected = true
                    isConnecting = false
                    uiOnOffActivated = true
                    uiStatusText = String.format(getString(R.string.tap_to_disconnect), connectionName)
                    uiCheckIpVisible = true
                    onSoftEtherTrafficUpdated(SoftEtherVpnService.currentTrafficSnapshot)
                }
                SoftEtherVpnService.STATE_DISCONNECTED, SoftEtherVpnService.STATE_ERROR -> {
                    isSoftEtherConnected = false
                    isConnecting = false
                    refreshTrafficMonitor()
                    if (!isAnyConnected) {
                        uiOnOffActivated = false
                        uiStatusText = String.format(getString(R.string.tap_to_connect_last), connectionName)
                        uiCheckIpVisible = false
                    }
                }
                SoftEtherVpnService.STATE_CONNECTING -> {
                    isConnecting = true
                    uiOnOffActivated = true
                    uiStatusText = getString(R.string.softether_connecting)
                }
                SoftEtherVpnService.STATE_TLS_HANDSHAKE -> {
                    isConnecting = true
                    uiOnOffActivated = true
                    uiStatusText = getString(R.string.softether_tls_handshake)
                }
                SoftEtherVpnService.STATE_PROTOCOL_HANDSHAKE -> {
                    isConnecting = true
                    uiOnOffActivated = true
                    uiStatusText = getString(R.string.softether_protocol_handshake)
                }
                SoftEtherVpnService.STATE_AUTHENTICATING -> {
                    isConnecting = true
                    uiOnOffActivated = true
                    uiStatusText = getString(R.string.softether_authenticating)
                }
                SoftEtherVpnService.STATE_SESSION_SETUP -> {
                    isConnecting = true
                    uiOnOffActivated = true
                    uiStatusText = getString(R.string.softether_session_setup)
                }
                SoftEtherVpnService.STATE_DISCONNECTING -> {
                    isConnecting = false // Disconnecting is not "connecting"
                    uiOnOffActivated = false
                    uiStatusText = getString(R.string.softether_disconnecting)
                }
            }
        }
    }

    private fun initSSTP() {
        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        listener = SharedPreferences.OnSharedPreferenceChangeListener { _: SharedPreferences?, key: String? ->
            activity?.runOnUiThread {
                if (OscPrefKey.ROOT_STATE.toString() == key) {
                    val newState = prefs.getBoolean(OscPrefKey.ROOT_STATE.toString(), false)
                    if (!newState) {
                        if (isSSTPConnectOrDisconnecting) {
                            uiStatusText = getString(R.string.sstp_disconnected)
                        } else {
                            uiStatusText = getString(R.string.sstp_disconnected_by_error)
                        }
                        isSSTPConnected = false
                        uiCheckIpVisible = false
                        bindData()
                        refreshTrafficMonitor()
                    }
                    isSSTPConnectOrDisconnecting = false
                }
                if (OscPrefKey.HOME_CONNECTED_IP.toString() == key) {
                    val connectedIp =
                        prefs.getString(OscPrefKey.HOME_CONNECTED_IP.toString(), "")
                    if ("" != connectedIp) {
                        if (dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
                            // Paid SSTP connected, treat as disconnected state
                            uiStatusText =
                                String.format(getString(R.string.tap_to_connect_last), connectionName)
                            uiOnOffActivated = false
                            uiCheckIpVisible = false
                        } else {
                            uiStatusText = getString(R.string.sstp_connected, connectedIp)
                            isSSTPConnected = true
                            uiOnOffActivated = true
                            uiCheckIpVisible = true
                            onSstpTrafficUpdated(SstpVpnService.currentTrafficSnapshot)
                        }
                    }
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)

        // Check initial SSTP state and update UI
        isSSTPConnected = prefs.getBoolean(OscPrefKey.ROOT_STATE.toString(), false)
        if (isSSTPConnected) {
            val connectedIp = prefs.getString(OscPrefKey.HOME_CONNECTED_IP.toString(), "")
            if (connectedIp!!.isNotEmpty()) {
                if (dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)) {
                    // Paid SSTP was already connected, treat as disconnected
                    uiStatusText = String.format(getString(R.string.tap_to_connect_last), connectionName)
                    uiOnOffActivated = false
                    uiCheckIpVisible = false
                    isSSTPConnected = false  // Treat as not connected
                } else {
                    uiStatusText = getString(R.string.sstp_connected, connectedIp)
                    uiOnOffActivated = true
                    uiCheckIpVisible = true
                    refreshTrafficMonitor()
                }
            }
        }
    }

    private fun startVpnSSTPService(action: String) {
        if (action == ACTION_VPN_CONNECT) {
            val isStartUpDetail = dataUtil!!.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
            val targetClass = if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java
            SstpVpnService.notificationTargetActivity = targetClass
            SstpVpnService.mDisplaySpeed =
                dataUtil!!.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
        }
        val intent = Intent(requireContext(), SstpVpnService::class.java).setAction(action)
        if (action == ACTION_VPN_CONNECT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }
    }

    private val startActivityIntentSSTPVPN: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        handleActivityResult(START_VPN_SSTP, it.resultCode)
    }

    private fun handleActivityResult(requestCode: Int, resultCode: Int) {
        try {
            if (resultCode == Activity.RESULT_OK) {
                if (requestCode == START_VPN_SSTP) {
                    connectSSTPVPN()
                }
                dataUtil!!.setBooleanSetting(DataUtil.USER_ALLOWED_VPN, true)
            } else {
                dataUtil!!.setBooleanSetting(DataUtil.USER_ALLOWED_VPN, false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "handleActivityResult error", e)
        }
    }

    private fun startSSTPVPN() {
        requestNotificationPermission()
        if (checkStatus()) {
            stopVpn()
        }
        val intent = VpnService.prepare(requireContext())
        if (intent != null) {
            try {
                startActivityIntentSSTPVPN.launch(intent)
            } catch (_: ActivityNotFoundException) {
                Log.e(TAG, "OS does not support VPN")
            }
        } else {
            handleActivityResult(START_VPN_SSTP, Activity.RESULT_OK)
        }
    }

    private fun connectSSTPVPN() {
        if (mVpnGateConnection == null) return
        val excludedApps = App.instance?.excludedAppDao?.getAllExcludedApps() ?: emptyList()
        val excludedPackageNames = excludedApps.map { it.packageName }.toSet()
        prefs.edit {
            putString(
                OscPrefKey.HOME_HOSTNAME.toString(),
                mVpnGateConnection!!.calculateHostName
            )
            putString(
                OscPrefKey.HOME_COUNTRY.toString(),
                mVpnGateConnection!!.countryShort?.uppercase() ?: ""
            )
            putString(OscPrefKey.HOME_USERNAME.toString(), "vpn")
            putString(OscPrefKey.HOME_PASSWORD.toString(), "vpn")
            putString(OscPrefKey.SSL_PORT.toString(), mVpnGateConnection!!.tcpPort.toString())
            putStringSet(OscPrefKey.ROUTE_EXCLUDED_APPS.toString(), excludedPackageNames)
        }
        uiOnOffActivated = true
        uiStatusText = getString(R.string.sstp_connecting)
        startVpnSSTPService(ACTION_VPN_CONNECT)
    }

    private fun handleSSTPBtn() {
        isSSTPConnectOrDisconnecting = true
        val params = Bundle()
        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
        params.putString("ip", mVpnGateConnection!!.ip)
        params.putString("country", mVpnGateConnection!!.countryLong)
        val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
        if (isSSTPConnected && sstpHostName != mVpnGateConnection!!.calculateHostName) {
            // Connected but not must disconnect old first
            startVpnSSTPService(ACTION_VPN_DISCONNECT)
            params.putString("type", "replace connect via MS-SSTP")
            Handler(Looper.getMainLooper()).postDelayed({ connectSSTPVPN() }, 100)
        } else if (!isSSTPConnected) {
            // Check if SSTP is actually running (paid SSTP case)
            if (prefs.getBoolean(OscPrefKey.ROOT_STATE.toString(), false)) {
                // Paid SSTP running, disconnect it first
                startVpnSSTPService(ACTION_VPN_DISCONNECT)
                Handler(Looper.getMainLooper()).postDelayed({
                    dataUtil!!.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                    val connectParams = Bundle()
                    connectParams.putString("hostname", mVpnGateConnection!!.calculateHostName)
                    connectParams.putString("ip", mVpnGateConnection!!.ip)
                    connectParams.putString("country", mVpnGateConnection!!.countryLong)
                    connectParams.putString("type", "connect via MS-SSTP")
                    FirebaseAnalytics.getInstance(mContext!!).logEvent("Connect_Via_SSTP", connectParams)
                    dataUtil!!.lastVPNConnection = mVpnGateConnection
                    startSSTPVPN()
                }, 500)
            } else {
                dataUtil!!.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                params.putString("type", "connect via MS-SSTP")
                FirebaseAnalytics.getInstance(mContext!!).logEvent("Connect_Via_SSTP", params)
                dataUtil!!.lastVPNConnection = mVpnGateConnection
                startSSTPVPN()
            }
        } else {
            params.putString("type", "cancel MS-SSTP")
            FirebaseAnalytics.getInstance(mContext!!).logEvent("Cancel_Via_SSTP", params)
            startVpnSSTPService(ACTION_VPN_DISCONNECT)
            uiOnOffActivated = false
            uiStatusText = getString(R.string.sstp_disconnecting)
        }
    }
}


@Composable
private fun StatusScreenContent(
    statusText: String,
    isActivated: Boolean,
    isEnabled: Boolean,
    checkIpVisible: Boolean,
    excludeAppsText: String,
    uploadSession: String,
    uploadSpeed: String,
    downloadSession: String,
    downloadSpeed: String,
    totalUpload: String,
    totalDownload: String,
    onOnOffClick: () -> Unit,
    onExcludeAppsClick: () -> Unit,
    onClearStatisticsClick: () -> Unit,
    onCheckIpClick: () -> Unit,
) {
    val accent = if (isActivated) Color(0xFF1B8F4A) else MaterialTheme.colorScheme.primary
    val actionLabel = if (isActivated) stringResource(R.string.disconnect) else stringResource(R.string.connect_to_this_server)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(if (isEnabled) accent else accent.copy(alpha = 0.4f))
                    .clickable(enabled = isEnabled, onClick = onOnOffClick),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_power_blue),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        colorFilter = ColorFilter.tint(Color.White)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = actionLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Text(
                text = statusText,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                textAlign = TextAlign.Center,
                color = if (isActivated) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (checkIpVisible) {
                OutlinedButton(onClick = onCheckIpClick) {
                    Text(stringResource(R.string.check_ip))
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.traffic_session),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(stringResource(R.string.uploaded_data), "$uploadSpeed\n$uploadSession", Modifier.weight(1f))
                        StatTile(stringResource(R.string.downloaded_data), "$downloadSpeed\n$downloadSession", Modifier.weight(1f))
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.total_traffic),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = onClearStatisticsClick) {
                            Text(stringResource(R.string.clear_statistics))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(stringResource(R.string.uploaded_data), totalUpload, Modifier.weight(1f))
                        StatTile(stringResource(R.string.downloaded_data), totalDownload, Modifier.weight(1f))
                    }
                }
            }

            OutlinedButton(onClick = onExcludeAppsClick, modifier = Modifier.fillMaxWidth()) {
                Text(excludeAppsText.ifEmpty { stringResource(R.string.exclude_apps_text, 0) })
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
    }
}
