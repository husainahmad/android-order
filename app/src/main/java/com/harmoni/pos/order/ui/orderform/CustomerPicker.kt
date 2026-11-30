package com.harmoni.pos.order.ui.orderform

import androidx.fragment.app.FragmentManager
import com.harmoni.pos.order.data.model.Customer

private const val CUSTOMER_PICKER_TAG = "customer_picker"

fun showCustomerPicker(
    manager: FragmentManager?,
    onSelect: (Customer) -> Unit,
    onClear: () -> Unit,
) {
    if (manager == null) return
    val dialog = CustomerPickerDialogFragment()
    dialog.setOnCustomerListener(
        object : CustomerPickerDialogFragment.OnCustomerListener {
            override fun onSelect(customer: Customer) = onSelect(customer)
            override fun onClear() = onClear()
        },
    )
    dialog.show(manager, CUSTOMER_PICKER_TAG)
}
