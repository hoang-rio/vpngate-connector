package vn.unlimit.vpngate.fragment.paidserver

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.firebase.analytics.FirebaseAnalytics
import de.blinkt.openvpn.core.OpenVPNService
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.BuildConfig
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.PaidServerActivity
import vn.unlimit.vpngate.activities.paid.ServerActivity
import vn.unlimit.vpngate.adapter.OnItemClickListener
import vn.unlimit.vpngate.adapter.SessionAdapter
import vn.unlimit.vpngate.databinding.LayoutDataChartBinding
import vn.unlimit.vpngate.databinding.LayoutSessionListBinding
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.models.ConnectedSession
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.request.RequestListener
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.utils.SpinnerInit
import vn.unlimit.vpngate.viewmodels.ChartViewModel
import vn.unlimit.vpngate.viewmodels.SessionViewModel
import vn.unlimit.vpngate.viewmodels.UserViewModel

class HomeFragment : Fragment(), View.OnClickListener {
    private val paidServerUtil = App.instance!!.paidServerUtil!!
    private var userViewModel: UserViewModel? = null
    private var paidServerActivity: PaidServerActivity? = null
    private var isObservedRefresh = false
    private var isAttached = false
    private var chartViewModel: ChartViewModel? = null
    private var sessionViewModel: SessionViewModel? = null
    private var sessionAdapter: SessionAdapter? = null

    private var welcomeText by mutableStateOf("")
    private var dataSizeText by mutableStateOf("")
    private var refreshing by mutableStateOf(false)

    private var chartBinding: LayoutDataChartBinding? = null
    private var sessionBinding: LayoutSessionListBinding? = null

