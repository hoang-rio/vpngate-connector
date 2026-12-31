package vn.unlimit.vpngate.activities

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import android.view.ViewGroup
import android.view.View
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import androidx.core.content.res.ResourcesCompat
import androidx.core.net.toUri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.preference.PreferenceManager
import com.bumptech.glide.Glide
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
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
import vn.unlimit.vpngate.BuildConfig
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.databinding.ActivityDetailBinding
import vn.unlimit.vpngate.dialog.ConnectionUseProtocol
import vn.unlimit.vpngate.dialog.MessageDialog
import vn.unlimit.vpngate.dialog.VpnProtocolSelectionDialog
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.utils.DataUtil
import vn.unlimit.vpngate.utils.InsetUtils
import vn.unlimit.vpngate.utils.Ipv6Ula
import vn.unlimit.vpngate.utils.NotificationUtil
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader

/**
 * Created by hoangnd on 2/5/2018.
 */
class DetailActivity : AppCompatActivity(), View.OnClickListener, VpnStatus.StateListener,
    ByteCountListener {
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
    private lateinit var dataUtil: DataUtil
    private var mVpnGateConnection: VPNGateConnection? = null
    private var detailCountryText by mutableStateOf("")
    private var detailFlagUrl by mutableStateOf("")
    private var detailIp by mutableStateOf("")
    private var detailHostname by mutableStateOf("")
    private var detailScore by mutableStateOf("")
    private var detailUptime by mutableStateOf("")
    private var detailSpeed by mutableStateOf("")
    private var detailPing by mutableStateOf("")
    private var detailSession by mutableStateOf("")
    private var detailOwner by mutableStateOf("")
    private var detailTotalUser by mutableStateOf("")
    private var detailTotalTraffic by mutableStateOf("")
    private var detailLogType by mutableStateOf("")
    private var detailTcpPort by mutableStateOf("")
    private var detailUdpPort by mutableStateOf("")
    private var detailSeTcpPort by mutableStateOf(0)
    private var detailSeUdpPort by mutableStateOf(0)
    private var detailSstpSupport by mutableStateOf(false)
    private var detailL2tpSupport by mutableStateOf(false)
    private var detailStatusText by mutableStateOf("")
    private var detailNetStats by mutableStateOf("")
    private var detailNetStatsVisible by mutableStateOf(false)
    private var detailCheckIpVisible by mutableStateOf(false)
    private var detailConnectEnabled by mutableStateOf(true)
    private var detailConnectLabel by mutableStateOf("")
    private var detailIsConnected by mutableStateOf(false)
    private var detailIsConnecting by mutableStateOf(false)
    private var detailExcludeAppsText by mutableStateOf("")
    private var detailShowImport by mutableStateOf(false)
    private var detailHasOpenVpnInstalled by mutableStateOf(false)
    private var detailShowSoftEther by mutableStateOf(false)
    private lateinit var vpnProfile: VpnProfile
    private var mInterstitialAd: InterstitialAd? = null
    private var adViewBellow: AdView? = null
    private lateinit var prefs: SharedPreferences
    private lateinit var listener: OnSharedPreferenceChangeListener
    private var isConnecting = false
    private var isAuthFailed = false
    private var isShowAds = false
    private var isSSTPConnectOrDisconnecting = false
    private var isSSTPConnected = false
    private var isFullScreenAdLoaded = false
    private lateinit var binding: ActivityDetailBinding
    private lateinit var excludeAppsManager: vn.unlimit.vpngate.utils.ExcludeAppsManager
    private var isSoftEtherConnected = false
    @Volatile
    private var isSoftEtherConnecting = false
    private var lastDisconnectTime: Long = 0
    private val disconnectCooldownMS = 1000L // 1 second cooldown after disconnect
    private var pendingSoftEtherUseTcp: Boolean = true // Track pending SoftEther connection protocol
    private var notificationPermissionRequested = false // Track if we've already requested notification permission
    private var pendingImportUseUdp: Boolean? = null
    private var adMobInitRunnable: Runnable? = null
    private var interstitialInitRunnable: Runnable? = null

    private val softEtherStateListener = object : SoftEtherVpnService.StateListener {
        override fun onSoftEtherStateChanged(state: String, assignedIp: String) {
            // Already delivered on main thread by SoftEtherVpnService
            Log.d(TAG, if (assignedIp.isNotEmpty()) "SoftEther state: $state ip=$assignedIp" else "SoftEther state: $state")

            // Don't show terminal states (DISCONNECTED/ERROR) unless we were
            // already in an active SoftEther session — prevents "SoftEther Disconnected"
            // showing on fresh screen open when no SoftEther session ever ran.
            if ((state == SoftEtherVpnService.STATE_DISCONNECTED || state == SoftEtherVpnService.STATE_ERROR)
                && !isSoftEtherConnected && !isSoftEtherConnecting) {
                return
            }

            when (state) {
                SoftEtherVpnService.STATE_CONNECTING -> {
                    isSoftEtherConnected = false
                    isConnecting = true
                    isSoftEtherConnecting = true
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_apply_button, null
                    )
                    binding.btnConnect.text = getString(R.string.cancel)
                    binding.txtStatus.text = getString(R.string.softether_connecting)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_TLS_HANDSHAKE -> {
                    isSoftEtherConnected = false
                    isConnecting = true
                    isSoftEtherConnecting = true
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_apply_button, null
                    )
                    binding.btnConnect.text = getString(R.string.cancel)
                    binding.txtStatus.text = getString(R.string.softether_tls_handshake)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_PROTOCOL_HANDSHAKE -> {
                    isSoftEtherConnected = false
                    isConnecting = true
                    isSoftEtherConnecting = true
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_apply_button, null
                    )
                    binding.btnConnect.text = getString(R.string.cancel)
                    binding.txtStatus.text = getString(R.string.softether_protocol_handshake)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_AUTHENTICATING -> {
                    isSoftEtherConnected = false
                    isConnecting = true
                    isSoftEtherConnecting = true
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_apply_button, null
                    )
                    binding.btnConnect.text = getString(R.string.cancel)
                    binding.txtStatus.text = getString(R.string.softether_authenticating)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_SESSION_SETUP -> {
                    isSoftEtherConnected = false
                    isConnecting = true
                    isSoftEtherConnecting = true
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_apply_button, null
                    )
                    binding.btnConnect.text = getString(R.string.cancel)
                    binding.txtStatus.text = getString(R.string.softether_session_setup)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_CONNECTED -> {
                    isSoftEtherConnected = true
                    isConnecting = false
                    isSoftEtherConnecting = false
                    // Only show disconnect + speed stats when the connected server
                    // is the one being viewed (this handler replays on every onResume).
                    if (isCurrent) {
                        binding.btnConnect.background = ResourcesCompat.getDrawable(
                            resources, R.drawable.selector_red_button, null
                        )
                        binding.btnConnect.text = getString(R.string.disconnect)
                        binding.txtStatus.text = getString(R.string.softether_connected, assignedIp)
                        binding.txtNetStats.visibility = View.VISIBLE
                        renderSoftEtherTraffic(SoftEtherVpnService.currentTrafficSnapshot)
                        binding.txtCheckIp.visibility = View.VISIBLE
                    }
                }
                SoftEtherVpnService.STATE_DISCONNECTING -> {
                    // Keep isSoftEtherConnected=true so the guard allows STATE_DISCONNECTED through next
                    isSoftEtherConnected = true
                    isConnecting = false
                    isSoftEtherConnecting = false
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_primary_button, null
                    )
                    binding.btnConnect.text = getString(R.string.connect_to_this_server)
                    binding.txtStatus.text = getString(R.string.softether_disconnecting)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_DISCONNECTED -> {
                    isSoftEtherConnected = false
                    isConnecting = false
                    isSoftEtherConnecting = false
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_primary_button, null
                    )
                    binding.btnConnect.text = getString(R.string.connect_to_this_server)
                    binding.txtStatus.text = getString(R.string.softether_disconnected)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                SoftEtherVpnService.STATE_ERROR -> {
                    isSoftEtherConnected = false
                    isConnecting = false
                    isSoftEtherConnecting = false
                    binding.btnConnect.background = ResourcesCompat.getDrawable(
                        resources, R.drawable.selector_primary_button, null
                    )
                    binding.btnConnect.text = getString(R.string.retry_connect)
                    binding.txtStatus.text = getString(R.string.softether_disconnected_by_error)
                    binding.txtNetStats.visibility = View.GONE
                    binding.txtCheckIp.visibility = View.GONE
                }
                else -> Log.w(TAG, "Unknown SoftEther state: $state")
            }
            syncDetailComposeState()
        }
    }

    private val softEtherTrafficListener = object : SoftEtherVpnService.TrafficListener {
        override fun onSoftEtherTrafficUpdated(snapshot: SoftEtherTrafficSnapshot) {
            if (!isSoftEtherConnected || !isCurrent) return
            renderSoftEtherTraffic(snapshot)
        }
    }

    private val sstpTrafficListener = object : SstpVpnService.TrafficListener {
        override fun onSstpTrafficUpdated(snapshot: SstpTrafficSnapshot) {
            if (!isSSTPConnected || !isCurrent) return
            renderSstpTraffic(snapshot)
        }
    }

    private fun renderSoftEtherTraffic(snapshot: SoftEtherTrafficSnapshot) {
        binding.txtNetStats.visibility = View.VISIBLE
        binding.txtNetStats.text = String.format(
            getString(de.blinkt.openvpn.R.string.statusline_bytecount),
            OpenVPNService.humanReadableByteCount(snapshot.inBytes, false, resources),
            OpenVPNService.humanReadableByteCount(snapshot.inBytesPerSecond(), true, resources),
            OpenVPNService.humanReadableByteCount(snapshot.outBytes, false, resources),
            OpenVPNService.humanReadableByteCount(snapshot.outBytesPerSecond(), true, resources)
        )
        syncDetailComposeState()
    }

    private fun renderSstpTraffic(snapshot: SstpTrafficSnapshot) {
        binding.txtNetStats.visibility = View.VISIBLE
        binding.txtNetStats.text = String.format(
            getString(de.blinkt.openvpn.R.string.statusline_bytecount),
            OpenVPNService.humanReadableByteCount(snapshot.inBytes, false, resources),
            OpenVPNService.humanReadableByteCount(snapshot.inBytesPerSecond(), true, resources),
            OpenVPNService.humanReadableByteCount(snapshot.outBytes, false, resources),
            OpenVPNService.humanReadableByteCount(snapshot.outBytesPerSecond(), true, resources)
        )
        syncDetailComposeState()
    }

    private fun startVpnSSTPService(action: String) {
        if (action == ACTION_VPN_CONNECT) {
            val isStartUpDetail = dataUtil.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
            val targetClass = if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java
            SstpVpnService.notificationTargetActivity = targetClass
            SstpVpnService.mDisplaySpeed =
                dataUtil.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
        }
        val intent = Intent(applicationContext, SstpVpnService::class.java).setAction(action)
        if (action == ACTION_VPN_CONNECT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.startForegroundService(intent)
        } else {
            applicationContext.startService(intent)
        }
    }

    private fun initSSTP() {
        prefs = PreferenceManager.getDefaultSharedPreferences(this)
        listener =
            OnSharedPreferenceChangeListener { _: SharedPreferences?, key: String? ->
                if (OscPrefKey.ROOT_STATE.toString() == key) {
                    val newState = prefs.getBoolean(OscPrefKey.ROOT_STATE.toString(), false)
                    if (!newState) {
                        if (isSSTPConnectOrDisconnecting) {
                            if (isSSTPConnected) {
                                binding.txtStatus.setText(R.string.sstp_disconnected)
                            } else {
                                binding.txtStatus.setText(R.string.canceled)
                            }
                        } else {
                            binding.txtStatus.setText(R.string.sstp_disconnected_by_error)
                        }
                        isSSTPConnected = false
                        isConnecting = false
                        isSSTPConnectOrDisconnecting = false
                        binding.txtCheckIp.visibility = View.GONE
                        binding.txtNetStats.visibility = View.GONE
                        binding.btnConnect.background = ResourcesCompat.getDrawable(
                            resources, R.drawable.selector_primary_button, null
                        )
                        binding.btnConnect.setText(R.string.connect_to_this_server)
                        syncDetailComposeState()
                    }
                }
                if (OscPrefKey.HOME_CONNECTED_IP.toString() == key) {
                    val connectedIp = prefs.getString(OscPrefKey.HOME_CONNECTED_IP.toString(), "")
                    if (connectedIp!!.isNotEmpty()) {
                        isSSTPConnected = true
                        isConnecting = false
                        isSSTPConnectOrDisconnecting = false
                        dataUtil.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                        // Only reflect the connection on screen when it belongs to this server
                        val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
                        if (mVpnGateConnection != null && sstpHostName == mVpnGateConnection!!.calculateHostName) {
                            binding.txtStatus.text = getString(R.string.sstp_connected, connectedIp)
                            binding.txtCheckIp.visibility = View.VISIBLE
                            renderSstpTraffic(SstpVpnService.currentTrafficSnapshot)
                            binding.btnConnect.background = ResourcesCompat.getDrawable(
                                resources, R.drawable.selector_red_button, null
                            )
                            binding.btnConnect.setText(R.string.disconnect)
                        }
                        val intent = Intent(BaseProvider.ACTION.ACTION_CONNECT_VPN)
                        sendBroadcast(intent)
                        syncDetailComposeState()
                    }
                }
            }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        isSSTPConnected = prefs.getBoolean(OscPrefKey.ROOT_STATE.toString(), false)
        // Only show disconnect + stats when the connected SSTP server is the one on screen
        val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
        if (isSSTPConnected && mVpnGateConnection != null && sstpHostName == mVpnGateConnection!!.calculateHostName) {
            binding.txtCheckIp.visibility = View.VISIBLE
            renderSstpTraffic(SstpVpnService.currentTrafficSnapshot)
            binding.btnConnect.background = ResourcesCompat.getDrawable(
                resources, R.drawable.selector_red_button, null
            )
            binding.btnConnect.setText(R.string.disconnect)
        }
        syncDetailComposeState()
    }

    @SuppressLint("SetTextI18n")
    public override fun onCreate(savedInstanceState: Bundle?) {
        // Force the Window to install its decor (and content container) before AppCompat
        // installs the sub-decor, avoiding the intermittent ContentFrameLayout NPE in
        // AppCompatDelegateImpl.applyFixedSizeWindow (aosp issue 207638 family, still
        // reported on newer appcompat). Most relevant when launched from a notification
        // that finishes this activity before setContentView runs.
        @Suppress("DEPRECATION")
        window.decorView
        super.onCreate(savedInstanceState)
        dataUtil = (application as App).dataUtil!!
        // Initialize exclude apps manager early to prevent crashes when loading VPN profile
        excludeAppsManager = vn.unlimit.vpngate.utils.ExcludeAppsManager(this)
        
        // Handle disconnect action from notification
        if (intent.action == SoftEtherVpnService.ACTION_DISCONNECT) {
            Log.d(TAG, "Disconnect action from notification")
            disconnectSoftEther()
            finish()
            return
        }
        
        if (intent.getIntExtra(TYPE_START, TYPE_NORMAL) == TYPE_FROM_NOTIFY) {
            val lastMethod = dataUtil.getStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
            mVpnGateConnection = dataUtil.lastVPNConnection
            if (lastMethod != "softether" && mVpnGateConnection != null) {
                loadVpnProfile(dataUtil.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false))
            }
            try {
                val params = Bundle()
                params.putString("from", "Notification")
                params.putString("ip", mVpnGateConnection?.ip)
                params.putString("hostname", mVpnGateConnection?.calculateHostName)
                params.putString("country", mVpnGateConnection?.countryLong)
                FirebaseAnalytics.getInstance(applicationContext).logEvent("Open_Detail", params)
            } catch (ex: NullPointerException) {
                Log.e(TAG, "onCreate error", ex)
            }
        } else {
            mVpnGateConnection = IntentCompat.getParcelableExtra(
                intent, BaseProvider.PASS_DETAIL_VPN_CONNECTION,
                VPNGateConnection::class.java
            )
        }
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val initialRootLeft = binding.root.paddingLeft
        val initialRootRight = binding.root.paddingRight
        val initialScrollBottom = binding.scrollView.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val insets = InsetUtils.getSystemBarsInsets(windowInsets)
            binding.root.updatePadding(
                left = initialRootLeft + insets.left,
                right = initialRootRight + insets.right
            )
            binding.composeDetailHeader.updatePadding(
                left = insets.left,
                right = insets.right
            )
            binding.scrollView.updatePadding(bottom = initialScrollBottom + insets.bottom)
            windowInsets
        }
        setupComposeHeader()
        setupComposeBody()
        setupConnectBar()
        ViewCompat.requestApplyInsets(binding.root)
        excludeAppsManager.setCallback(object : vn.unlimit.vpngate.utils.ExcludeAppsManager.ExcludeAppsCallback {
            override fun updateButtonText(count: Int) {
                binding.btnExcludeApps.text = getString(R.string.exclude_apps_text, count)
                detailExcludeAppsText = getString(R.string.exclude_apps_text, count)
            }

            override fun restartVpnIfRunning() {
                var vpnRestarted = false
                val useUdp = dataUtil.getBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, false)
                // Check if OpenVPN is currently running and restart it
                if (isCurrent && checkStatus()) {
                    // Disconnect first
                    stopVpn()
                    // Wait a bit then reconnect
                    Handler(mainLooper).postDelayed({
                        handleConnection(useUdp)
                    }, 500)
                    vpnRestarted = true
                }
                // Check if SSTP is currently running and restart it
                else if (isSSTPConnected) {
                    // Disconnect SSTP first
                    startVpnSSTPService(ACTION_VPN_DISCONNECT)
                    // Wait a bit then reconnect
                    Handler(mainLooper).postDelayed({
                        connectSSTPVPN()
                    }, 500)
                    vpnRestarted = true
                }
                // Check if SoftEther is currently running and restart it
                else if (isSoftEtherConnected || isSoftEtherConnecting) {
                    disconnectSoftEther()
                    Handler(mainLooper).postDelayed({
                        startSoftEtherConnection(!useUdp)
                    }, 500)
                    vpnRestarted = true
                }

                if (vpnRestarted) {
                    Toast.makeText(this@DetailActivity, getString(R.string.vpn_restarted_for_settings), Toast.LENGTH_LONG).show()
                }
            }
        })

        binding.btnSaveConfigFile.setOnClickListener(this)
        binding.btnInstallOpenvpn.setOnClickListener(this)
        binding.btnBack.setOnClickListener(this)
        binding.btnConnect.setOnClickListener(this)
        binding.txtCheckIp.setOnClickListener(this)
        binding.btnL2tpConnect.setOnClickListener(this)
        binding.btnExcludeApps.setOnClickListener(this)
        excludeAppsManager.updateExcludeAppsButtonText { text ->
            binding.btnExcludeApps.text = text
        }
        initAdMob()
        initInterstitialAd()
        initSSTP()
        bindData()
        VpnStatus.addStateListener(this)
        VpnStatus.addByteCountListener(this)
        binding.txtStatus.text = ""
        binding.scrollView.viewTreeObserver.addOnGlobalLayoutListener(
            object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    binding.scrollView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    adjustAdPosition()
                }
            }
        )
    }

    private fun initAdMob() {
        if (!dataUtil.hasAds()) return
        val runnable = Runnable {
            if (isFinishing || isDestroyed) return@Runnable
            try {
                //Banner bellow
                adViewBellow = AdView(applicationContext)
                binding.adContainerFixed.addView(adViewBellow)
                val bannerAdRequest = com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest.Builder(
                    getString(R.string.admob_banner_bellow_detail),
                    com.google.android.libraries.ads.mobile.sdk.banner.AdSize.LARGE_BANNER
                ).build()
                adViewBellow!!.loadAd(bannerAdRequest, object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.banner.BannerAd> {
                    override fun onAdLoaded(ad: com.google.android.libraries.ads.mobile.sdk.banner.BannerAd) {
                        Log.d(TAG, "Banner ad loaded")
                        runOnUiThread { adjustAdPosition() }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnUiThread {
                            adViewBellow?.visibility = View.GONE
                            binding.adContainerFixed.visibility = View.GONE
                            binding.adContainerInline.visibility = View.GONE
                        }
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "initAdMob error", e)
            }
        }
        adMobInitRunnable = runnable
        App.runWhenInitialized(runnable)
    }

    /**
     * When scroll content fits viewport: move banner inline below Check IP (higher CTR).
     * When content overflows: move banner to fixed position at screen bottom (always visible).
     */
    private fun adjustAdPosition() {
        if (!dataUtil.hasAds() || adViewBellow == null) return
        val scrollViewHeight = binding.scrollView.height
        val contentHeight = binding.lnContentDetail.height
        if (scrollViewHeight == 0 || contentHeight == 0) return
        if (contentHeight <= scrollViewHeight) {
            binding.adContainerFixed.visibility = View.GONE
            binding.adContainerInline.visibility = View.VISIBLE
            if (adViewBellow?.parent !== binding.adContainerInline) {
                (adViewBellow?.parent as? ViewGroup)?.removeView(adViewBellow)
                binding.adContainerInline.addView(adViewBellow)
            }
        } else {
            binding.adContainerInline.visibility = View.GONE
            binding.adContainerFixed.visibility = View.VISIBLE
            if (adViewBellow?.parent !== binding.adContainerFixed) {
                (adViewBellow?.parent as? ViewGroup)?.removeView(adViewBellow)
                binding.adContainerFixed.addView(adViewBellow)
            }
            val adHeight = binding.adContainerFixed.height
            binding.lnContentDetail.setPadding(0, 0, 0, adHeight)
        }
    }

    public override fun onDestroy() {
        super.onDestroy()
        adMobInitRunnable?.let { App.cancelPendingCallbacks(it) }
        interstitialInitRunnable?.let { App.cancelPendingCallbacks(it) }
        VpnStatus.removeStateListener(this)
        VpnStatus.removeByteCountListener(this)
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    override fun setConnectedVPN(uuid: String) {
        // Do nothing
    }

    override fun updateState(
        state: String,
        logmessage: String,
        localizedResId: Int,
        status: ConnectionStatus,
        intent: Intent?
    ) {
        runOnUiThread {
            try {
                // Don't let OpenVPN state override an active SoftEther or SSTP connection
                if (isSoftEtherConnected || isSoftEtherConnecting || isSSTPConnected || isSSTPConnectOrDisconnecting) return@runOnUiThread

                binding.txtStatus.text = VpnStatus.getLastCleanLogMessage(this)
                when (status) {
                    ConnectionStatus.LEVEL_CONNECTED -> {
                        if (isCurrent) {
                            binding.btnConnect.background = ResourcesCompat.getDrawable(
                                resources, R.drawable.selector_red_button, null
                            )
                            binding.btnConnect.text = getString(R.string.disconnect)
                            binding.txtNetStats.visibility = View.VISIBLE
                            if (isConnecting && mVpnGateConnection!!.message!!.isNotEmpty() && dataUtil.getIntSetting(
                                    DataUtil.SETTING_HIDE_OPERATOR_MESSAGE_COUNT,
                                    0
                                ) == 0
                            ) {
                                val messageDialog = MessageDialog.newInstance(
                                    mVpnGateConnection!!.message, dataUtil
                                )
                                if (!isFinishing && !isDestroyed) {
                                    messageDialog.show(
                                        supportFragmentManager,
                                        MessageDialog::class.java.name
                                    )
                                } else if (!isFinishing) {
                                    messageDialog.show(
                                        supportFragmentManager,
                                        MessageDialog::class.java.name
                                    )
                                }
                            }
                            val isStartUpDetail =
                                dataUtil.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
                            OpenVPNService.setNotificationActivityClass(if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java)
                            dataUtil.setBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                        }
                        isConnecting = false
                        isAuthFailed = false
                        binding.txtCheckIp.visibility = View.VISIBLE
                    }

                    ConnectionStatus.LEVEL_NOTCONNECTED -> if (!isConnecting && !isAuthFailed) {
                        if (!isSSTPConnected) {
                            binding.txtCheckIp.visibility = View.GONE
                        }
                        binding.btnConnect.setText(R.string.connect_to_this_server)
                        binding.btnConnect.background = ResourcesCompat.getDrawable(
                            resources, R.drawable.selector_primary_button, null
                        )
                        if (isCurrent) {
                            binding.txtStatus.setText(R.string.disconnected)
                        } else {
                            binding.txtStatus.text = ""
                        }
                        binding.txtNetStats.visibility = View.GONE
                    }

                    ConnectionStatus.LEVEL_AUTH_FAILED -> {
                        isAuthFailed = true
                        binding.btnConnect.text = getString(R.string.retry_connect)
                        val params = Bundle()
                        params.putString("ip", mVpnGateConnection!!.ip)
                        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                        params.putString("country", mVpnGateConnection!!.countryLong)
                        FirebaseAnalytics.getInstance(applicationContext)
                            .logEvent("Connect_Error", params)
                        binding.btnConnect.background = ResourcesCompat.getDrawable(
                            resources, R.drawable.selector_primary_button, null
                        )
                        binding.txtStatus.text = resources.getString(R.string.vpn_auth_failure)
                        binding.txtCheckIp.visibility = View.GONE
                        isConnecting = false
                    }

                    else -> binding.txtCheckIp.visibility = View.GONE
                }
                syncDetailComposeState()
                if (dataUtil.getBooleanSetting(DataUtil.USER_ALLOWED_VPN, false) && !isShowAds) {
                    loadAds()
                }
            } catch (e: Exception) {
                Log.e(TAG, "UpdateState error", e)
            }
        }
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private fun bindData() {
        if (mVpnGateConnection != null) {
            try {
                val flagUrl = dataUtil.baseUrl + "/images/flags/" + mVpnGateConnection!!.countryShort + ".png"
                detailFlagUrl = flagUrl
                detailCountryText = mVpnGateConnection!!.countryLong ?: ""
                Glide.with(this)
                    .load(flagUrl)
                    .placeholder(R.color.colorOverlay)
                    .error(R.color.colorOverlay)
                    .into(binding.imgFlag)
                binding.txtCountry.text = mVpnGateConnection!!.countryLong
                binding.txtIp.text = mVpnGateConnection!!.ip
                binding.txtHostname.text = mVpnGateConnection!!.calculateHostName
                binding.txtScore.text = mVpnGateConnection!!.scoreAsString
                binding.txtUptime.text = mVpnGateConnection!!.getCalculateUpTime(applicationContext)
                binding.txtSpeed.text = mVpnGateConnection!!.calculateSpeed
                binding.txtPing.text = mVpnGateConnection!!.pingAsString
                binding.txtSession.text = mVpnGateConnection!!.numVpnSessionAsString
                binding.txtOwner.text = mVpnGateConnection!!.operator
                binding.txtTotalUser.text = mVpnGateConnection!!.totalUser.toString()
                binding.txtTotalTraffic.text = mVpnGateConnection!!.calculateTotalTraffic
                binding.txtLogType.text = mVpnGateConnection!!.logType
                detailIp = mVpnGateConnection!!.ip ?: ""
                detailHostname = mVpnGateConnection!!.calculateHostName ?: ""
                detailScore = mVpnGateConnection!!.scoreAsString ?: ""
                detailUptime = mVpnGateConnection!!.getCalculateUpTime(applicationContext) ?: ""
                detailSpeed = ((mVpnGateConnection!!.calculateSpeed ?: "").trim()).let { if (it.isEmpty() || it == "-") it else "$it Mb/s" }
                detailPing = ((mVpnGateConnection!!.pingAsString ?: "").trim()).let { if (it.isEmpty() || it == "-") it else "$it ms" }
                detailSession = mVpnGateConnection!!.numVpnSessionAsString ?: ""
                detailOwner = mVpnGateConnection!!.operator ?: ""
                detailTotalUser = mVpnGateConnection!!.totalUser.toString()
                detailTotalTraffic = mVpnGateConnection!!.calculateTotalTraffic ?: ""
                detailLogType = mVpnGateConnection!!.logType ?: ""
                val isIncludeUDP =
                    dataUtil.getBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, true)
                if (!isIncludeUDP || mVpnGateConnection!!.tcpPort == 0) {
                    binding.lnTcp.visibility = View.GONE
                    detailTcpPort = ""
                } else {
                    binding.txtTcpPort.text = mVpnGateConnection!!.tcpPort.toString()
                    detailTcpPort = mVpnGateConnection!!.tcpPort.toString()
                }
                if (!isIncludeUDP || mVpnGateConnection!!.udpPort == 0) {
                    binding.lnUdp.visibility = View.GONE
                    detailUdpPort = ""
                } else {
                    binding.txtUdpPort.text = mVpnGateConnection!!.udpPort.toString()
                    detailUdpPort = mVpnGateConnection!!.udpPort.toString()
                }
                if (mVpnGateConnection!!.isL2TPSupport()) {
                    binding.lnTcp.visibility = View.VISIBLE
                    binding.lnL2tpBtn.visibility = View.VISIBLE
                } else {
                    binding.lnL2tp.visibility = View.GONE
                    binding.lnL2tpBtn.visibility = View.GONE
                }
                detailL2tpSupport = mVpnGateConnection!!.isL2TPSupport()

                if (mVpnGateConnection!!.isSSTPSupport()) {
                    binding.lnSstp.visibility = View.VISIBLE
                } else {
                    binding.lnSstp.visibility = View.GONE
                }
                detailSstpSupport = mVpnGateConnection!!.isSSTPSupport()
                detailSeTcpPort = mVpnGateConnection!!.seTcpPort
                detailSeUdpPort = mVpnGateConnection!!.seUdpPort

                if (isCurrent && (checkStatus() || isSSTPConnected || isSoftEtherConnected)) {
                    binding.btnConnect.text = resources.getString(R.string.disconnect)
                    binding.btnConnect.background =
                        resources.getDrawable(R.drawable.selector_red_button, resources.newTheme())
                    
                    if (isSSTPConnected) {
                         val connectedIp = prefs.getString(OscPrefKey.HOME_CONNECTED_IP.toString(), "")
                         if (connectedIp!!.isNotEmpty()) {
                             binding.txtStatus.text = getString(R.string.sstp_connected, connectedIp)
                         } else {
                             binding.txtStatus.text = getString(R.string.sstp_connecting)
                         }
                    } else {
                        binding.txtStatus.text = VpnStatus.getLastCleanLogMessage(this)
                    }
                    
                    if (isSSTPConnected) {
                        binding.txtNetStats.visibility = View.VISIBLE
                        renderSstpTraffic(SstpVpnService.currentTrafficSnapshot)
                    } else {
                        binding.txtNetStats.visibility = View.VISIBLE
                        if (isSoftEtherConnected) {
                            renderSoftEtherTraffic(SoftEtherVpnService.currentTrafficSnapshot)
                        }
                    }
                    binding.txtCheckIp.visibility = View.VISIBLE
                } else {
                    binding.txtNetStats.visibility = View.GONE
                }
                syncDetailComposeState()
            } catch (e: Exception) {
                Log.e(TAG, "bindData error", e)
            }
        }
    }

    private val isCurrent: Boolean
        get() {
            val vpnGateConnection = dataUtil.lastVPNConnection
            return vpnGateConnection != null && mVpnGateConnection != null && vpnGateConnection.name == mVpnGateConnection!!.name
        }

    public override fun onResume() {
        super.onResume()

        // Register SoftEther state listener — same pattern as OpenVPN's VpnStatus.addStateListener.
        // addStateListener() immediately replays currentState, so we always get the right UI.
        SoftEtherVpnService.addStateListener(softEtherStateListener)
        SoftEtherVpnService.addTrafficListener(softEtherTrafficListener)
        SstpVpnService.addTrafficListener(sstpTrafficListener)

        try {
            Handler(Looper.getMainLooper()).postDelayed({
                val intent = Intent(this, OpenVPNService::class.java)
                OpenVPNService.mDisplaySpeed =
                    dataUtil.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
                SoftEtherVpnService.mDisplaySpeed =
                    dataUtil.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
                SstpVpnService.mDisplaySpeed =
                    dataUtil.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)
                intent.action = OpenVPNService.START_SERVICE
                bindService(intent, mConnection, BIND_AUTO_CREATE)
            }, 300)
            if (!App.isImportToOpenVPN) {
                binding.btnInstallOpenvpn.visibility = View.GONE
                binding.btnSaveConfigFile.visibility = View.GONE
                binding.btnConnect.visibility = View.VISIBLE
            } else {
                binding.btnConnect.visibility = View.GONE
                if (dataUtil.hasOpenVPNInstalled()) {
                    binding.btnSaveConfigFile.visibility = View.VISIBLE
                    binding.btnInstallOpenvpn.visibility = View.GONE
                } else {
                    binding.btnSaveConfigFile.visibility = View.GONE
                    binding.btnInstallOpenvpn.visibility = View.VISIBLE
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "onResume error", e)
        }
        syncDetailComposeState()
    }

    public override fun onPause() {
        try {
            super.onPause()
            // Unregister SoftEther state listener
            SoftEtherVpnService.removeStateListener(softEtherStateListener)
            SoftEtherVpnService.removeTrafficListener(softEtherTrafficListener)
            SstpVpnService.removeTrafficListener(sstpTrafficListener)
            TotalTraffic.saveTotal(this)
            unbindService(mConnection)
        } catch (e: Exception) {
            Log.e(TAG, "onPause error", e)
        }
    }

    private fun handleImport(useUdp: Boolean) {
        loadAds()
        val data = if (useUdp) {
            mVpnGateConnection?.openVpnConfigDataUdp
        } else {
            mVpnGateConnection?.getOpenVpnConfigDataString()
        }
        if (data.isNullOrEmpty()) {
            Toast.makeText(applicationContext, "OpenVPN config is empty", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingImportUseUdp = useUdp
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_WRITE_STORAGE_PERMISSION)
                return
            }
            val fileName = mVpnGateConnection!!.getName(useUdp) + ".ovpn"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/x-openvpn-profile")
                    put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = contentResolver
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Cannot create download entry")
                resolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) }
                    ?: throw IllegalStateException("Cannot open download stream")
                values.clear()
                values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val writeFile = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    fileName
                )
                FileOutputStream(writeFile).use { it.write(data.toByteArray()) }
            }
            Toast.makeText(
                applicationContext,
                getString(R.string.saved_ovpn_file_in, "Download/$fileName"),
                Toast.LENGTH_LONG
            ).show()
            Handler(Looper.getMainLooper()).postDelayed({
                val intent = packageManager.getLaunchIntentForPackage("net.openvpn.openvpn")
                if (intent != null) {
                    intent.action = Intent.ACTION_VIEW
                    startActivity(intent)
                }
            }, 500)
        } catch (e: Exception) {
            Log.e(TAG, "handleImport error", e)
            Toast.makeText(applicationContext, "Error saving OpenVPN config", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleConnection(useUdp: Boolean) {
        loadAds()
        if (isSSTPConnected) {
            startVpnSSTPService(ACTION_VPN_DISCONNECT)
        }
        val needToStopSoftEther = isSoftEtherConnected || isSoftEtherConnecting
        if (needToStopSoftEther) {
            disconnectSoftEther()
        }
        if (checkStatus()) {
            stopVpn()
            val params = Bundle()
            params.putString("type", "replace current")
            params.putString("hostname", mVpnGateConnection!!.calculateHostName)
            params.putString("ip", mVpnGateConnection!!.ip)
            params.putString("country", mVpnGateConnection!!.countryLong)
            FirebaseAnalytics.getInstance(applicationContext).logEvent("Connect_VPN", params)
            binding.txtCheckIp.visibility = View.GONE
            Handler(Looper.getMainLooper()).postDelayed(
                { prepareVpn(useUdp) },
                if (needToStopSoftEther) 1000L else 500L
            )
        } else {
            val params = Bundle()
            params.putString("type", "connect new")
            params.putString("hostname", mVpnGateConnection!!.calculateHostName)
            params.putString("ip", mVpnGateConnection!!.ip)
            params.putString("country", mVpnGateConnection!!.countryLong)
            FirebaseAnalytics.getInstance(applicationContext).logEvent("Connect_VPN", params)
            if (needToStopSoftEther) {
                // Wait for the SoftEther tunnel to fully tear down before starting OpenVPN
                binding.txtCheckIp.visibility = View.GONE
                Handler(Looper.getMainLooper()).postDelayed({ prepareVpn(useUdp) }, 1000L)
            } else {
                prepareVpn(useUdp)
            }
        }
        binding.btnConnect.background = ResourcesCompat.getDrawable(
            resources,
            R.drawable.selector_apply_button,
            null
        )
        binding.txtStatus.text = getString(R.string.connecting)
        isConnecting = true
        binding.btnConnect.setText(R.string.cancel)
        dataUtil.lastVPNConnection = mVpnGateConnection
        sendConnectVPN()
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private fun syncDetailComposeState() {
        detailStatusText = binding.txtStatus.text?.toString().orEmpty()
        detailNetStats = binding.txtNetStats.text?.toString().orEmpty()
        detailNetStatsVisible = binding.txtNetStats.visibility == View.VISIBLE
        detailCheckIpVisible = binding.txtCheckIp.visibility == View.VISIBLE
        detailConnectEnabled = binding.btnConnect.isEnabled
        detailIsConnected = isCurrent && (checkStatus() || isSSTPConnected || isSoftEtherConnected)
        detailIsConnecting = !detailIsConnected && (isConnecting || isSoftEtherConnecting || (isSSTPConnectOrDisconnecting && !isSSTPConnected))
        val connectText = binding.btnConnect.text?.toString().orEmpty()
        detailConnectLabel = connectText
        val excludeCount = try { excludeAppsManager.getExcludedAppsCount() } catch (_: Exception) { -1 }
        detailExcludeAppsText = if (excludeCount >= 0) getString(R.string.exclude_apps_text, excludeCount) else binding.btnExcludeApps.text?.toString().orEmpty()
        detailShowImport = App.isImportToOpenVPN
        detailHasOpenVpnInstalled = try { dataUtil.hasOpenVPNInstalled() } catch (_: Exception) { false }
    }

    private fun setupComposeBody() {
        binding.composeDetailBody.setContent {
            vn.unlimit.vpngate.ui.theme.HubTheme {
                val context = androidx.compose.ui.platform.LocalContext.current
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.material3.OutlinedCard(
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (detailFlagUrl.isNotEmpty()) {
                                    AndroidView(
                                        modifier = Modifier.size(48.dp),
                                        factory = { ctx -> android.widget.ImageView(ctx) },
                                        update = { imageView ->
                                            com.bumptech.glide.Glide.with(imageView)
                                                .load(detailFlagUrl)
                                                .placeholder(vn.unlimit.vpngate.R.color.colorOverlay)
                                                .error(vn.unlimit.vpngate.R.color.colorOverlay)
                                                .into(imageView)
                                        }
                                    )
                                    Spacer(Modifier.width(14.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(detailCountryText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(detailIp, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(detailHostname, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                androidx.compose.material3.OutlinedButton(onClick = { copyIpToClipboard() }) {
                                    Text(stringResource(R.string.copy_ip))
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.status), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            androidx.compose.material3.OutlinedCard(
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        detailStatusText.ifEmpty { stringResource(R.string.status_not_connected) },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = when {
                                            detailIsConnected -> if (vn.unlimit.vpngate.ui.theme.hubTokens().isDark) vn.unlimit.vpngate.ui.theme.StatusConnectedDark else vn.unlimit.vpngate.ui.theme.StatusConnected
                                            detailIsConnecting -> if (vn.unlimit.vpngate.ui.theme.hubTokens().isDark) vn.unlimit.vpngate.ui.theme.StatusConnectingDark else vn.unlimit.vpngate.ui.theme.StatusConnecting
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (detailNetStatsVisible && detailNetStats.isNotEmpty()) {
                                        Text(detailNetStats, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (detailCheckIpVisible) {
                                        androidx.compose.material3.TextButton(onClick = { binding.txtCheckIp.performClick() }) {
                                            Text(stringResource(R.string.check_ip))
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.metrics), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DetailStatTile(stringResource(R.string.ping), detailPing.ifEmpty { "-" }, Modifier.weight(1f))
                                    DetailStatTile(stringResource(R.string.speed), detailSpeed.ifEmpty { "-" }, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DetailStatTile(stringResource(R.string.score), detailScore.ifEmpty { "-" }, Modifier.weight(1f))
                                    DetailStatTile(stringResource(R.string.uptime), detailUptime.ifEmpty { "-" }, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DetailStatTile(stringResource(R.string.session), detailSession.ifEmpty { "-" }, Modifier.weight(1f))
                                    DetailStatTile(stringResource(R.string.owner), detailOwner.ifEmpty { "-" }, Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DetailStatTile(stringResource(R.string.total_user), detailTotalUser.ifEmpty { "-" }, Modifier.weight(1f))
                                    DetailStatTile(stringResource(R.string.total_traffic), detailTotalTraffic.ifEmpty { "-" }, Modifier.weight(1f))
                                }
                            }
                        }

                        androidx.compose.material3.OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.protocol), fontWeight = FontWeight.SemiBold)
                                val includeUdp = dataUtil.getBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, true)
                                val protocols = vn.unlimit.vpngate.ui.components.buildVpnProtocolLabels(
                                    tcpPort = detailTcpPort.toIntOrNull() ?: 0,
                                    udpPort = detailUdpPort.toIntOrNull() ?: 0,
                                    seTcpPort = detailSeTcpPort,
                                    seUdpPort = detailSeUdpPort,
                                    sstpSupported = detailSstpSupport,
                                    l2tpSupported = detailL2tpSupport,
                                    includeUdp = includeUdp,
                                )
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    protocols.forEach { label -> vn.unlimit.vpngate.ui.components.HubProtocolPill(label) }
                                    if (protocols.isEmpty()) Text("-", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${stringResource(R.string.log)}: ${detailLogType.ifEmpty { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        androidx.compose.material3.OutlinedButton(
                            onClick = { binding.btnExcludeApps.performClick() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(detailExcludeAppsText.ifEmpty { stringResource(R.string.exclude_apps_text, 0) })
                        }
                        if (detailShowImport) {
                            if (detailHasOpenVpnInstalled) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { binding.btnSaveConfigFile.performClick() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.save_config_file))
                                }
                            } else {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { binding.btnInstallOpenvpn.performClick() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.install_openvpn))
                                }
                            }
                        }
                        if (detailL2tpSupport) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { binding.btnL2tpConnect.performClick() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.connect_via_l2tp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun DetailStatTile(label: String, value: String, modifier: Modifier = Modifier) {
        androidx.compose.material3.OutlinedCard(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }

    private fun copyIpToClipboard() {
        try {
            val clipboard = getSystemService(android.content.ClipboardManager::class.java)
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("ip", detailIp))
            Toast.makeText(this, getString(R.string.copied) + " " + detailIp, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {}
    }

    private fun setupConnectBar() {
        binding.composeConnectBar.setContent {
            vn.unlimit.vpngate.ui.theme.HubTheme {
                if (!App.isImportToOpenVPN) {
                    androidx.compose.material3.Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            val btnContainer = when {
                                detailIsConnected -> MaterialTheme.colorScheme.error
                                detailIsConnecting -> Color(0xFFFD754C)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val btnContent = when {
                                detailIsConnected -> MaterialTheme.colorScheme.onError
                                detailIsConnecting -> Color.White
                                else -> MaterialTheme.colorScheme.onPrimary
                            }
                            androidx.compose.material3.Button(
                                onClick = { binding.btnConnect.performClick() },
                                enabled = detailConnectEnabled,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = btnContainer,
                                    contentColor = btnContent
                                )
                            ) {
                                Text(detailConnectLabel.ifEmpty { stringResource(R.string.connect_to_this_server) })
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    private fun setupComposeHeader() {
        binding.composeDetailHeader.setContent {
            vn.unlimit.vpngate.ui.theme.HubTheme {
                val colors = vn.unlimit.vpngate.ui.components.hubTopBarColors(vn.unlimit.vpngate.ui.theme.HubUiContext.FREE)
                androidx.compose.material3.Surface(color = colors.containerColor) {
                    androidx.compose.material3.TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (detailFlagUrl.isNotEmpty()) {
                                    AndroidView(
                                        modifier = Modifier.size(30.dp),
                                        factory = { context -> android.widget.ImageView(context) },
                                        update = { imageView ->
                                            com.bumptech.glide.Glide.with(imageView)
                                                .load(detailFlagUrl)
                                                .placeholder(vn.unlimit.vpngate.R.color.colorOverlay)
                                                .error(vn.unlimit.vpngate.R.color.colorOverlay)
                                                .into(imageView)
                                        }
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    text = detailCountryText,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        },
                        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.statusBarsPadding(),
                        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                            containerColor = colors.containerColor,
                            titleContentColor = colors.contentColor,
                            navigationIconContentColor = colors.contentColor,
                            actionIconContentColor = colors.contentColor,
                        )
                    )
                }
            }
        }
    }

    override fun onClick(view: View) {
        try {
            if (view == binding.btnBack) {
                finish()
                return
            }
            if (view == binding.btnConnect) {
                if (!isConnecting) {
                    if (isSoftEtherConnected && isCurrent) {
                        // Disconnect active SoftEther connection to this server
                        disconnectSoftEther()
                        // Immediately reflect the disconnecting state in UI
                        binding.btnConnect.background = ResourcesCompat.getDrawable(
                            resources, R.drawable.selector_primary_button, null
                        )
                        binding.btnConnect.text = getString(R.string.connect_to_this_server)
                        binding.txtStatus.text = getString(R.string.softether_disconnecting)
                        binding.txtNetStats.visibility = View.GONE
                        binding.txtCheckIp.visibility = View.GONE
                    } else if (isSSTPConnected) {
                        // Disconnect active MS-SSTP connection
                        handleSSTPBtn()
                    } else if (checkStatus() && isCurrent) {
                        val params = Bundle()
                        params.putString("type", "disconnect current")
                        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                        params.putString("ip", mVpnGateConnection!!.ip)
                        params.putString("country", mVpnGateConnection!!.countryLong)
                        FirebaseAnalytics.getInstance(applicationContext)
                            .logEvent("Disconnect_VPN", params)
                        stopVpn()
                        binding.btnConnect.background =
                            resources.getDrawable(R.drawable.selector_primary_button, resources.newTheme())
                        binding.btnConnect.setText(R.string.connect_to_this_server)
                        binding.txtStatus.setText(R.string.disconnecting)
                    } else {
                        // Show VPN Protocol Selection Dialog
                        showVpnProtocolSelectionDialog()
                    }
                } else {
                    val params = Bundle()
                    params.putString("type", "cancel connect to vpn")
                    params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                    params.putString("ip", mVpnGateConnection!!.ip)
                    params.putString("country", mVpnGateConnection!!.countryLong)
                    FirebaseAnalytics.getInstance(applicationContext).logEvent("Cancel_VPN", params)
                    // Check if it's a SoftEther connection being canceled
                    if (isSoftEtherConnecting) {
                        disconnectSoftEther()
                    } else if (isSSTPConnectOrDisconnecting) {
                        startVpnSSTPService(ACTION_VPN_DISCONNECT)
                    } else {
                        stopVpn()
                    }
                    binding.btnConnect.background =
                        resources.getDrawable(R.drawable.selector_primary_button, resources.newTheme())
                    binding.btnConnect.setText(R.string.connect_to_this_server)
                    binding.txtStatus.text = getString(R.string.canceled)
                    isConnecting = false
                    isSoftEtherConnecting = false
                }
                syncDetailComposeState()
            } else if (view == binding.txtCheckIp) {
                val params = Bundle()
                params.putString("type", "check ip click")
                params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                params.putString("ip", mVpnGateConnection!!.ip)
                params.putString("country", mVpnGateConnection!!.countryLong)
                FirebaseAnalytics.getInstance(applicationContext).logEvent("Click_Check_IP", params)
                val browserIntent = Intent(
                    Intent.ACTION_VIEW,
                    FirebaseRemoteConfig.getInstance().getString("vpn_check_ip_url").toUri()
                )
                startActivity(browserIntent)
            } else if (view == binding.btnL2tpConnect) {
                val params = Bundle()
                params.putString("type", "connect via L2TP")
                params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                params.putString("ip", mVpnGateConnection!!.ip)
                params.putString("country", mVpnGateConnection!!.countryLong)
                FirebaseAnalytics.getInstance(applicationContext)
                    .logEvent("Connect_Via_L2TP", params)
                loadAds()
                val l2tpIntent = Intent(this, L2TPConnectActivity::class.java)
                l2tpIntent.putExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, mVpnGateConnection)
                startActivity(l2tpIntent)
            }
            if (view == binding.btnInstallOpenvpn) {
                try {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            "market://details?id=net.openvpn.openvpn".toUri()
                        )
                    )
                } catch (_: ActivityNotFoundException) {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            "https://play.google.com/store/apps/details?id=net.openvpn.openvpn".toUri()
                        )
                    )
                }
            }
            if (view == binding.btnSaveConfigFile) {
                if (mVpnGateConnection!!.tcpPort > 0 && mVpnGateConnection!!.udpPort > 0) {
                    val connectionUseProtocol =
                        ConnectionUseProtocol.newInstance(mVpnGateConnection, object: ConnectionUseProtocol.ClickResult {
                            override fun onResult(useUdp: Boolean) {
                                handleImport(useUdp)
                            }
                        })
                    if (!isFinishing && !isDestroyed) {
                        connectionUseProtocol.show(
                            supportFragmentManager,
                            ConnectionUseProtocol::class.java.name
                        )
                    } else if (!isFinishing) {
                        connectionUseProtocol.show(
                            supportFragmentManager,
                            ConnectionUseProtocol::class.java.name
                        )
                    }
                } else {
                    handleImport(false)
                }
            }
            if (view == binding.btnExcludeApps) {
                excludeAppsManager.openExcludeAppsManager(supportFragmentManager)
            }
        } catch (e: Exception) {
            Log.e(TAG, "onClick error", e)
        }
    }

    private fun connectSSTPVPN() {
        dataUtil.setStringSetting(DataUtil.LAST_CONNECT_METHOD, "sstp")
        val needToStopSoftEther = isSoftEtherConnected || isSoftEtherConnecting
        if (needToStopSoftEther) {
            disconnectSoftEther()
        }
        val excludedApps = App.instance?.excludedAppDao?.getAllExcludedApps() ?: emptyList()
        val excludedPackageNames = excludedApps.map { it.packageName }.toSet()

        prefs.edit {
            putString(
                OscPrefKey.HOME_HOSTNAME.toString(),
                mVpnGateConnection!!.calculateHostName
            )
            putString(
                OscPrefKey.HOME_COUNTRY.toString(),
                mVpnGateConnection!!.countryShort!!.uppercase()
            )
            putString(
                OscPrefKey.HOME_SERVER_NAME.toString(),
                mVpnGateConnection!!.getName(false)
            )
            putString(OscPrefKey.HOME_USERNAME.toString(), "vpn")
            putString(OscPrefKey.HOME_PASSWORD.toString(), "vpn")
            putString(OscPrefKey.SSL_PORT.toString(), mVpnGateConnection!!.tcpPort.toString())
            putStringSet(OscPrefKey.ROUTE_EXCLUDED_APPS.toString(), excludedPackageNames)
            putBoolean(OscPrefKey.PPP_IPv6_ENABLED.toString(), true)
            putString(OscPrefKey.HOME_ULA_V6.toString(), Ipv6Ula.getOrDerive(this@DetailActivity))
        }
        isConnecting = true
        binding.btnConnect.background = ResourcesCompat.getDrawable(
            resources, R.drawable.selector_apply_button, null
        )
        binding.btnConnect.setText(R.string.cancel)
        binding.txtStatus.setText(R.string.sstp_connecting)
        loadAds()
        if (needToStopSoftEther) {
            // Wait for the SoftEther tunnel to fully tear down before starting SSTP
            Handler(mainLooper).postDelayed({
                if (!isFinishing && !isDestroyed) {
                    startVpnSSTPService(ACTION_VPN_CONNECT)
                }
            }, 1000L)
        } else {
            startVpnSSTPService(ACTION_VPN_CONNECT)
        }
        syncDetailComposeState()
    }

    private val startActivityIntentSSTPVPN: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        handleActivityResult(START_VPN_SSTP, it.resultCode)
    }

    private val startActivityIntentSoftEther: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // When VPN permission is granted, proceed with SoftEther connection
        if (it.resultCode == RESULT_OK) {
            startSoftEtherConnection()
        }
    }

    private fun startSSTPVPN() {
        if (checkStatus()) {
            stopVpn()
        }
        val intent = VpnService.prepare(this)

        if (intent != null) {
            try {
                startActivityIntentSSTPVPN.launch(intent)
            } catch (_: ActivityNotFoundException) {
                Log.e(TAG, "OS does not support VPN")
            }
        } else {
            handleActivityResult(START_VPN_SSTP, RESULT_OK)
        }
    }

    private fun handleSSTPBtn() {
        isSSTPConnectOrDisconnecting = true
        val params = Bundle()
        params.putString("hostname", mVpnGateConnection!!.calculateHostName)
        params.putString("ip", mVpnGateConnection!!.ip)
        params.putString("country", mVpnGateConnection!!.countryLong)
        val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
        if (isSSTPConnected && sstpHostName != mVpnGateConnection!!.calculateHostName) {
            startVpnSSTPService(ACTION_VPN_DISCONNECT)
            params.putString("type", "replace connect via MS-SSTP")
            binding.txtCheckIp.visibility = View.GONE
            Handler(mainLooper).postDelayed({ this.connectSSTPVPN() }, 100)
        } else if (!isSSTPConnected && !isConnecting) {
            params.putString("type", "connect via MS-SSTP")
            FirebaseAnalytics.getInstance(applicationContext).logEvent("Connect_Via_SSTP", params)
            dataUtil.lastVPNConnection = mVpnGateConnection
            startSSTPVPN()
        } else {
            params.putString("type", "cancel MS-SSTP")
            FirebaseAnalytics.getInstance(applicationContext).logEvent("Cancel_Via_SSTP", params)
            startVpnSSTPService(ACTION_VPN_DISCONNECT)
            isConnecting = false
            binding.btnConnect.background = ResourcesCompat.getDrawable(
                resources, R.drawable.selector_primary_button, null
            )
            binding.btnConnect.setText(R.string.connect_to_this_server)
            binding.txtStatus.setText(R.string.sstp_disconnecting)
        }
        syncDetailComposeState()
    }

    private fun initInterstitialAd() {
        if (!dataUtil.hasAds()) return
        val runnable = Runnable {
            if (isFinishing || isDestroyed) return@Runnable
            try {
                val adRequest = AdRequest.Builder(getString(R.string.admob_full_screen_detail)).build()
                InterstitialAd.load(
                    adRequest,
                    object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<InterstitialAd> {
                        override fun onAdLoaded(interstitialAd: InterstitialAd) {
                            isFullScreenAdLoaded = true
                            mInterstitialAd = interstitialAd
                            Log.e(TAG, "Full screen ads loaded")
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            isFullScreenAdLoaded = false
                            mInterstitialAd = null
                            Log.e(TAG, String.format("Full screen ads failed to load %s", adError))
                        }
                    })
            } catch (e: Exception) {
                Log.e(TAG, "initInterstitialAd error", e)
            }
        }
        interstitialInitRunnable = runnable
        App.runWhenInitialized(runnable)
    }

    private fun loadAds() {
        try {
            if (dataUtil.hasAds() && App.isMobileAdsInitialized && dataUtil.getBooleanSetting(
                    DataUtil.USER_ALLOWED_VPN,
                    false
                ) && isFullScreenAdLoaded && mInterstitialAd != null
            ) {
                isShowAds = true
                isFullScreenAdLoaded = false
                mInterstitialAd!!.adEventCallback = object : com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback {
                    override fun onAdDismissedFullScreenContent() {
                        mInterstitialAd = null
                        isShowAds = false
                    }
                    override fun onAdFailedToShowFullScreenContent(error: com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError) {
                        mInterstitialAd = null
                        isShowAds = false
                    }
                }
                mInterstitialAd!!.show(this)
            }
        } catch (e: Exception) {
            Log.e(TAG, "loadAds error", e)
        }
    }

    private fun sendConnectVPN() {
        val intent = Intent(BaseProvider.ACTION.ACTION_CONNECT_VPN)
        sendBroadcast(intent)
    }

    /**
     * Resolves the primary DNS to use based on user settings:
     * 1. Block Ads → AdGuard primary DNS (from Firebase Remote Config)
     * 2. Custom DNS → user-defined primary DNS
     * 3. Fallback → 8.8.8.8
     */
    private fun resolvePrimaryDns(): String {
        return when {
            dataUtil.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ->
                FirebaseRemoteConfig.getInstance()
                    .getString(getString(R.string.dns_block_ads_primary_cfg_key))
                    .ifEmpty { "8.8.8.8" }
            dataUtil.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false) ->
                dataUtil.getStringSetting(DataUtil.CUSTOM_DNS_IP_1, "8.8.8.8") ?: "8.8.8.8"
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
            dataUtil.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ->
                FirebaseRemoteConfig.getInstance()
                    .getString(getString(R.string.dns_block_ads_alternative_cfg_key))
                    .ifEmpty { "8.8.4.4" }
            dataUtil.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false) ->
                dataUtil.getStringSetting(DataUtil.CUSTOM_DNS_IP_2, "8.8.4.4")
                    ?.takeIf { it.isNotEmpty() } ?: "8.8.4.4"
            else -> "8.8.4.4"
        }
    }

    private fun prepareVpn(useUdp: Boolean) {
        if (loadVpnProfile(useUdp)) {
            startOpenVpn()
        } else {
            Toast.makeText(this, getString(R.string.error_load_profile), Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadVpnProfile(useUDP: Boolean): Boolean {
        val data = if (useUDP) {
            mVpnGateConnection!!.openVpnConfigDataUdp!!.toByteArray()
        } else {
            mVpnGateConnection!!.getOpenVpnConfigDataString()!!.toByteArray()
        }
        dataUtil.setBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, useUDP)
        dataUtil.setStringSetting(DataUtil.LAST_CONNECT_METHOD, "openvpn")
        val cp = ConfigParser()
        val isr = InputStreamReader(ByteArrayInputStream(data))
        try {
            cp.parseConfig(isr)
            vpnProfile = cp.convertProfile()
            vpnProfile.mName = mVpnGateConnection!!.getName(useUDP)
            // Inject the per-install ULA so the tunnel sources fd00::/8 and the
            // server's NAT66 can route IPv6 (the server never pushes ifconfig-ipv6).
            val ulaV6 = Ipv6Ula.getOrDerive(this)
            vpnProfile.mUseIPv6 = true
            vpnProfile.mIPv6Address = "$ulaV6/64"
            vpnProfile.mUseDefaultRoutev6 = true
            vpnProfile.mCompatMode = App.VPN_PROFILE_COMPAT_MODE_24X
            if (dataUtil.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false) ||
                dataUtil.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false)
            ) {
                vpnProfile.mOverrideDNS = true
                vpnProfile.mDNS1 = resolvePrimaryDns()
                vpnProfile.mDNS2 = resolveSecondaryDns()
            }
            // Configure split tunneling - exclude apps from VPN
            excludeAppsManager.configureSplitTunneling(vpnProfile)
            ProfileManager.setTemporaryProfile(applicationContext, vpnProfile)
        } catch (e: IOException) {
            Log.e(TAG, "loadVpnProfile error", e)
            return false
        } catch (e: ConfigParseError) {
            Log.e(TAG, "loadVpnProfile error", e)
            return false
        }

        return true
    }

    private fun checkStatus(): Boolean {
        try {
            return VpnStatus.isVPNActive()
        } catch (e: Exception) {
            Log.e(TAG, "checkStatus error", e)
        }

        return false
    }

    private fun stopVpn() {
        //prepareStopVPN();
        ProfileManager.setConnectedVpnProfileDisconnected(this)
        if (mVPNService != null) {
            try {
                mVPNService!!.stopVPN(false)
            } catch (e: RemoteException) {
                VpnStatus.logException(e)
            }
        }
    }

    private val startActivityIntentOpenVPN: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        handleActivityResult(START_VPN_PROFILE, it.resultCode)
    }

    private fun startOpenVpn() {
        val intent = VpnService.prepare(this)

        if (intent != null) {
            VpnStatus.updateStateString(
                "USER_VPN_PERMISSION", "", R.string.state_user_vpn_permission,
                ConnectionStatus.LEVEL_WAITING_FOR_USER_INPUT
            )
            // Start the query
            try {
                startActivityIntentOpenVPN.launch(intent)
            } catch (_: ActivityNotFoundException) {
                // Shame on you Sony! At least one user reported that
                // an official Sony Xperia Arc S image triggers this exception
                VpnStatus.logError(de.blinkt.openvpn.R.string.no_vpn_support_image)
            }
        } else {
            handleActivityResult(START_VPN_PROFILE, RESULT_OK)
        }
    }

    private fun handleActivityResult(requestCode: Int, resultCode: Int) {
        try {
            if (resultCode == RESULT_OK) {
                if (requestCode == START_VPN_PROFILE) {
                    VPNLaunchHelper.startOpenVpn(vpnProfile, baseContext, null, true)
                }
                if (requestCode == START_VPN_SSTP) {
                    connectSSTPVPN()
                }
                NotificationUtil(this).requestPermission()
                dataUtil.setBooleanSetting(DataUtil.USER_ALLOWED_VPN, true)
            } else {
                dataUtil.setBooleanSetting(DataUtil.USER_ALLOWED_VPN, false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "handleActivityResult error", e)
        }
    }

    override fun updateByteCount(`in`: Long, out: Long, diffIn: Long, diffOut: Long) {
        if (!isCurrent || isSSTPConnected || isSoftEtherConnected) {
            return
        }
        runOnUiThread {
            val netstat = String.format(
                getString(de.blinkt.openvpn.R.string.statusline_bytecount),
                OpenVPNService.humanReadableByteCount(`in`, false, resources),
                OpenVPNService.humanReadableByteCount(
                    diffIn / OpenVPNManagement.mBytecountInterval,
                    true,
                    resources
                ),
                OpenVPNService.humanReadableByteCount(out, false, resources),
                OpenVPNService.humanReadableByteCount(
                    diffOut / OpenVPNManagement.mBytecountInterval,
                    true,
                    resources
                )
            )
            binding.txtNetStats.text = netstat
            syncDetailComposeState()
        }
    }

    /**
     * Show the VPN Protocol Selection Dialog
     */
    private fun showVpnProtocolSelectionDialog() {
        // Safety checks
        if (isFinishing || isDestroyed) {
            Log.w(TAG, "Cannot show dialog, activity is finishing or destroyed")
            return
        }
        
        if (mVpnGateConnection == null) {
            Log.e(TAG, "Cannot show dialog, VPN connection is null")
            Toast.makeText(this, R.string.error_load_profile, Toast.LENGTH_SHORT).show()
            return
        }

        // Count available protocols using same visibility logic as the dialog
        val conn = mVpnGateConnection!!
        val hasOpenVpnTcp = conn.tcpPort > 0 && conn.openVpnConfigData != null
        val hasOpenVpnUdp = conn.udpPort > 0
        val hasSoftEtherTcp = conn.seTcpPort > 0
        val hasSoftEtherUdp = conn.seUdpPort > 0
        val hasSstp = conn.isSSTPSupport() && conn.tcpPort > 0
        // Config with no explicit port info — port is embedded in the .ovpn file itself
        val hasOpenVpnConfigOnly = conn.openVpnConfigData != null && !hasOpenVpnTcp && !hasOpenVpnUdp

        val availableCount = listOf(hasOpenVpnTcp, hasOpenVpnUdp, hasSoftEtherTcp, hasSoftEtherUdp, hasSstp, hasOpenVpnConfigOnly).count { it }

        // Skip the dialog and connect directly when only one protocol is available
        if (availableCount == 1) {
            Log.d(TAG, "Only one protocol available, connecting directly")
            when {
                hasOpenVpnConfigOnly -> handleConnection(false) // config-only: port embedded in .ovpn
                hasOpenVpnTcp -> handleConnection(false)
                hasOpenVpnUdp -> handleConnection(true)
                hasSoftEtherTcp -> startSoftEtherConnection(true)
                hasSoftEtherUdp -> startSoftEtherConnection(false)
                hasSstp -> handleSSTPBtn()
            }
            return
        }
        
        try {
            val dialog = VpnProtocolSelectionDialog.newInstance(mVpnGateConnection, true)
            dialog.setProtocolSelectionListener(object : VpnProtocolSelectionDialog.ProtocolSelectionListener {
                override fun onProtocolSelected(protocol: VpnProtocolSelectionDialog.VpnProtocol) {
                    // Check activity is still valid
                    if (isFinishing || isDestroyed) {
                        Log.w(TAG, "Activity no longer valid when protocol selected")
                        return
                    }
                    
                    when (protocol) {
                        VpnProtocolSelectionDialog.VpnProtocol.OPENVPN_TCP -> {
                            handleConnection(false) // TCP
                        }
                        VpnProtocolSelectionDialog.VpnProtocol.OPENVPN_UDP -> {
                            handleConnection(true) // UDP
                        }
                        VpnProtocolSelectionDialog.VpnProtocol.SOFTEther_TCP -> {
                            // Start SoftEther VPN connection with TCP
                            startSoftEtherConnection(true)
                        }
                        VpnProtocolSelectionDialog.VpnProtocol.SOFTEther_UDP -> {
                            // Start SoftEther VPN connection with UDP
                            startSoftEtherConnection(false)
                        }
                        VpnProtocolSelectionDialog.VpnProtocol.MS_SSTP -> {
                            handleSSTPBtn()
                        }
                    }
                }
            })
            dialog.show(supportFragmentManager, VpnProtocolSelectionDialog.TAG)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing protocol selection dialog", e)
            Toast.makeText(this, R.string.error_unknown, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Disconnect SoftEther VPN connection from notification
     */
    private fun disconnectSoftEther() {
        Log.d(TAG, "Disconnecting SoftEther")
        
        // Update state immediately to prevent race conditions
        isConnecting = false
        isSoftEtherConnecting = false
        lastDisconnectTime = System.currentTimeMillis()
        
        // Send disconnect intent to service
        try {
            val intent = Intent(this, SoftEtherVpnService::class.java).apply {
                action = SoftEtherVpnService.ACTION_DISCONNECT
            }
            startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending disconnect intent", e)
        }
        
        // Log analytics
        try {
            val params = Bundle()
            params.putString("type", "disconnect")
            params.putString("protocol", if (dataUtil.getBooleanSetting(DataUtil.LAST_CONNECT_SOFTETHER_USE_UDP, false)) "UDP" else "TCP")
            params.putString("hostname", mVpnGateConnection?.calculateHostName ?: "")
            params.putString("ip", mVpnGateConnection?.ip ?: "")
            FirebaseAnalytics.getInstance(applicationContext).logEvent("Disconnect_Via_SoftEther", params)
        } catch (e: Exception) {
            Log.e(TAG, "Error logging analytics", e)
        }
    }

    /**
     * Start SoftEther VPN connection
     * @param useTcp true for TCP, false for UDP
     */
    private fun startSoftEtherConnection(useTcp: Boolean = true) {
        // Safety checks
        if (mVpnGateConnection == null) {
            Log.e(TAG, "Cannot start SoftEther connection: VPN connection is null")
            Toast.makeText(this, R.string.error_load_profile, Toast.LENGTH_SHORT).show()
            return
        }

        // Request notification permission FIRST (required for Android 13+)
        // This ensures notifications can be displayed when VPN connects
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.d(TAG, "Requesting POST_NOTIFICATIONS permission before VPN permission")
                // Store the useTcp value for later use in permission callback
                pendingSoftEtherUseTcp = useTcp
                notificationPermissionRequested = true
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_NOTIFICATION_PERMISSION
                )
                // Return here and wait for permission result callback
                return
            }
        }

        // After notification permission is granted (or skipped on older Android), 
        // continue with VPN permission check and connection
        continueSoftEtherConnection(useTcp)
    }

    private fun continueSoftEtherConnection(useTcp: Boolean) {
        // Check and request VPN permission
        val vpnIntent = VpnService.prepare(this)
        if (vpnIntent != null) {
            // Need to request permission - launch activity
            Log.d(TAG, "VPN permission required, launching VPN permission dialog")
            try {
                startActivityIntentSoftEther.launch(vpnIntent)
            } catch (_: ActivityNotFoundException) {
                Log.e(TAG, "OS does not support VPN")
                Toast.makeText(this, R.string.error_unknown, Toast.LENGTH_SHORT).show()
            }
            return
        }

        // Switching from an existing SoftEther tunnel (to a different server):
        // stop it first — the cooldown below waits for the old tunnel to tear down
        // so the singleton service can accept the new connection.
        if (isSoftEtherConnected || isSoftEtherConnecting) {
            disconnectSoftEther()
        }

        // Check cooldown period after disconnect
        val timeSinceDisconnect = System.currentTimeMillis() - lastDisconnectTime
        if (timeSinceDisconnect < disconnectCooldownMS) {
            Log.d(TAG, "Waiting for cooldown period: ${disconnectCooldownMS - timeSinceDisconnect}ms remaining")
            Handler(mainLooper).postDelayed({
                if (!isFinishing && !isDestroyed) {
                    continueSoftEtherConnection(useTcp)
                }
            }, disconnectCooldownMS - timeSinceDisconnect)
            return
        }
        
        // Prevent multiple connection attempts
        if (isConnecting || isSoftEtherConnecting) {
            Log.w(TAG, "Connection already in progress, ignoring request")
            return
        }
        
        try {
            // Disconnect any existing VPN first
            if (isSSTPConnected) {
                startVpnSSTPService(ACTION_VPN_DISCONNECT)
            }
            if (checkStatus()) {
                stopVpn()
            }

            // Log analytics
            try {
                val params = Bundle()
                params.putString("type", "connect via SoftEther")
                params.putString("protocol", if (useTcp) "TCP" else "UDP")
                params.putString("hostname", mVpnGateConnection!!.calculateHostName)
                params.putString("ip", mVpnGateConnection!!.ip)
                params.putString("country", mVpnGateConnection!!.countryLong)
                FirebaseAnalytics.getInstance(applicationContext).logEvent("Connect_Via_SoftEther", params)
            } catch (e: Exception) {
                Log.e(TAG, "Error logging analytics", e)
            }

            // Create ConnectionConfig for SoftEther using the same mName format as OpenVPN
            val serverName = mVpnGateConnection!!.getName(!useTcp, true) // Protocol-appropriate mName format
            
            // Determine serverHost based on user preference for IP or domain (same logic as OpenVPN)
            val useDomainToConnect = dataUtil.getBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, false)
            val serverHost = if (useDomainToConnect) {
                mVpnGateConnection!!.calculateHostName
            } else {
                mVpnGateConnection!!.ip!!
            }
            
            // Use appropriate port based on protocol selection. A UDP-only
            // server has no TCP port; the transport targets the server IP and
            // reaches it via NAT-T, so the port is a placeholder for the config.
            val isUdpOnly = mVpnGateConnection!!.isUdpOnly
            if (isUdpOnly) {
                Log.i(TAG, "UDP-only server (no SoftEther TCP port): NAT-T path implied")
            }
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
                excludedApps = (App.instance?.excludedAppDao?.getAllExcludedApps() ?: emptyList())
                    .map { it.packageName },
                isMetered = false,
                useTcp = useTcp,
                udpPort = mVpnGateConnection!!.seUdpPort,
                udpOnly = isUdpOnly,
                clientProductName = if (BuildConfig.FLAVOR == "pro") "VPN Gate Connector Pro" else "VPN Gate Connector",
                clientVersion = BuildConfig.VERSION_NAME,
                clientBuild = BuildConfig.VERSION_CODE
            )

            // Set the target activity for SoftEther notifications
            val isStartUpDetail = dataUtil.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0) == 0
            val targetClass = if (isStartUpDetail) DetailActivity::class.java else MainActivity::class.java
            SoftEtherVpnService.notificationTargetActivity = targetClass

            // Create intent to start SoftEther VPN service
            val intent = Intent(this, SoftEtherVpnService::class.java).apply {
                action = SoftEtherVpnService.ACTION_CONNECT
                putExtra(SoftEtherVpnService.EXTRA_CONFIG, config)
            }

            // Start the service
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            // Update UI
            binding.btnConnect.background = ResourcesCompat.getDrawable(
                resources,
                R.drawable.selector_apply_button,
                null
            )
            binding.txtStatus.text = getString(R.string.softether_connecting)
            isConnecting = true
            isSoftEtherConnecting = true
            binding.btnConnect.setText(R.string.cancel)
            dataUtil.lastVPNConnection = mVpnGateConnection
            dataUtil.setBooleanSetting(DataUtil.LAST_CONNECT_USE_UDP, !useTcp)
            dataUtil.setBooleanSetting(DataUtil.LAST_CONNECT_SOFTETHER_USE_UDP, !useTcp)
            dataUtil.setStringSetting(DataUtil.LAST_CONNECT_METHOD, "softether")
            sendConnectVPN()

            Toast.makeText(this, R.string.softether_connecting, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Error starting SoftEther connection", e)
            isConnecting = false
            isSoftEtherConnecting = false
            Toast.makeText(this, R.string.error_unknown, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            REQUEST_NOTIFICATION_PERMISSION -> {
                if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                    Log.d(TAG, "POST_NOTIFICATIONS permission granted")
                } else {
                    Log.d(TAG, "POST_NOTIFICATIONS permission denied, but continuing with connection")
                }
                // Permission granted or denied, continue with VPN connection anyway
                // Notifications will display on Android 13+ if permission granted
                // Connection will proceed regardless of notification permission
                notificationPermissionRequested = false
                continueSoftEtherConnection(pendingSoftEtherUseTcp)
                return
            }
            REQUEST_WRITE_STORAGE_PERMISSION -> {
                val useUdp = pendingImportUseUdp
                pendingImportUseUdp = null
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED && useUdp != null) {
                    handleImport(useUdp)
                }
                return
            }
        }
    }

    @androidx.annotation.Keep
    companion object {
        const val TYPE_FROM_NOTIFY: Int = 1001
        const val TYPE_NORMAL: Int = 1000
        const val TYPE_START: String = "vn.unlimit.vpngate.TYPE_START"
        const val START_VPN_PROFILE: Int = 70
        const val START_VPN_SSTP: Int = 80
        const val REQUEST_NOTIFICATION_PERMISSION: Int = 90
        const val REQUEST_WRITE_STORAGE_PERMISSION: Int = 100
        const val ACTION_VPN_CONNECT: String = "kittoku.osc.connect"
        const val ACTION_VPN_DISCONNECT: String = "kittoku.osc.disconnect"
        private const val TAG = "DetailActivity"
        private var mVPNService: IOpenVPNServiceInternal? = null
    }
}
