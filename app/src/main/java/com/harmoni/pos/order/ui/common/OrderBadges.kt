package com.harmoni.pos.order.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.PaymentMethods

@Composable
fun OrderPaymentBadge(order: Order, modifier: Modifier = Modifier) {
    val palette = ordersPalette()
    val method = order.getPaymentName()
    val unpaid = PaymentMethods.PAYMENT_UNPAID.equals(method, ignoreCase = true)
    val label = when {
        unpaid -> stringResource(R.string.payment_unpaid)
        PaymentMethods.PAYMENT_CASH.equals(method, ignoreCase = true) -> stringResource(R.string.payment_cash)
        PaymentMethods.PAYMENT_CARD.equals(method, ignoreCase = true) -> stringResource(R.string.payment_card)
        PaymentMethods.PAYMENT_QR.equals(method, ignoreCase = true) ||
            PaymentMethods.PAYMENT_QRIS.equals(method, ignoreCase = true) -> stringResource(R.string.payment_qris)
        else -> method
    }
    Badge(
        text = label,
        textColor = if (unpaid) palette.confirmedFg else MaterialTheme.colorScheme.onSurface,
        background = if (unpaid) palette.unpaidBg else palette.badgeBg,
        modifier = modifier,
    )
}

@Composable
fun OrderStatusBadge(order: Order, modifier: Modifier = Modifier) {
    val palette = ordersPalette()
    val colors = when {
        order.isPaid() -> palette.paidFg to palette.paidBg
        order.isVoid() -> palette.voidFg to palette.voidBg
        order.isConfirmed() -> palette.confirmedFg to palette.confirmedBg
        else -> MaterialTheme.colorScheme.onSurfaceVariant to palette.badgeBg
    }
    Badge(
        text = order.getStatus(),
        textColor = colors.first,
        background = colors.second,
        modifier = modifier,
    )
}

@Composable
private fun Badge(
    text: String,
    textColor: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Text(
            text = text,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(background)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class OrdersPalette(
    val paidFg: Color,
    val paidBg: Color,
    val confirmedFg: Color,
    val confirmedBg: Color,
    val voidFg: Color,
    val voidBg: Color,
    val unpaidBg: Color,
    val badgeBg: Color,
)

private val LightOrdersPalette = OrdersPalette(
    paidFg = Color(0xFF2E7D4F),
    paidBg = Color(0xFFE3F3E8),
    confirmedFg = Color(0xFF8A5000),
    confirmedBg = Color(0xFFFFF1D6),
    voidFg = Color(0xFFA32D2D),
    voidBg = Color(0xFFF9DEDC),
    unpaidBg = Color(0xFFFFF1D6),
    badgeBg = Color(0xFFF3ECE6),
)

private val DarkOrdersPalette = OrdersPalette(
    paidFg = Color(0xFF6FE39B),
    paidBg = Color(0xFF123A24),
    confirmedFg = Color(0xFFFFC24D),
    confirmedBg = Color(0xFF3D2E08),
    voidFg = Color(0xFFFF6B6B),
    voidBg = Color(0xFF3F1414),
    unpaidBg = Color(0xFF3D2E08),
    badgeBg = Color(0xFF2A2220),
)

@Composable
private fun ordersPalette(): OrdersPalette =
    if (isSystemInDarkTheme()) DarkOrdersPalette else LightOrdersPalette
