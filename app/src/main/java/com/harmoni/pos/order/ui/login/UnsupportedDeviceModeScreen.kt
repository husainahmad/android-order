package com.harmoni.pos.order.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentResultListener
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.remote.DeviceAddressManager
import com.harmoni.pos.order.ui.common.DeviceAddressDialogFragment
import com.harmoni.pos.order.util.findFragmentActivity

@Composable
fun UnsupportedDeviceModeScreen(
    mode: String,
    onChangeDeviceAddress: () -> Unit,
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val label = modeLabel(mode)

    DisposableEffect(activity, lifecycleOwner) {
        val manager = activity?.supportFragmentManager
        val listener = FragmentResultListener { _, _ -> onBackToSignIn() }
        manager?.setFragmentResultListener(
            DeviceAddressDialogFragment.REQUEST_KEY,
            lifecycleOwner,
            listener,
        )
        onDispose {
            manager?.clearFragmentResultListener(DeviceAddressDialogFragment.REQUEST_KEY)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.unsupported_mode_title),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.unsupported_mode_message, label),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.unsupported_mode_current_mode, label),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                R.string.unsupported_mode_address,
                DeviceAddressManager.get(),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onChangeDeviceAddress,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                Text(stringResource(R.string.change_device_address))
            }
            TextButton(onClick = onBackToSignIn) {
                Text(stringResource(R.string.back_to_sign_in))
            }
        }
    }
}

@Composable
private fun modeLabel(mode: String): String = when (mode) {
    DeviceConfiguration.MODE_CASHIER_POS -> stringResource(R.string.device_mode_cashier_pos)
    DeviceConfiguration.MODE_TABLE_ORDER -> stringResource(R.string.device_mode_table_order)
    DeviceConfiguration.MODE_SELF_ORDER_KIOSK ->
        stringResource(R.string.device_mode_self_order_kiosk)
    DeviceConfiguration.MODE_QUICK_ORDER -> stringResource(R.string.device_mode_quick_order)
    "" -> stringResource(R.string.device_mode_unknown)
    else -> mode
}
