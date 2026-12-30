package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.DialogFragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.models.ExcludedApp
import vn.unlimit.vpngate.ui.theme.HubTheme

class AppSelectionDialog : DialogFragment() {

    private var listener: AppSelectionListener? = null
    private var excludedApps: List<ExcludedApp> = emptyList()
    private var originalExcludedApps: List<ExcludedApp> = emptyList()
    private var isLoadingCancelled = false

    interface AppSelectionListener {
        fun onAppsSelected(apps: List<ExcludedApp>)
    }

    fun setAppSelectionListener(listener: AppSelectionListener) {
        this.listener = listener
    }

    fun setExcludedApps(excludedApps: List<ExcludedApp>) {
        this.excludedApps = excludedApps
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.setTitle(getString(R.string.add_apps_to_exclude))
        dialog.setCanceledOnTouchOutside(false)
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        originalExcludedApps = excludedApps.toList()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        AppSelectionScreen(
                            excludedApps = excludedApps,
                            originalExcludedApps = originalExcludedApps,
                            loadApps = { getInstalledAppsSafe() },
                            onCancel = {
                                isLoadingCancelled = true
                                dismiss()
                            },
                            onApply = { selected ->
                                listener?.onAppsSelected(selected)
                                dismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val rootView = view ?: return
        val dialogWidth = (resources.displayMetrics.widthPixels * REGULAR_DIALOG_WIDTH_RATIO).toInt()
        val screenHeight = resources.displayMetrics.heightPixels
        rootView.measure(
            View.MeasureSpec.makeMeasureSpec(dialogWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val desiredHeight = rootView.measuredHeight
        if (desiredHeight <= screenHeight) {
            dialog?.window?.setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        } else {
            dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }

    private fun getInstalledAppsSafe(): List<ExcludedApp> {
        return try {
            getInstalledApps()
        } catch (e: Exception) {
            e.printStackTrace()
            if (!isLoadingCancelled && isAdded && activity != null) {
                requireActivity().runOnUiThread {
                    if (!isLoadingCancelled && isAdded && activity != null) {
                        Toast.makeText(context, "Error loading apps", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            emptyList()
        }
    }

    @Suppress("QueryPermissionsNeeded")
    private fun getInstalledApps(): List<ExcludedApp> {
        val pm = requireContext().packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return apps.filter { appInfo ->
            appInfo.packageName != requireContext().packageName
        }.map { appInfo ->
            ExcludedApp(
                packageName = appInfo.packageName,
                appName = pm.getApplicationLabel(appInfo).toString()
            )
        }.sortedBy { it.appName }
    }

    companion object {
        private const val REGULAR_DIALOG_WIDTH_RATIO = 0.9f
    }
}

@Composable
private fun AppSelectionScreen(
    excludedApps: List<ExcludedApp>,
    originalExcludedApps: List<ExcludedApp>,
    loadApps: () -> List<ExcludedApp>,
    onCancel: () -> Unit,
    onApply: (List<ExcludedApp>) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var allApps by remember { mutableStateOf<List<ExcludedApp>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedPackages by remember { mutableStateOf(excludedApps.map { it.packageName }.toSet()) }

    LaunchedEffect(Unit) {
        val apps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadApps() }
        allApps = apps
        loading = false
    }

    val filtered = remember(allApps, query) {
        if (query.isEmpty()) allApps
        else allApps.filter { it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
    }
    val originalPackages = remember(originalExcludedApps) { originalExcludedApps.map { it.packageName }.toSet() }
    val hasChanges = selectedPackages != originalPackages

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = stringResource(R.string.exclude_apps_text, selectedPackages.size), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
        if (!loading) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = selectedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPackages = if (checked) selectedPackages - app.packageName else selectedPackages + app.packageName
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AndroidView(
                                modifier = Modifier.size(40.dp),
                                factory = { context -> ImageView(context) },
                                update = { imageView ->
                                    try {
                                        val pm = imageView.context.packageManager
                                        imageView.setImageDrawable(pm.getApplicationIcon(app.packageName))
                                    } catch (_: Exception) {
                                        imageView.setImageResource(R.drawable.ic_setting_black)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(text = app.appName, style = MaterialTheme.typography.bodyLarge)
                                Text(text = app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedPackages = if (isChecked) selectedPackages + app.packageName else selectedPackages - app.packageName
                                }
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button(onClick = {
                val selected = allApps.filter { selectedPackages.contains(it.packageName) }
                onApply(selected)
            }, enabled = !loading && hasChanges, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.apply))
            }
        }
    }
}
