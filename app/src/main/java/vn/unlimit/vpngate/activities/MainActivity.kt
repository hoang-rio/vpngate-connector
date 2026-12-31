package vn.unlimit.vpngate.activities

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.preference.PreferenceManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.updatePadding
import vn.unlimit.vpngate.utils.InsetUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.App.Companion.instance
import vn.unlimit.vpngate.BuildConfig
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.LoginActivity
import vn.unlimit.vpngate.activities.paid.PaidServerActivity
import vn.unlimit.vpngate.databinding.ActivityMainBinding
import vn.unlimit.vpngate.dialog.FilterBottomSheetDialog
import vn.unlimit.vpngate.dialog.FilterBottomSheetDialog.Companion.newInstance
import vn.unlimit.vpngate.dialog.FilterBottomSheetDialog.OnButtonClickListener
import vn.unlimit.vpngate.dialog.SortBottomSheetDialog
import vn.unlimit.vpngate.fragment.AboutFragment
import vn.unlimit.vpngate.fragment.HelpFragment
import vn.unlimit.vpngate.fragment.HomeFragment
import vn.unlimit.vpngate.fragment.PrivacyPolicyFragment
import vn.unlimit.vpngate.fragment.SettingFragment
import vn.unlimit.vpngate.fragment.StatusFragment
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.utils.DataUtil
import vn.unlimit.vpngate.utils.DataUtil.Companion.isOnline
import vn.unlimit.vpngate.ui.components.ContextSwitchPill
import vn.unlimit.vpngate.ui.components.HubTopAppBar
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.utils.PaidServerUtil
import kittoku.osc.preference.OscPrefKey
import vn.unlimit.vpngate.viewmodels.ConnectionListViewModel
import java.util.Objects
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity(), View.OnClickListener {
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)
    var connectionListViewModel: ConnectionListViewModel? = null
    var isLoading: Boolean = false
    var doubleBackToExitPressedOnce: Boolean = false
    private var selectedMenuItem: MenuItem? = null
    private var dataUtil: DataUtil? = null
    private var currentUrl: String? = ""
    private var currentFragmentTag: String? = null
    var sortProperty: String? = ""
        private set
    private var currentTitle: String? = ""
    private var mMenu: Menu? = null
    var sortType: Int = VPNGateConnectionList.ORDER.ASC
        private set
    private var disallowLoadHome = false
    private var adView: AdView? = null
    private var isInFront = false
    private lateinit var binding: ActivityMainBinding
    private var selectedFreeTab by mutableStateOf(FreeTab.SERVER_LIST)
    private var currentScreen by mutableStateOf("home")
    private var statusTabVisible by mutableStateOf(false)
    private var privacyGate by mutableStateOf(false)
    private var hasActiveFilter by mutableStateOf(false)
    private var searchExpanded by mutableStateOf(false)
    private var searchQuery by mutableStateOf("")
    private var showMoreMenu by mutableStateOf(false)

    private enum class FreeTab { SERVER_LIST, STATUS, SETTINGS }
    private val broadcastReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            when (action) {
                BaseProvider.ACTION.ACTION_CHANGE_NETWORK_STATE -> {
                    if (isInFront) {
                        initState()
                    }
                }

                BaseProvider.ACTION.ACTION_CLEAR_CACHE -> connectionListViewModel?.vpnGateConnectionList?.postValue(
                    null
                )

                BaseProvider.ACTION.ACTION_CONNECT_VPN -> {
                    try {
                        checkStatusMenu()
                    } catch (e: Exception) {
                        Log.e(TAG, "Got exception when handle broadcast receive", e)
                    }
                }

                else -> {}
            }
        }
    }
    private var consentInformation: ConsentInformation? = null
    private var paidServerUtil: PaidServerUtil? = null

    public override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("currentUrl", currentUrl)
        outState.putString("currentTitle", currentTitle)
        outState.putString("currentFragmentTag", currentFragmentTag)
        outState.putString("selectedFreeTab", selectedFreeTab.name)
        outState.putString("currentScreenState", currentScreen)
        super.onSaveInstanceState(outState)
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        dataUtil = (application as App).dataUtil
        connectionListViewModel = ViewModelProvider(this)[ConnectionListViewModel::class.java]
        connectionListViewModel!!.isLoading.observe(this) { aBoolean: Boolean ->
            if (aBoolean) {
                if (vpnGateConnectionList == null || vpnGateConnectionList!!.size() == 0) {
                    binding.incLoading.lnLoading.visibility = View.VISIBLE
                }
            } else if (intent.getStringExtra(TARGET_FRAGMENT) == null) {
                postVPNGateAPI()
            }
        }
        connectionListViewModel!!.isError.observe(this) { isError: Boolean ->
            if (isError) {
                onError("")
            } else {
                binding.incError.lnError.visibility = View.GONE
            }
        }
        if (savedInstanceState != null) {
            isLoading = false
            currentUrl = savedInstanceState.getString("currentUrl")
            currentTitle = savedInstanceState.getString("currentTitle")
            currentFragmentTag = savedInstanceState.getString("currentFragmentTag")
            val restoredTab = savedInstanceState.getString("selectedFreeTab")
            if (restoredTab != null) {
                selectedFreeTab = runCatching { FreeTab.valueOf(restoredTab) }.getOrDefault(FreeTab.SERVER_LIST)
            }
            val restoredScreen = savedInstanceState.getString("currentScreenState")
            if (!restoredScreen.isNullOrEmpty()) {
                currentScreen = restoredScreen
            } else {
                currentScreen = currentUrl ?: "home"
            }
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.incError.lnError.setOnClickListener(this)
        ViewCompat.setOnApplyWindowInsetsListener(binding.activityMainRoot) { _, windowInsets ->
            val insets = InsetUtils.getSystemBarsInsets(windowInsets)
            val isNight = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
            val topColor = if (isNight) android.graphics.Color.parseColor("#123F9E") else android.graphics.Color.parseColor("#1B4ED8")
            binding.composeTopBar.setBackgroundColor(topColor)
            binding.composeTopBar.updatePadding(left = insets.left, top = insets.top, right = insets.right)
            binding.composeSearchBar.updatePadding(left = insets.left, right = insets.right)
            binding.composeBottomNav.updatePadding(left = insets.left, right = insets.right, bottom = insets.bottom)
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.activityMainRoot)
        setupComposeShell()
        setupSearchBar()
        sortProperty = dataUtil!!.getStringSetting(SORT_PROPERTY_KEY, "")
        sortType = dataUtil!!.getIntSetting(SORT_TYPE_KEY, VPNGateConnectionList.ORDER.ASC)
        paidServerUtil = instance!!.paidServerUtil!!
        // Set startup screen to free server when open MainActivity
        checkNotNull(paidServerUtil)
        paidServerUtil!!.setStartupScreen(PaidServerUtil.StartUpScreen.FREE_SERVER)
        val filter = IntentFilter()
        filter.addAction(BaseProvider.ACTION.ACTION_CHANGE_NETWORK_STATE)
        filter.addAction(BaseProvider.ACTION.ACTION_CLEAR_CACHE)
        filter.addAction(BaseProvider.ACTION.ACTION_CONNECT_VPN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(broadcastReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(broadcastReceiver, filter)
        }
        if (!dataUtil!!.hasAds()) {
            hideAdContainer()
        }

        checkUMP()
        if (consentInformation != null) {
            if (BuildConfig.DEBUG && consentInformation!!.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED) {
                consentInformation!!.reset()
            }
            if (consentInformation!!.canRequestAds()) {
                initAdMob()
            }
        } else {
            hideAdContainer()
        }
        setupComposeShell()
        addBackPressedHandler()
        lifecycleScope.launch(Dispatchers.IO) {
            disallowLoadHome =
                vpnGateConnectionList != null && vpnGateConnectionList!!
                    .size() > 0
            withContext(Dispatchers.Main) {
                initState()
            }
        }
    }

    private fun updateSearchBarVisibility() {
        val show = !privacyGate && selectedFreeTab == FreeTab.SERVER_LIST
        binding.composeSearchBar.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun setupSearchBar() {
        binding.composeSearchBar.setContent {
            HubTheme(context = HubUiContext.FREE) {
                if (!privacyGate && selectedFreeTab == FreeTab.SERVER_LIST) {
                    androidx.compose.material3.Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.background
                    ) {
                        Row(
                            modifier = androidx.compose.ui.Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { onSearchQueryChanged(it) },
                                modifier = androidx.compose.ui.Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { closeSearch() }) {
                                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.close))
                                        }
                                    }
                                },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
                            )
                            IconButton(onClick = { openSortDialog() }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_sort_white),
                                    contentDescription = stringResource(R.string.sort),
                                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { openFilterDialog() }) {
                                androidx.compose.material3.BadgedBox(
                                    badge = {
                                        if (hasActiveFilter) {
                                            androidx.compose.material3.Badge()
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_filter_white),
                                        contentDescription = stringResource(R.string.filter),
                                        tint = if (hasActiveFilter) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        updateSearchBarVisibility()
    }

    private fun setupComposeShell() {
        binding.composeTopBar.setContent {
            HubTheme(context = HubUiContext.FREE) {
                val title = if (privacyGate) {
                    stringResource(R.string.privacy_policy_title)
                } else {
                    when (currentScreen) {
                        "status" -> stringResource(R.string.status)
                        "setting" -> stringResource(R.string.setting)
                        "help" -> stringResource(R.string.help)
                        "about" -> stringResource(R.string.about)
                        "privacy-policy" -> stringResource(R.string.privacy_policy_title)
                        else -> stringResource(R.string.app_name)
                    }
                }
                HubTopAppBar(
                    title = title,
                    context = HubUiContext.FREE,
                    actions = {
                        if (!privacyGate) {
                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = null)
                                }
                                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.help)) },
                                        onClick = {
                                            showMoreMenu = false
                                            selectedFreeTab = FreeTab.SETTINGS
                                            replaceFragment("help")
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.about)) },
                                        onClick = {
                                            showMoreMenu = false
                                            selectedFreeTab = FreeTab.SETTINGS
                                            replaceFragment("about")
                                        }
                                    )
                                    if (dataUtil?.hasAds() == true) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.get_pro_version)) },
                                            onClick = {
                                                showMoreMenu = false
                                                openGetPro()
                                            }
                                        )
                                    }
                                }
                            }
                            ContextSwitchPill(
                                label = stringResource(R.string.paid_server),
                                onClick = { openPaidServerContext() }
                            )
                        }
                    }
                )
            }
        }
        binding.composeBottomNav.setContent {
            HubTheme(context = HubUiContext.FREE) {
                if (!privacyGate) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = selectedFreeTab == FreeTab.SERVER_LIST,
                                onClick = { onFreeTabSelected(FreeTab.SERVER_LIST) },
                                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                label = { Text(stringResource(R.string.home)) }
                            )
                            NavigationBarItem(
                                selected = selectedFreeTab == FreeTab.STATUS,
                                onClick = { onFreeTabSelected(FreeTab.STATUS) },
                                icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                                label = { Text(stringResource(R.string.status)) },
                                enabled = statusTabVisible
                            )
                            NavigationBarItem(
                                selected = selectedFreeTab == FreeTab.SETTINGS,
                                onClick = { onFreeTabSelected(FreeTab.SETTINGS) },
                                icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                label = { Text(stringResource(R.string.setting)) }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openSortDialog() {
        val sortBottomSheetDialog = SortBottomSheetDialog.newInstance(sortProperty, sortType)
        sortBottomSheetDialog.setOnApplyClickListener(object : SortBottomSheetDialog.OnApplyClickListener {
            override fun onApplyClick(sortProperty: String?, sortType: Int) {
                if (dataUtil!!.hasAds()) {
                    Toast.makeText(applicationContext, getText(R.string.feature_available_in_pro), Toast.LENGTH_LONG).show()
                    return
                }
                this@MainActivity.sortProperty = sortProperty
                this@MainActivity.sortType = sortType
                dataUtil!!.setStringSetting(SORT_PROPERTY_KEY, this@MainActivity.sortProperty)
                dataUtil!!.setIntSetting(SORT_TYPE_KEY, this@MainActivity.sortType)
                val currentFragment = supportFragmentManager.findFragmentByTag(HomeFragment::class.java.name) as HomeFragment?
                if (currentFragment != null) {
                    val params = Bundle()
                    params.putString("property", this@MainActivity.sortProperty)
                    params.putString("type", if (this@MainActivity.sortType == VPNGateConnectionList.ORDER.ASC) "ASC" else "DESC")
                    FirebaseAnalytics.getInstance(applicationContext).logEvent("Sort", params)
                    currentFragment.sort(this@MainActivity.sortProperty, this@MainActivity.sortType)
                }
            }
        })
        if (!isFinishing) {
            sortBottomSheetDialog.show(supportFragmentManager, SortBottomSheetDialog.TAG)
        }
    }

    private fun openFilterDialog() {
        if (vpnGateConnectionList == null) return
        val filterBottomSheetDialog = newInstance(vpnGateConnectionList!!.filter)
        filterBottomSheetDialog.onButtonClickListener = object : OnButtonClickListener {
            override fun onButtonClick(filter: VPNGateConnectionList.Filter?) {
                hasActiveFilter = filter != null
                val homeFragment = supportFragmentManager.findFragmentByTag(HomeFragment::class.java.name) as HomeFragment?
                if (homeFragment != null && vpnGateConnectionList != null) {
                    val params = Bundle()
                    params.putString("filterObj", Gson().toJson(filter))
                    FirebaseAnalytics.getInstance(applicationContext).logEvent("Filter", params)
                    vpnGateConnectionList!!.filter = filter
                    homeFragment.advanceFilter(filter)
                }
            }
        }
        if (!isFinishing) {
            filterBottomSheetDialog.show(supportFragmentManager, FilterBottomSheetDialog.TAG)
        }
    }

    private fun onSearchQueryChanged(newText: String) {
        searchQuery = newText
        val currentFragment = supportFragmentManager.findFragmentByTag(HomeFragment::class.java.name) as HomeFragment?
        if (currentFragment != null) {
            val params = Bundle()
            params.putString(FirebaseAnalytics.Param.SEARCH_TERM, newText)
            FirebaseAnalytics.getInstance(applicationContext).logEvent(FirebaseAnalytics.Event.SEARCH, params)
            currentFragment.filter(newText)
        }
    }

    private fun closeSearch() {
        searchExpanded = false
        searchQuery = ""
        val currentFragment = supportFragmentManager.findFragmentByTag(HomeFragment::class.java.name) as HomeFragment?
        currentFragment?.closeSearch()
    }

    private fun openGetPro() {
        if (dataUtil?.hasAds() == true && dataUtil?.hasProInstalled() == true) {
            val launchIntent = packageManager.getLaunchIntentForPackage("vn.unlimit.vpngatepro")
            if (launchIntent != null) {
                startActivity(launchIntent)
            }
            finish()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=vn.unlimit.vpngatepro".toUri()))
        } catch (ex: ActivityNotFoundException) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=vn.unlimit.vpngatepro".toUri()))
            } catch (_: ActivityNotFoundException) {
                // No activity to handle this action
            }
        }
    }

    private fun openPaidServerContext() {
        if (paidServerUtil?.isLoggedIn() == true) {
            val intentPaidServer = Intent(this, PaidServerActivity::class.java)
            startActivity(intentPaidServer)
            finish()
        } else {
            val intentLogin = Intent(this, LoginActivity::class.java)
            startActivity(intentLogin)
            // Do not finish MainActivity here: keep back-stack so user can return.
        }
    }

    private fun onFreeTabSelected(tab: FreeTab) {
        if (tab != FreeTab.SERVER_LIST && (searchExpanded || searchQuery.isNotEmpty())) {
            closeSearch()
        }
        when (tab) {
            FreeTab.SERVER_LIST -> {
                selectedFreeTab = tab
                updateSearchBarVisibility()
                if (vpnGateConnectionList == null || vpnGateConnectionList!!.size() == 0) {
                    callDataServer()
                }
                replaceFragment("home")
                disallowLoadHome = false
            }

            FreeTab.STATUS -> {
                val prefs = PreferenceManager.getDefaultSharedPreferences(this)
                val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
                val isOpenVPNFreeConnected = dataUtil!!.lastVPNConnection != null
                val isSSTPFreeConnected = !sstpHostName.isNullOrEmpty() && !dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
                if (!isOpenVPNFreeConnected && !isSSTPFreeConnected) {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.connect_one_warning),
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
                selectedFreeTab = tab
                updateSearchBarVisibility()
                replaceFragment("status")
                disallowLoadHome = true
            }

            FreeTab.SETTINGS -> {
                selectedFreeTab = tab
                updateSearchBarVisibility()
                replaceFragment("setting")
            }
        }
    }

    private fun checkStatusMenu() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val sstpHostName = prefs.getString(OscPrefKey.HOME_HOSTNAME.toString(), "")
        val isOpenVPNFreeConnected = dataUtil!!.lastVPNConnection != null
        val isSSTPFreeConnected = !sstpHostName.isNullOrEmpty() && !dataUtil!!.getBooleanSetting(DataUtil.IS_LAST_CONNECTED_PAID, false)
        statusTabVisible = isOpenVPNFreeConnected || isSSTPFreeConnected
    }

    private fun checkUMP() {
        if (!dataUtil!!.hasAds()) {
            return
        }
//        val debugSettings = ConsentDebugSettings.Builder(this)
//            .addTestDeviceHashedId("5A08C90645CF1173979B5320A03D1195")
//            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
//            .build()
        // Set tag for under age of consent. false means users are not under age
        // of consent.
        val params = ConsentRequestParameters.Builder()
//            .setConsentDebugSettings(debugSettings)
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInformation = UserMessagingPlatform.getConsentInformation(this)
        consentInformation!!.requestConsentInfoUpdate(
            this,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                    this
                ) { loadAndShowError: FormError? ->
                    if (loadAndShowError != null) {
                        // Consent gathering failed.
                        Log.w(
                            TAG, String.format(
                                "%s: %s",
                                loadAndShowError.errorCode,
                                loadAndShowError.message
                            )
                        )
                        if (loadAndShowError.errorCode == FormError.ErrorCode.INVALID_OPERATION) {
                            initAdMob()
                        }
                    }
                    if (consentInformation!!.canRequestAds()) {
                        initAdMob()
                    } else if (!isMobileAdsInitializeCalled.get()) {
                        hideAdContainer()
                    }
                }
            },
            { requestConsentError: FormError ->
                // Consent gathering failed.
                Log.w(
                    TAG, String.format(
                        "%s: %s",
                        requestConsentError.errorCode,
                        requestConsentError.message
                    )
                )
            })
    }

    private fun initAdMob() {
        if (!dataUtil!!.hasAds()) return
        App.runWhenInitialized {
            try {
                if (isMobileAdsInitializeCalled.getAndSet(true)) {
                    return@runWhenInitialized
                }
                adView = AdView(applicationContext)
                (findViewById<View>(R.id.ad_container_home) as RelativeLayout).addView(adView)
                val bannerAdRequest = BannerAdRequest.Builder(resources.getString(R.string.admob_banner_bottom_home), com.google.android.libraries.ads.mobile.sdk.banner.AdSize.LARGE_BANNER).build()
                adView!!.loadAd(bannerAdRequest, object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.banner.BannerAd> {
                    override fun onAdLoaded(ad: com.google.android.libraries.ads.mobile.sdk.banner.BannerAd) {
                        Log.d(TAG, "Banner ad loaded")
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        runOnUiThread {
                            adView!!.visibility = View.GONE
                            hideAdContainer()
                        }
                        Log.e(TAG, adError.toString())
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "Got exception when initAdMob", e)
            }
        }
    }

    private fun hideAdContainer() {
        try {
            binding.adContainerHome.visibility = View.GONE
        } catch (e: Exception) {
            Log.e(TAG, "Got exception when hideAdContainer", e)
        }
    }

    /**
     * Check network and process first state
     */
    private fun initState() {
        checkStatusMenu()
        if (!dataUtil!!.isAcceptedPrivacyPolicy) {
            privacyGate = true
            updateSearchBarVisibility()
            replaceFragment("privacy-policy")
            return
        }
        privacyGate = false
        updateSearchBarVisibility()
        if (dataUtil!!.getIntSetting(
                DataUtil.SETTING_STARTUP_SCREEN,
                0
            ) == 1 && dataUtil!!.lastVPNConnection != null
        ) {
            selectedFreeTab = FreeTab.STATUS
            updateSearchBarVisibility()
            replaceFragment("status")
            return
        }
        val targetFragment = intent.getStringExtra(TARGET_FRAGMENT)
        if (targetFragment != null) {
            intent.removeExtra(TARGET_FRAGMENT)
            replaceFragment(targetFragment)
            return
        }
        this.loadData()
    }

    private fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            if (!disallowLoadHome) {
                if (isOnline(applicationContext)) {
                    runOnUiThread {
                        binding.incNoNetwork.lnNoNetwork.visibility = View.GONE
                    }
                    if (dataUtil?.connectionsCache == null) {
                        withContext(Dispatchers.Main) {
                            if (supportFragmentManager.isStateSaved.not()) {
                                callDataServer()
                            }
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            displayHome()
                        }
                    }
                } else {
                    runOnUiThread {
                        binding.incNoNetwork.lnNoNetwork.visibility = View.VISIBLE
                        binding.incError.lnError.visibility = View.GONE
                        binding.incLoading.lnLoading.visibility = View.GONE
                        binding.frameContent.visibility = View.GONE
                    }
                }
            } else {
                runOnUiThread {
                    setTitleActionbar(currentTitle)
                    binding.incError.lnError.visibility = View.GONE
                    binding.incLoading.lnLoading.visibility = View.GONE
                }
            }
        }
    }

    override fun onClick(view: View) {
        if (view == binding.incError.lnError) {
            binding.incError.lnError.visibility = View.GONE
            callDataServer()
        }
    }

    override fun onResume() {
        super.onResume()
        isInFront = true
    }

    override fun onPause() {
        super.onPause()
        isInFront = false
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(broadcastReceiver)
    }

    fun callDataServer() {
        isLoading = true
        binding.incError.lnError.visibility = View.GONE
        binding.frameContent.visibility = View.GONE
        supportFragmentManager.findFragmentByTag(HomeFragment::class.java.name)?.let {
            supportFragmentManager.commit { hide(it) }
        }
        binding.incNoNetwork.lnNoNetwork.visibility = View.GONE
        connectionListViewModel!!.getAPIData()
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        mMenu = menu
        toggleAction(currentUrl == "home")
        val menuSearch = menu.findItem(R.id.action_search)
        menuSearch.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(item: MenuItem): Boolean {
                val currentFragment = supportFragmentManager.findFragmentByTag(
                    HomeFragment::class.java.name
                ) as HomeFragment?
                currentFragment?.filter("")
                return true
            }

            override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                val currentFragment = supportFragmentManager.findFragmentByTag(
                    HomeFragment::class.java.name
                ) as HomeFragment?
                currentFragment?.closeSearch()
                return true
            }
        })
        try {
            val searchView =
                menuSearch.actionView as SearchView? ?: return super.onCreateOptionsMenu(menu)
            searchView.maxWidth = Int.MAX_VALUE
            val editText =
                searchView.findViewById<EditText>(androidx.appcompat.R.id.search_src_text)
            editText.imeOptions = EditorInfo.IME_ACTION_DONE
            editText.setTextColor(resources.getColor(R.color.colorWhite, theme))
            editText.setHintTextColor(resources.getColor(R.color.colorWhiteTransparent, theme))
            searchView.queryHint = getString(R.string.search_hint)
            searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String): Boolean {
                    return false
                }

                override fun onQueryTextChange(newText: String): Boolean {
                    val closeBtn =
                        searchView.findViewById<View>(androidx.appcompat.R.id.search_close_btn)
                    if (closeBtn != null) {
                        closeBtn.visibility = View.GONE
                    }
                    val currentFragment = supportFragmentManager.findFragmentByTag(
                        HomeFragment::class.java.name
                    ) as HomeFragment?
                    if (currentFragment != null) {
                        val params = Bundle()
                        params.putString(FirebaseAnalytics.Param.SEARCH_TERM, newText)
                        FirebaseAnalytics.getInstance(applicationContext)
                            .logEvent(FirebaseAnalytics.Event.SEARCH, params)
                        currentFragment.filter(newText)
                        return true
                    }
                    return false
                }
            })
            if (vpnGateConnectionList != null && vpnGateConnectionList!!.filter != null) {
                menu.findItem(R.id.action_filter).setIcon(R.drawable.ic_filter_active_white)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Got exception when handle search view", e)
        }
        return super.onCreateOptionsMenu(menu)
    }

    private fun postVPNGateAPI() {
        val vpnGateConnectionList = connectionListViewModel!!.vpnGateConnectionList.value
        isLoading = false
        binding.frameContent.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            if (vpnGateConnectionList != null && "" != sortProperty) {
                vpnGateConnectionList.sort(sortProperty, sortType, true)
            }
            if (dataUtil!!.isAcceptedPrivacyPolicy) {
                withContext(Dispatchers.Main) {
                    displayHome()
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (isLoading) {
            Toast.makeText(
                this,
                resources.getText(R.string.feature_not_available),
                Toast.LENGTH_LONG
            ).show()
            return true
        }
        val itemId = item.itemId
        if (itemId == R.id.action_sort) {
            val sortBottomSheetDialog = SortBottomSheetDialog.newInstance(
                sortProperty, sortType
            )
            sortBottomSheetDialog.setOnApplyClickListener(object :
                SortBottomSheetDialog.OnApplyClickListener {
                override fun onApplyClick(sortProperty: String?, sortType: Int) {
                    if (dataUtil!!.hasAds()) {
                        Toast.makeText(
                            applicationContext,
                            getText(R.string.feature_available_in_pro),
                            Toast.LENGTH_LONG
                        ).show()
                        return
                    }
                    this@MainActivity.sortProperty = sortProperty
                    this@MainActivity.sortType = sortType
                    dataUtil!!.setStringSetting(SORT_PROPERTY_KEY, this@MainActivity.sortProperty)
                    dataUtil!!.setIntSetting(SORT_TYPE_KEY, this@MainActivity.sortType)
                    val currentFragment = supportFragmentManager.findFragmentByTag(
                        HomeFragment::class.java.name
                    ) as HomeFragment?
                    if (currentFragment != null) {
                        val params = Bundle()
                        params.putString("property", this@MainActivity.sortProperty)
                        params.putString(
                            "type",
                            if (this@MainActivity.sortType == VPNGateConnectionList.ORDER.ASC) "ASC" else "DESC"
                        )
                        FirebaseAnalytics.getInstance(applicationContext).logEvent("Sort", params)
                        currentFragment.sort(
                            this@MainActivity.sortProperty,
                            this@MainActivity.sortType
                        )
                    }
                }

            })
            if (!isFinishing && !isDestroyed) {
                sortBottomSheetDialog.show(supportFragmentManager, SortBottomSheetDialog.TAG)
            } else if (!isFinishing) {
                sortBottomSheetDialog.show(supportFragmentManager, SortBottomSheetDialog.TAG)
            }
            return true
        }

        if (itemId == R.id.action_filter && vpnGateConnectionList != null) {
            val filterBottomSheetDialog = newInstance(
                vpnGateConnectionList!!.filter
            )
            filterBottomSheetDialog.onButtonClickListener =
                object : OnButtonClickListener {
                    override fun onButtonClick(filter: VPNGateConnectionList.Filter?) {
                        hasActiveFilter = filter != null
                        val homeFragment = supportFragmentManager.findFragmentByTag(
                            HomeFragment::class.java.name
                        ) as HomeFragment?
                        if (homeFragment != null && vpnGateConnectionList != null) {
                            val params = Bundle()
                            params.putString("filterObj", Gson().toJson(filter))
                            FirebaseAnalytics.getInstance(applicationContext)
                                .logEvent("Filter", params)
                            vpnGateConnectionList!!.filter = filter
                            homeFragment.advanceFilter(filter)
                        }
                    }
                }
            if (!isFinishing && !isDestroyed) {
                filterBottomSheetDialog.show(supportFragmentManager, FilterBottomSheetDialog.TAG)
            } else if (!isFinishing) {
                filterBottomSheetDialog.show(supportFragmentManager, FilterBottomSheetDialog.TAG)
            }
        }

        return super.onOptionsItemSelected(item)
    }

    private fun displayHome() {
        isLoading = false
        binding.incLoading.lnLoading.visibility = View.GONE
        if (vpnGateConnectionList != null && (currentUrl.isNullOrEmpty() || currentUrl == "home")) {
            replaceFragment("home")
        }
    }

    @SuppressLint("NonConstantResourceId")
    private fun stopRequest() {
        try {
            binding.incError.lnError.visibility = View.GONE
            binding.incLoading.lnLoading.visibility = View.GONE
            binding.incNoNetwork.lnNoNetwork.visibility = View.GONE
        } catch (e: Exception) {
            Log.e(TAG, "Got exception when handle stopRequest", e)
        }
    }

    fun replaceFragmentForSettings(url: String) {
        replaceFragment(url)
    }

    private fun replaceFragment(url: String?) {
        try {
            Log.d(TAG, "replaceFragment: $url")
            if (url != null && (url != currentUrl || url == "home")) {
                toggleAction(url == "home" && vpnGateConnectionList != null)
                if (url != "home") {
                    binding.incLoading.lnLoading.visibility = View.GONE
                    binding.incNoNetwork.lnNoNetwork.visibility = View.GONE
                    binding.incError.lnError.visibility = View.GONE
                }
                currentUrl = url
                currentScreen = url
                var fragment: Fragment? = null
                var tag: String? = ""
                var title = resources.getString(R.string.app_name)
                when (url) {
                    "privacy-policy" -> {
                        tag = PrivacyPolicyFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: PrivacyPolicyFragment()
                        title = getString(R.string.privacy_policy_title)
                    }

                    "home" -> {
                        tag = HomeFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: HomeFragment()
                    }

                    "status" -> {
                        tag = StatusFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: StatusFragment()
                        title = resources.getString(R.string.status)
                    }

                    "setting" -> {
                        tag = SettingFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: SettingFragment()
                        title = resources.getString(R.string.setting)
                    }

                    "help" -> {
                        tag = HelpFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: HelpFragment()
                        title = resources.getString(R.string.help)
                    }

                    "about" -> {
                        tag = AboutFragment::class.java.name
                        fragment = supportFragmentManager.findFragmentByTag(
                            tag
                        ) ?: AboutFragment()
                        title = resources.getString(R.string.about)
                        selectedFreeTab = FreeTab.SETTINGS
                    }

                    else -> {}
                }
                if (fragment != null) {
                    binding.frameContent.visibility = View.VISIBLE
                    setTitleActionbar(title)
                    val transaction = supportFragmentManager.beginTransaction()
                    if (!fragment.isAdded) {
                        transaction.add(binding.frameContent.id, fragment, tag)
                    }
                    if (currentFragmentTag != null && currentFragmentTag != tag) {
                        supportFragmentManager.findFragmentByTag(currentFragmentTag)?.let {
                            transaction.hide(it)
                        }
                    }
                    transaction.show(fragment)
                    transaction.commitNow()
                    currentFragmentTag = tag
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Got exception when handle replaceFragment", e)
        }
    }

    private fun startHome() {
        this.loadData()
        Log.d(TAG, "replaceFragment startHome")
        replaceFragment("home")
    }

    fun restartApp() {
        try {
            val i = checkNotNull(
                baseContext.packageManager
                    .getLaunchIntentForPackage(baseContext.packageName)
            )
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(i)
            this.finishAffinity()
        } catch (e: Exception) {
            Log.e(TAG, "Got exception when handle restartApp", e)
            this.startHome()
        }
    }

    private fun toggleAction(visible: Boolean) {
        if (mMenu != null) {
            mMenu!!.findItem(R.id.action_search).setVisible(visible)
            mMenu!!.findItem(R.id.action_sort).setVisible(visible)
            mMenu!!.findItem(R.id.action_filter).setVisible(visible)
        }
    }

    private fun addBackPressedHandler() {
        onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentScreen == "help" || currentScreen == "about") {
                    if (selectedFreeTab == FreeTab.SETTINGS) {
                        replaceFragment("setting")
                    } else {
                        selectedFreeTab = FreeTab.SERVER_LIST
                        disallowLoadHome = false
                        replaceFragment("home")
                        updateSearchBarVisibility()
                    }
                    return
                }
                if (selectedFreeTab != FreeTab.SERVER_LIST) {
                    selectedFreeTab = FreeTab.SERVER_LIST
                    disallowLoadHome = false
                    if (vpnGateConnectionList == null || vpnGateConnectionList!!.size() == 0) {
                        callDataServer()
                    }
                    replaceFragment("home")
                    updateSearchBarVisibility()
                    return
                }
                if (doubleBackToExitPressedOnce) {
                    this@MainActivity.finish()
                    return
                }
                doubleBackToExitPressedOnce = true
                Toast.makeText(
                    this@MainActivity,
                    resources.getString(R.string.press_back_again_to_exit),
                    Toast.LENGTH_SHORT
                ).show()
                Handler(mainLooper).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
            }
        })
    }

    private fun setTitleActionbar(title: String?) {
        currentTitle = title
        if (supportActionBar != null) {
            supportActionBar!!.title = title
        }
    }

    fun onError(error: String?) {
        val params = Bundle()
        params.putString("screen", "home")
        FirebaseAnalytics.getInstance(applicationContext).logEvent("Error", params)
        binding.frameContent.visibility = View.GONE
        binding.incLoading.lnLoading.visibility = View.GONE
        binding.incError.lnError.visibility = View.VISIBLE
        binding.incNoNetwork.lnNoNetwork.visibility = View.GONE
        Log.w(TAG, "Error on MainActivity.onError %s".format(error))
    }

    var vpnGateConnectionList: VPNGateConnectionList?
        get() = connectionListViewModel!!.vpnGateConnectionList.value
        set(inVpnGateConnectionList) {
            lifecycleScope.launch {
                connectionListViewModel!!.vpnGateConnectionList.value = inVpnGateConnectionList
                withContext(Dispatchers.Main) {
                    hasActiveFilter = inVpnGateConnectionList?.filter != null
                }
            }
        }

    companion object {
        const val TARGET_FRAGMENT: String = "TARGET_FRAGMENT"
        private const val TAG = "MainActivity"
        private const val SORT_PROPERTY_KEY = "SORT_PROPERTY_KEY"
        private const val SORT_TYPE_KEY = "SORT_TYPE_KEY"
    }
}
