package vn.unlimit.vpngate.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.App.Companion.instance
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.DetailActivity
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.customview.ThreadSafeNativeAdView
import vn.unlimit.vpngate.dialog.CopyBottomSheetDialog
import vn.unlimit.vpngate.dialog.CopyBottomSheetDialog.Companion.newInstance
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.ui.components.PingBadge
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.utils.DataUtil
import vn.unlimit.vpngate.viewmodels.ConnectionListViewModel

class HomeFragment : Fragment() {
    companion object {
        private const val TAG = "HOME_FREE"
        private const val AD_INTERVAL = 4
    }

    private var mContext: Context? = null
    private var connectionListViewModel: ConnectionListViewModel? = null
    private var dataUtil: DataUtil? = null
    private var isSearching = false
    private var mKeyword = ""
    private var mActivity: MainActivity? = null
    private var interstitialAd: InterstitialAd? = null
    private var isShowedAd = true
    private var adInitRunnable: Runnable? = null

    private var uiList by mutableStateOf<List<VPNGateConnection>>(emptyList())
    private var uiEmptyTextRes by mutableStateOf(R.string.no_server_available)
    private var uiEmptyTextArg by mutableStateOf<String?>(null)
    private var uiRefreshing by mutableStateOf(false)
    private var uiLoading by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        if (dataUtil!!.hasAds() && (interstitialAd == null || isShowedAd)) {
            val runnable = Runnable {
                if (!isAdded) return@Runnable
                val adRequest = AdRequest.Builder(getString(R.string.admob_full_screen_detail)).build()
                InterstitialAd.load(
                    adRequest,
                    object : com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback<InterstitialAd> {
                        override fun onAdLoaded(interstitialAd: InterstitialAd) {
                            this@HomeFragment.interstitialAd = interstitialAd
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            this@HomeFragment.interstitialAd = null
                            Log.e(TAG, loadAdError.toString())
                        }
                    })
                isShowedAd = false
            }
            adInitRunnable = runnable
            App.runWhenInitialized(runnable)
        }
    }

    private fun startDetailAct(vpnGateConnection: VPNGateConnection?) {
        try {
            val intent = Intent(context, DetailActivity::class.java)
            intent.putExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, vpnGateConnection)
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    private fun checkAndShowAd(vpnGateConnection: VPNGateConnection?): Boolean {
        if (dataUtil!!.hasAds() && App.isMobileAdsInitialized) {
            if (interstitialAd != null) {
                interstitialAd!!.adEventCallback = object : InterstitialAdEventCallback {
                    override fun onAdDismissedFullScreenContent() {
                        startDetailAct(vpnGateConnection)
                    }

                    override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                        startDetailAct(vpnGateConnection)
                    }
                }
                interstitialAd!!.show(requireActivity())
                isShowedAd = true
                return true
            }
        }
        return false
    }

    override fun onAttach(context: Context) {
        mContext = context
        super.onAttach(context)
    }

    override fun onDestroy() {
        super.onDestroy()
        adInitRunnable?.let { App.cancelPendingCallbacks(it) }
    }

    override fun onCreate(savedBundle: Bundle?) {
        super.onCreate(savedBundle)
        try {
            dataUtil = instance!!.dataUtil
            connectionListViewModel = (this.activity as? MainActivity)?.connectionListViewModel
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mActivity = activity as MainActivity?
        val showNativeAd = dataUtil?.hasAds() == true &&
            FirebaseRemoteConfig.getInstance().getBoolean(getString(R.string.cfg_show_native_ad))
        val adUnitId = getString(R.string.admob_native_unit_id)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    HomeScreenContent(
                        items = uiList,
                        refreshing = uiRefreshing,
                        showLoading = uiLoading && uiList.isEmpty(),
                        emptyText = uiEmptyTextArg ?: stringResource(uiEmptyTextRes),
                        showNativeAd = showNativeAd,
                        adUnitId = adUnitId,
                        onRefresh = {
                            isSearching = false
                            mKeyword = ""
                            uiRefreshing = true
                            connectionListViewModel?.getAPIData()
                        },
                        onItemClick = { item -> onItemClicked(item) },
                        onItemLongClick = { item -> onItemLongClicked(item) }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (connectionListViewModel == null) {
            connectionListViewModel = (activity as? MainActivity)?.connectionListViewModel
        }
        val viewModel = connectionListViewModel ?: return
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading: Boolean? ->
            uiLoading = isLoading == true
            uiRefreshing = isLoading == true
            if (isLoading == false && viewModel.vpnGateConnectionList.value != null) {
                onAPISuccess(viewModel.vpnGateConnectionList.value)
            }
        }
        viewModel.isError.observe(viewLifecycleOwner) { isError: Boolean ->
            if (isError) onError("")
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb(if (isSearching) mKeyword else null)
            withContext(Dispatchers.Main) { displayList(list) }
        }
    }

    private fun loadListFromDb(keyword: String? = null): VPNGateConnectionList {
        val list = VPNGateConnectionList()
        list.filter = mActivity?.vpnGateConnectionList?.filter
        list.mKeyword = keyword
        if ("" != mActivity!!.sortProperty) {
            list.sort(mActivity!!.sortProperty, mActivity!!.sortType)
        } else {
            list.advancedFilter()
        }
        return list
    }

    private fun toUiList(list: VPNGateConnectionList?): List<VPNGateConnection> {
        if (list == null) return emptyList()
        val out = ArrayList<VPNGateConnection>(list.size())
        for (i in 0 until list.size()) {
            out.add(list.get(i))
        }
        return out
    }

    private fun displayList(
        list: VPNGateConnectionList?,
        emptyTextRes: Int = R.string.no_server_available
    ) {
        uiEmptyTextRes = emptyTextRes
        uiEmptyTextArg = null
        uiList = toUiList(list)
    }

    fun advanceFilter(filter: VPNGateConnectionList.Filter?) {
        mActivity!!.vpnGateConnectionList?.filter = filter
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb(if (isSearching && "" != mKeyword) mKeyword else null)
            withContext(Dispatchers.Main) { displayList(list, R.string.empty_filter_result) }
        }
    }

    fun filter(keyword: String) {
        mKeyword = keyword
        isSearching = "" != keyword
        lifecycleScope.launch(Dispatchers.IO) {
            val filterResult = loadListFromDb(if ("" != keyword) keyword else null)
            withContext(Dispatchers.Main) {
                if (filterResult.size() == 0) {
                    uiEmptyTextRes = R.string.empty_search_result
                    uiEmptyTextArg = getString(R.string.empty_search_result, keyword)
                    uiList = emptyList()
                } else {
                    displayList(filterResult)
                }
            }
        }
    }

    fun sort(property: String?, type: Int) {
        try {
            lifecycleScope.launch(Dispatchers.IO) {
                val list = loadListFromDb(if (isSearching && "" != mKeyword) mKeyword else null)
                withContext(Dispatchers.Main) { displayList(list) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    fun closeSearch() {
        isSearching = false
        mKeyword = ""
        mActivity!!.vpnGateConnectionList?.mKeyword = null
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb()
            withContext(Dispatchers.Main) { displayList(list) }
        }
    }

    private fun onItemClicked(o: VPNGateConnection) {
        val params = Bundle()
        params.putString("ip", o.ip)
        params.putString("hostname", o.calculateHostName)
        params.putString("country", o.countryLong)
        FirebaseAnalytics.getInstance(mContext!!).logEvent("Select_Server", params)
        if (!checkAndShowAd(o)) startDetailAct(o)
    }

    private fun onItemLongClicked(o: VPNGateConnection) {
        try {
            val params = Bundle()
            params.putString("ip", o.ip)
            params.putString("hostname", o.calculateHostName)
            params.putString("country", o.countryLong)
            FirebaseAnalytics.getInstance(mContext!!).logEvent("Long_Click_Server", params)
            val dialog = newInstance(o)
            if (!mActivity!!.isFinishing && !mActivity!!.isDestroyed) {
                dialog.show(parentFragmentManager, CopyBottomSheetDialog::class.java.name)
            } else if (!mActivity!!.isFinishing) {
                dialog.show(parentFragmentManager, CopyBottomSheetDialog::class.java.name)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    fun onRefresh() {
        isSearching = false
        mKeyword = ""
        uiRefreshing = true
        connectionListViewModel?.getAPIData()
    }

    private fun onAPISuccess(o: Any?) {
        if (o == null) {
            uiRefreshing = false
            return
        }
        isSearching = false
        mKeyword = ""
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb()
            withContext(Dispatchers.Main) {
                mActivity!!.vpnGateConnectionList = list
                displayList(list)
                uiRefreshing = false
            }
        }
    }

    fun onError(error: String?) {
        try {
            uiRefreshing = false
            uiLoading = false
            val mainActivity = activity as MainActivity?
            mainActivity?.onError(error)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreenContent(
    items: List<VPNGateConnection>,
    refreshing: Boolean,
    showLoading: Boolean,
    emptyText: String,
    showNativeAd: Boolean,
    adUnitId: String,
    onRefresh: () -> Unit,
    onItemClick: (VPNGateConnection) -> Unit,
    onItemLongClick: (VPNGateConnection) -> Unit,
) {
    val listState = rememberLazyListState()
    val showToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            when {
                showLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(items, key = { _, item -> "${item.ip}-${item.calculateHostName}-${item.countryShort}" }) { index, item ->
                            ServerRow(
                                item = item,
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) }
                            )
                            val shouldShowAd = showNativeAd && adUnitId.isNotEmpty() && (index + 1) % 3 == 0
                            if (shouldShowAd) {
                                Spacer(Modifier.height(8.dp))
                                NativeAdItem(adUnitId = adUnitId)
                            }
                        }
                    }
                }
            }

            if (showToTop && items.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text("↑", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServerRow(
    item: VPNGateConnection,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dataUtil = (context.applicationContext as App).dataUtil
    val includeUdp = dataUtil?.getBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, true) ?: true

    val isAmoledDark = MaterialTheme.colorScheme.background == MaterialTheme.colorScheme.surface
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAmoledDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
        ),
        border = if (isAmoledDark) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isAmoledDark) 0.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            AndroidView(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp)),
                factory = { ctx ->
                    ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                },
                update = { imageView ->
                    val baseUrl = (imageView.context.applicationContext as App).dataUtil?.baseUrl.orEmpty()
                    Glide.with(imageView)
                        .load(baseUrl + "/images/flags/" + item.countryShort + ".png")
                        .placeholder(R.color.colorOverlay)
                        .error(R.color.colorOverlay)
                        .into(imageView)
                }
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.countryLong.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    PingBadge(pingMs = item.ping)
                }
                Text(
                    text = item.ip.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.calculateHostName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallStat(stringResource(R.string.speed), item.calculateSpeed)
                    SmallStat(stringResource(R.string.session), item.numVpnSessionAsString)
                    SmallStat(stringResource(R.string.uptime), item.getCalculateUpTime(context))
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fun portSuffix(port: Int, hideDefault443: Boolean = false): String {
                        return if (hideDefault443 && port == 443) "" else ":$port"
                    }

                    val showOvpnTcp = includeUdp && item.tcpPort > 0
                    val showOvpnUdp = includeUdp && item.udpPort > 0
                    if (showOvpnTcp && showOvpnUdp && item.tcpPort == item.udpPort) {
                        ProtocolPill("OVPN${portSuffix(item.tcpPort)}")
                    } else {
                        if (showOvpnTcp) ProtocolPill("OVPN TCP${portSuffix(item.tcpPort)}")
                        if (showOvpnUdp) ProtocolPill("OVPN UDP${portSuffix(item.udpPort)}")
                    }

                    val showSeTcp = item.seTcpPort > 0
                    val showSeUdp = includeUdp && item.seUdpPort > 0
                    if (showSeTcp && showSeUdp && item.seTcpPort == item.seUdpPort) {
                        ProtocolPill("SE${portSuffix(item.seTcpPort, hideDefault443 = true)}")
                    } else {
                        if (showSeTcp) ProtocolPill("SE TCP${portSuffix(item.seTcpPort, hideDefault443 = true)}")
                        if (showSeUdp) ProtocolPill("SE UDP${portSuffix(item.seUdpPort, hideDefault443 = true)}")
                    }

                    if (item.isSSTPSupport()) {
                        val sstpPort = item.tcpPort
                        ProtocolPill(if (sstpPort > 0 && sstpPort != 443) "SSTP:$sstpPort" else "SSTP")
                    }
                    if (item.isL2TPSupport()) ProtocolPill("L2TP")
                }
            }
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ProtocolPill(text: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun NativeAdItem(adUnitId: String) {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
            val view = LayoutInflater.from(context).inflate(R.layout.item_native_ad, android.widget.FrameLayout(context), false)
            val adViewHolder = NativeAdViews(view)
            loadNativeAdForCompose(adUnitId, adViewHolder)
            view
        }
    )
}

