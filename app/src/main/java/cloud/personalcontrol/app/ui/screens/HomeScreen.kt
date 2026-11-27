package cloud.personalcontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cloud.personalcontrol.app.data.model.TransactionDto
import cloud.personalcontrol.app.ui.MainUiState
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.formatCents
import cloud.personalcontrol.app.util.formatMonthLabel
import cloud.personalcontrol.app.util.formatShortDate
import cloud.personalcontrol.app.util.formatSignedCents
import cloud.personalcontrol.app.util.parseHexColor

@Composable
fun HomeScreen(
    state: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRefresh: () -> Unit,
) {
    val dash = state.dashboard
    val daily = state.goalsOverview?.dailyBudget

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonthHeader(
                title = state.user?.name?.takeIf { it.isNotBlank() }?.let { "Olá, ${it.substringBefore(" ")}" }
                    ?: "PersonalControl",
                monthLabel = formatMonthLabel(state.selectedMonth),
                onPrev = onPreviousMonth,
                onNext = onNextMonth,
                onRefresh = onRefresh,
            )
        }

        if (state.isRefreshing) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PcColors.Primary,
                    trackColor = PcColors.SurfaceElevated,
                )
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PcColors.Expense.copy(alpha = 0.14f))
                        .border(1.dp, PcColors.Expense.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(state.errorMessage, color = PcColors.Expense, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Card principal de saldo
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1F1738), PcColors.Surface)
                        )
                    )
                    .border(1.dp, PcColors.Border, RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Saldo total em contas", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = formatCents(dash?.totalBalanceCents ?: 0L),
                    color = PcColors.TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SummaryPill(
                        label = "Receitas",
                        value = formatCents(dash?.monthIncomeCents ?: 0L),
                        color = PcColors.Income,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    SummaryPill(
                        label = "Despesas",
                        value = formatCents(dash?.monthExpenseCents ?: 0L),
                        color = PcColors.Expense,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Saldo do mês: ${formatSignedCents(dash?.monthNetCents ?: 0L)}",
                        color = if ((dash?.monthNetCents ?: 0L) >= 0) PcColors.Income else PcColors.Expense,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    if ((dash?.openCardInvoicesCents ?: 0L) > 0L) {
                        Text(
                            text = "Faturas: ${formatCents(dash!!.openCardInvoicesCents)}",
                            color = PcColors.Primary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // Banner rápido de Streak Diário
        if (daily != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PcColors.Surface)
                        .border(1.dp, PcColors.Border, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(PcColors.Warning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = PcColors.Warning,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${daily.currentStreak} dias de streak",
                                color = PcColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val limitText = daily.dailyLimitCents?.let { " / ${formatCents(it)}" } ?: ""
                            Text(
                                text = "Hoje: ${formatCents(daily.todaySpentCents)}$limitText",
                                color = PcColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    val withinLimit = daily.dailyLimitCents == null || daily.todaySpentCents <= daily.dailyLimitCents
                    Text(
                        text = if (withinLimit) "No limite" else "Acima",
                        color = if (withinLimit) PcColors.Income else PcColors.Expense,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        // Gastos por categoria (top 5)
        val categories = dash?.expenseByCategory.orEmpty().take(5)
        if (categories.isNotEmpty()) {
            item {
                SectionCard(title = "Gastos por categoria") {
                    val total = categories.sumOf { it.amountCents }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categories.forEach { cat ->
                            val ratio = (cat.amountCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            val color = parseHexColor(cat.color)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(cat.name, color = PcColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        formatCents(cat.amountCents),
                                        color = PcColors.TextSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = color,
                                    trackColor = PcColors.SurfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Últimos lançamentos
        item {
            Text(
                text = "Últimos lançamentos",
                color = PcColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        val recent = dash?.recentTransactions.orEmpty().take(8)
        if (recent.isEmpty()) {
            item {
                Text(
                    text = "Nenhum lançamento neste mês. Toque em + para registrar.",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            items(recent, key = { it.id }) { tx ->
                TransactionItemCard(tx = tx)
            }
        }
    }
}

@Composable
fun MonthHeader(
    title: String,
    monthLabel: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = PcColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior", tint = PcColors.TextSecondary)
            }
            Text(
                text = monthLabel,
                color = PcColors.TextPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Próximo mês", tint = PcColors.TextSecondary)
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = PcColors.Primary)
            }
        }
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PcColors.SurfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(2.dp))
        Text(value, color = color, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PcColors.Surface)
            .border(1.dp, PcColors.Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, color = PcColors.TextPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
fun TransactionItemCard(
    tx: TransactionDto,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val isIncome = tx.type == "income"
    val isTransfer = tx.type == "transfer"
    val amountColor = when {
        isIncome -> PcColors.Income
        isTransfer -> PcColors.Primary
        else -> PcColors.Expense
    }
    val dotColor = parseHexColor(tx.categoryColor, if (isIncome) PcColors.Income else PcColors.Primary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PcColors.Surface)
            .border(1.dp, PcColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.description.ifBlank { tx.categoryName ?: "Sem descrição" },
                color = PcColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    formatShortDate(tx.occurredOn),
                    tx.accountName,
                    tx.categoryName,
                ).joinToString(" • "),
                color = PcColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        val prefix = if (isIncome) "+" else if (isTransfer) "" else "-"
        Text(
            text = "$prefix${formatCents(tx.amountCents)}",
            color = amountColor,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (trailingAction != null) {
            trailingAction()
        }
    }
}
