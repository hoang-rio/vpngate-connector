package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.ui.theme.HubTheme

class SortBottomSheetDialog : BottomSheetDialogFragment() {
    private var mSortProperty: String? = null
    private var mSortType = VPNGateConnectionList.ORDER.ASC
    private var onApplyClickListener: OnApplyClickListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mSortProperty = requireArguments().getString(PROPERTY_KEY)
        mSortType = requireArguments().getInt(TYPE_KEY)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireActivity())
        dialog.setOnShowListener { dia ->
            val d = dia as BottomSheetDialog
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
        val initialProperty = mSortProperty ?: VPNGateConnectionList.SortProperty.SESSION
        val initialType = mSortType
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SortSheetContent(
                            initialProperty = initialProperty,
                            initialType = initialType,
                            onApply = { property, type ->
                                onApplyClickListener?.onApplyClick(property, type)
                                dismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    fun setOnApplyClickListener(inOnApplyClickListener: OnApplyClickListener?) {
        if ("" != mSortProperty) {
            onApplyClickListener = inOnApplyClickListener
        }
    }

    interface OnApplyClickListener {
        fun onApplyClick(sortProperty: String?, sortType: Int)
    }

    companion object {
        private const val PROPERTY_KEY = "PROPERTY_KEY"
        private const val TYPE_KEY = "TYPE_KEY"
        const val TAG = "SortBottomSheetDialog"

        fun newInstance(sortProperty: String?, sortType: Int): SortBottomSheetDialog {
            val sortBottomSheetDialog = SortBottomSheetDialog()
            val args = Bundle()
            args.putString(PROPERTY_KEY, sortProperty)
            args.putInt(TYPE_KEY, sortType)
            sortBottomSheetDialog.arguments = args
            return sortBottomSheetDialog
        }
    }
}

@Composable
private fun SortSheetContent(
    initialProperty: String,
    initialType: Int,
    onApply: (String, Int) -> Unit,
) {
    var property by remember { mutableStateOf(initialProperty) }
    var sortType by remember { mutableIntStateOf(initialType) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = stringResource(R.string.sort), style = MaterialTheme.typography.titleLarge)

        androidx.compose.material3.OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = stringResource(R.string.sort_property), style = MaterialTheme.typography.titleSmall)
                SortRadioRow(stringResource(R.string.session), property == VPNGateConnectionList.SortProperty.SESSION) { property = VPNGateConnectionList.SortProperty.SESSION }
                SortRadioRow(stringResource(R.string.country), property == VPNGateConnectionList.SortProperty.COUNTRY) { property = VPNGateConnectionList.SortProperty.COUNTRY }
                SortRadioRow(stringResource(R.string.speed), property == VPNGateConnectionList.SortProperty.SPEED) { property = VPNGateConnectionList.SortProperty.SPEED }
                SortRadioRow(stringResource(R.string.ping), property == VPNGateConnectionList.SortProperty.PING) { property = VPNGateConnectionList.SortProperty.PING }
                SortRadioRow(stringResource(R.string.score), property == VPNGateConnectionList.SortProperty.SCORE) { property = VPNGateConnectionList.SortProperty.SCORE }
                SortRadioRow(stringResource(R.string.uptime), property == VPNGateConnectionList.SortProperty.UPTIME) { property = VPNGateConnectionList.SortProperty.UPTIME }
            }
        }

        androidx.compose.material3.OutlinedCard(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = stringResource(R.string.sort_type), style = MaterialTheme.typography.titleSmall)
                SortRadioRow(stringResource(R.string.sort_asc), sortType == VPNGateConnectionList.ORDER.ASC) { sortType = VPNGateConnectionList.ORDER.ASC }
                SortRadioRow(stringResource(R.string.sort_desc), sortType == VPNGateConnectionList.ORDER.DESC) { sortType = VPNGateConnectionList.ORDER.DESC }
            }
        }

        Button(
            onClick = { onApply(property, sortType) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Text(stringResource(R.string.apply))
        }
    }
}

@Composable
private fun SortRadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
