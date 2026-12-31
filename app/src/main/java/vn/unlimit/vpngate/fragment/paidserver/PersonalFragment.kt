package vn.unlimit.vpngate.fragment.paidserver

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.google.common.base.Strings
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.request.RequestListener
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.DeviceViewModel
import vn.unlimit.vpngate.viewmodels.UserViewModel

class PersonalFragment : Fragment() {

    private var deviceViewModel: DeviceViewModel? = null
    private val userViewModel by lazy { ViewModelProvider(this)[UserViewModel::class.java] }
    private val loadingDialog by lazy { LoadingDialog.newInstance() }
    private var showNotificationSetting by mutableStateOf(false)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    PersonalScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        deviceViewModel = ViewModelProvider(this)[DeviceViewModel::class.java]
        val hasDevice = deviceViewModel!!.deviceInfo.value != null && !Strings.isNullOrEmpty(deviceViewModel!!.deviceInfo.value?._id)
        showNotificationSetting = hasDevice
        deviceViewModel!!.deviceInfo.observe(viewLifecycleOwner) { info ->
            showNotificationSetting = info != null && !Strings.isNullOrEmpty(info._id)
        }
        userViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            if (isLoading) {
                loadingDialog.show(requireActivity().supportFragmentManager, LoadingDialog::class.java.name)
            } else if (loadingDialog.isVisible) {
                loadingDialog.dismiss()
            }
        }
    }

    private fun openAbout() {
        val intent = Intent(requireContext(), MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        intent.putExtra(MainActivity.TARGET_FRAGMENT, "about")
        startActivity(intent)
    }

    private fun deleteAccount() {
        AlertDialog.Builder(requireContext())
            .setPositiveButton(R.string.sure_btn) { _, _ ->
                userViewModel.deleteAccount(object : RequestListener {
                    override fun onSuccess(result: Any?) {
                        val deleteResult = result as Boolean
                        if (deleteResult) {
                            userViewModel.localLogout(requireActivity())
                            Toast.makeText(requireContext(), R.string.account_deleted, Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(requireContext(), R.string.account_activate_failed, Toast.LENGTH_LONG).show()
                        }
                    }

                    override fun onError(error: String?) {
                        //Nothing to do hear
                    }
                })
            }
            .setNegativeButton(R.string.cancel_btn) { dialogInterface, _ -> dialogInterface.dismiss() }
            .create().apply {
                setTitle(R.string.delete_account_dialog_title)
                setMessage(getString(R.string.delete_account_description))
                show()
            }
    }

    @Composable
    private fun PersonalScreen() {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    if (showNotificationSetting) {
                        PersonalRow(stringResource(R.string.personal_notification_setting)) { findNavController().navigate(R.id.navigation_notification_setting) }
                    }
                    PersonalRow(stringResource(R.string.personal_profile)) { findNavController().navigate(R.id.navigation_profile) }
                    PersonalRow(stringResource(R.string.personal_change_password)) { findNavController().navigate(R.id.navigation_change_pass) }
                    PersonalRow(stringResource(R.string.about), showDivider = false) { openAbout() }
                }
            }

            OutlinedButton(
                onClick = { deleteAccount() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.delete_account_btn))
            }
        }
    }

    @Composable
    private fun PersonalRow(title: String, showDivider: Boolean = true, onClick: () -> Unit) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showDivider) {
                androidx.compose.material3.HorizontalDivider()
            }
        }
    }
}
