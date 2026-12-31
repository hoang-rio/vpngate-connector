package vn.unlimit.vpngate.fragment.paidserver

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.DeviceViewModel

class NotificationSettingFragment : Fragment() {
    private var deviceViewModel: DeviceViewModel? = null
    private val loadingDialog = LoadingDialog.newInstance()
    private var notifyEnabled by mutableStateOf(false)
    private var notifyBusy by mutableStateOf(false)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    NotificationSettingScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    private fun bindViewModel() {
        deviceViewModel = ViewModelProvider(requireActivity())[DeviceViewModel::class.java]
        notifyEnabled = deviceViewModel!!.deviceInfo.value?.notificationSetting?.data == true
        deviceViewModel!!.deviceInfo.observe(viewLifecycleOwner) {
            notifyEnabled = it.notificationSetting?.data == true
        }
        deviceViewModel!!.isLoading.observe(viewLifecycleOwner) {
            notifyBusy = it
            if (it) {
                loadingDialog.show(parentFragmentManager, LoadingDialog::class.java.name)
            } else if (loadingDialog.isVisible) {
                loadingDialog.dismiss()
            }
        }
        deviceViewModel!!.getNotificationSetting()
    }

    @Composable
    private fun NotificationSettingScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.personal_notification_setting), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.notification_setting_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = notifyEnabled,
                            enabled = !notifyBusy,
                            onCheckedChange = { checked ->
                                notifyEnabled = checked
                                deviceViewModel?.setNotificationSetting(checked)
                            }
                        )
                    }
                }
            }
    }
}
