package vn.unlimit.vpngate.fragment.paidserver

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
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
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.PurchaseViewModel
import vn.unlimit.vpngate.viewmodels.UserViewModel
import java.util.Collections

class BuyDataFragment : Fragment() {
    private var listSkus: Array<String>? = null
    private var dataUtil = App.instance!!.dataUtil!!
    private var paidServerUtil = App.instance!!.paidServerUtil!!
    private var billingClient: BillingClient? = null
    private var isBillingDisconnected = false
    private var isBillingReady = false
    private var userViewModel: UserViewModel? = null
    private var buyingProductDetails: ProductDetails? = null
    private var isAttached = false
    private var loadingDialog: LoadingDialog? = null
    private var paidServerActivity: PaidServerActivity? = null
    private var purchaseViewModel: PurchaseViewModel? = null

    private var dataSizeText by mutableStateOf("")
    private var skuList by mutableStateOf<List<ProductDetails>>(emptyList())
    private var isSkuLoading by mutableStateOf(false)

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
        val bytes = paidServerUtil.getUserInfo()?.dataSize ?: 0L
        dataSizeText = OpenVPNService.humanReadableByteCount(bytes, false, resources)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    BuyDataScreen()
                }
            }
        }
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
            if (isAttached && userInfo != null) {
                dataSizeText = OpenVPNService.humanReadableByteCount(
                    userInfo.dataSize ?: 0L,
                    false,
                    resources
                )
            }
        }
        purchaseViewModel = ViewModelProvider(requireActivity())[PurchaseViewModel::class.java]
        purchaseViewModel?.isLoggedIn?.observe(viewLifecycleOwner) { isLoggedIn ->
            if (!isLoggedIn) {
                // Go to login screen if user login status is changed
                val intentLogin = Intent(paidServerActivity, LoginActivity::class.java)
                startActivity(intentLogin)
                paidServerActivity!!.finish()
            }
        }
        val handlePurchaseCompletion: (Boolean?) -> Unit = { isLoading ->
            if (purchaseViewModel?.purchaseInProgress == true && !isLoading!!) {
                purchaseViewModel?.purchaseInProgress = false
                dismissLoadingDialog()
                if (userViewModel?.errorCode == null) {
                    // Create purchase complete
                    Log.i(
                        TAG,
                        "Purchase product %s complete".format(buyingProductDetails?.productId ?: "unknown")
                    )
                    // Force fetch user to update data size
                    userViewModel?.fetchUser(forceFetch = true)
                    Toast.makeText(
                        context,
                        getString(R.string.purchase_successful, buyingProductDetails?.title ?: getString(R.string.app_name)),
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
                    params.putString("username", paidServerUtil.getUserInfo()?.username)
                    params.putString("packageId", buyingProductDetails?.productId)
                    params.putString("errorCode", userViewModel?.errorCode?.toString())
                    context?.let {
                        FirebaseAnalytics.getInstance(it)
                            .logEvent("Paid_Server_Create_Purchase_Error", params)
                    }
                    Log.e(
                        TAG,
                        "Purchase product %s error with errorCode: %s".format(
                            buyingProductDetails?.productId ?: "unknown",
                            userViewModel?.errorCode
                        )
                    )
                    Toast.makeText(context, getString(errorMsg), Toast.LENGTH_LONG).show()
                }
            }
        }
        purchaseViewModel?.isLoading?.observe(viewLifecycleOwner, handlePurchaseCompletion)
        // Handle case where purchase finished while fragment was recreated.
        handlePurchaseCompletion(purchaseViewModel?.isLoading?.value)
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
        isSkuLoading = true
        billingClient?.queryProductDetailsAsync(params.build()) { result, queryDetails ->
            val listProductDetails = queryDetails.productDetailsList
            val act = activity
            if (act != null && isAdded) {
                act.runOnUiThread {
                    if (!isAdded) return@runOnUiThread
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        Collections.sort(
                            listProductDetails,
                            Comparator { productDetails: ProductDetails, productDetails1: ProductDetails ->
                                return@Comparator productDetails.oneTimePurchaseOfferDetails!!.priceAmountMicros.compareTo(
                                    productDetails1.oneTimePurchaseOfferDetails!!.priceAmountMicros
                                )
                            })
                        skuList = listProductDetails.toList()
                        isSkuLoading = false
                    } else {
                        isSkuLoading = false
                        context?.let {
                            Toast.makeText(it, getString(R.string.get_sku_list_error), Toast.LENGTH_LONG).show()
                            FirebaseAnalytics.getInstance(it).logEvent("Paid_Server_List_Package_Error", null)
                        }
                        if (isAdded) {
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    private fun buyProduct(productDetails: ProductDetails) {
        if (!isBillingReady || billingClient?.isReady != true) {
            isBillingReady = false
            Toast.makeText(requireContext(), getString(R.string.get_sku_list_error), Toast.LENGTH_SHORT).show()
            purchaseViewModel?.purchaseInProgress = false
            initBilling()
            return
        }
        buyingProductDetails = productDetails
        val productDetailsParamsList =
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .build()
            )
        val billingFlowParams =
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build()
        purchaseViewModel?.purchaseInProgress = true
        val responseCode = billingClient?.launchBillingFlow(
            activity as PaidServerActivity,
            billingFlowParams
        )?.responseCode
        if (responseCode != null && responseCode == BillingClient.BillingResponseCode.OK) {
            Log.i(TAG, "Launch purchase flow success")
        } else {
            Log.e(TAG, "Launch purchase flow failed: responseCode=$responseCode")
            purchaseViewModel?.purchaseInProgress = false
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        showLoadingDialog()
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
                        vm?.purchaseInProgress = false
                        dismissLoadingDialog()
                        return@post
                    }
                    vm.createPurchase(purchase, productDetails)
                }
            } else {
                Log.w(TAG, "Consume purchase failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    vm?.purchaseInProgress = false
                    dismissLoadingDialog()
                }
            }
        }
    }

    private fun showLoadingDialog() {
        val fm = paidServerActivity?.supportFragmentManager ?: return
        val existing = fm.findFragmentByTag(LoadingDialog::class.java.name) as? LoadingDialog
        if (existing != null && existing.isAdded) {
            loadingDialog = existing
            return
        }
        val dialog = LoadingDialog.newInstance(getString(R.string.processing_text))
        loadingDialog = dialog
        dialog.show(fm, LoadingDialog::class.java.name)
    }

    private fun dismissLoadingDialog() {
        try {
            val fm = paidServerActivity?.supportFragmentManager
            val tagged = fm?.findFragmentByTag(LoadingDialog::class.java.name) as? LoadingDialog
            (tagged ?: loadingDialog)?.dismissAllowingStateLoss()
        } catch (e: Exception) {
            Log.w(TAG, "Dismiss loading dialog failed", e)
        } finally {
            loadingDialog = null
        }
    }

    @Composable
    private fun BuyDataScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.remaining_data_size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(dataSizeText.ifEmpty { stringResource(R.string.calculating_data_size) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            when {
                isSkuLoading -> {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(skuList) { _, productDetails ->
                            SkuCard(productDetails = productDetails, onBuy = { buyProduct(productDetails) })
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun SkuCard(productDetails: ProductDetails, onBuy: () -> Unit) {
        val offer = productDetails.oneTimePurchaseOfferDetails
        val qty = productDetails.productId.replace(Regex("[^0-9]"), "").toIntOrNull()?.coerceAtLeast(1) ?: 1
        val priceToGb = ((offer?.priceAmountMicros ?: 0L) / 1000000 / qty).toInt()
        OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(productDetails.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(productDetails.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
                    Text(getString(R.string.btn_buy_data, offer?.formattedPrice.orEmpty(), priceToGb.toString(), offer?.priceCurrencyCode.orEmpty()))
                }
            }
        }
    }
}