private class NativeAdViews(itemView: View) {
    val nativeAdWrapper: ThreadSafeNativeAdView = itemView.findViewById(R.id.native_ad_view)
    val adMedia: com.google.android.libraries.ads.mobile.sdk.nativead.MediaView = itemView.findViewById(R.id.ad_media)
    val adHeadline: TextView = itemView.findViewById(R.id.ad_headline)
    val adBody: TextView = itemView.findViewById(R.id.ad_body)
    val adCallToAction: Button = itemView.findViewById(R.id.ad_call_to_action)
    val adAppIcon: ImageView = itemView.findViewById(R.id.ad_app_icon)
    val adPrice: TextView = itemView.findViewById(R.id.ad_price)
    val adStars: RatingBar = itemView.findViewById(R.id.ad_stars)
    val adStore: TextView = itemView.findViewById(R.id.ad_store)
    val adAdvertiser: TextView = itemView.findViewById(R.id.ad_advertiser)
    val adLoadingContainer: com.facebook.shimmer.ShimmerFrameLayout = itemView.findViewById(R.id.ad_loading_container)
}

private fun loadNativeAdForCompose(adUnitId: String, adViewHolder: NativeAdViews) {
    App.runWhenInitialized {
        val adRequest = NativeAdRequest.Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE)).build()
        NativeAdLoader.load(adRequest, object : NativeAdLoaderCallback {
            override fun onNativeAdLoaded(nativeAd: NativeAd) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    populateNativeAdView(nativeAd, adViewHolder)
                }
            }
            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.e("HomeFragment", "Native ad failed to load: ${adError.message}")
            }
        })
    }
}

