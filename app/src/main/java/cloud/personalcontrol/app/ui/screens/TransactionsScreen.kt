package cloud.personalcontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cloud.personalcontrol.app.ui.MainUiState
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.formatCents
import cloud.personalcontrol.app.util.formatMonthLabel

@Composable
fun TransactionsScreen(
    state: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: (String) -> Unit,
    onApplyRecurringOne: (String) -> Unit,
    onApplyRecurringAll: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("all") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val query = searchQuery.trim().lowercase()
    val filtered = state.transactions.filter { tx ->
        val matchesType = when (filter) {
            "expense" -> tx.type == "expense"
            "income" -> tx.type == "income"
            else -> true
        }
        val matchesQuery = query.isEmpty() ||
            tx.description.lowercase().contains(query) ||
            (tx.categoryName?.lowercase()?.contains(query) == true) ||
            tx.accountName.lowercase().contains(query)
        matchesType && matchesQuery
    }

    val pendingRecurring = state.recurring.filter { !it.appliedInMonth }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            MonthHeader(
                title = "Extrato",
                monthLabel = formatMonthLabel(state.selectedMonth),
                onPrev = onPreviousMonth,
                onNext = onNextMonth,
                onRefresh = onRefresh,
            )
        }

        // Busca rápida no extrato
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar por descrição, categoria ou conta...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = PcColors.TextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar", tint = PcColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PcColors.Primary,
                    unfocusedBorderColor = PcColors.Border,
                    focusedContainerColor = PcColors.Surface,
                    unfocusedContainerColor = PcColors.Surface,
                    focusedTextColor = PcColors.TextPrimary,
                    unfocusedTextColor = PcColors.TextPrimary,
                    cursorColor = PcColors.Primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Contas fixas / recorrentes do mês
        if (state.recurring.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PcColors.Surface)
                        .border(1.dp, PcColors.Border, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Contas Fixas (${state.recurring.size})",
                                color = PcColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (pendingRecurring.isEmpty()) "Todas lançadas neste mês"
                                else "${pendingRecurring.size} pendente(s) no mês",
                                color = if (pendingRecurring.isEmpty()) PcColors.Income else PcColors.TextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (pendingRecurring.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = onApplyRecurringAll,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = PcColors.Primary.copy(alpha = 0.2f),
                                    contentColor = PcColors.Primary,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text("Lançar todas", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    state.recurring.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.name,
                                    color = PcColors.TextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Dia ${rec.dayOfMonth} • ${rec.accountName} • ${formatCents(rec.amountCents)}",
                                    color = PcColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (rec.appliedInMonth) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Lançada",
                                    tint = PcColors.Income,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                FilledTonalButton(
                                    onClick = { onApplyRecurringOne(rec.id) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = PcColors.SurfaceElevated,
                                        contentColor = PcColors.Primary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text("Lançar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PcColors.Primary.copy(alpha = 0.22f),
                    selectedLabelColor = PcColors.Primary,
                    containerColor = PcColors.Surface,
                    labelColor = PcColors.TextSecondary,
                )
                FilterChip(
                    selected = filter == "all",
                    onClick = { filter = "all" },
                    label = { Text("Todos (${filtered.size})") },
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == "expense",
                    onClick = { filter = "expense" },
                    label = { Text("Despesas") },
                    colors = chipColors,
                )
                FilterChip(
                    selected = filter == "income",
                    onClick = { filter = "income" },
                    label = { Text("Receitas") },
                    colors = chipColors,
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "Nenhum lançamento encontrado para este filtro.",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionItemCard(
                    tx = tx,
                    trailingAction = {
                        IconButton(
                            onClick = { onDelete(tx.id) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Excluir",
                                tint = PcColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}
