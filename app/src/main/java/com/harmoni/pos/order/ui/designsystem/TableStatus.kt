package com.harmoni.pos.order.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.OrderStatus
import com.harmoni.pos.order.ui.theme.LocalPosExtraColors

data class PosStatusStyle(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
fun tableStatusStyle(status: String, selected: Boolean = false): PosStatusStyle {
    val extra = LocalPosExtraColors.current
    if (selected) {
        return PosStatusStyle(
            container = extra.tableSelectedContainer,
            content = extra.onTableSelected,
            border = extra.tableSelectedContainer,
        )
    }
    val scheme = MaterialTheme.colorScheme
    return when (status.uppercase()) {
        DiningTable.STATUS_OCCUPIED -> PosStatusStyle(
            container = extra.tableOccupiedContainer,
            content = extra.onTableOccupied,
            border = extra.tableOccupiedContainer,
        )

        DiningTable.STATUS_BILL_REQUESTED -> PosStatusStyle(
            container = extra.tableBillRequestedContainer,
            content = extra.onTableBillRequested,
            border = extra.tableBillRequestedContainer,
        )

        DiningTable.STATUS_RESERVED -> PosStatusStyle(
            container = extra.tableReservedContainer,
            content = extra.onTableReserved,
            border = extra.tableReservedBorder,
        )

        else -> PosStatusStyle(
            container = scheme.surface,
            content = scheme.onSurface,
            border = scheme.outline,
        )
    }
}

@Composable
fun tableStatusLabel(status: String): String = stringResource(
    when (status.uppercase()) {
        DiningTable.STATUS_OCCUPIED -> R.string.table_status_occupied
        DiningTable.STATUS_RESERVED -> R.string.table_status_reserved
        DiningTable.STATUS_BILL_REQUESTED -> R.string.table_status_bill_requested
        else -> R.string.table_status_available
    },
)

@Composable
fun orderStatusStyle(status: String): PosStatusStyle {
    val scheme = MaterialTheme.colorScheme
    return when (status.uppercase()) {
        OrderStatus.PENDING -> PosStatusStyle(
            scheme.tertiaryContainer,
            scheme.onTertiaryContainer,
            scheme.tertiaryContainer,
        )

        OrderStatus.CONFIRMED -> PosStatusStyle(
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
            scheme.primaryContainer,
        )

        OrderStatus.PAID -> PosStatusStyle(
            scheme.surfaceContainerHighest,
            scheme.onSurface,
            scheme.surfaceContainerHighest,
        )

        OrderStatus.VOID -> PosStatusStyle(
            scheme.errorContainer,
            scheme.onErrorContainer,
            scheme.errorContainer,
        )

        else -> PosStatusStyle(
            scheme.outlineVariant,
            scheme.onSurfaceVariant,
            scheme.outlineVariant,
        )
    }
}

@Composable
fun orderStatusLabel(status: String): String = when (status.uppercase()) {
    OrderStatus.PENDING -> stringResource(R.string.table_bill_status_pending)
    OrderStatus.CONFIRMED -> stringResource(R.string.filter_confirmed)
    OrderStatus.PAID -> stringResource(R.string.filter_paid)
    OrderStatus.VOID -> stringResource(R.string.filter_void)
    else -> status
}
