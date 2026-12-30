package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.utils.DataUtil

class MessageDialog : DialogFragment() {
    private var operatorMessage: String? = null
    private var dataUtil: DataUtil? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    var hideFiveTimes by remember { mutableStateOf(false) }
                    Surface(shape = MaterialTheme.shapes.medium) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = operatorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = hideFiveTimes,
                                    onCheckedChange = {
                                        hideFiveTimes = it
                                        dataUtil?.setIntSetting(
                                            DataUtil.SETTING_HIDE_OPERATOR_MESSAGE_COUNT,
                                            if (it) 5 else 0
                                        )
                                    }
                                )
                                Text(text = stringResource(R.string.hide_op_message_5time))
                            }
                            Button(onClick = { dismiss() }, modifier = Modifier.align(Alignment.End)) {
                                Text(stringResource(R.string.close))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        try {
            dialog.window?.requestFeature(Window.FEATURE_NO_TITLE)
        } catch (_: Exception) {
        }
        return dialog
    }

    companion object {
        fun newInstance(message: String?, dataUtil: DataUtil): MessageDialog {
            val f = MessageDialog()
            f.operatorMessage = message
            f.dataUtil = dataUtil
            return f
        }
    }
}
