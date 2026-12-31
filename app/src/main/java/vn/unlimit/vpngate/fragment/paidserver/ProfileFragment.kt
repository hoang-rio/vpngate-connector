package vn.unlimit.vpngate.fragment.paidserver

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.DatePicker
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import vn.unlimit.vpngate.R
import vn.unlimit.vpngate.activities.paid.PaidServerActivity
import vn.unlimit.vpngate.dialog.LoadingDialog
import vn.unlimit.vpngate.request.RequestListener
import vn.unlimit.vpngate.ui.theme.HubTheme
import vn.unlimit.vpngate.ui.theme.HubUiContext
import vn.unlimit.vpngate.viewmodels.UserViewModel
import java.util.Calendar

class ProfileFragment : Fragment(), DatePickerDialog.OnDateSetListener {
    private var timeZonesDisplay: Array<out String>? = null
    private var timeZonesValue: Array<out String>? = null
    private var datePickerDialog: DatePickerDialog? = null
    private val calendar = Calendar.getInstance()
    private val loadingDialog = LoadingDialog.newInstance()
    private var userViewModel: UserViewModel? = null

    private var username by mutableStateOf("")
    private var email by mutableStateOf("")
    private var fullName by mutableStateOf("")
    private var birthday by mutableStateOf("")
    private var timezone by mutableStateOf("")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        timeZonesDisplay = resources.getStringArray(R.array.list_time_zone_display)
        timeZonesValue = resources.getStringArray(R.array.list_time_zone_value)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HubTheme(context = HubUiContext.PAID) {
                    ProfileScreen()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViewModel()
    }

    private fun bindViewModel() {
        userViewModel = (activity as PaidServerActivity).userViewModel
        userViewModel?.isLoading?.observe(viewLifecycleOwner) {
            if (it) {
                loadingDialog.show(requireActivity().supportFragmentManager, LoadingDialog::class.java.name)
                return@observe
            }
            if (loadingDialog.isVisible) {
                loadingDialog.dismiss()
            }
        }
        username = userViewModel?.userInfo?.value?.username.orEmpty()
        email = userViewModel?.userInfo?.value?.email.orEmpty()
        fullName = userViewModel?.userInfo?.value?.fullname.orEmpty()
        val bd = userViewModel?.userInfo?.value?.birthday
        if (!bd.isNullOrEmpty()) {
            val dateArr = bd.split("/")
            if (dateArr.size == 3) {
                calendar.set(Calendar.YEAR, dateArr[2].toInt())
                calendar.set(Calendar.MONTH, dateArr[1].toInt() - 1)
                calendar.set(Calendar.DATE, dateArr[0].toInt())
            }
            birthday = bd
        }
        timezone = userViewModel?.userInfo?.value?.timeZone.orEmpty()
        datePickerDialog = DatePickerDialog(
            requireContext(),
            this,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE)
        )
    }

    private fun showDatePicker() {
        datePickerDialog?.show()
    }

    private fun checkDigit(number: Int): String = if (number <= 9) "0$number" else number.toString()

    @SuppressLint("SetTextI18n")
    override fun onDateSet(view: DatePicker?, year: Int, month: Int, dayOfMonth: Int) {
        birthday = "${checkDigit(dayOfMonth)}/${checkDigit(month + 1)}/$year"
    }

    private fun normalizeTimeZone() {
        if (timezone.isEmpty()) return
        val tmpArray = timezone.split(": ")
        if (tmpArray.size == 2) {
            timezone = tmpArray[1]
        }
    }

    private fun save() {
        var errorMsg: CharSequence? = null
        normalizeTimeZone()
        when (true) {
            fullName.isEmpty() -> errorMsg = getString(R.string.validate_field_cannot_empty, getText(R.string.prompt_full_name))
            birthday.isEmpty() -> errorMsg = getString(R.string.validate_field_cannot_empty, getText(R.string.prompt_birthday))
            timezone.isEmpty() -> errorMsg = getString(R.string.validate_field_cannot_empty, getText(R.string.prompt_timezone))
            (timeZonesValue?.indexOf(timezone) == -1) -> errorMsg = getText(R.string.invalid_timezone)
            else -> {}
        }
        if (errorMsg != null) {
            Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
            return
        }
        userViewModel?.updateProfile(fullName, birthday, timezone, object : RequestListener {
            override fun onSuccess(result: Any?) {
                Toast.makeText(requireContext(), getText(R.string.update_profile_success), Toast.LENGTH_SHORT).show()
                userViewModel?.fetchUser(forceFetch = true)
                if (loadingDialog.isVisible) loadingDialog.dismiss()
                findNavController().popBackStack()
            }

            override fun onError(error: String?) {
                Toast.makeText(requireContext(), getText(R.string.update_profile_error), Toast.LENGTH_SHORT).show()
                if (loadingDialog.isVisible) loadingDialog.dismiss()
            }
        })
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ProfileScreen() {
        val tzOptions = remember { (timeZonesDisplay?.toList() ?: emptyList()) }
        var tzExpanded by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                OutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(value = username, onValueChange = {}, label = { Text(stringResource(R.string.prompt_user)) }, enabled = false, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = {}, label = { Text(stringResource(R.string.prompt_email)) }, enabled = false, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(stringResource(R.string.prompt_full_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = birthday,
                            onValueChange = {},
                            label = { Text(stringResource(R.string.prompt_birthday)) },
                            readOnly = true,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                androidx.compose.material3.TextButton(onClick = { showDatePicker() }) { Text("📅") }
                            }
                        )
                        ExposedDropdownMenuBox(expanded = tzExpanded, onExpandedChange = { tzExpanded = it }) {
                            OutlinedTextField(
                                value = timezone,
                                onValueChange = { timezone = it; tzExpanded = true },
                                label = { Text(stringResource(R.string.prompt_timezone)) },
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true).fillMaxWidth()
                            )
                            val filtered = tzOptions.filter { it.contains(timezone, ignoreCase = true) || timezone.isBlank() }
                            if (filtered.isNotEmpty()) {
                                ExposedDropdownMenu(expanded = tzExpanded, onDismissRequest = { tzExpanded = false }) {
                                    filtered.take(30).forEach { option ->
                                        DropdownMenuItem(text = { Text(option) }, onClick = {
                                            timezone = option
                                            normalizeTimeZone()
                                            tzExpanded = false
                                        })
                                    }
                                }
                            }
                        }
                        Button(onClick = { save() }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
    }
}
