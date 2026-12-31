package vn.unlimit.vpngate.fragment

import android.os.Bundle
import android.text.Html
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.MainActivity
import vn.unlimit.vpngate.ui.theme.HubTheme
import java.io.IOException

class PrivacyPolicyFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val mainActivity = activity as? MainActivity
        val html = readTextFromResource().removeHtmlHeadTitleAndStyle()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme {
                    PrivacyPolicyScreen(
                        html = html,
                        onAccept = {
                            App.instance!!.dataUtil!!.isAcceptedPrivacyPolicy = true
                            mainActivity?.restartApp()
                        },
                        onDecline = { mainActivity?.finish() }
                    )
                }
            }
        }
    }

    private fun readTextFromResource(): String {
        return try {
            resources.openRawResource(R.raw.privacy_policy).use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: IOException) {
            e.printStackTrace()
            ""
        }
    }

    private fun String.removeHtmlHeadTitleAndStyle(): String =
        replace(Regex("<title[^>]*>.*?</title>", RegexOption.IGNORE_CASE), "")
            .replace(
                Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                ""
            )
}

@Composable
private fun PrivacyPolicyScreen(
    html: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { context ->
                val scroll = android.widget.ScrollView(context)
                val tv = TextView(context).apply {
                    movementMethod = LinkMovementMethod.getInstance()
                    setTextIsSelectable(true)
                    val p = (16 * context.resources.displayMetrics.density).toInt()
                    setPadding(p, p, p, p)
                }
                scroll.addView(tv)
                scroll
            },
            update = { scrollView ->
                val textView = scrollView.getChildAt(0) as TextView
                val isNight = (scrollView.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
                textView.setTextColor(if (isNight) android.graphics.Color.parseColor("#E6EAF2") else android.graphics.Color.parseColor("#171C24"))
                textView.setLinkTextColor(if (isNight) android.graphics.Color.parseColor("#7BA2FF") else android.graphics.Color.parseColor("#1B4ED8"))
                textView.text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
            }
        )
        Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.btn_accept))
                }
                Button(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC62828),
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.btn_decide))
                }
            }
        }
    }
    }
}
