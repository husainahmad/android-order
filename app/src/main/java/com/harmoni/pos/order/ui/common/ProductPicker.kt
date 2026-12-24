package com.harmoni.pos.order.ui.common

import androidx.fragment.app.FragmentManager
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.SelectedComboComponent
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.ui.orderform.ProductDetailDialog

typealias OnProductAdded = (
    Product,
    Sku,
    List<SelectedCustomization>,
    List<SelectedComboComponent>,
    Int,
    String?,
) -> Unit

fun openProductDetail(
    manager: FragmentManager?,
    product: Product,
    loadCustomizations: (Int, ProductCustomizationCallback) -> Unit,
    onAdd: OnProductAdded,
) {
    if (manager == null) return
    // A combo always needs its components picked, even with a single SKU and no
    // customizations, because the menu service rejects a combo with a required
    // group left empty.
    if (product.isCombo) {
        showProductDetail(manager, product, emptyList(), onAdd)
        return
    }
    loadCustomizations(
        product.id,
        object : ProductCustomizationCallback {
            override fun onSuccess(data: List<ProductCustomization>) {
                showProductDetail(manager, product, data, onAdd)
            }

            override fun onError(message: String?) {
                showProductDetail(manager, product, emptyList(), onAdd)
            }
        },
    )
}

fun showProductDetail(
    manager: FragmentManager,
    product: Product,
    customizations: List<ProductCustomization>,
    onAdd: OnProductAdded,
) {
    val skus = product.skus.orEmpty()
    if (!product.isCombo && customizations.isEmpty() && skus.size == 1) {
        onAdd(product, skus[0], emptyList(), emptyList(), 1, null)
        return
    }
    val dialog = ProductDetailDialog()
    dialog.setProduct(product)
    dialog.setCustomizations(customizations)
    dialog.setInitialNote("")
    dialog.setOnSkuListener(
        object : ProductDetailDialog.OnSkuListener {
            override fun onAdd(
                product: Product,
                sku: Sku,
                customizations: List<SelectedCustomization>,
                comboSelections: List<SelectedComboComponent>,
                quantity: Int,
                note: String?,
            ) {
                onAdd(product, sku, customizations, comboSelections, quantity, note)
            }
        },
    )
    dialog.show(manager, "product_detail")
}
