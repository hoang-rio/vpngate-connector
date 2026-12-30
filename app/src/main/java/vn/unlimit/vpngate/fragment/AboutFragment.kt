package vn.unlimit.vpngate.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import vn.unlimit.vpngate.BuildConfig
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.ui.theme.HubTheme

class AboutFragment : Fragment() {
    companion object {
        const val TAG = "AboutFragment"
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
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        AboutScreen(
                            versionName = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE,
                            onOpenUrl = ::openUrl
                        )
                    }
                }
            }
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (th: Throwable) {
            Log.e(TAG, "Got error when open url", th)
        }
    }
}

@Composable
private fun AboutScreen(versionName: String, versionCode: Int, onOpenUrl: (String) -> Unit) {
    val appName = stringResource(R.string.app_name)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 7.dp, end = 7.dp, top = 20.dp, bottom = 16.dp),
    ) {
        Text(
            text = appName,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.version), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$versionName ($versionCode)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 7.dp)
            )
        }

        SectionHeading(text = stringResource(R.string.about), topPadding = 10)
        Text(
            text = stringResource(R.string.about_html, appName),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 10.dp)
        )
        LinkText(text = stringResource(R.string.vpn_gate_link), onOpenUrl = onOpenUrl)

        SectionHeading(text = stringResource(R.string.license), topPadding = 10)
        Text(
            text = stringResource(R.string.license_html, appName),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 10.dp)
        )

        SubHeading(text = stringResource(R.string.license_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_link), onOpenUrl = onOpenUrl)

        SubHeading(text = stringResource(R.string.license_glide_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_glide_link), onOpenUrl = onOpenUrl)

        SubHeading(text = stringResource(R.string.license_sstp_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_sstp_link), onOpenUrl = onOpenUrl)

        SubHeading(text = stringResource(R.string.license_softether_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_softether_link), onOpenUrl = onOpenUrl)

        SubHeading(text = stringResource(R.string.license_openssl_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_openssl_link), onOpenUrl = onOpenUrl)

        SubHeading(text = stringResource(R.string.license_full_notice_label), topPadding = 10)
        LinkText(text = stringResource(R.string.license_full_notice_link), onOpenUrl = onOpenUrl)
    }
}

@Composable
private fun SectionHeading(text: String, topPadding: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = topPadding.dp)
    )
}

@Composable
private fun SubHeading(text: String, topPadding: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = topPadding.dp)
    )
}

@Composable
private fun LinkText(text: String, onOpenUrl: (String) -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 5.dp).clickable { onOpenUrl(text) }
    )
}