    companion object {
        const val TAG = "HomeFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if (paidServerUtil.getUserInfo() != null) {
            welcomeText = getString(R.string.home_paid_welcome, paidServerUtil.getUserInfo()!!.username)
            dataSizeText = OpenVPNService.humanReadableByteCount(paidServerUtil.getUserInfo()!!.dataSize ?: 0, false, resources)
        } else {
            dataSizeText = getString(R.string.calculating_data_size)
        }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    PaidHomeScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        isAttached = true
    }

    override fun onStart() {
        super.onStart()
        if (userViewModel?.isProfileUpdate == true && paidServerUtil.getUserInfo() != null) {
            val userInfo = paidServerUtil.getUserInfo()!!
            welcomeText = getString(R.string.home_paid_welcome, userInfo.fullname)
            dataSizeText = OpenVPNService.humanReadableByteCount(userInfo.dataSize ?: 0L, false, resources)
        }
    }

    override fun onDetach() {
        super.onDetach()
        isAttached = false
    }

    private fun ensureChartBinding(context: Context): LayoutDataChartBinding {
        val existing = chartBinding
        if (existing != null) return existing
        val binding = LayoutDataChartBinding.inflate(LayoutInflater.from(context))
        val chartTypes = resources.getStringArray(R.array.chart_type)
        val spinnerInit = SpinnerInit(context, binding.spinChartType)
        spinnerInit.setStringArray(chartTypes, chartTypes[0])
        spinnerInit.onItemSelectedIndexListener = object : SpinnerInit.OnItemSelectedIndexListener {
            override fun onItemSelected(name: String?, index: Int) {
                when (index) {
                    0 -> chartViewModel?.chartType?.value = ChartViewModel.ChartType.HOURLY
                    1 -> chartViewModel?.chartType?.value = ChartViewModel.ChartType.DAILY
                    2 -> chartViewModel?.chartType?.value = ChartViewModel.ChartType.MONTHLY
                }
                val params = Bundle()
                params.putString("username", userViewModel?.userInfo?.value?.username)
                params.putString("chart_type", chartViewModel?.chartType?.value.toString())
                FirebaseAnalytics.getInstance(context).logEvent("user_change_chart_type", params)
            }
        }
        binding.lnChartError.setOnClickListener { chartViewModel?.getChartData() }
        chartBinding = binding
        return binding
    }

    private fun ensureSessionBinding(context: Context): LayoutSessionListBinding {
        val existing = sessionBinding
        if (existing != null) return existing
        val binding = LayoutSessionListBinding.inflate(LayoutInflater.from(context))
        binding.rcvSession.layoutManager = LinearLayoutManager(context)
        sessionAdapter = SessionAdapter(context).also { adapter ->
            adapter.onDisconnectListener = object : OnItemClickListener {
                override fun onItemClick(o: Any?, position: Int) {
                    disConnectSession(o as ConnectedSession)
                }
            }
            adapter.onOpenDetailServer = object : OnItemClickListener {
                override fun onItemClick(o: Any?, position: Int) {
                    openDetailServer()
                }
            }
            binding.rcvSession.adapter = adapter
        }
        binding.lnSessionError.setOnClickListener { sessionViewModel?.getListSession() }
        sessionBinding = binding
        return binding
    }

    private fun bindViewModel() {
        paidServerActivity = (activity as PaidServerActivity)
        this.userViewModel = paidServerActivity?.userViewModel
        userViewModel?.userInfo?.observe(viewLifecycleOwner) { userInfo ->
            if (userInfo != null && isAttached) {
                welcomeText = getString(R.string.home_paid_welcome, userInfo.fullname)
                dataSizeText = OpenVPNService.humanReadableByteCount(userInfo.dataSize ?: 0L, false, resources)
            }
        }
        chartViewModel = ViewModelProvider(this)[ChartViewModel::class.java]
        chartViewModel?.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            chartBinding?.incLoadingChart?.lnLoading?.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        chartViewModel?.chartData?.observe(viewLifecycleOwner) { chartData ->
            if (chartData.size > 0) {
                this.drawChart(chartData)
            }
        }
        chartViewModel?.chartType?.observe(viewLifecycleOwner) {
            chartViewModel?.getChartData()
        }
        chartViewModel?.isError?.observe(viewLifecycleOwner) { isError ->
            chartBinding?.lnChartError?.visibility = if (isError) View.VISIBLE else View.GONE
        }
        sessionViewModel = ViewModelProvider(this)[SessionViewModel::class.java]
        sessionViewModel?.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            sessionBinding?.lnLoadingSession?.lnLoading?.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        sessionViewModel?.isError?.observe(viewLifecycleOwner) { isError ->
            sessionBinding?.lnSessionError?.visibility = if (isError) View.VISIBLE else View.GONE
        }
        sessionViewModel?.sessionList?.observe(viewLifecycleOwner) { sessionList ->
            sessionAdapter?.initialize(sessionList)
            sessionBinding?.lnSessionEmpty?.visibility = if (sessionList.isEmpty()) View.VISIBLE else View.GONE
        }
        chartViewModel?.getChartData()
        sessionViewModel?.getListSession()
    }

    private fun openDetailServer() {
        val intentServer = Intent(context, ServerActivity::class.java)
        val paidServer = paidServerUtil.getLastConnectServer()
        intentServer.putExtra(BaseProvider.PASS_DETAIL_VPN_CONNECTION, paidServer)
        startActivity(intentServer)
    }

    private fun disConnectSession(connectedSession: ConnectedSession) {
        val alertDialogBuilder = AlertDialog.Builder(requireContext())
        alertDialogBuilder.setTitle(R.string.disconnect_session)
        alertDialogBuilder.setMessage(
            getString(
                R.string.alert_disconnect_confirm,
                connectedSession.sessionId,
                connectedSession.clientInfo?.ip,
                connectedSession.serverId?.serverName
            )
        )
        alertDialogBuilder.setPositiveButton(R.string.sure_btn) { dialog, _ ->
            dialog.dismiss()
            val loadingDialog = LoadingDialog.newInstance(getString(R.string.disconnecting_session))
            loadingDialog.show(parentFragmentManager, TAG)
            val params = Bundle()
            params.putString("username", userViewModel?.userInfo?.value?.username)
            params.putString("server_name", connectedSession.serverId?.serverName)
            params.putString("session_id", connectedSession.sessionId)
            sessionViewModel?.deleteSession(connectedSession._id, object : RequestListener {
                override fun onSuccess(result: Any?) {
                    loadingDialog.dismiss()
                    Toast.makeText(requireContext(), getString(R.string.disconnect_success, connectedSession.sessionId), Toast.LENGTH_LONG).show()
                    sessionViewModel?.getListSession()
                    FirebaseAnalytics.getInstance(requireContext()).logEvent("user_disconnect_session_success", params)
                }

                override fun onError(error: String?) {
                    loadingDialog.dismiss()
                    Toast.makeText(requireContext(), getString(R.string.disconnect_failed, connectedSession.sessionId), Toast.LENGTH_LONG).show()
                    FirebaseAnalytics.getInstance(requireContext()).logEvent("user_disconnect_session_failure", params)
                }
            })
        }
        alertDialogBuilder.setNegativeButton(R.string.cancel_btn) { dialog, _ -> dialog.dismiss() }
        alertDialogBuilder.show()
    }

    class ChartValueFormatter : ValueFormatter() {
        override fun getAxisLabel(value: Float, axis: AxisBase?): String {
            return "%.1f MB".format(value)
        }

        override fun getFormattedValue(value: Float): String {
            return if (value > 0) "%.1f MB".format(value) else ""
        }
    }

    private fun drawChart(entries: ArrayList<Entry>) {
        val b = chartBinding ?: return
        val dataSet = LineDataSet(entries, getString(R.string.chart_transferred))
        dataSet.setDrawFilled(true)
        dataSet.lineWidth = 2.5F
        dataSet.fillColor = ContextCompat.getColor(requireContext(), R.color.colorProgressPaid)
        dataSet.color = ContextCompat.getColor(requireContext(), R.color.colorLink)
        dataSet.valueTextColor = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
        dataSet.fillAlpha = 150
        dataSet.valueFormatter = ChartValueFormatter()
        dataSet.setDrawCircles(false)
        val lineData = LineData(dataSet)
        b.lineChart.data = lineData
        b.lineChart.description!!.isEnabled = false
        b.lineChart.legend!!.textColor = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
        b.lineChart.xAxis?.position = XAxis.XAxisPosition.BOTTOM
        b.lineChart.axisLeft?.axisMinimum = 0F
        b.lineChart.axisRight?.isEnabled = false
        b.lineChart.xAxis?.valueFormatter = IndexAxisValueFormatter(chartViewModel!!.xLabels)
        b.lineChart.xAxis?.textColor = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
        b.lineChart.axisLeft?.valueFormatter = ChartValueFormatter()
        b.lineChart.axisLeft?.textColor = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
        b.lineChart.invalidate()
        b.incLoadingChart.lnLoading.visibility = View.GONE
    }

    private fun doRefresh() {
        try {
            if (isAttached) {
                refreshing = true
                userViewModel?.fetchUser(true, paidServerActivity, true)
                chartViewModel?.getChartData()
                sessionViewModel?.getListSession()
            } else {
                refreshing = false
            }
            if (!isObservedRefresh) {
                userViewModel?.isLoading?.observe(paidServerActivity!!) {
                    refreshing = it
                }
                isObservedRefresh = true
            }
        } catch (th: Throwable) {
            Log.e(TAG, "OnRefresh error", th)
        }
    }

    override fun onResume() {
        super.onResume()
        if (isAttached) {
            userViewModel?.fetchUser(true, paidServerActivity)
        }
    }

    override fun onClick(view: View?) {
        // kept for legacy compatibility if needed
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PaidHomeScreen() {
        val welcomeValue = welcomeText
        val dataValue = dataSizeText
        val isRefreshing = refreshing
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { doRefresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = welcomeValue.ifEmpty { stringResource(R.string.home_paid_welcome, "") },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.remaining_data_size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(dataValue.ifEmpty { stringResource(R.string.calculating_data_size) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActionTile(
                                title = stringResource(R.string.action_buy_data),
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { findNavController().navigate(R.id.navigation_buy_data) }
                            )
                            ActionTile(
                                title = stringResource(R.string.action_purchase_history),
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                content = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { findNavController().navigate(R.id.navigation_purchase_history) }
                            )
                        }
                    }
                }

                // Chart (legacy view for MPAndroidChart)
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    factory = { ctx ->
                        val b = ensureChartBinding(ctx)
                        (b.root.parent as? ViewGroup)?.removeView(b.root)
                        b.root
                    },
                    update = { _ ->
                        val data = chartViewModel?.chartData?.value
                        if (!data.isNullOrEmpty()) drawChart(data)
                        val isError = chartViewModel?.isError?.value == true
                        chartBinding?.lnChartError?.visibility = if (isError) View.VISIBLE else View.GONE
                    }
                )

                // Session list (legacy RecyclerView)
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(460.dp),
                    factory = { ctx ->
                        val b = ensureSessionBinding(ctx)
                        (b.root.parent as? ViewGroup)?.removeView(b.root)
                        b.root
                    },
                    update = { _ ->
                        val list = sessionViewModel?.sessionList?.value
                        if (list != null) {
                            sessionAdapter?.initialize(list)
                            sessionBinding?.lnSessionEmpty?.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                        }
                        val isError = sessionViewModel?.isError?.value == true
                        sessionBinding?.lnSessionError?.visibility = if (isError) View.VISIBLE else View.GONE
                    }
                )

                if (BuildConfig.DEBUG) {
                    Text(
                        text = "Logout (debug)",
                        modifier = Modifier.clickable { userViewModel?.logout(activity) }.padding(8.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    @Composable
    private fun ActionTile(title: String, modifier: Modifier = Modifier, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
        Box(
            modifier = modifier
                .background(container, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 18.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(title, color = content, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
