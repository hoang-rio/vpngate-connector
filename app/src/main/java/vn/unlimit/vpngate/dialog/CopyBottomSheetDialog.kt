package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.firebase.analytics.FirebaseAnalytics
import vn.unlimit.vpngate.App.Companion.instance
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.ui.theme.HubTheme

class CopyBottomSheetDialog : BottomSheetDialogFragment() {
    private var mVpnGateConnection: VPNGateConnection? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireActivity())
        dialog.setOnShowListener { dialog1 ->
            try {
                val d = dialog1 as BottomSheetDialog
                val bottomSheet = d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
                if (bottomSheet != null) BottomSheetBehavior.from(bottomSheet).state = BottomSheetBehavior.STATE_EXPANDED
            } catch (_: Throwable) {
            }
        }
        return dialog
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val connection = mVpnGateConnection ?: run {
            mVpnGateConnection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arguments?.getParcelable(ARG_CONNECTION, VPNGateConnection::class.java)
            } else {
                @Suppress("DEPRECATION")
                arguments?.getParcelable(ARG_CONNECTION)
            }
            mVpnGateConnection
        }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        if (connection == null) {
                            Text("")
                        } else {
                            CopySheetContent(
                                connection = connection,
                                onCopyIp = { copy("ip", connection.ip.orEmpty(), connection) },
                                onCopyHost = { copy("hostname", connection.calculateHostName, connection) }
                            )
                        }
                    }
                }
            }
        }.also {
            if (connection == null) dismissAllowingStateLoss()
        }
    }

    private fun copy(type: String, value: String, connection: VPNGateConnection) {
        try {
            val clipboard = requireActivity().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val params = Bundle().apply {
                putString("type", type)
                putString("ip", connection.ip)
                putString("hostname", connection.calculateHostName)
                putString("country", connection.countryLong)
            }
            FirebaseAnalytics.getInstance(requireActivity().applicationContext).logEvent("Copy", params)
            clipboard.setPrimaryClip(ClipData.newPlainText("text", value))
            Toast.makeText(context, resources.getString(R.string.copied), Toast.LENGTH_SHORT).show()
            dismiss()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        private const val ARG_CONNECTION = "vpn_gate_connection"

        @JvmStatic
        fun newInstance(vpnGateConnection: VPNGateConnection?): CopyBottomSheetDialog {
            val copyBottomSheetDialog = CopyBottomSheetDialog()
            copyBottomSheetDialog.mVpnGateConnection = vpnGateConnection
            copyBottomSheetDialog.arguments = Bundle().apply {
                putParcelable(ARG_CONNECTION, vpnGateConnection)
            }
            return copyBottomSheetDialog
        }
    }
}

@Composable
private fun CopySheetContent(
    connection: VPNGateConnection,
    onCopyIp: () -> Unit,
    onCopyHost: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AndroidView(
                modifier = Modifier.size(36.dp),
                factory = { context -> ImageView(context) },
                update = { imageView ->
                    val baseUrl = instance?.dataUtil?.baseUrl.orEmpty()
                    Glide.with(imageView)
                        .load(baseUrl + "/images/flags/" + connection.countryShort + ".png")
                        .placeholder(R.color.colorOverlay)
                        .error(R.color.colorOverlay)
                        .into(imageView)
                }
            )
            Text(text = connection.ip.orEmpty(), style = MaterialTheme.typography.titleMedium)
        }
        Button(onClick = onCopyIp, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.copy_ip))
        }
        OutlinedButton(onClick = onCopyHost, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.copy_hostname))
        }
    }
}
