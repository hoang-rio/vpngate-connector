package vn.unlimit.vpngate.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.ui.theme.HubTheme

class HelpFragment : Fragment() {
    private val minContentLength = 50
    private val minNameLength = 10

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
                        HelpScreen(
                            minNameLength = minNameLength,
                            minContentLength = minContentLength,
                            onSend = { name, content -> sendHelp(name, content) }
                        )
                    }
                }
            }
        }
    }

    private fun sendHelp(name: String, content: String) {
        try {
            val subject = resources.getString(R.string.help_request_from) + " " + name
            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse(
                    String.format(
                        "mailto:support@vpngate-connector.com?subject=%s&body=%s",
                        subject,
                        content
                    )
                )
            }
            startActivity(Intent.createChooser(mailIntent, resources.getString(R.string.send_email)))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, resources.getString(R.string.email_error_fix), Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun HelpScreen(
    minNameLength: Int,
    minContentLength: Int,
    onSend: (String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val nameError = name.length < minNameLength
    val contentError = content.length < minContentLength

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = stringResource(R.string.help), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.name_hint, minNameLength)) },
            isError = showErrors && nameError,
            supportingText = {
                if (showErrors && nameError) Text(stringResource(R.string.name_error_message, minNameLength))
            },
            singleLine = true
        )
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.content_hint, minContentLength)) },
            isError = showErrors && contentError,
            supportingText = {
                if (showErrors && contentError) Text(stringResource(R.string.content_error_message, minContentLength))
            },
            minLines = 5
        )
        Button(
            onClick = {
                showErrors = true
                if (!nameError && !contentError) onSend(name, content)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.btn_send))
        }
    }
}
