package com.harmoni.pos.order.ui.orderform

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.ComboSelection
import com.harmoni.pos.order.data.model.CustomizationOption
import com.harmoni.pos.order.data.model.CustomizationSelection
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductComboGroup
import com.harmoni.pos.order.data.model.ProductComboGroupItem
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.SelectedComboComponent
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import com.harmoni.pos.order.util.CurrencyUtils

class ProductDetailDialog : BottomSheetDialogFragment() {

    interface OnSkuListener {
        fun onAdd(
            product: Product,
            sku: Sku,
            customizations: List<@JvmSuppressWildcards SelectedCustomization>,
            comboSelections: List<@JvmSuppressWildcards SelectedComboComponent>,
            quantity: Int,
            note: String?,
        )
    }

    private var product: Product? = null
    private var customizations: List<ProductCustomization> = emptyList()
    private var initialNote: String = ""
    private var listener: OnSkuListener? = null

    fun setProduct(product: Product) {
        this.product = product
    }

    fun setCustomizations(customizations: List<ProductCustomization>) {
        this.customizations = customizations
    }

    fun setInitialNote(note: String?) {
        this.initialNote = note.orEmpty()
    }

    fun setOnSkuListener(listener: OnSkuListener) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        val currentProduct = product
        if (currentProduct != null) {
            val groups = customizations
            val note = initialNote
            val skuListener = listener
            setContent {
                KopiHarmoniTheme {
                    ProductDetailContent(
                        product = currentProduct,
                        customizations = groups,
                        initialNote = note,
                        onAdd = { sku, selected, combos, quantity, lineNote ->
                            skuListener?.onAdd(
                                currentProduct,
                                sku,
                                selected,
                                combos,
                                quantity,
                                lineNote,
                            )
                        },
                        onDismiss = { dismiss() },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val dialog = dialog as? BottomSheetDialog ?: return
        val sheet = dialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet,
        ) ?: return
        val params = sheet.layoutParams
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        sheet.layoutParams = params
        val maxHeight = (resources.displayMetrics.heightPixels * 0.86f).toInt()
        sheet.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    sheet.viewTreeObserver.removeOnPreDrawListener(this)
                    if (sheet.height > maxHeight) {
                        val lp = sheet.layoutParams
                        lp.height = maxHeight
                        sheet.layoutParams = lp
                    }
                    return true
                }
            },
        )
        val behavior = BottomSheetBehavior.from(sheet)
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
        behavior.skipCollapsed = true
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailContent(
    product: Product,
    customizations: List<ProductCustomization>,
    initialNote: String,
    onAdd: (
        Sku,
        List<SelectedCustomization>,
        List<SelectedComboComponent>,
        Int,
        String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val isCombo = product.isCombo
    val comboGroups = remember(product.id) { product.sortedComboGroups }
    val skus = product.skus.orEmpty().filter { it.isOrderable() }

    var selectedSku by remember {
        mutableStateOf<Sku?>(if (isCombo && skus.size > 1) null else skus.firstOrNull())
    }
    var quantity by remember { mutableIntStateOf(1) }
    var note by rememberSaveable { mutableStateOf(initialNote) }
    val selection = remember { CustomizationSelection() }
    val combos = remember { ComboSelection() }
    var version by remember { mutableIntStateOf(0) }

    val resolved = remember(version, customizations) { selection.resolved(customizations) }
    val unmet = remember(version, customizations) {
        selection.unmetRequirements(customizations)
    }
    val pendingCombo = remember(version, comboGroups) { combos.resolved(comboGroups) }
    val unmetCombo = remember(version, comboGroups) { combos.unmetRequirements(comboGroups) }
    val surcharge = resolved.sumOf { it.price * it.quantity }
    val comboExtra = pendingCombo.sumOf { it.lineExtra }
    val lineTotal = ((selectedSku?.price ?: 0.0) + surcharge + comboExtra) * quantity
    val ready = selectedSku != null && if (isCombo) unmetCombo.isEmpty() else unmet.isEmpty()

    fun changed() {
        version++
    }

    val displayName = if (isCombo) {
        buildString {
            append(product.name)
            append(" · ").append(stringResource(R.string.combo_badge))
        }
    } else {
        product.name
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitle = buildString {
                        append(
                            CurrencyUtils.formatRp(
                                selectedSku?.price ?: skus.firstOrNull()?.price ?: 0.0,
                            ),
                        )
                        if (skus.size > 1 && selectedSku != null) {
                            append(" · ").append(selectedSku?.name)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (skus.size > 1) {
                    Text(
                        text = stringResource(R.string.select_variant),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        skus.forEach { sku ->
                            FilterChip(
                                selected = selectedSku?.id == sku.id,
                                onClick = {
                                    selectedSku = if (selectedSku?.id == sku.id) null else sku
                                    selection.clear()
                                    changed()
                                },
                                label = {
                                    Text(
                                        "${sku.name} · ${CurrencyUtils.formatRp(sku.price)}",
                                    )
                                },
                            )
                        }
                    }
                }

                if (isCombo) {
                    val locked = skus.size > 1 && selectedSku == null
                    comboGroups.forEach { group ->
                        ComboGroupSection(
                            group = group,
                            selection = combos,
                            locked = locked,
                            onChange = ::changed,
                        )
                    }
                } else {
                    customizations.forEach { group ->
                        CustomizationGroup(
                            group = group,
                            selection = selection,
                            onChange = ::changed,
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.kitchen_note)) },
                    placeholder = { Text(stringResource(R.string.kitchen_note_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { if (quantity > 1) quantity-- },
                        enabled = quantity > 1,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.remove),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = quantity.toString(),
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedButton(
                        onClick = { quantity++ },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Button(
                    onClick = {
                        val sku = selectedSku ?: return@Button
                        onAdd(
                            sku,
                            if (isCombo) emptyList() else resolved,
                            if (isCombo) pendingCombo else emptyList(),
                            quantity,
                            note.trim().ifEmpty { null },
                        )
                        onDismiss()
                    },
                    enabled = ready,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                        .height(52.dp),
                ) {
                    Text(
                        text = stringResource(R.string.add_to_order) +
                            " · " + CurrencyUtils.formatRp(lineTotal),
                    )
                }
            }
        }
    }
}

@Composable
private fun ComboGroupSection(
    group: ProductComboGroup,
    selection: ComboSelection,
    locked: Boolean,
    onChange: () -> Unit,
) {
    Column(Modifier.padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = group.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = comboGroupHint(group),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (locked) {
            Text(
                text = stringResource(R.string.combo_select_variant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            group.sortedItems.forEach { item ->
                ComboItemRow(
                    item = item,
                    group = group,
                    selection = selection,
                    onChange = onChange,
                )
            }
        }
    }
}

@Composable
private fun ComboItemRow(
    item: ProductComboGroupItem,
    group: ProductComboGroup,
    selection: ComboSelection,
    onChange: () -> Unit,
) {
    val selected = selection.isSelected(item, group)
    val canSelect = selected || selection.canAdd(item, group)
    val count = selection.quantity(item, group)
    val supportsQuantity = item.maxQuantity > 1
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable(enabled = canSelect) {
                selection.toggle(item, group)
                onChange()
            },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(
                    if (selected) R.drawable.ic_check_box else R.drawable.ic_check_box_outline,
                ),
                contentDescription = null,
                tint = if (canSelect) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (item.extraCharge > 0) {
                        "+" + CurrencyUtils.formatRp(item.extraCharge)
                    } else {
                        stringResource(R.string.free)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (supportsQuantity && selected) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            selection.decrement(item, group)
                            onChange()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.remove),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = {
                            selection.increment(item, group)
                            onChange()
                        },
                        enabled = selection.canIncrement(item, group),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun comboGroupHint(group: ProductComboGroup): String {
    val min = group.minCount
    val max = group.maxCount
    return when {
        min > 0 && group.allowsMultiple && max > min ->
            stringResource(R.string.group_hint_choose_range, min, max)
        min > 0 -> stringResource(R.string.group_hint_choose_one)
        group.allowsMultiple && max > 1 ->
            stringResource(R.string.group_hint_choose_up_to, max)
        else -> stringResource(R.string.group_hint_optional)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizationGroup(
    group: ProductCustomization,
    selection: CustomizationSelection,
    onChange: () -> Unit,
) {
    Column(Modifier.padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = group.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = groupHint(group),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (group.description.isNotEmpty()) {
            Text(
                text = group.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (group.allowsMultiple() || group.allowsQuantity()) {
            group.sortedOptions.forEach { option ->
                OptionCard(
                    group = group,
                    option = option,
                    selection = selection,
                    onChange = onChange,
                )
            }
        } else {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                group.sortedOptions.forEach { option ->
                    val selected = selection.isSelected(
                        option.id,
                        group.customizationId,
                    )
                    val label = buildString {
                        append(option.name)
                        if (option.price > 0) {
                            append(" · +").append(CurrencyUtils.formatRp(option.price))
                        }
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selection.select(option.id, group)
                            onChange()
                        },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionCard(
    group: ProductCustomization,
    option: CustomizationOption,
    selection: CustomizationSelection,
    onChange: () -> Unit,
) {
    val selected = selection.isSelected(option.id, group.customizationId)
    val count = selection.count(option.id, group.customizationId)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable {
                selection.select(option.id, group)
                onChange()
            },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(
                    if (selected) R.drawable.ic_check_box else R.drawable.ic_check_box_outline,
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
            ) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (option.price > 0) {
                        "+" + CurrencyUtils.formatRp(option.price)
                    } else {
                        stringResource(R.string.free)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (group.allowsQuantity() && selected) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            selection.decrement(option.id, group)
                            onChange()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.remove),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = {
                            selection.increment(option.id, group)
                            onChange()
                        },
                        enabled = selection.canIncrement(option.id, group),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun groupHint(group: ProductCustomization): String {
    val min = group.minCount
    val max = group.maxCount
    return when {
        min > 0 && group.allowsMultiple() && max > min ->
            stringResource(R.string.group_hint_choose_range, min, max)
        min > 0 -> stringResource(R.string.group_hint_choose_one)
        group.allowsMultiple() && max > 1 ->
            stringResource(R.string.group_hint_choose_up_to, max)
        else -> stringResource(R.string.group_hint_optional)
    }
}
