package vn.unlimit.vpngate.fragment

import android.content.Context
import android.content.Intent
import android.net.InetAddresses.isNumericAddress
import android.os.Build
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import de.blinkt.openvpn.core.OpenVPNService
import kittoku.osc.preference.OscPrefKey
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.App.Companion.instance
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.DetailActivity
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.provider.BaseProvider
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.utils.DataUtil
import java.text.DateFormat

class SettingFragment : Fragment() {
    private lateinit var dataUtil: DataUtil

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedState: Bundle?): View {
        dataUtil = instance!!.dataUtil!!
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SettingScreen(
                        dataUtil = dataUtil,
                        isImportToOpenVpn = App.isImportToOpenVPN,
                        hasAds = dataUtil.hasAds(),
                        onClearCache = { clearListServerCache(true) },
                        onOpenHelp = { (activity as? MainActivity)?.replaceFragmentForSettings("help") },
                        onOpenAbout = { (activity as? MainActivity)?.replaceFragmentForSettings("about") },
                        onOpenGetPro = {
                            val launched = try {
                                val launchIntent = requireContext().packageManager.getLaunchIntentForPackage("vn.unlimit.vpngatepro")
                                if (launchIntent != null) {
                                    startActivity(launchIntent)
                                    true
                                } else {
                                    false
                                }
                            } catch (_: Exception) {
                                false
                            }
                            if (!launched) {
                                try {
                                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=vn.unlimit.vpngatepro")))
                                } catch (_: Exception) {
                                    try {
                                        startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=vn.unlimit.vpngatepro")))
                                    } catch (_: Exception) { }
                                }
                            }
                        },
                        onSendClearCache = { sendClearCache() },
                        onAnalytics = { event, params -> FirebaseAnalytics.getInstance(requireContext()).logEvent(event, params) },
                        onApplyDnsToPrefs = { enabled, dns1, dns2 -> applyDnsToPrefs(enabled, dns1, dns2) },
                        onApplyBlockAdsDns = { enabled -> applyBlockAdsDns(enabled) },
                        onSetNotificationClass = { index ->
                            OpenVPNService.setNotificationActivityClass(if (index == 0) DetailActivity::class.java else MainActivity::class.java)
                        },
                        onShowToast = { msgRes -> Toast.makeText(context, getText(msgRes), Toast.LENGTH_SHORT).show() },
                        onShowToastLong = { msgRes -> Toast.makeText(context, getString(msgRes), Toast.LENGTH_LONG).show() }
                    )
                    }
                }
            }
        }
    }

    private fun clearListServerCache(showToast: Boolean): Boolean {
        val activity = activity as? MainActivity
        return if (dataUtil.clearConnectionCache()) {
            if (showToast) Toast.makeText(activity, resources.getString(R.string.setting_clear_cache_success), Toast.LENGTH_SHORT).show()
            sendClearCache()
            true
        } else {
            if (showToast) Toast.makeText(activity, resources.getString(R.string.setting_clear_cache_error), Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun sendClearCache() {
        try {
            requireContext().sendBroadcast(Intent(BaseProvider.ACTION.ACTION_CLEAR_CACHE))
        } catch (_: Exception) {
        }
    }

    private fun applyDnsToPrefs(enabled: Boolean, dns1: String, dns2: String) {
        val editor = PreferenceManager.getDefaultSharedPreferences(requireContext()).edit()
        if (enabled) {
            editor.putBoolean(OscPrefKey.DNS_DO_USE_CUSTOM_SERVER.toString(), true)
            editor.putString(OscPrefKey.DNS_CUSTOM_ADDRESS.toString(), dns1)
            editor.putString(OscPrefKey.DNS_CUSTOM_ADDRESS_SECONDARY.toString(), dns2)
        } else {
            editor.putBoolean(OscPrefKey.DNS_DO_USE_CUSTOM_SERVER.toString(), false)
            editor.remove(OscPrefKey.DNS_CUSTOM_ADDRESS.toString())
            editor.remove(OscPrefKey.DNS_CUSTOM_ADDRESS_SECONDARY.toString())
        }
        editor.apply()
    }

    private fun applyBlockAdsDns(enabled: Boolean) {
        val editor = PreferenceManager.getDefaultSharedPreferences(requireContext()).edit()
        if (enabled) {
            editor.putBoolean(OscPrefKey.DNS_DO_USE_CUSTOM_SERVER.toString(), true)
            editor.putString(OscPrefKey.DNS_CUSTOM_ADDRESS.toString(), FirebaseRemoteConfig.getInstance().getString(getString(R.string.dns_block_ads_primary_cfg_key)))
            editor.putString(OscPrefKey.DNS_CUSTOM_ADDRESS_SECONDARY.toString(), FirebaseRemoteConfig.getInstance().getString(getString(R.string.dns_block_ads_alternative_cfg_key)))
        } else {
            editor.putBoolean(OscPrefKey.DNS_DO_USE_CUSTOM_SERVER.toString(), false)
            editor.remove(OscPrefKey.DNS_CUSTOM_ADDRESS.toString())
            editor.remove(OscPrefKey.DNS_CUSTOM_ADDRESS_SECONDARY.toString())
        }
        editor.apply()
    }
}

private fun isValidIP(value: String): Boolean {
    return value.isNotEmpty() && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isNumericAddress(value) || Patterns.IP_ADDRESS.matcher(value).matches())
}

@Composable
private fun SettingScreen(
    dataUtil: DataUtil,
    isImportToOpenVpn: Boolean,
    hasAds: Boolean,
    onClearCache: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenGetPro: () -> Unit,
    onSendClearCache: () -> Unit,
    onAnalytics: (String, Bundle) -> Unit,
    onApplyDnsToPrefs: (Boolean, String, String) -> Unit,
    onApplyBlockAdsDns: (Boolean) -> Unit,
    onSetNotificationClass: (Int) -> Unit,
    onShowToast: (Int) -> Unit,
    onShowToastLong: (Int) -> Unit,
) {
    val cacheTimes = stringArrayResource(R.array.setting_cache_time).toList()
    val startupScreens = stringArrayResource(R.array.startup_screen).toList()

    var cacheIndex by remember { mutableIntStateOf(dataUtil.getIntSetting(DataUtil.SETTING_CACHE_TIME_KEY, 0).coerceIn(0, (cacheTimes.size - 1).coerceAtLeast(0))) }
    var lastClear by remember { mutableStateOf(dataUtil.getStringSetting(DataUtil.SETTING_CACHE_TIME_KEY, "")) }
    var udpEnabled by remember { mutableStateOf(dataUtil.getBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, true)) }
    var blockAds by remember { mutableStateOf(dataUtil.getBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false)) }
    var customDns by remember { mutableStateOf(dataUtil.getBooleanSetting(DataUtil.USE_CUSTOM_DNS, false)) }
    var dns1 by rememberSaveable { mutableStateOf(dataUtil.getStringSetting(DataUtil.CUSTOM_DNS_IP_1, "8.8.8.8") ?: "8.8.8.8") }
    var dns2 by rememberSaveable { mutableStateOf(dataUtil.getStringSetting(DataUtil.CUSTOM_DNS_IP_2, "") ?: "") }
    var dns1Error by remember { mutableStateOf<String?>(null) }
    var dns2Error by remember { mutableStateOf<String?>(null) }
    var useDomain by remember { mutableStateOf(dataUtil.getBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, false)) }
    var notifySpeed by remember { mutableStateOf(dataUtil.getBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, true)) }
    var startupIndex by remember { mutableIntStateOf(dataUtil.getIntSetting(DataUtil.SETTING_STARTUP_SCREEN, 0).coerceIn(0, (startupScreens.size - 1).coerceAtLeast(0))) }

    fun refreshLastClear() {
        lastClear = dataUtil.getStringSetting(DataUtil.SETTING_CACHE_TIME_KEY, "") ?: ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        // When imported to OpenVPN, DNS/block-ads settings are hidden (match original behavior).

        if (dataUtil.lastVPNConnection != null && startupScreens.isNotEmpty()) {
            SectionTitle(stringResource(R.string.setting_startup_screen))
            Text(
                text = stringResource(R.string.setting_startup_screen_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            DropdownSetting(
                value = startupScreens[startupIndex],
                options = startupScreens,
                onSelect = { idx ->
                    startupIndex = idx
                    dataUtil.setIntSetting(DataUtil.SETTING_STARTUP_SCREEN, idx)
                    val params = Bundle().apply { putString("selected_screen", startupScreens[idx]) }
                    onAnalytics("Change_StartUp_Screen_Setting", params)
                    onSetNotificationClass(idx)
                }
            )
            HorizontalDivider()
        }

        SettingSwitchRow(
            title = stringResource(R.string.enable_notification_speed),
            subtitle = stringResource(R.string.enable_notification_speed_hint),
            checked = notifySpeed,
            onCheckedChange = {
                notifySpeed = it
                dataUtil.setBooleanSetting(DataUtil.SETTING_NOTIFY_SPEED, it)
                onShowToast(R.string.setting_apply_on_next_connection_time)
                val params = Bundle().apply { putString("enabled", it.toString()) }
                onAnalytics("Change_Notify_Speed_Setting", params)
            }
        )
        HorizontalDivider()

        SettingSwitchRow(
            title = stringResource(R.string.udp_setting_label),
            subtitle = stringResource(R.string.udp_setting_hint),
            checked = udpEnabled,
            onCheckedChange = {
                udpEnabled = it
                dataUtil.setBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, it)
                dataUtil.clearConnectionCache()
                refreshLastClear()
                onSendClearCache()
                val params = Bundle().apply { putString("enabled", it.toString()) }
                onAnalytics("Change_Include_UDP_Setting", params)
            }
        )
        HorizontalDivider()

        SettingSwitchRow(
            title = stringResource(R.string.use_domain_label),
            subtitle = stringResource(R.string.use_domain_hint),
            checked = useDomain,
            onCheckedChange = {
                useDomain = it
                dataUtil.setBooleanSetting(DataUtil.USE_DOMAIN_TO_CONNECT, it)
                val params = Bundle().apply { putString("enabled", it.toString()) }
                onAnalytics("Change_Use_Domain_To_Connect_Setting", params)
            }
        )
        HorizontalDivider()

        SectionTitle(stringResource(R.string.setting_cache_label))
        Text(
            text = stringResource(R.string.setting_cache_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        DropdownSetting(
            value = cacheTimes.getOrElse(cacheIndex) { cacheTimes.firstOrNull().orEmpty() },
            options = cacheTimes,
            onSelect = { idx ->
                cacheIndex = idx
                dataUtil.setIntSetting(DataUtil.SETTING_CACHE_TIME_KEY, idx)
                val params = Bundle().apply { putString("selected_cache_value", cacheTimes[idx]) }
                onAnalytics("Change_Cache_Time_Setting", params)
            }
        )
        val autoClearLabel = stringResource(R.string.setting_cache_auto_clear_label)
        val lastClearValue = lastClear
        val lastClearDisplay = if (lastClearValue.isNullOrEmpty()) {
            autoClearLabel
        } else {
            val formatted = try {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(java.util.Date(lastClearValue.toLong()))
            } catch (_: Exception) {
                null
            }
            if (formatted == null) autoClearLabel else "$autoClearLabel: $formatted"
        }
        Text(
            text = lastClearDisplay,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Button(onClick = { onClearCache(); refreshLastClear() }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.setting_cache_clear))
        }
        HorizontalDivider()

        if (!isImportToOpenVpn) {
        SettingSwitchRow(
            title = stringResource(R.string.block_ads_setting_label),
            subtitle = stringResource(R.string.block_ads_setting_hint),
            checked = blockAds,
            onCheckedChange = { enabled ->
                if (hasAds && enabled) {
                    onShowToastLong(R.string.feature_available_in_pro)
                    return@SettingSwitchRow
                }
                blockAds = enabled
                onShowToast(R.string.setting_apply_on_next_connection_time)
                if (enabled) {
                    if (customDns) {
                        customDns = false
                        dataUtil.setBooleanSetting(DataUtil.USE_CUSTOM_DNS, false)
                    }
                    dns1Error = null; dns2Error = null
                    onApplyBlockAdsDns(true)
                } else {
                    onApplyBlockAdsDns(false)
                }
                dataUtil.setBooleanSetting(DataUtil.SETTING_BLOCK_ADS, enabled)
                val params = Bundle().apply { putString("enabled", enabled.toString()) }
                onAnalytics("Change_Block_Ads_Setting", params)
            }
        )
        HorizontalDivider()

        SettingSwitchRow(
            title = stringResource(R.string.dns_setting_label),
            subtitle = stringResource(R.string.dns_setting_hint),
            checked = customDns,
            onCheckedChange = { enabled ->
                customDns = enabled
                dataUtil.setBooleanSetting(DataUtil.USE_CUSTOM_DNS, enabled)
                if (enabled) {
                    if (blockAds) {
                        blockAds = false
                        dataUtil.setBooleanSetting(DataUtil.SETTING_BLOCK_ADS, false)
                    }
                    onApplyDnsToPrefs(true, dns1, dns2)
                } else {
                    dns1Error = null; dns2Error = null
                    onApplyDnsToPrefs(false, dns1, dns2)
                }
                val params = Bundle().apply { putString("enabled", enabled.toString()) }
                onAnalytics("Change_Custom_DNS_Setting", params)
            }
        )
        if (customDns) {
            OutlinedTextField(
                value = dns1,
                onValueChange = { dns1 = it; dns1Error = null },
                label = { Text(stringResource(R.string.dns_ip_1)) },
                placeholder = { Text(stringResource(R.string.dns_ip_1_hint)) },
                isError = dns1Error != null,
                supportingText = { dns1Error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = dns2,
                onValueChange = { dns2 = it; dns2Error = null },
                label = { Text(stringResource(R.string.dns_ip_2)) },
                placeholder = { Text(stringResource(R.string.dns_ip_2_hint)) },
                isError = dns2Error != null,
                supportingText = { dns2Error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true
            )
            val dns1ErrText = "Invalid IP address"
            val dns2ErrText = "Invalid IP address" 
            Button(
                onClick = {
                    var ok = true
                    if (!isValidIP(dns1)) { dns1Error = dns1ErrText; ok = false }
                    if (dns2.isNotEmpty() && !isValidIP(dns2)) { dns2Error = dns2ErrText; ok = false }
                    if (ok) {
                        dataUtil.setStringSetting(DataUtil.CUSTOM_DNS_IP_1, dns1)
                        dataUtil.setStringSetting(DataUtil.CUSTOM_DNS_IP_2, dns2)
                        onApplyDnsToPrefs(true, dns1, dns2)
                        dns1Error = null; dns2Error = null
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
        HorizontalDivider()
        }

        SectionTitle(stringResource(R.string.help) + " / " + stringResource(R.string.about))
        if (hasAds) {
            NavRow(title = stringResource(R.string.get_pro_version), onClick = onOpenGetPro)
        }
        NavRow(title = stringResource(R.string.help), onClick = onOpenHelp)
        NavRow(title = stringResource(R.string.about), onClick = onOpenAbout)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NavRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownSetting(
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}
