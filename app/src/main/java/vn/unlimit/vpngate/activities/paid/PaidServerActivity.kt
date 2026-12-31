package vn.unlimit.vpngate.activities.paid

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.google.common.base.Strings
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.databinding.ActivityPaidServerBinding
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.ui.components.ContextSwitchPill
import vn.unlimit.vpngate.ui.components.HubTopAppBar
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.utils.InsetUtils
import vn.unlimit.vpngate.utils.NotificationUtil
import vn.unlimit.vpngate.utils.PaidServerUtil
import vn.unlimit.vpngate.viewmodels.DeviceViewModel
import vn.unlimit.vpngate.viewmodels.UserViewModel

class PaidServerActivity : AppCompatActivity() {

    private var isFromLogin = false
    var userViewModel: UserViewModel? = null
    private var deviceViewModel: DeviceViewModel? = null
    private var doubleBackToExitPressedOnce = false
    private var isPaused = false
    private lateinit var binding: ActivityPaidServerBinding
    private var lastSystemBarInsets: Insets = Insets.NONE
    private var selectedPaidTabId by mutableIntStateOf(R.id.navigation_home)
    private var currentPaidDestinationId by mutableIntStateOf(R.id.navigation_home)
    private lateinit var navController: NavController

    companion object {
        const val TAG = "PaidServerActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        bindViewModel()
        super.onCreate(savedInstanceState)
        binding = ActivityPaidServerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostContainer: View = findViewById(R.id.nav_host_fragment)
        val initialNavHostLeft = navHostContainer.paddingLeft
        val initialNavHostRight = navHostContainer.paddingRight
        val initialNavHostBottom = navHostContainer.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            window.decorView.setBackgroundColor(resources.getColor(R.color.colorPaidServer, theme))
            val insets = InsetUtils.getSystemBarsInsets(windowInsets)
            lastSystemBarInsets = insets
            val isNight = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
            val topBarColor = if (isNight) Color.parseColor("#0F5A3A") else Color.parseColor("#0B8A5C")
            binding.composeTopBar.setBackgroundColor(topBarColor)
            binding.composeTopBar.updatePadding(
                left = insets.left,
                top = insets.top,
                right = insets.right,
            )
            binding.composeBottomNav.updatePadding(
                left = insets.left,
                right = insets.right,
                bottom = insets.bottom,
            )
            navHostContainer.updatePadding(
                left = initialNavHostLeft + insets.left,
                right = initialNavHostRight + insets.right,
                bottom = initialNavHostBottom
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.root)

        val paidServerUtil = (application as App).paidServerUtil
        paidServerUtil?.setStartupScreen(PaidServerUtil.StartUpScreen.PAID_SERVER)

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
        navController.addOnDestinationChangedListener { _, destination, _ ->
            currentPaidDestinationId = destination.id
            selectedPaidTabId = when (destination.id) {
                R.id.navigation_server_list -> R.id.navigation_server_list
                R.id.navigation_personal,
                R.id.navigation_profile,
                R.id.navigation_change_pass,
                R.id.navigation_notification_setting -> R.id.navigation_personal
                R.id.navigation_home,
                R.id.navigation_buy_data,
                R.id.navigation_purchase_history -> R.id.navigation_home
                else -> selectedPaidTabId
            }
            binding.root.post { updateLegacyHeadersForDestination(destination.id) }
        }

        setupComposeShell()
        supportActionBar?.hide()

        onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackPress()
            }
        })
    }

    private fun setupComposeShell() {
        binding.composeTopBar.setContent {
            HubTheme(context = HubUiContext.PAID) {
                val composeManagedSubPages = setOf(
                    R.id.navigation_profile,
                    R.id.navigation_change_pass,
                    R.id.navigation_notification_setting,
                    R.id.navigation_purchase_history
                )
                val isSubPage = currentPaidDestinationId !in setOf(R.id.navigation_home, R.id.navigation_server_list, R.id.navigation_personal)
                val isComposeManagedSubPage = currentPaidDestinationId in composeManagedSubPages
                val titleRes = when (currentPaidDestinationId) {
                    R.id.navigation_server_list -> R.string.title_servers
                    R.id.navigation_personal -> R.string.title_personal
                    R.id.navigation_profile -> R.string.personal_profile
                    R.id.navigation_change_pass -> R.string.personal_change_password
                    R.id.navigation_notification_setting -> R.string.personal_notification_setting
                    R.id.navigation_purchase_history -> R.string.title_purchase_history
                    R.id.navigation_buy_data -> if (isComposeManagedSubPage) R.string.title_buy_data else R.string.title_home
                    else -> R.string.title_home
                }
                HubTopAppBar(
                    title = stringResource(titleRes),
                    context = HubUiContext.PAID,
                    navigationIcon = {
                        if (isComposeManagedSubPage) {
                            androidx.compose.material3.IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        }
                    },
                    actions = {
                        if (selectedPaidTabId == R.id.navigation_home) {
                            androidx.compose.material3.IconButton(onClick = { userViewModel?.logout(this@PaidServerActivity) }) {
                                Icon(Icons.Filled.ExitToApp, contentDescription = null)
                            }
                        }
                        if (!isSubPage) {
                            ContextSwitchPill(
                                label = stringResource(R.string.title_free_server),
                                onClick = { switchToFreeServer() }
                            )
                        }
                    }
                )
            }
        }
        binding.composeBottomNav.setContent {
            HubTheme(context = HubUiContext.PAID) {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedPaidTabId == R.id.navigation_home,
                            onClick = { navigateToTab(R.id.navigation_home) },
                            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.title_home)) }
                        )
                        NavigationBarItem(
                            selected = selectedPaidTabId == R.id.navigation_server_list,
                            onClick = { navigateToTab(R.id.navigation_server_list) },
                            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                            label = { Text(stringResource(R.string.title_servers)) }
                        )
                        NavigationBarItem(
                            selected = selectedPaidTabId == R.id.navigation_personal,
                            onClick = { navigateToTab(R.id.navigation_personal) },
                            icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            label = { Text(stringResource(R.string.title_personal)) }
                        )
                    }
                }
            }
        }
    }

    private fun navigateToTab(destinationId: Int) {
        if (navController.currentDestination?.id == destinationId) return
        val options = androidx.navigation.navOptions {
            popUpTo(R.id.navigation_home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        navController.navigate(destinationId, null, options)
    }

    private fun switchToFreeServer() {
        val paidServerUtil = (application as App).paidServerUtil
        paidServerUtil?.setStartupScreen(PaidServerUtil.StartUpScreen.FREE_SERVER)
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }

    private fun bindViewModel() {
        userViewModel = ViewModelProvider(this)[UserViewModel::class.java]
        deviceViewModel = ViewModelProvider(this)[DeviceViewModel::class.java]
        userViewModel!!.isLoggedIn.observe(this) { isLoggedIn ->
            if (!isLoggedIn!!) {
                // Go to login screen if user login status is changed
                val intentLogin = Intent(this@PaidServerActivity, LoginActivity::class.java)
                startActivity(intentLogin)
                finish()
            }
        }
        isFromLogin = intent.getBooleanExtra(BaseProvider.FROM_LOGIN, false)
        if (!isFromLogin) {
            userViewModel!!.fetchUser(true, this, true)
        } else {
            NotificationUtil(this).requestPermission()
        }
        if (isFromLogin || deviceViewModel?.deviceInfo?.value == null || Strings.isNullOrEmpty(
                deviceViewModel?.deviceInfo?.value?._id
            )
        ) {
            deviceViewModel!!.addDevice()
        }
    }

    override fun onPause() {
        super.onPause()
        isPaused = true
    }

    override fun onResume() {
        super.onResume()
        if (!isFromLogin && isPaused) {
            userViewModel!!.fetchUser(true, this)
        }
        isPaused = false
    }

    fun handleBackPress() {
        val navController = findNavControllerCompat()
        if (navController.currentDestination?.id == R.id.navigation_home) {
            if (doubleBackToExitPressedOnce) {
                finish()
                return
            }
            doubleBackToExitPressedOnce = true
            Toast.makeText(
                this,
                resources.getString(R.string.press_back_again_to_exit),
                Toast.LENGTH_SHORT
            ).show()
            Handler(mainLooper).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
        } else {
            navController.popBackStack()
        }
    }

    private fun findNavControllerCompat(): NavController {
        return if (::navController.isInitialized) navController else
            (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment).navController
    }

    private fun updateLegacyHeadersForDestination(destinationId: Int) {
        val isMainTab = destinationId == R.id.navigation_home ||
            destinationId == R.id.navigation_server_list ||
            destinationId == R.id.navigation_personal
        val currentFragmentView = (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment)
            ?.childFragmentManager
            ?.primaryNavigationFragment
            ?.view ?: run {
                binding.root.postDelayed({ updateLegacyHeadersForDestination(destinationId) }, 50)
                return
            }

        val homeHeaderBackground = currentFragmentView.findViewById<View?>(R.id.header_background)
        val homeTitle = currentFragmentView.findViewById<View?>(R.id.text_home)
        val homeLogout = currentFragmentView.findViewById<View?>(R.id.iv_logout)
        val navBar = currentFragmentView.findViewById<View?>(R.id.nav_bar)
        val navDetail = currentFragmentView.findViewById<View?>(R.id.nav_detail)

        if (isMainTab) {
            homeHeaderBackground?.visibility = View.GONE
            homeTitle?.visibility = View.GONE
            homeLogout?.visibility = View.GONE
            navBar?.visibility = View.GONE
            navDetail?.visibility = View.GONE
        } else {
            // Subpages keep their own headers/back actions during interop.
            if (homeHeaderBackground != null) homeHeaderBackground.visibility = View.VISIBLE
            if (homeTitle != null) homeTitle.visibility = View.VISIBLE
            if (homeLogout != null) homeLogout.visibility = View.VISIBLE
            if (navBar != null) navBar.visibility = View.VISIBLE
            if (navDetail != null) navDetail.visibility = View.VISIBLE
            applyInsetsToCurrentFragment(lastSystemBarInsets)
        }
    }

    private fun applyInsetsToCurrentFragment(insets: Insets) {
        val currentFragmentView = (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment)
            ?.childFragmentManager
            ?.primaryNavigationFragment
            ?.view ?: return

        val navDetail = currentFragmentView.findViewById<View?>(R.id.nav_detail)
        val navBar = currentFragmentView.findViewById<View?>(R.id.nav_bar)
        val homeHeaderBackground = currentFragmentView.findViewById<View?>(R.id.header_background)

        when {
            navDetail != null -> applyHeaderInsets(navDetail, insets)
            navBar != null -> applyHeaderInsets(navBar, insets)
            homeHeaderBackground != null -> applyHomeHeaderInsets(currentFragmentView, homeHeaderBackground, insets)
        }
    }

    private fun applyHeaderInsets(header: View, insets: Insets) {
        val initialState = (header.tag as? HeaderInsetsState) ?: HeaderInsetsState(
            height = header.layoutParams.height,
            paddingLeft = header.paddingLeft,
            paddingTop = header.paddingTop,
            paddingRight = header.paddingRight,
            paddingBottom = header.paddingBottom
        ).also { header.tag = it }

        header.updateLayoutParams<ViewGroup.LayoutParams> {
            height = if (initialState.height > 0) {
                initialState.height + insets.top
            } else {
                initialState.height
            }
        }
        header.updatePadding(
            left = initialState.paddingLeft + insets.left,
            top = initialState.paddingTop + insets.top,
            right = initialState.paddingRight + insets.right,
            bottom = initialState.paddingBottom
        )
    }

    private fun applyHomeHeaderInsets(root: View, headerBackground: View, insets: Insets) {
        val headerState = (headerBackground.tag as? HomeHeaderState) ?: HomeHeaderState(
            height = headerBackground.layoutParams.height,
            titleTopMargin = (root.findViewById<View>(R.id.text_home).layoutParams as ViewGroup.MarginLayoutParams).topMargin,
            titleLeftMargin = (root.findViewById<View>(R.id.text_home).layoutParams as ViewGroup.MarginLayoutParams).leftMargin,
            titleRightMargin = (root.findViewById<View>(R.id.text_home).layoutParams as ViewGroup.MarginLayoutParams).rightMargin,
            logoutTopMargin = (root.findViewById<View>(R.id.iv_logout).layoutParams as ViewGroup.MarginLayoutParams).topMargin,
            logoutRightMargin = (root.findViewById<View>(R.id.iv_logout).layoutParams as ViewGroup.MarginLayoutParams).rightMargin
        ).also { headerBackground.tag = it }

        val titleView = root.findViewById<View>(R.id.text_home)
        val logoutView = root.findViewById<View>(R.id.iv_logout)

        headerBackground.updateLayoutParams<ViewGroup.LayoutParams> {
            height = headerState.height + insets.top
        }
        titleView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = headerState.titleTopMargin + insets.top
            leftMargin = headerState.titleLeftMargin + insets.left
            rightMargin = headerState.titleRightMargin + insets.right
        }
        logoutView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = headerState.logoutTopMargin + insets.top
            rightMargin = headerState.logoutRightMargin + insets.right
        }
    }

    private data class HeaderInsetsState(
        val height: Int,
        val paddingLeft: Int,
        val paddingTop: Int,
        val paddingRight: Int,
        val paddingBottom: Int,
    )

    private data class HomeHeaderState(
        val height: Int,
        val titleTopMargin: Int,
        val titleLeftMargin: Int,
        val titleRightMargin: Int,
        val logoutTopMargin: Int,
        val logoutRightMargin: Int,
    )
}
