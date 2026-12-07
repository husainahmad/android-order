package com.harmoni.pos.order.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.harmoni.pos.order.R
import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import com.harmoni.pos.order.util.DialogFrame
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DeviceAddressDialogFragment : DialogFragment() {

    @Inject
    lateinit var deviceStore: DeviceStore

    companion object {
        const val REQUEST_KEY = "device_address"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCancelable(true)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val composeView = ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KopiHarmoniTheme {
                    DeviceAddressDialogBody(
                        initialAddress = deviceStore.address(),
                        onSave = { address -> saveAddress(address) },
                    )
                }
            }
        }
        return DialogFrame.wrap(inflater.context, composeView) ?: composeView
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        val metrics = resources.displayMetrics
        val width = minOf((metrics.widthPixels * 0.82f).toInt(), (560 * metrics.density).toInt())
        window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        DialogFrame.dimBehind(window, 0.35f)
        dialog?.setCanceledOnTouchOutside(true)
    }

    private fun saveAddress(value: String) {
        val address = value.trim()
        if (address.isEmpty()) return
        deviceStore.saveAddress(address)
        deviceStore.clearMode()
        parentFragmentManager.setFragmentResult(REQUEST_KEY, Bundle())
        dismiss()
    }
}

@Composable
fun DeviceAddressDialogBody(
    initialAddress: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var showError by remember { mutableStateOf(false) }

    fun save() {
        if (address.isBlank()) {
            showError = true
            return
        }
        onSave(address.trim())
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
    ) {
        Text(
            text = stringResource(R.string.device_address),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.device_address_dialog_message),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = address,
            onValueChange = { value ->
                address = value
                showError = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            label = { Text(stringResource(R.string.device_address_hint)) },
            singleLine = true,
            isError = showError,
            supportingText = if (showError) {
                { Text(stringResource(R.string.device_address_required)) }
            } else {
                null
            },
            trailingIcon = if (address.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { address = "" }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
        )
        Button(
            onClick = { save() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(top = 16.dp),
            enabled = address.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Text(stringResource(R.string.save))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceAddressDialogBodyPreview() {
    KopiHarmoniTheme(darkTheme = false) {
        DeviceAddressDialogBody(
            initialAddress = "TABLET-01",
            onSave = {},
        )
    }
}
