package com.harmoni.pos.order.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.SalesReportRow
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.TimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun SalesReportDialog(
    onDismiss: () -> Unit,
    viewModel: SalesReportViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var startDate by rememberSaveable { mutableStateOf(TimeUtils.todayDate()) }
    var endDate by rememberSaveable { mutableStateOf(TimeUtils.todayDate()) }
    var picking by remember { mutableStateOf<DateTarget?>(null) }

    LaunchedEffect(Unit) { viewModel.load(startDate, endDate) }

    LaunchedEffect(state.error) {
        if (!state.error.isNullOrBlank()) {
            delay(4_000)
            viewModel.clearError()
        }
    }

    val gross = remember(state.rows) { state.rows.sumOf { it.grossSales } }
    val discount = remember(state.rows) { state.rows.sumOf { it.discount } }
    val net = remember(state.rows) { state.rows.sumOf { it.netSales } }
    val qty = remember(state.rows) { state.rows.sumOf { it.quantity } }

    ReportDialogFrame(
        title = stringResource(R.string.sales_report),
        subtitle = stringResource(R.string.report_subtitle_sales_by_product),
        iconRes = R.drawable.ic_report_sales,
        onDismiss = onDismiss,
    ) {
        DateRangeFilter(
            startDate = startDate,
            endDate = endDate,
            loading = state.loading,
            onPickStart = { picking = DateTarget.START },
            onPickEnd = { picking = DateTarget.END },
            onLoad = { viewModel.load(startDate, endDate) },
        )
        state.error?.let {
            Spacer(Modifier.height(12.dp))
            ErrorText(it)
        }
        Spacer(Modifier.height(16.dp))
        KpiRow(
            listOf(
                stringResource(R.string.kpi_gross) to CurrencyUtils.formatRp(gross),
                stringResource(R.string.kpi_discount) to CurrencyUtils.formatRp(discount),
                stringResource(R.string.kpi_net) to CurrencyUtils.formatRp(net),
                stringResource(R.string.kpi_qty) to qty.toString(),
            ),
        )
        Spacer(Modifier.height(16.dp))
        ReportTable(
            modifier = Modifier.weight(1f),
            loading = state.loading,
            empty = state.rows.isEmpty(),
            header = salesHeader(),
        ) {
            items(state.rows) { row -> SalesRow(row) }
        }
        Spacer(Modifier.height(12.dp))
        TotalBar(
            String.format(
                Locale.US,
                "TOTAL   QTY: %d   Gross: %s   Discount: %s   Net: %s",
                qty,
                CurrencyUtils.formatRp(gross),
                CurrencyUtils.formatRp(discount),
                CurrencyUtils.formatRp(net),
            ),
        )
    }

    picking?.let { target ->
        DatePickerModal(
            initial = if (target == DateTarget.START) startDate else endDate,
            onDismiss = { picking = null },
            onPick = { value ->
                if (target == DateTarget.START) startDate = value else endDate = value
                picking = null
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyReportDialog(
    onDismiss: () -> Unit,
    viewModel: DailyReportViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var startDate by rememberSaveable { mutableStateOf(TimeUtils.todayDate()) }
    var endDate by rememberSaveable { mutableStateOf(TimeUtils.todayDate()) }
    var picking by remember { mutableStateOf<DateTarget?>(null) }

    LaunchedEffect(Unit) { viewModel.load(startDate, endDate) }

    LaunchedEffect(state.error) {
        if (!state.error.isNullOrBlank()) {
            delay(4_000)
            viewModel.clearError()
        }
    }

    val discount = remember(state.rows) { state.rows.sumOf { it.discount } }
    val net = remember(state.rows) { state.rows.sumOf { it.netSales } }
    val qty = remember(state.rows) { state.rows.sumOf { it.quantity } }
    val grouped = remember(state.rows) { state.rows.groupBy { it.date } }

    ReportDialogFrame(
        title = stringResource(R.string.daily_report),
        subtitle = stringResource(R.string.report_subtitle_sales_by_day),
        iconRes = R.drawable.ic_report_daily,
        onDismiss = onDismiss,
    ) {
        DateRangeFilter(
            startDate = startDate,
            endDate = endDate,
            loading = state.loading,
            onPickStart = { picking = DateTarget.START },
            onPickEnd = { picking = DateTarget.END },
            onLoad = { viewModel.load(startDate, endDate) },
        )
        state.error?.let {
            Spacer(Modifier.height(12.dp))
            ErrorText(it)
        }
        Spacer(Modifier.height(16.dp))
        KpiRow(
            listOf(
                stringResource(R.string.kpi_net) to CurrencyUtils.formatRp(net),
                stringResource(R.string.kpi_discount) to CurrencyUtils.formatRp(discount),
                stringResource(R.string.kpi_qty) to qty.toString(),
            ),
        )
        Spacer(Modifier.height(16.dp))
        ReportTable(
            modifier = Modifier.weight(1f),
            loading = state.loading,
            empty = state.rows.isEmpty(),
            header = dailyHeader(),
        ) {
            grouped.forEach { (date, rows) ->
                stickyHeader(key = "header-$date") { DateHeader(date) }
                items(rows) { row -> DailyRow(row) }
            }
        }
        Spacer(Modifier.height(12.dp))
        TotalBar(
            String.format(
                Locale.US,
                "TOTAL   QTY: %d   Net: %s   Discount: %s",
                qty,
                CurrencyUtils.formatRp(net),
                CurrencyUtils.formatRp(discount),
            ),
        )
        state.volume?.let { volume ->
            Spacer(Modifier.height(12.dp))
            VolumeBar(
                String.format(
                    Locale.US,
                    "Total Orders : %d    Peak Time : %d    Non Peak Time : %d",
                    volume.totalOrders,
                    volume.peakTimeOrders,
                    volume.nonPeakTimeOrders,
                ),
            )
        }
    }

    picking?.let { target ->
        DatePickerModal(
            initial = if (target == DateTarget.START) startDate else endDate,
            onDismiss = { picking = null },
            onPick = { value ->
                if (target == DateTarget.START) startDate = value else endDate = value
                picking = null
            },
        )
    }
}

private enum class DateTarget { START, END }

@Composable
private fun ReportDialogFrame(
    title: String,
    subtitle: String,
    iconRes: Int,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(start = 20.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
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
                        .fillMaxSize()
                        .padding(20.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun DateRangeFilter(
    startDate: String,
    endDate: String,
    loading: Boolean,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onLoad: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterLabel(stringResource(R.string.start_date))
            DateButton(startDate, onPickStart)
            FilterLabel(stringResource(R.string.end_date))
            DateButton(endDate, onPickEnd)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onLoad,
                enabled = !loading,
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.load_report))
                }
            }
        }
    }
}

@Composable
private fun FilterLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DateButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun KpiRow(items: List<Pair<String, String>>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEach { (label, value) ->
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private data class TableColumn(
    val label: String,
    val weight: Float,
    val alignEnd: Boolean = false,
)

@Composable
private fun salesHeader(): List<TableColumn> = listOf(
    TableColumn(stringResource(R.string.category), 0.16f),
    TableColumn(stringResource(R.string.product), 0.28f),
    TableColumn(stringResource(R.string.qty), 0.08f, alignEnd = true),
    TableColumn(stringResource(R.string.gross_sales), 0.16f, alignEnd = true),
    TableColumn(stringResource(R.string.discount), 0.16f, alignEnd = true),
    TableColumn(stringResource(R.string.net_sales), 0.16f, alignEnd = true),
)

@Composable
private fun dailyHeader(): List<TableColumn> = listOf(
    TableColumn(stringResource(R.string.date), 0.14f),
    TableColumn(stringResource(R.string.product), 0.38f),
    TableColumn(stringResource(R.string.qty), 0.10f, alignEnd = true),
    TableColumn(stringResource(R.string.net_sales), 0.19f, alignEnd = true),
    TableColumn(stringResource(R.string.discount), 0.19f, alignEnd = true),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReportTable(
    modifier: Modifier,
    loading: Boolean,
    empty: Boolean,
    header: List<TableColumn>,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.fillMaxSize()) {
            TableRow(header, isHeader = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
            Box(Modifier.weight(1f)) {
                LazyColumn(Modifier.fillMaxSize()) {
                    content()
                }
                if (loading && empty) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(28.dp),
                    )
                } else if (!loading && empty) {
                    Text(
                        text = stringResource(R.string.no_products),
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SalesRow(row: SalesReportRow) {
    TableRow(
        listOf(
            TableColumn(row.categoryName, 0.16f),
            TableColumn(row.productName, 0.28f),
            TableColumn(row.quantity.toString(), 0.08f, alignEnd = true),
            TableColumn(CurrencyUtils.formatRp(row.grossSales), 0.16f, alignEnd = true),
            TableColumn(CurrencyUtils.formatRp(row.discount), 0.16f, alignEnd = true),
            TableColumn(CurrencyUtils.formatRp(row.netSales), 0.16f, alignEnd = true),
        ),
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
}

@Composable
private fun DailyRow(row: DailyReportViewModel.Row) {
    TableRow(
        listOf(
            TableColumn(row.date, 0.14f),
            TableColumn(row.productName, 0.38f),
            TableColumn(row.quantity.toString(), 0.10f, alignEnd = true),
            TableColumn(CurrencyUtils.formatRp(row.netSales), 0.19f, alignEnd = true),
            TableColumn(CurrencyUtils.formatRp(row.discount), 0.19f, alignEnd = true),
        ),
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
}

@Composable
private fun TableRow(columns: List<TableColumn>, isHeader: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        columns.forEach { column ->
            Text(
                text = column.label,
                modifier = Modifier.weight(column.weight),
                style = if (isHeader) {
                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = if (isHeader) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = if (column.alignEnd) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (column != columns.last()) {
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

@Composable
private fun DateHeader(date: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = date,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun TotalBar(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun VolumeBar(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerModal(
    initial: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val initialMillis = remember(initial) {
        runCatching {
            LocalDate.parse(initial)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onPick(date.toString())
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}
