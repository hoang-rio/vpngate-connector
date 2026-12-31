package vn.unlimit.vpngate.fragment.paidserver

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.SignUpActivity
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.UserViewModel
import java.util.regex.Pattern

class ChangePassFragment : Fragment() {
    private var userViewModel: UserViewModel? = null
    private val loadingDialog = LoadingDialog.newInstance()
    private var currentPassword by mutableStateOf("")
    private var newPassword by mutableStateOf("")
    private var reNewPassword by mutableStateOf("")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    ChangePassScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    private fun bindViewModel() {
        userViewModel = ViewModelProvider(this)[UserViewModel::class.java]
        userViewModel!!.isLoading.observe(viewLifecycleOwner) {
            if (it) {
                loadingDialog.show(parentFragmentManager, LoadingDialog::class.java.name)
                return@observe
            }
            if (loadingDialog.isVisible) {
                loadingDialog.dismiss()
            }
        }
    }

    private fun submit() {
        try {
            if (currentPassword.isEmpty()) throw Exception(getString(R.string.validate_field_cannot_empty, getString(R.string.prompt_password)))
            if (newPassword.isEmpty()) throw Exception(getString(R.string.validate_field_cannot_empty, getString(R.string.prompt_new_password)))
            if (reNewPassword.isEmpty()) throw Exception(getString(R.string.validate_field_cannot_empty, getString(R.string.prompt_re_new_password)))
            val matcher = Pattern.compile(SignUpActivity.PASSWORD_REGEX).matcher(newPassword)
            if (!matcher.matches()) throw Exception(getString(R.string.new_password_is_invalid))
            if (currentPassword == newPassword) throw Exception(getString(R.string.new_password_must_not_same_as_current_password))
            if (newPassword != reNewPassword) throw Exception(getString(R.string.re_type_password_does_not_match))
            userViewModel?.changePass(currentPassword, newPassword, requireActivity())
        } catch (ex: Exception) {
            Toast.makeText(requireContext(), ex.message.toString(), Toast.LENGTH_SHORT).show()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ChangePassScreen() {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PasswordField(value = currentPassword, onValueChange = { currentPassword = it }, label = stringResource(R.string.prompt_password))
                        PasswordField(value = newPassword, onValueChange = { newPassword = it }, label = stringResource(R.string.prompt_new_password))
                        PasswordField(value = reNewPassword, onValueChange = { reNewPassword = it }, label = stringResource(R.string.prompt_re_new_password))
                        Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
    }

    @Composable
    private fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
