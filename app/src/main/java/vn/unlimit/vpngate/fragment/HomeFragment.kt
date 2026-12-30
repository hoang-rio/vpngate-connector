package vn.unlimit.vpngate.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout.OnRefreshListener
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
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
import vn.unlimit.vpngate.adapter.OnItemClickListener
import vn.unlimit.vpngate.adapter.OnItemLongClickListener
import vn.unlimit.vpngate.adapter.OnScrollListener
import vn.unlimit.vpngate.adapter.VPNGateListAdapter
import vn.unlimit.vpngate.databinding.FragmentHomeBinding
import vn.unlimit.vpngate.dialog.CopyBottomSheetDialog
import vn.unlimit.vpngate.dialog.CopyBottomSheetDialog.Companion.newInstance
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.utils.DataUtil
import vn.unlimit.vpngate.viewmodels.ConnectionListViewModel

/**
 * Created by hoangnd on 1/30/2018.
 */
class HomeFragment : Fragment(), OnRefreshListener, View.OnClickListener, OnItemClickListener,
    OnItemLongClickListener, OnScrollListener {
    companion object {
        private const val TAG = "HOME_FREE"
    }

    private var mContext: Context? = null
    private var vpnGateListAdapter: VPNGateListAdapter? = null
    private var connectionListViewModel: ConnectionListViewModel? = null
    private var dataUtil: DataUtil? = null
    private var isSearching = false
    private var mKeyword = ""
    private var mActivity: MainActivity? = null
    private var interstitialAd: InterstitialAd? = null

    //Flag ads is showed need request new ad
    private var isShowedAd = true
    private lateinit var binding: FragmentHomeBinding
    private var adInitRunnable: Runnable? = null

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
                        // Called when fullscreen content failed to show.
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
            vpnGateListAdapter = VPNGateListAdapter(mContext!!)
            val showNativeAd = dataUtil!!.hasAds() &&
                FirebaseRemoteConfig.getInstance().getBoolean(getString(R.string.cfg_show_native_ad))
            vpnGateListAdapter!!.setHasAds(showNativeAd)
            vpnGateListAdapter!!.setAdUnitId(getString(R.string.admob_native_unit_id))
            connectionListViewModel = (this.activity as? MainActivity)?.connectionListViewModel
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mActivity = activity as MainActivity?
        binding = FragmentHomeBinding.inflate(layoutInflater)
        binding.lnSwipeRefresh.setColorSchemeResources(R.color.colorAccent)
        binding.lnSwipeRefresh.setOnRefreshListener(this)
        binding.rcvConnection.setAdapter(vpnGateListAdapter)
        binding.rcvConnection.setLayoutManager(LinearLayoutManager(mContext))
        vpnGateListAdapter!!.setOnItemClickListener(this)
        vpnGateListAdapter!!.setOnItemLongClickListener(this)
        vpnGateListAdapter!!.setOnScrollListener(this)
        binding.btnToTop.setOnClickListener(this)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (connectionListViewModel == null) {
            connectionListViewModel = (activity as? MainActivity)?.connectionListViewModel
        }
        val viewModel = connectionListViewModel ?: return
        // Observe with viewLifecycleOwner so callbacks never touch a destroyed binding.
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading: Boolean? ->
            binding.lnSwipeRefresh.isRefreshing = isLoading == true
            if (isLoading == false && viewModel.vpnGateConnectionList.value != null) {
                onAPISuccess(viewModel.vpnGateConnectionList.value)
            }
        }
        viewModel.isError.observe(viewLifecycleOwner) { isError: Boolean ->
            if (isError) {
                onError("")
            }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb(if (isSearching) mKeyword else null)
            withContext(Dispatchers.Main) {
                displayList(list)
            }
        }
    }

    /**
     * Always build a fresh snapshot from the committed Room DB rows. The shared
     * ViewModel list can be concurrently filtered/sorted by other coroutines,
     * so rendering from it directly can produce a stale/empty list even when DB
     * has data.
     */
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

    private fun displayList(
        list: VPNGateConnectionList?,
        emptyTextRes: Int = R.string.no_server_available
    ) {
        val listSize = list?.size() ?: 0
        vpnGateListAdapter!!.initialize(list)
        if (listSize == 0) {
            binding.txtEmpty.setText(emptyTextRes)
            binding.txtEmpty.visibility = View.VISIBLE
            binding.rcvConnection.visibility = View.GONE
        } else {
            binding.txtEmpty.visibility = View.GONE
            binding.rcvConnection.visibility = View.VISIBLE
        }
    }

    fun advanceFilter(filter: VPNGateConnectionList.Filter?) {
        mActivity!!.vpnGateConnectionList?.filter = filter
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb(if (isSearching && "" != mKeyword) mKeyword else null)
            withContext(Dispatchers.Main) {
                displayList(list, R.string.empty_filter_result)
            }
        }
    }

    /**
     * Search by keyword
     *
     * @param keyword search keyword
     */
    fun filter(keyword: String) {
        mKeyword = keyword
        isSearching = "" != keyword
        lifecycleScope.launch(Dispatchers.IO) {
            val filterResult = loadListFromDb(if ("" != keyword) keyword else null)
            withContext(Dispatchers.Main) {
                if (filterResult.size() == 0) {
                    binding.txtEmpty.text = getString(R.string.empty_search_result, keyword)
                    binding.txtEmpty.visibility = View.VISIBLE
                    binding.rcvConnection.visibility = View.GONE
                    vpnGateListAdapter!!.initialize(filterResult)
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
                withContext(Dispatchers.Main) {
                    displayList(list)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }

    /**
     * Close search
     */
    fun closeSearch() {
        isSearching = false
        mKeyword = ""
        mActivity!!.vpnGateConnectionList?.mKeyword = null
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb()
            withContext(Dispatchers.Main) {
                displayList(list)
            }
        }
        binding.lnSwipeRefresh.isEnabled = true
        binding.lnSwipeRefresh.isRefreshing = false
    }

    override fun onClick(view: View) {
        if (view == binding.btnToTop) {
            binding.rcvConnection.smoothScrollToPosition(0)
        }
    }

    override fun onItemClick(o: Any?, position: Int) {
        val params = Bundle()
        params.putString("ip", (o as VPNGateConnection?)!!.ip)
        params.putString("hostname", o!!.calculateHostName)
        params.putString("country", o.countryLong)
        FirebaseAnalytics.getInstance(mContext!!).logEvent("Select_Server", params)
        if (!checkAndShowAd(o)) {
            startDetailAct(o)
        }
    }

    override fun onItemLongClick(o: Any?, position: Int) {
        try {
            val params = Bundle()
            params.putString("ip", (o as VPNGateConnection?)!!.ip)
            params.putString("hostname", o!!.calculateHostName)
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

    override fun onScrollUp() {
        binding.btnToTop.visibility = View.VISIBLE
    }

    override fun onScrollDown() {
        binding.btnToTop.visibility = View.GONE
    }

    override fun onRefresh() {
        isSearching = false
        mKeyword = ""
        binding.lnSwipeRefresh.isEnabled = true
        connectionListViewModel?.getAPIData()
    }

    private fun onAPISuccess(o: Any?) {
        if (o == null) {
            binding.lnSwipeRefresh.isRefreshing = false
            return
        }
        // A successful refresh supersedes any previous local search/filter text.
        isSearching = false
        mKeyword = ""
        lifecycleScope.launch(Dispatchers.IO) {
            val list = loadListFromDb()
            withContext(Dispatchers.Main) {
                mActivity!!.vpnGateConnectionList = list
                displayList(list)
                binding.lnSwipeRefresh.isRefreshing = false
            }
        }
    }

    fun onError(error: String?) {
        try {
            binding.lnSwipeRefresh.isRefreshing = false
            binding.lnSwipeRefresh.isEnabled = true
            val mainActivity = activity as MainActivity?
            mainActivity?.onError(error)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, e.message, e)
        }
    }
}
