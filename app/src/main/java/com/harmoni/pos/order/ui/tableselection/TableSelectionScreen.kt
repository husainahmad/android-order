package com.harmoni.pos.order.ui.tableselection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosSettingsFooter
import com.harmoni.pos.order.ui.designsystem.PosTopTab
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.ui.settings.rememberSettingsLauncher
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.CurrencyUtils

private val OccupiedGreen = Color(0xFF0B6B4F)
private val SelectedBlack = Color(0xFF1B1B1B)
private val ReservedYellow = Color(0xFFFFF2C8)
private val ReservedInk = Color(0xFF8A6A18)

@Composable
fun TableSelectionRoute(
    onBackToLogin: () -> Unit,
    onAddOrder: (Int) -> Unit,
    onViewOrder: (Int) -> Unit,
    viewModel: TableSelectionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val username = remember { TokenManager.getUsername().orEmpty() }
    val context = LocalContext.current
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

    TableSelectionScreen(
        state = state,
        username = username,
        onRefresh = viewModel::refresh,
        onFloorSelect = viewModel::selectFloor,
        onTableSelect = viewModel::selectTable,
        onAddOrder = {
            viewModel.selectedTable()?.let { onAddOrder(it.id) }
        },
        onViewOrder = {
            viewModel.selectedTable()?.let { onViewOrder(it.id) }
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
    onBackToLogin: () -> Unit,
    onSettings: () -> Unit,
    dark: Boolean,
    onToggleTheme: () -> Unit,
) {
    val selectedTable = state.tables.firstOrNull { it.id == state.selectedTableId }
    val visibleTables = state.visibleTables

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
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 4.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PosTopTab(
                    label = stringResource(R.string.dine_in),
                    selected = true,
                    onClick = {},
                )
            }
            Text(
                text = stringResource(R.string.cashier_format, username.ifBlank { "-" }),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp, end = 4.dp),
            )
            TextButton(onClick = onRefresh, enabled = !state.isLoading) {
                Text(stringResource(R.string.refresh))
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
            LegendItem(
                label = stringResource(R.string.table_status_available),
                marker = LegendMarker.Outline,
            )
            LegendItem(
                label = stringResource(R.string.table_status_occupied),
                marker = LegendMarker.Occupied,
            )
            LegendItem(
                label = stringResource(R.string.table_status_reserved),
                marker = LegendMarker.Reserved,
            )
            LegendItem(
                label = stringResource(R.string.table_status_bill_requested),
                marker = LegendMarker.Bill,
            )
        }

        state.error?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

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
                        onTableSelect = onTableSelect,
                        modifier = Modifier
                            .weight(0.67f)
                            .fillMaxHeight(),
                    )
                    SelectedTablePane(
                        table = selectedTable,
                        runningTotal = state.orderTotalsByTableId[selectedTable?.id ?: -1] ?: 0.0,
                        onAddOrder = onAddOrder,
                        onViewOrder = onViewOrder,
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
                        onTableSelect = onTableSelect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                    )
                    SelectedTablePane(
                        table = selectedTable,
                        runningTotal = state.orderTotalsByTableId[selectedTable?.id ?: -1] ?: 0.0,
                        onAddOrder = onAddOrder,
                        onViewOrder = onViewOrder,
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
    onTableSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(14.dp)) {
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
                        onClick = { onTableSelect(table.id) },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = tableCardColors(table, selected)
    val secondary = tableSecondaryLabel(table)
    val shape = when (table.shape.uppercase()) {
        "ROUND" -> CircleShape
        "RECTANGLE" -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(12.dp)
    }
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = shape,
        color = colors.first,
        border = BorderStroke(1.dp, colors.second),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
private fun SelectedTablePane(
    table: DiningTable?,
    runningTotal: Double,
    onAddOrder: () -> Unit,
    onViewOrder: () -> Unit,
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
            OutlinedButton(onClick = {}) {
                Text(stringResource(R.string.table_add_customer))
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onViewOrder,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.view_order_and_pay), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onAddOrder,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.add_order), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.move_table))
            }
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.merge_table))
            }
        }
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
