package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.gson.Gson
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.ui.theme.HubTheme

class FilterBottomSheetDialog : BottomSheetDialogFragment() {
    companion object {
        private const val ARG_FILTER = "arg_filter"

        @JvmStatic
        fun newInstance(filter: VPNGateConnectionList.Filter?): FilterBottomSheetDialog {
            val dialog = FilterBottomSheetDialog()
            dialog.arguments = Bundle().apply {
                putString(ARG_FILTER, Gson().toJson(filter))
            }
            return dialog
        }

        const val TAG = "FilterBottomSheetDialog"
    }

    private var mFilter = VPNGateConnectionList.Filter()
    var onButtonClickListener: OnButtonClickListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mFilter = arguments?.getString(ARG_FILTER)?.let {
            try {
                Gson().fromJson(it, VPNGateConnectionList.Filter::class.java)
            } catch (_: Exception) {
                null
            }
        } ?: VPNGateConnectionList.Filter()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireActivity())
        dialog.setOnShowListener { localDialog ->
            val d = localDialog as BottomSheetDialog
            val bottomSheet = d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            if (bottomSheet != null) BottomSheetBehavior.from(bottomSheet).state = BottomSheetBehavior.STATE_EXPANDED
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val initial = mFilter
        val showL2tp = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        FilterSheetContent(
                            initial = initial,
                            showL2tp = showL2tp,
                            onReset = {
                                onButtonClickListener?.onButtonClick(null)
                                dismiss()
                            },
                            onApply = { filter ->
                                if (!filter.isShowTCP && !filter.isShowUDP && !filter.isShowSoftEtherTcp && !filter.isShowSoftEtherUdp && !filter.isShowL2TP && !filter.isShowSSTP) {
                                    Toast.makeText(context, resources.getString(R.string.must_check_at_least_1_protocol), Toast.LENGTH_SHORT).show()
                                    return@FilterSheetContent
                                }
                                onButtonClickListener?.onButtonClick(filter)
                                dismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    interface OnButtonClickListener {
        fun onButtonClick(filter: VPNGateConnectionList.Filter?)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheetContent(
    initial: VPNGateConnectionList.Filter,
    showL2tp: Boolean,
    onReset: () -> Unit,
    onApply: (VPNGateConnectionList.Filter) -> Unit,
) {
    val operators = stringArrayResource(R.array.number_filter_operator).toList()
    val operatorEnums = VPNGateConnectionList.NumberFilterOperator.entries.toTypedArray()

    var showTcp by remember { mutableStateOf(initial.isShowTCP) }
    var showUdp by remember { mutableStateOf(initial.isShowUDP) }
    var showSeTcp by remember { mutableStateOf(initial.isShowSoftEtherTcp) }
    var showSeUdp by remember { mutableStateOf(initial.isShowSoftEtherUdp) }
    var showL2tpChecked by remember { mutableStateOf(initial.isShowL2TP && showL2tp) }
    var showSstp by remember { mutableStateOf(initial.isShowSSTP) }

    var ping by remember { mutableStateOf(initial.ping?.toString() ?: "") }
    var pingOp by remember { mutableStateOf(initial.pingFilterOperator) }
    var speed by remember { mutableStateOf(initial.speed?.toString() ?: "") }
    var speedOp by remember { mutableStateOf(initial.speedFilterOperator) }
    var session by remember { mutableStateOf(initial.sessionCount?.toString() ?: "") }
    var sessionOp by remember { mutableStateOf(initial.sessionCountFilterOperator) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = stringResource(R.string.filter), style = MaterialTheme.typography.titleLarge)

        androidx.compose.material3.OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = stringResource(R.string.filter_server_protocol), style = MaterialTheme.typography.titleSmall)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterProtocolPill(label = "OVPN TCP", selected = showTcp) { showTcp = it }
                    FilterProtocolPill(label = "OVPN UDP", selected = showUdp) { showUdp = it }
                    FilterProtocolPill(label = "SE TCP", selected = showSeTcp) { showSeTcp = it }
                    FilterProtocolPill(label = "SE UDP", selected = showSeUdp) { showSeUdp = it }
                    FilterProtocolPill(label = "SSTP", selected = showSstp) { showSstp = it }
                    if (showL2tp) FilterProtocolPill(label = "L2TP", selected = showL2tpChecked) { showL2tpChecked = it }
                }
            }
        }

        androidx.compose.material3.OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = stringResource(R.string.ping), style = MaterialTheme.typography.titleSmall)
                NumberFilterRow(
                    value = ping,
                    onValueChange = { ping = it.filter(Char::isDigit) },
                    operators = operators,
                    selectedOperator = pingOp,
                    operatorEnums = operatorEnums,
                    onOperatorSelected = { pingOp = it }
                )

                Text(text = stringResource(R.string.speed), style = MaterialTheme.typography.titleSmall)
                NumberFilterRow(
                    value = speed,
                    onValueChange = { speed = it.filter(Char::isDigit) },
                    operators = operators,
                    selectedOperator = speedOp,
                    operatorEnums = operatorEnums,
                    onOperatorSelected = { speedOp = it }
                )

                Text(text = stringResource(R.string.session), style = MaterialTheme.typography.titleSmall)
                NumberFilterRow(
                    value = session,
                    onValueChange = { session = it.filter(Char::isDigit) },
                    operators = operators,
                    selectedOperator = sessionOp,
                    operatorEnums = operatorEnums,
                    onOperatorSelected = { sessionOp = it }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.reset))
            }
            Button(onClick = {
                val filter = VPNGateConnectionList.Filter().apply {
                    isShowTCP = showTcp
                    isShowUDP = showUdp
                    isShowSoftEtherTcp = showSeTcp
                    isShowSoftEtherUdp = showSeUdp
                    isShowL2TP = showL2tpChecked
                    isShowSSTP = showSstp
                    this.ping = ping.toIntOrNull()
                    this.speed = speed.toIntOrNull()
                    this.sessionCount = session.toIntOrNull()
                    this.pingFilterOperator = pingOp
                    this.speedFilterOperator = speedOp
                    this.sessionCountFilterOperator = sessionOp
                }
                onApply(filter)
            }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.apply))
            }
        }
    }
}

@Composable
private fun FilterProtocolPill(label: String, selected: Boolean, onSelectedChange: (Boolean) -> Unit) {
    androidx.compose.material3.Surface(
        onClick = { onSelectedChange(!selected) },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumberFilterRow(
    value: String,
    onValueChange: (String) -> Unit,
    operators: List<String>,
    selectedOperator: VPNGateConnectionList.NumberFilterOperator,
    operatorEnums: Array<VPNGateConnectionList.NumberFilterOperator>,
    onOperatorSelected: (VPNGateConnectionList.NumberFilterOperator) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedIndex = operatorEnums.indexOf(selectedOperator).coerceAtLeast(0)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
            OutlinedTextField(
                value = operators.getOrElse(selectedIndex) { operators.firstOrNull().orEmpty() },
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                singleLine = true
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                operators.forEachIndexed { index, option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = {
                        expanded = false
                        val enumValue = operatorEnums.getOrNull(index) ?: selectedOperator
                        onOperatorSelected(enumValue)
                    })
                }
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}
