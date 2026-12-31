package vn.unlimit.vpngate.fragment.paidserver

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.PurchaseHistory
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.PurchaseViewModel

class PurchaseHistoryFragment : Fragment() {
    private var purchaseViewModal: PurchaseViewModel? = null
    private var isInitListingPurchase = mutableStateOf(false)
    private var loadingState = mutableStateOf(false)
    private var listState = mutableStateOf<List<PurchaseHistory>>(emptyList())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    PurchaseHistoryScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    private fun bindViewModel() {
        purchaseViewModal = ViewModelProvider(this)[PurchaseViewModel::class.java]
        purchaseViewModal?.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            loadingState.value = isLoading == true
            if (!isInitListingPurchase.value) return@observe
            if (isLoading != true) {
                isInitListingPurchase.value = false
            }
        }
        purchaseViewModal?.purchaseList?.observe(viewLifecycleOwner) { purchaseList ->
            listState.value = purchaseList?.toList().orEmpty()
        }
        isInitListingPurchase.value = true
        purchaseViewModal?.listPurchase(true)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PurchaseHistoryScreen() {
        val vm = purchaseViewModal ?: return
        val isLoading by loadingState
        val items by listState
        val isInit by isInitListingPurchase
        val lazyState = rememberLazyListState()
        val shouldLoadMore by remember {
            derivedStateOf {
                val last = lazyState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                items.isNotEmpty() && last >= items.size - 2
            }
        }
        LaunchedEffect(shouldLoadMore, isLoading) {
            if (shouldLoadMore && !isLoading && !vm.isOutOfData) {
                vm.listPurchase()
            }
        }

        Column(Modifier.fillMaxSize()) {
            when {
                isLoading && isInit && items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                items.isEmpty() && !isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.history_have_not_purchase), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    PullToRefreshBox(
                        isRefreshing = isLoading && isInit,
                        onRefresh = {
                            isInitListingPurchase.value = true
                            vm.listPurchase(true)
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = lazyState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(items) { index, item ->
                                PurchaseHistoryCard(index + 1, item)
                            }
                            if (isLoading && !isInit) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.height(24.dp))
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(8.dp)) }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun PurchaseHistoryCard(index: Int, item: PurchaseHistory) {
        OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("#$index", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.getCreated().orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.dataSizeStr.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(item.getDisplayDataSize(resources).orEmpty(), style = MaterialTheme.typography.bodyMedium)
                Text("%s%s".format(item.currencyPrice, item.currency), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
