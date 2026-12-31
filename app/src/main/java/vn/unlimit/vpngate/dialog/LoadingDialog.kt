package vn.unlimit.vpngate.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.ui.theme.HubTheme

class LoadingDialog : DialogFragment() {
    private var loadingText: String? = null

    companion object {
        fun newInstance(loadingText: String): LoadingDialog {
            val loadingDialog = LoadingDialog()
            loadingDialog.loadingText = loadingText
            return loadingDialog
        }

        fun newInstance(): LoadingDialog {
            val loadingDialog = LoadingDialog()
            loadingDialog.loadingText = App.instance!!.getString(R.string.default_loading_text)
            return loadingDialog
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    Surface(shape = MaterialTheme.shapes.medium) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(text = loadingText.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        try {
            dialog.setCanceledOnTouchOutside(false)
            dialog.window?.requestFeature(Window.FEATURE_NO_TITLE)
            dialog.window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            )
        } catch (_: Exception) {
        }
        return dialog
    }

    private fun safeShow(manager: FragmentManager, tag: String? = LoadingDialog::class.java.name): Boolean {
        if (isAdded || manager.isStateSaved) {
            return false
        }
        if (tag != null && manager.findFragmentByTag(tag) != null) {
            return false
        }
        return try {
            super.show(manager, tag)
            true
        } catch (_: IllegalStateException) {
            false
        }
    }

    override fun show(manager: FragmentManager, tag: String?) {
        safeShow(manager, tag)
    }
}
