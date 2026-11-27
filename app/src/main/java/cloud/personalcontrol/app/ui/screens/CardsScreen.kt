package cloud.personalcontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cloud.personalcontrol.app.data.model.CardDto
import cloud.personalcontrol.app.data.model.CardInvoiceDto
import cloud.personalcontrol.app.ui.MainUiState
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.formatCents
import cloud.personalcontrol.app.util.formatMonthLabel
import cloud.personalcontrol.app.util.formatShortDate
import cloud.personalcontrol.app.util.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(
    state: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRefresh: () -> Unit,
    onOpenInvoice: (cardId: String) -> Unit,
    onCloseInvoice: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonthHeader(
                title = "Cartões",
                monthLabel = formatMonthLabel(state.selectedMonth),
                onPrev = onPreviousMonth,
                onNext = onNextMonth,
                onRefresh = onRefresh,
            )
        }

        if (state.isLoadingInvoice) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PcColors.Primary,
                    trackColor = PcColors.SurfaceElevated,
                )
            }
        }

        if (state.cards.isEmpty()) {
            item {
                Text(
                    text = "Nenhum cartão cadastrado.",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            items(state.cards, key = { it.id }) { card ->
                CreditCardItem(
                    card = card,
                    onClick = {
                        if (card.kind == "credit") onOpenInvoice(card.id)
                    },
                )
            }
        }
    }

    state.selectedInvoice?.let { invoice ->
        CardInvoiceSheet(invoice = invoice, onDismiss = onCloseInvoice)
    }
}

@Composable
private fun CreditCardItem(
    card: CardDto,
    onClick: () -> Unit,
) {
    val accent = parseHexColor(card.color)
    val isCredit = card.kind == "credit"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), PcColors.Surface)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable(enabled = isCredit, onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(card.name, color = PcColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                val subtitle = listOfNotNull(
                    card.issuer.takeIf { it.isNotBlank() },
                    card.last4?.let { "•••• $it" },
                ).joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = PcColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                text = card.brand.uppercase(),
                color = accent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        if (isCredit) {
            val limit = card.creditLimitCents ?: 0L
            val ratio = if (limit > 0L) (card.usedLimitCents.toFloat() / limit.toFloat()).coerceIn(0f, 1f) else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Fatura atual", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = formatCents(card.currentInvoiceCents),
                        color = PcColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Disponível", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = formatCents(card.availableLimitCents),
                        color = PcColors.Income,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                color = accent,
                trackColor = PcColors.SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Limite: ${formatCents(limit)}", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                Text(
                    text = "Toque para ver fatura →",
                    color = PcColors.Primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        } else {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Conta vinculada: ${card.linkedAccountName ?: "-"}",
                color = PcColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
            card.linkedAccountBalanceCents?.let { bal ->
                Text(
                    text = "Saldo: ${formatCents(bal)}",
                    color = PcColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardInvoiceSheet(
    invoice: CardInvoiceDto,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PcColors.Surface,
        contentColor = PcColors.TextPrimary,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${invoice.cardName} • ${formatMonthLabel(invoice.billingMonth)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PcColors.TextPrimary,
                    )
                    Text(
                        text = "Fecha ${formatShortDate(invoice.closingDate)} • Vence ${formatShortDate(invoice.dueDate)} • Status: ${invoice.status}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PcColors.TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Total da fatura", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatCents(invoice.totalCents),
                                color = PcColors.TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Restante", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatCents(invoice.remainingCents),
                                color = if (invoice.remainingCents <= 0L) PcColors.Income else PcColors.Expense,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (invoice.items.isEmpty()) {
                item {
                    Text(
                        text = "Nenhuma compra lançada nesta fatura.",
                        color = PcColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                items(invoice.items, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PcColors.SurfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val title = item.description.ifBlank { item.categoryName ?: "Compra" }
                            val suffix = if (item.installmentTotal > 1) " (${item.installmentNumber}/${item.installmentTotal})" else ""
                            Text(
                                text = "$title$suffix",
                                color = PcColors.TextPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOfNotNull(
                                    formatShortDate(item.occurredOn),
                                    item.categoryName,
                                ).joinToString(" • "),
                                color = PcColors.TextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        val isRefund = item.type == "refund"
                        Text(
                            text = "${if (isRefund) "+" else "-"}${formatCents(item.amountCents)}",
                            color = if (isRefund) PcColors.Income else PcColors.Expense,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
