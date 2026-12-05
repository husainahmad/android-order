package com.harmoni.pos.order.ui.tableselection

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosErrorBanner
import com.harmoni.pos.order.ui.designsystem.PosSettingsFooter
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.ui.orderform.showCustomerPicker
import com.harmoni.pos.order.ui.settings.rememberSettingsLauncher
import com.harmoni.pos.order.ui.session.SessionViewModel
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.findFragmentActivity
import kotlin.math.roundToInt

private val OccupiedGreen = Color(0xFF0B6B4F)
private val SelectedBlack = Color(0xFF1B1B1B)
private val ReservedYellow = Color(0xFFFFF2C8)
private val ReservedInk = Color(0xFF8A6A18)

@Composable
fun TableSelectionRoute(
    onBackToLogin: () -> Unit,
    onAddOrder: (Int, String) -> Unit,
    onViewOrder: (Int) -> Unit,
    viewModel: TableSelectionViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val username = remember(sessionViewModel) { sessionViewModel.username }
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val dark by ThemeController.isDark.collectAsState()
    val openSettings = rememberSettingsLauncher(onBackToLogin)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var handledStatusEvent by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(state.statusEvent) {
        if (state.statusEvent > handledStatusEvent) {
            handledStatusEvent = state.statusEvent
            val failure = state.statusEventMessage
            val text = if (failure.isNullOrBlank()) {
                context.getString(R.string.table_status_updated)
            } else {
                context.getString(R.string.table_status_update_failed, failure)
            }
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    var handledMergeEvent by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(state.mergeEvent) {
        if (state.mergeEvent > handledMergeEvent) {
            handledMergeEvent = state.mergeEvent
            val failure = state.mergeEventMessage
            val text = if (failure.isNullOrBlank()) {
                context.getString(R.string.table_merge_success)
            } else {
                context.getString(R.string.table_merge_failed, failure)
            }
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    fun openCustomerPicker() {
        showCustomerPicker(
            manager = activity?.supportFragmentManager,
            onSelect = { customer ->
                viewModel.setCustomer(
                    if (customer.nameValue.isNotEmpty()) customer.nameValue else customer.phoneValue,
                )
            },
            onClear = { viewModel.setCustomer("") },
        )
    }

    TableSelectionScreen(
        state = state,
        username = username,
        onRefresh = viewModel::refresh,
        onFloorSelect = viewModel::selectFloor,
        onTableSelect = viewModel::selectTable,
        onAddOrder = {
            viewModel.selectedTable()?.let { onAddOrder(it.id, state.selectedCustomerName) }
        },
        onViewOrder = {
            viewModel.selectedTable()?.let { table ->
                onViewOrder(state.masterTableId(table.id))
            }
        },
        onCustomerAdd = ::openCustomerPicker,
        onErrorDismiss = viewModel::clearError,
        isUpdatingStatus = state.isUpdatingStatus,
        merging = state.merging,
        onMerge = viewModel::mergeTables,
        onUnmerge = viewModel::unmergeTable,
        layoutEditMode = state.layoutEditMode,
        savingLayout = state.savingLayout,
        onToggleLayoutEdit = { viewModel.setLayoutEditMode(!state.layoutEditMode) },
        onMoveTable = viewModel::moveTable,
        onResizeTable = viewModel::resizeTable,
        onSaveTableLayout = viewModel::saveTableLayout,
        onSeat = { guestCount ->
            viewModel.selectedTable()?.let { viewModel.seatTable(it.id, guestCount) }
        },
        onRequestBill = {
            viewModel.selectedTable()?.let { viewModel.markBillRequested(it.id) }
        },
        onClear = {
            viewModel.selectedTable()?.let { viewModel.clearTable(it.id) }
        },
        onCheckoutReservation = {
            viewModel.selectedTable()?.let { viewModel.checkoutReservation(it.id) }
        },
        onBackToLogin = onBackToLogin,
        onSettings = openSettings,
        dark = dark,
        onToggleTheme = { ThemeController.toggle(context) },
    )
}

@Composable
private fun TableSelectionScreen(
    state: TableSelectionUiState,
    username: String,
    onRefresh: () -> Unit,
    onFloorSelect: (Int) -> Unit,
    onTableSelect: (Int) -> Unit,
    onAddOrder: () -> Unit,
    onViewOrder: () -> Unit,
    onCustomerAdd: () -> Unit,
    onErrorDismiss: () -> Unit,
    isUpdatingStatus: Boolean,
    merging: Boolean,
    onMerge: (Int, Int) -> Unit,
    onUnmerge: (Int) -> Unit,
    layoutEditMode: Boolean,
    savingLayout: Boolean,
    onToggleLayoutEdit: () -> Unit,
    onMoveTable: (Int, Int, Int) -> Unit,
    onResizeTable: (Int, Int, Int) -> Unit,
    onSaveTableLayout: (Int) -> Unit,
    onSeat: (Int?) -> Unit,
    onRequestBill: () -> Unit,
    onClear: () -> Unit,
    onCheckoutReservation: () -> Unit,
    onBackToLogin: () -> Unit,
    onSettings: () -> Unit,
    dark: Boolean,
    onToggleTheme: () -> Unit,
) {
    val selectedTable = state.tables.firstOrNull { it.id == state.selectedTableId }
    val visibleTables = state.visibleTables
    val context = LocalContext.current
    var mergeSourceId by remember { mutableStateOf<Int?>(null) }
    var unmergeTargetId by remember { mutableStateOf<Int?>(null) }
    val selectedGroup = selectedTable?.let { table -> state.groupFor(table.id) }
    val selectedIsMember = selectedTable?.let { state.isMergedMember(it.id) } == true
    val selectedHasMembers = selectedGroup?.memberTableNumbers?.isNotEmpty() == true
    val selectedMergeSummary = selectedGroup
        ?.takeIf { group -> group.memberTableNumbers.isNotEmpty() }
        ?.let { group ->
            val names = (listOf(group.masterTableNumber) + group.memberTableNumbers)
                .mapNotNull { id -> state.tables.firstOrNull { it.id.toString() == id }?.name }
            names.joinToString(" + ")
        }
    fun mergeLabelFor(table: DiningTable): String? {
        val group = state.groupFor(table.id) ?: return null
        if (group.memberTableNumbers.isEmpty()) return null
        if (group.memberTableNumbers.contains(table.id.toString())) {
            val masterName = state.tables.firstOrNull { it.id.toString() == group.masterTableNumber }?.name
                ?: group.masterTableNumber
            return context.getString(R.string.table_merged_into, masterName)
        }
        return context.getString(R.string.table_merge_group_count, group.memberTableNumbers.size + 1)
    }
    var pendingAction by remember { mutableStateOf<TableStatusAction?>(null) }
    var pendingAddOrderAfterSeat by remember { mutableStateOf(false) }
    LaunchedEffect(state.selectedTableId) {
        pendingAction = null
        pendingAddOrderAfterSeat = false
    }
    LaunchedEffect(state.statusEvent) {
        if (pendingAddOrderAfterSeat && !state.statusEventMessage.isNullOrBlank()) {
            pendingAddOrderAfterSeat = false
        }
    }
    LaunchedEffect(state.tables, pendingAddOrderAfterSeat) {
        if (!pendingAddOrderAfterSeat) return@LaunchedEffect
        val table = state.tables.firstOrNull { it.id == state.selectedTableId }
        if (table != null && table.status.equals(DiningTable.STATUS_OCCUPIED, ignoreCase = true)) {
            pendingAddOrderAfterSeat = false
            onAddOrder()
        }
    }
    val handleAddOrder: () -> Unit = {
        val table = selectedTable
        if (table != null) {
            if (table.status.equals(DiningTable.STATUS_AVAILABLE, ignoreCase = true) ||
                table.status.equals(DiningTable.STATUS_RESERVED, ignoreCase = true)
            ) {
                pendingAddOrderAfterSeat = true
                pendingAction = TableStatusAction.Seat
            } else {
                onAddOrder()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosBrandMark(
                modifier = Modifier.padding(start = 12.dp, end = 10.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.cashier_format, username.ifBlank { "-" }),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp, end = 4.dp),
            )
            TextButton(onClick = onRefresh, enabled = !state.isLoading) {
                Text(stringResource(R.string.refresh))
            }
            if (savingLayout) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp,
                )
            }
            TextButton(onClick = onToggleLayoutEdit, enabled = !state.isLoading) {
                Text(
                    stringResource(
                        if (layoutEditMode) {
                            R.string.table_layout_done
                        } else {
                            R.string.table_layout_edit
                        },
                    ),
                )
            }
            TextButton(onClick = onBackToLogin) {
                Text(stringResource(R.string.logout))
            }
            PosUserAvatar(
                username = username,
                modifier = Modifier.padding(start = 4.dp, end = 14.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.floor_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 10.dp),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.floors.forEach { floor ->
                    ZonePill(
                        label = floor.name,
                        selected = state.selectedFloorId == floor.id,
                        onClick = { onFloorSelect(floor.id) },
                    )
                }
            }
        }

        PosErrorBanner(message = state.error, onDismiss = onErrorDismiss)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val wide = maxWidth >= 720.dp
            if (wide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TableFloorPlanPane(
                        tables = visibleTables,
                        selectedTableId = state.selectedTableId,
                        loading = state.isLoading,
                        editMode = layoutEditMode,
                        onTableSelect = onTableSelect,
                        onMoveTable = onMoveTable,
                        onResizeTable = onResizeTable,
                        onSaveTableLayout = onSaveTableLayout,
                        mergeLabelFor = { table -> mergeLabelFor(table) },
                        modifier = Modifier
                            .weight(0.67f)
                            .fillMaxHeight(),
                    )
                    SelectedTablePane(
                        table = selectedTable,
                        runningTotal = state.orderTotalsByTableId[selectedTable?.id ?: -1] ?: 0.0,
                        customer = state.selectedCustomerName,
                        mergeSummary = selectedMergeSummary,
                        isMergedMember = selectedIsMember,
                        hasMergeMembers = selectedHasMembers,
                        merging = merging,
                        onMerge = { mergeSourceId = selectedTable?.id },
                        onUnmerge = { unmergeTargetId = selectedTable?.id },
                        onCustomerAdd = onCustomerAdd,
                        onAddOrder = handleAddOrder,
                        onViewOrder = onViewOrder,
                        isUpdatingStatus = isUpdatingStatus,
                        onStatusAction = { pendingAction = it },
                        modifier = Modifier
                            .weight(0.33f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    TableFloorPlanPane(
                        tables = visibleTables,
                        selectedTableId = state.selectedTableId,
                        loading = state.isLoading,
                        editMode = layoutEditMode,
                        onTableSelect = onTableSelect,
                        onMoveTable = onMoveTable,
                        onResizeTable = onResizeTable,
                        onSaveTableLayout = onSaveTableLayout,
                        mergeLabelFor = { table -> mergeLabelFor(table) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                    )
                    SelectedTablePane(
                        table = selectedTable,
                        runningTotal = state.orderTotalsByTableId[selectedTable?.id ?: -1] ?: 0.0,
                        customer = state.selectedCustomerName,
                        mergeSummary = selectedMergeSummary,
                        isMergedMember = selectedIsMember,
                        hasMergeMembers = selectedHasMembers,
                        merging = merging,
                        onMerge = { mergeSourceId = selectedTable?.id },
                        onUnmerge = { unmergeTargetId = selectedTable?.id },
                        onCustomerAdd = onCustomerAdd,
                        onAddOrder = handleAddOrder,
                        onViewOrder = onViewOrder,
                        isUpdatingStatus = isUpdatingStatus,
                        onStatusAction = { pendingAction = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        PosSettingsFooter(
            onSettings = onSettings,
            dark = dark,
            onToggleTheme = onToggleTheme,
        )
    }

    if (selectedTable != null) {
        when (pendingAction) {
            TableStatusAction.Seat -> SeatTableDialog(
                tableName = selectedTable.name,
                onDismiss = {
                    pendingAction = null
                    pendingAddOrderAfterSeat = false
                },
                onConfirm = { guestCount ->
                    pendingAction = null
                    onSeat(guestCount)
                },
            )
            TableStatusAction.RequestBill -> StatusConfirmDialog(
                title = stringResource(R.string.ready_for_bill),
                message = stringResource(R.string.confirm_ready_for_bill, selectedTable.name),
                onDismiss = { pendingAction = null },
                onConfirm = {
                    pendingAction = null
                    onRequestBill()
                },
            )
            TableStatusAction.Clear -> StatusConfirmDialog(
                title = stringResource(R.string.clear_table),
                message = stringResource(R.string.confirm_clear_table, selectedTable.name),
                onDismiss = { pendingAction = null },
                onConfirm = {
                    pendingAction = null
                    onClear()
                },
            )
            TableStatusAction.CheckoutReservation -> StatusConfirmDialog(
                title = stringResource(R.string.checkout_reservation),
                message = stringResource(
                    R.string.confirm_checkout_reservation,
                    selectedTable.name,
                    selectedTable.openedAt.ifBlank { "-" },
                ),
                onDismiss = { pendingAction = null },
                onConfirm = {
                    pendingAction = null
                    onCheckoutReservation()
                },
            )
            TableStatusAction.CancelReservation -> StatusConfirmDialog(
                title = stringResource(R.string.cancel_reservation),
                message = stringResource(R.string.confirm_cancel_reservation, selectedTable.name),
                onDismiss = { pendingAction = null },
                onConfirm = {
                    pendingAction = null
                    onClear()
                },
            )
            null -> Unit
        }
    }

    mergeSourceId?.let { sourceId ->
        val source = state.tables.firstOrNull { it.id == sourceId }
        val sourceGroup = state.groupFor(sourceId)
        val groupIds = buildSet {
            sourceGroup?.let { group ->
                add(group.masterTableNumber)
                addAll(group.memberTableNumbers)
            }
            add(sourceId.toString())
        }
        val candidates = state.tables.filter { table ->
            table.id.toString() !in groupIds &&
                !state.isMergedMember(table.id) &&
                (table.status.equals(DiningTable.STATUS_OCCUPIED, ignoreCase = true) ||
                    table.status.equals(DiningTable.STATUS_BILL_REQUESTED, ignoreCase = true))
        }
        MergeTargetDialog(
            sourceName = source?.name.orEmpty(),
            candidates = candidates,
            totals = state.orderTotalsByTableId,
            onDismiss = { mergeSourceId = null },
            onSelect = { targetId ->
                mergeSourceId = null
                onMerge(sourceId, targetId)
            },
        )
    }

    unmergeTargetId?.let { targetId ->
        val table = state.tables.firstOrNull { it.id == targetId }
        val group = state.groupFor(targetId)
        val isMaster = group?.masterTableNumber == targetId.toString()
        AlertDialog(
            onDismissRequest = { unmergeTargetId = null },
            title = { Text(stringResource(R.string.table_unmerge_confirm_title)) },
            text = {
                Text(
                    if (isMaster) {
                        stringResource(R.string.table_unmerge_confirm_master, table?.name.orEmpty())
                    } else {
                        stringResource(R.string.table_unmerge_confirm_member, table?.name.orEmpty())
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        unmergeTargetId = null
                        onUnmerge(targetId)
                    },
                ) {
                    Text(stringResource(R.string.table_unmerge))
                }
            },
            dismissButton = {
                TextButton(onClick = { unmergeTargetId = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun MergeTargetDialog(
    sourceName: String,
    candidates: List<DiningTable>,
    totals: Map<Int, Double>,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.table_merge_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.table_merge_hint, sourceName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.table_merge_no_targets),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
                candidates.forEach { table ->
                    TextButton(
                        onClick = { onSelect(table.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(table.name)
                            Text(CurrencyUtils.formatRp(totals[table.id] ?: 0.0))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ZonePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) SelectedBlack else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) SelectedBlack else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

private enum class LegendMarker { Outline, Occupied, Reserved, Bill }

@Composable
private fun LegendItem(label: String, marker: LegendMarker) {
    val shape = RoundedCornerShape(2.dp)
    Row(
        modifier = Modifier.padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (marker) {
            LegendMarker.Outline -> Surface(
                modifier = Modifier.size(12.dp),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {}
            LegendMarker.Occupied -> Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(OccupiedGreen, shape),
            )
            LegendMarker.Reserved -> Surface(
                modifier = Modifier.size(12.dp),
                shape = shape,
                color = ReservedYellow,
                border = BorderStroke(1.dp, ReservedInk),
            ) {}
            LegendMarker.Bill -> Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(SelectedBlack, shape),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun TableFloorPlanPane(
    tables: List<DiningTable>,
    selectedTableId: Int?,
    loading: Boolean,
    editMode: Boolean,
    onTableSelect: (Int) -> Unit,
    onMoveTable: (Int, Int, Int) -> Unit,
    onResizeTable: (Int, Int, Int) -> Unit,
    onSaveTableLayout: (Int) -> Unit,
    mergeLabelFor: (DiningTable) -> String?,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(14.dp)) {
            val density = LocalDensity.current
            val canvasWidthPx = with(density) { maxWidth.toPx() }
            val canvasHeightPx = with(density) { maxHeight.toPx() }
            when {
                loading -> CircularProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center),
                    strokeWidth = 2.dp,
                )
                tables.isEmpty() -> Text(
                    text = stringResource(R.string.no_tables),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> tables.forEach { table ->
                    val widthPct = table.width.percent(12).coerceIn(5, 100)
                    val heightPct = table.height.percent(12).coerceIn(5, 100)
                    val xPct = table.posX.percent(10).coerceIn(0, 100 - widthPct)
                    val yPct = table.posY.percent(10).coerceIn(0, 100 - heightPct)
                    TableCard(
                        table = table,
                        selected = table.id == selectedTableId,
                        editMode = editMode,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        mergeLabel = mergeLabelFor(table),
                        onClick = { onTableSelect(table.id) },
                        onMove = { posX, posY -> onMoveTable(table.id, posX, posY) },
                        onResize = { width, height -> onResizeTable(table.id, width, height) },
                        onLayoutCommit = { onSaveTableLayout(table.id) },
                        modifier = Modifier
                            .offset(
                                x = maxWidth * (xPct / 100f),
                                y = maxHeight * (yPct / 100f),
                            )
                            .width(maxWidth * (widthPct / 100f))
                            .height(maxHeight * (heightPct / 100f)),
                    )
                }
            }
        }
    }
}

private fun Int?.percent(fallback: Int): Int = this ?: fallback

@Composable
private fun TableCard(
    table: DiningTable,
    selected: Boolean,
    editMode: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    mergeLabel: String?,
    onClick: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onResize: (Int, Int) -> Unit,
    onLayoutCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = tableCardColors(table, selected)
    val secondary = tableSecondaryLabel(table)
    val shape = when (table.shape.uppercase()) {
        "ROUND" -> CircleShape
        "RECTANGLE" -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(12.dp)
    }
    val latestTable by rememberUpdatedState(table)
    val canDrag = editMode && canvasWidthPx > 0f && canvasHeightPx > 0f

    val moveModifier = if (canDrag) {
        Modifier.pointerInput(canvasWidthPx, canvasHeightPx) {
            var startX = 0
            var startY = 0
            var accumulated = Offset.Zero
            detectDragGestures(
                onDragStart = {
                    val current = latestTable
                    startX = current.posX ?: 10
                    startY = current.posY ?: 10
                    accumulated = Offset.Zero
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    accumulated += dragAmount
                    val deltaX = (accumulated.x / canvasWidthPx * 100f).roundToInt()
                    val deltaY = (accumulated.y / canvasHeightPx * 100f).roundToInt()
                    onMove(startX + deltaX, startY + deltaY)
                },
                onDragEnd = onLayoutCommit,
                onDragCancel = onLayoutCommit,
            )
        }
    } else {
        Modifier
    }

    val resizeModifier = if (canDrag) {
        Modifier.pointerInput(canvasWidthPx, canvasHeightPx) {
            var startWidth = 0
            var startHeight = 0
            var accumulated = Offset.Zero
            detectDragGestures(
                onDragStart = {
                    val current = latestTable
                    startWidth = current.width ?: 12
                    startHeight = current.height ?: 12
                    accumulated = Offset.Zero
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    accumulated += dragAmount
                    val deltaWidth = (accumulated.x / canvasWidthPx * 100f).roundToInt()
                    val deltaHeight = (accumulated.y / canvasHeightPx * 100f).roundToInt()
                    onResize(startWidth + deltaWidth, startHeight + deltaHeight)
                },
                onDragEnd = onLayoutCommit,
                onDragCancel = onLayoutCommit,
            )
        }
    } else {
        Modifier
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.first,
        border = BorderStroke(1.dp, colors.second),
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(moveModifier)
                    .clickable(enabled = !editMode, onClick = onClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = table.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.third,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.third,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (mergeLabel != null) {
                    Text(
                        text = mergeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.third,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (editMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .padding(3.dp)
                        .background(colors.second, RoundedCornerShape(4.dp))
                        .then(resizeModifier),
                )
            }
        }
    }
}

@Composable
private fun tableCardColors(
    table: DiningTable,
    selected: Boolean,
): Triple<Color, Color, Color> {
    if (selected) return Triple(SelectedBlack, SelectedBlack, Color.White)
    return when (table.status.uppercase()) {
        DiningTable.STATUS_OCCUPIED -> Triple(OccupiedGreen, OccupiedGreen, Color.White)
        DiningTable.STATUS_BILL_REQUESTED -> Triple(SelectedBlack, SelectedBlack, Color.White)
        DiningTable.STATUS_RESERVED -> Triple(ReservedYellow, ReservedInk, ReservedInk)
        else -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.outline,
            MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun tableSecondaryLabel(table: DiningTable): String {
    val capacity = stringResource(R.string.table_capacity_format, table.capacity)
    return if (table.status.equals(DiningTable.STATUS_RESERVED, ignoreCase = true) &&
        table.openedAt.isNotBlank()
    ) {
        table.openedAt
    } else {
        capacity
    }
}

@Composable
private fun TablePrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun TableSecondaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Text(label)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SelectedTablePane(
    table: DiningTable?,
    runningTotal: Double,
    customer: String,
    mergeSummary: String?,
    isMergedMember: Boolean,
    hasMergeMembers: Boolean,
    merging: Boolean,
    onMerge: () -> Unit,
    onUnmerge: () -> Unit,
    onCustomerAdd: () -> Unit,
    onAddOrder: () -> Unit,
    onViewOrder: () -> Unit,
    isUpdatingStatus: Boolean,
    onStatusAction: (TableStatusAction) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = stringResource(R.string.table_selected),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        if (table == null) {
            Text(
                text = stringResource(R.string.table_select_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
            )
            return
        }

        Text(
            text = table.name,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val floorLabel = table.floor?.name.orEmpty().ifBlank { table.zone }
        Text(
            text = listOf(
                floorLabel,
                stringResource(R.string.table_capacity_format, table.capacity),
                tableStatusLabel(table.status),
            ).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        InfoLine(stringResource(R.string.table_guests), table.guestCount.toString())
        InfoLine(stringResource(R.string.table_opened), table.openedAt.ifBlank { "-" })
        InfoLine(
            stringResource(R.string.table_running_total),
            CurrencyUtils.formatRp(runningTotal),
        )
        mergeSummary?.let { summary ->
            InfoLine(stringResource(R.string.table_merged_with), summary)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.table_customer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onCustomerAdd) {
                Text(customer.ifBlank { stringResource(R.string.table_add_customer) })
            }
        }
        Spacer(Modifier.height(16.dp))
        if (isUpdatingStatus) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.table_status_updating),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        when (table.status.uppercase()) {
            DiningTable.STATUS_RESERVED -> {
                TablePrimaryButton(
                    label = stringResource(R.string.check_in_table),
                    enabled = !isUpdatingStatus,
                    onClick = { onStatusAction(TableStatusAction.CheckoutReservation) },
                )
                TableSecondaryButton(
                    label = stringResource(R.string.add_order),
                    enabled = !isUpdatingStatus,
                    onClick = onAddOrder,
                )
                TableSecondaryButton(
                    label = stringResource(R.string.cancel_reservation),
                    enabled = !isUpdatingStatus,
                    onClick = { onStatusAction(TableStatusAction.CancelReservation) },
                )
            }
            DiningTable.STATUS_OCCUPIED -> {
                TablePrimaryButton(
                    label = stringResource(R.string.add_order),
                    enabled = !isUpdatingStatus,
                    onClick = onAddOrder,
                )
                TableSecondaryButton(
                    label = stringResource(R.string.view_order_and_pay),
                    enabled = !isUpdatingStatus,
                    onClick = onViewOrder,
                )
                TableSecondaryButton(
                    label = stringResource(R.string.ready_for_bill),
                    enabled = !isUpdatingStatus,
                    onClick = { onStatusAction(TableStatusAction.RequestBill) },
                )
                TableMergeActions(
                    isMergedMember = isMergedMember,
                    hasMergeMembers = hasMergeMembers,
                    enabled = !isUpdatingStatus && !merging,
                    onMerge = onMerge,
                    onUnmerge = onUnmerge,
                )
            }
            DiningTable.STATUS_BILL_REQUESTED -> {
                TablePrimaryButton(
                    label = stringResource(R.string.view_order_and_pay),
                    enabled = !isUpdatingStatus,
                    onClick = onViewOrder,
                )
                TableSecondaryButton(
                    label = stringResource(R.string.clear_table),
                    enabled = !isUpdatingStatus,
                    onClick = { onStatusAction(TableStatusAction.Clear) },
                )
                TableMergeActions(
                    isMergedMember = isMergedMember,
                    hasMergeMembers = hasMergeMembers,
                    enabled = !isUpdatingStatus && !merging,
                    onMerge = onMerge,
                    onUnmerge = onUnmerge,
                )
            }
            else -> {
                TablePrimaryButton(
                    label = stringResource(R.string.seat_table),
                    enabled = !isUpdatingStatus,
                    onClick = { onStatusAction(TableStatusAction.Seat) },
                )
                TableSecondaryButton(
                    label = stringResource(R.string.add_order),
                    enabled = !isUpdatingStatus,
                    onClick = onAddOrder,
                )
            }
        }
    }
}

@Composable
private fun TableMergeActions(
    isMergedMember: Boolean,
    hasMergeMembers: Boolean,
    enabled: Boolean,
    onMerge: () -> Unit,
    onUnmerge: () -> Unit,
) {
    if (!isMergedMember) {
        TableSecondaryButton(
            label = stringResource(R.string.table_merge),
            enabled = enabled,
            onClick = onMerge,
        )
    }
    if (hasMergeMembers || isMergedMember) {
        TableSecondaryButton(
            label = stringResource(R.string.table_unmerge),
            enabled = enabled,
            onClick = onUnmerge,
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun tableStatusLabel(status: String): String = stringResource(
    when (status.uppercase()) {
        DiningTable.STATUS_OCCUPIED -> R.string.table_status_occupied
        DiningTable.STATUS_RESERVED -> R.string.table_status_reserved
        DiningTable.STATUS_BILL_REQUESTED -> R.string.table_status_bill_requested
        else -> R.string.table_status_available
    },
)

private enum class TableStatusAction {
    Seat,
    RequestBill,
    Clear,
    CheckoutReservation,
    CancelReservation,
}

@Composable
private fun StatusConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun SeatTableDialog(
    tableName: String,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit,
) {
    var guestCount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.seat_table)) },
        text = {
            Column {
                Text(stringResource(R.string.confirm_seat_table, tableName))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = guestCount,
                    onValueChange = { input ->
                        guestCount = input.filter { character -> character.isDigit() }.take(3)
                    },
                    label = { Text(stringResource(R.string.table_seat_guest_count)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(guestCount.toIntOrNull()) }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