private fun populateNativeAdView(nativeAd: NativeAd, adViewHolder: NativeAdViews) {
    adViewHolder.adLoadingContainer.visibility = View.GONE
    adViewHolder.nativeAdWrapper.visibility = View.VISIBLE
    val adWrapper = adViewHolder.nativeAdWrapper
    adWrapper.setHeadlineView(adViewHolder.adHeadline)
    adWrapper.setBodyView(adViewHolder.adBody)
    adWrapper.setCallToActionView(adViewHolder.adCallToAction)
    adWrapper.setIconView(adViewHolder.adAppIcon)
    adWrapper.setPriceView(adViewHolder.adPrice)
    adWrapper.setStarRatingView(adViewHolder.adStars)
    adWrapper.setStoreView(adViewHolder.adStore)
    adWrapper.setAdvertiserView(adViewHolder.adAdvertiser)
    adViewHolder.adHeadline.text = nativeAd.headline
    adViewHolder.adHeadline.visibility = if (nativeAd.headline != null) View.VISIBLE else View.GONE
    if (nativeAd.mediaContent != null) {
        adViewHolder.adMedia.mediaContent = nativeAd.mediaContent
        adViewHolder.adMedia.visibility = View.VISIBLE
    } else {
        adViewHolder.adMedia.visibility = View.GONE
    }
    adViewHolder.adBody.text = nativeAd.body
    adViewHolder.adBody.visibility = if (nativeAd.body != null) View.VISIBLE else View.GONE
    adViewHolder.adCallToAction.text = nativeAd.callToAction
    adViewHolder.adCallToAction.visibility = if (nativeAd.callToAction != null) View.VISIBLE else View.GONE
    if (nativeAd.icon != null) {
        adViewHolder.adAppIcon.setImageDrawable(nativeAd.icon!!.drawable)
        adViewHolder.adAppIcon.visibility = View.VISIBLE
    } else {
        adViewHolder.adAppIcon.visibility = View.GONE
    }
    adViewHolder.adPrice.text = nativeAd.price
    adViewHolder.adPrice.visibility = if (nativeAd.price != null) View.VISIBLE else View.GONE
    if (nativeAd.starRating != null) {
        adViewHolder.adStars.rating = nativeAd.starRating!!.toFloat()
        adViewHolder.adStars.visibility = View.VISIBLE
    } else {
        adViewHolder.adStars.visibility = View.GONE
    }
    adViewHolder.adStore.text = nativeAd.store
    adViewHolder.adStore.visibility = if (nativeAd.store != null) View.VISIBLE else View.GONE
    adViewHolder.adAdvertiser.text = nativeAd.advertiser
    adViewHolder.adAdvertiser.visibility = if (nativeAd.advertiser != null) View.VISIBLE else View.GONE
    adWrapper.registerNativeAd(nativeAd, adViewHolder.adMedia)
}
