package vn.unlimit.vpngate.fragment.paidserver

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import de.blinkt.openvpn.core.OpenVPNService
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.LoginActivity
import vn.unlimit.vpngate.activities.paid.PaidServerActivity
import vn.unlimit.vpngate.adapter.OnItemClickListener
import vn.unlimit.vpngate.adapter.SkuDetailsAdapter
import vn.unlimit.vpngate.databinding.FragmentBuyDataBinding
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.viewmodels.PurchaseViewModel
import vn.unlimit.vpngate.viewmodels.UserViewModel
import java.util.Collections

class BuyDataFragment : Fragment(), View.OnClickListener, OnItemClickListener {
    private lateinit var binding: FragmentBuyDataBinding
    private var listSkus: Array<String>? = null
    private var dataUtil = App.instance!!.dataUtil!!
    private var paidServerUtil = App.instance!!.paidServerUtil!!
    private var billingClient: BillingClient? = null
    private var skuDetailsAdapter: SkuDetailsAdapter? = null
    private var isBillingDisconnected = false
    private var isBillingReady = false
    private var userViewModel: UserViewModel? = null
    private var buyingProductDetails: ProductDetails? = null
    private var isClickedBuyData = false
    private var isAttached = false
    private var loadingDialog: LoadingDialog? = null
    private var paidServerActivity: PaidServerActivity? = null
    private var purchaseViewModel: PurchaseViewModel? = null
    private val purchasesUpdatedListener =
        PurchasesUpdatedListener { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                val params = Bundle()
                params.putString("username", paidServerUtil.getUserInfo()?.username)
                context?.let {
                    FirebaseAnalytics.getInstance(it)
                        .logEvent("Paid_Server_User_Cancel_Purchase", params)
                }
                Log.i(TAG, "User cancel purchase")
            } else {
                // Handle any other error codes.
                val params = Bundle()
                params.putString("username", paidServerUtil.getUserInfo()?.username)
                params.putString("errorCode", billingResult.responseCode.toString())
                context?.let {
                    FirebaseAnalytics.getInstance(it).logEvent("Paid_Server_Purchase_Error", params)
                }
                Log.e(
                    TAG,
                    "Error when process purchase with error code %s. Msg: %s".format(
                        billingResult.responseCode,
                        billingResult.debugMessage
                    )
                )
            }
        }

    companion object {
        const val TAG = "BuyDataFragment"
    }

    override fun onResume() {
        super.onResume()
        if (isBillingDisconnected) {
            initBilling()
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        isAttached = true
    }

    override fun onDetach() {
        super.onDetach()
        isAttached = false
        isBillingReady = false
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentBuyDataBinding.inflate(layoutInflater)
        binding.txtDataSize.text = OpenVPNService.humanReadableByteCount(
            paidServerUtil.getUserInfo()!!.dataSize!!, false, resources
        )
        binding.btnBack.setOnClickListener(this)
        binding.rcvSkuDetails.layoutManager = LinearLayoutManager(context)
        skuDetailsAdapter = SkuDetailsAdapter(context)
        skuDetailsAdapter!!.setOnItemClickListener(this)
        binding.rcvSkuDetails.adapter = skuDetailsAdapter
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isBillingReady = false
        billingClient = BillingClient.newBuilder(requireActivity())
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .build()
        initBilling()
        bindViewModel()
    }

    private fun bindViewModel() {
        paidServerActivity = activity as PaidServerActivity
        userViewModel = paidServerActivity!!.userViewModel
        userViewModel?.userInfo?.observe(viewLifecycleOwner) { userInfo ->
            run {
                if (isAttached) {
                    binding.txtDataSize.text = OpenVPNService.humanReadableByteCount(
                        userInfo!!.dataSize!!,
                        false,
                        resources
                    )
                }
            }
        }
        purchaseViewModel = ViewModelProvider(this)[PurchaseViewModel::class.java]
        purchaseViewModel?.isLoggedIn?.observe(viewLifecycleOwner) { isLoggedIn ->
            if (!isLoggedIn) {
                // Go to login screen if user login status is changed
                val intentLogin = Intent(paidServerActivity, LoginActivity::class.java)
                startActivity(intentLogin)
                paidServerActivity!!.finish()
            }
        }
        purchaseViewModel?.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            if (!isClickedBuyData) {
                return@observe
            }
            if (!isLoading) {
                isClickedBuyData = false
                loadingDialog!!.dismiss()
                if (userViewModel?.errorCode == null) {
                    // Create purchase complete
                    Log.i(
                        TAG,
                        "Purchase product %s complete".format(buyingProductDetails?.productId)
                    )
                    // Force fetch user to update data size
                    userViewModel?.fetchUser(forceFetch = true)
                    Toast.makeText(
                        context,
                        getString(R.string.purchase_successful, buyingProductDetails?.title),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    var errorMsg = R.string.invalid_purchase_request
                    if (userViewModel?.errorCode == 112) {
                        errorMsg = R.string.invalid_product_id
                    } else if (userViewModel?.errorCode == 111) {
                        errorMsg = R.string.duplicate_purchase_create_request
                    }
                    val params = Bundle()
                    params.putString(
                        "username",
                        paidServerUtil.getUserInfo()?.username
                    )
                    params.putString("packageId", buyingProductDetails?.productId)
                    params.putString("errorCode", userViewModel?.errorCode?.toString())
                    context?.let {
                        FirebaseAnalytics.getInstance(it)
                            .logEvent("Paid_Server_Create_Purchase_Error", params)
                    }
                    Log.e(
                        TAG,
                        "Purchase product %s error with errorCode: %s".format(
                            buyingProductDetails?.productId,
                            userViewModel?.errorCode
                        )
                    )
                    Toast.makeText(context, getString(errorMsg), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onClick(v: View?) {
        when (v) {
            binding.btnBack -> findNavController().popBackStack()
        }
    }

    private fun initBilling() {
        isBillingReady = false
        val listSkuStr: String = if (dataUtil.hasAds()) {
            FirebaseRemoteConfig.getInstance().getString(getString(R.string.cfg_paid_server_sku))
        } else {
            FirebaseRemoteConfig.getInstance()
                .getString(getString(R.string.cfg_paid_server_sku_pro_ver))
        }
        val gson = GsonBuilder().create()
        listSkus = gson.fromJson(listSkuStr, object : TypeToken<Array<String>>() {}.type)
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                isBillingReady = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    querySkuDetails()
                }
                isBillingDisconnected = false
            }

            override fun onBillingServiceDisconnected() {
                isBillingDisconnected = true
                isBillingReady = false
            }
        })
    }

    fun querySkuDetails() {
        val skuList = ArrayList<String>()
        skuList.addAll(listSkus!!)
        val productList = ArrayList<QueryProductDetailsParams.Product>()
        listSkus?.forEach {
            productList.add(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(productList)
        binding.incLoading.lnLoading.visibility = View.VISIBLE
        binding.rcvSkuDetails.visibility = View.GONE
        billingClient?.queryProductDetailsAsync(params.build()) { result, queryDetails ->
            val listProductDetails = queryDetails.productDetailsList
            if (isAttached) {
                requireActivity().runOnUiThread {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        binding.incLoading.lnLoading.visibility = View.GONE
                        binding.rcvSkuDetails.visibility = View.VISIBLE
                        Collections.sort(
                            listProductDetails,
                            Comparator { productDetails: ProductDetails, productDetails1: ProductDetails ->
                                return@Comparator productDetails.oneTimePurchaseOfferDetails!!.priceAmountMicros.compareTo(
                                    productDetails1.oneTimePurchaseOfferDetails!!.priceAmountMicros
                                )
                            })
                        skuDetailsAdapter!!.initialize(listProductDetails)
                    } else {
                        Toast.makeText(
                            context,
                            getString(R.string.get_sku_list_error),
                            Toast.LENGTH_LONG
                        ).show()
                        FirebaseAnalytics.getInstance(requireContext())
                            .logEvent("Paid_Server_List_Package_Error", null)
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }

    override fun onItemClick(o: Any?, position: Int) {
        if (o != null) {
            // Only launch the purchase flow when the billing client is actually
            // connected. Calling launchBillingFlow() while the client is still
            // connecting / disconnected can make the billing library start
            // ProxyBillingActivity with a null PendingIntent, which crashes in
            // ProxyBillingActivity.onCreate() (PendingIntent.getIntentSender()
            // on null).
            if (!isBillingReady || billingClient?.isReady != true) {
                isBillingReady = false
                Toast.makeText(
                    requireContext(),
                    getString(R.string.get_sku_list_error),
                    Toast.LENGTH_SHORT
                ).show()
                isClickedBuyData = false
                initBilling()
                return
            }
            buyingProductDetails = o as ProductDetails
            val productDetailsParamsList =
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(buyingProductDetails!!)
                        .build()
                )
            val billingFlowParams =
                BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()
            isClickedBuyData = true
            val responseCode = billingClient?.launchBillingFlow(
                activity as PaidServerActivity,
                billingFlowParams
            )?.responseCode
            if (responseCode != null && responseCode == BillingClient.BillingResponseCode.OK) {
                Log.i(TAG, "Launch purchase flow success")
            } else {
                Log.e(TAG, "Launch purchase flow failed: responseCode=$responseCode")
            }
        } else {
            isClickedBuyData = false
            Toast.makeText(
                requireContext(),
                getString(R.string.sku_item_click_error),
                Toast.LENGTH_SHORT
            ).show()
            querySkuDetails()
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (isAttached) {
            loadingDialog =
                if (loadingDialog == null) LoadingDialog.newInstance(getString(R.string.processing_text)) else loadingDialog
            loadingDialog?.show(
                paidServerActivity!!.supportFragmentManager,
                LoadingDialog::class.java.name
            )
        }
        val consumeParams =
            ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
        val vm = purchaseViewModel
        val productDetails = buyingProductDetails
        billingClient!!.consumeAsync(consumeParams) { billingResult, _ ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                Log.i(
                    TAG,
                    "Purchase product %s success from Google Play. Continue with api process".format(
                        purchase.products[0]
                    )
                )
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (vm == null || productDetails == null) {
                        Log.w(TAG, "Missing purchase context after consume success")
                        return@post
                    }
                    vm.createPurchase(purchase, productDetails)
                }
            } else {
                Log.w(TAG, "Consume purchase failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

}