package cloud.personalcontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cloud.personalcontrol.app.data.model.GoalDto
import cloud.personalcontrol.app.ui.MainUiState
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.formatCents
import cloud.personalcontrol.app.util.formatMonthLabel
import cloud.personalcontrol.app.util.parseCurrencyToCents
import cloud.personalcontrol.app.util.parseHexColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    state: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRefresh: () -> Unit,
    onSaveDailyBudget: (limitCents: Long, includeCardPurchases: Boolean) -> Unit,
    onCreateGoal: (name: String, kind: String, targetCents: Long) -> Unit,
    onContribute: (goalId: String, deltaCents: Long) -> Unit,
) {
    val overview = state.goalsOverview
    val daily = overview?.dailyBudget

    var showLimitDialog by remember { mutableStateOf(false) }
    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var customContributeGoal by remember { mutableStateOf<GoalDto?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonthHeader(
                title = "Metas & Streak",
                monthLabel = formatMonthLabel(state.selectedMonth),
                onPrev = onPreviousMonth,
                onNext = onNextMonth,
                onRefresh = onRefresh,
            )
        }

        if (daily != null) {
            item {
                SectionCard(title = "Streak Diário") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = PcColors.Warning,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${daily.currentStreak} dias seguidos",
                                    color = PcColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                )
                                Text(
                                    text = "Melhor no mês: ${daily.bestStreakInMonth}d • No limite: ${daily.daysWithinLimit}/${daily.daysElapsed}",
                                    color = PcColors.TextSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showLimitDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PcColors.SurfaceElevated,
                                contentColor = PcColors.Primary,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Limite", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val limit = daily.dailyLimitCents
                    if (limit != null && limit > 0L) {
                        val ratio = (daily.todaySpentCents.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                        val exceeded = daily.todaySpentCents > limit
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Gasto de hoje", color = PcColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "${formatCents(daily.todaySpentCents)} / ${formatCents(limit)}",
                                    color = if (exceeded) PcColors.Expense else PcColors.Income,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = if (exceeded) PcColors.Expense else PcColors.Income,
                                trackColor = PcColors.SurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    } else {
                        Text(
                            text = "Toque em \"Limite\" acima para definir seu teto diário e ativar o streak!",
                            color = PcColors.TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    // Grade de quadradinhos do mês
                    if (daily.days.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            daily.days.forEach { day ->
                                val bg = when (day.status) {
                                    "within", "ok" -> PcColors.Income.copy(alpha = 0.85f)
                                    "exceeded", "over" -> PcColors.Expense.copy(alpha = 0.85f)
                                    else -> PcColors.SurfaceElevated
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${day.dayOfMonth}",
                                        color = if (day.status == "future" || day.status == "unconfigured") PcColors.TextSecondary else PcColors.OnPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val goals = overview?.goals.orEmpty()
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Minhas Metas",
                    color = PcColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FilledTonalButton(
                    onClick = { showCreateGoalDialog = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PcColors.Primary.copy(alpha = 0.2f),
                        contentColor = PcColors.Primary,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nova meta", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma meta cadastrada ainda. Toque em \"Nova meta\" para criar.",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                GoalCard(
                    goal = goal,
                    onContribute = onContribute,
                    onCustomContribute = { customContributeGoal = goal },
                )
            }
        }
    }

    if (showLimitDialog) {
        DailyLimitDialog(
            initialLimitCents = daily?.dailyLimitCents,
            initialIncludeCards = daily?.includeCardPurchases ?: true,
            onDismiss = { showLimitDialog = false },
            onConfirm = { cents, includeCards ->
                showLimitDialog = false
                onSaveDailyBudget(cents, includeCards)
            },
        )
    }

    if (showCreateGoalDialog) {
        CreateGoalDialog(
            onDismiss = { showCreateGoalDialog = false },
            onConfirm = { name, kind, targetCents ->
                showCreateGoalDialog = false
                onCreateGoal(name, kind, targetCents)
            },
        )
    }

    customContributeGoal?.let { goal ->
        CustomContributeDialog(
            goalName = goal.name,
            onDismiss = { customContributeGoal = null },
            onConfirm = { cents ->
                customContributeGoal = null
                onContribute(goal.id, cents)
            },
        )
    }
}

@Composable
private fun GoalCard(
    goal: GoalDto,
    onContribute: (goalId: String, deltaCents: Long) -> Unit,
    onCustomContribute: () -> Unit,
) {
    val accent = parseHexColor(goal.color)
    val progress = (goal.progressPercent / 100f).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PcColors.Surface)
            .border(1.dp, PcColors.Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(goal.name, color = PcColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (goal.kind == "monthly_savings") "Economia mensal" else "Caixinha / Objetivo",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                text = "${goal.progressPercent}%",
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = PcColors.SurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatCents(goal.effectiveCents), color = PcColors.TextPrimary, style = MaterialTheme.typography.bodySmall)
            Text("Meta: ${formatCents(goal.targetCents)}", color = PcColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }

        if (goal.kind == "target") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(50_00L to "+ R$ 50", 100_00L to "+ R$ 100").forEach { (cents, label) ->
                    FilledTonalButton(
                        onClick = { onContribute(goal.id, cents) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PcColors.SurfaceElevated,
                            contentColor = PcColors.Primary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
                FilledTonalButton(
                    onClick = onCustomContribute,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PcColors.SurfaceElevated,
                        contentColor = PcColors.TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("+ Outro", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun DailyLimitDialog(
    initialLimitCents: Long?,
    initialIncludeCards: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean) -> Unit,
) {
    var valueText by remember {
        mutableStateOf(
            initialLimitCents?.let { String.format(java.util.Locale("pt", "BR"), "%.2f", it / 100.0) } ?: ""
        )
    }
    var includeCards by remember { mutableStateOf(initialIncludeCards) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PcColors.Surface,
        title = { Text("Limite de gasto diário", color = PcColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it; error = null },
                    label = { Text("Limite diário (R$)") },
                    placeholder = { Text("Ex.: 80,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Incluir compras no cartão", color = PcColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeCards, onCheckedChange = { includeCards = it })
                }
                if (error != null) {
                    Text(error!!, color = PcColors.Expense, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = parseCurrencyToCents(valueText)
                if (cents == null) {
                    error = "Informe um valor maior que zero."
                } else {
                    onConfirm(cents, includeCards)
                }
            }) {
                Text("Salvar", color = PcColors.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = PcColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun CreateGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("target") }
    var targetText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PcColors.Surface,
        title = { Text("Nova Meta", color = PcColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da meta") },
                    placeholder = { Text("Ex.: Reserva de emergência") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PcColors.Primary.copy(alpha = 0.24f),
                        selectedLabelColor = PcColors.Primary,
                    )
                    FilterChip(
                        selected = kind == "target",
                        onClick = { kind = "target" },
                        label = { Text("Caixinha") },
                        colors = colors,
                    )
                    FilterChip(
                        selected = kind == "monthly_savings",
                        onClick = { kind = "monthly_savings" },
                        label = { Text("Economia mensal") },
                        colors = colors,
                    )
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; error = null },
                    label = { Text("Valor objetivo (R$)") },
                    placeholder = { Text("Ex.: 5000,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, color = PcColors.Expense, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = parseCurrencyToCents(targetText)
                when {
                    name.isBlank() -> error = "Informe um nome para a meta."
                    cents == null -> error = "Informe um valor maior que zero."
                    else -> onConfirm(name, kind, cents)
                }
            }) {
                Text("Criar", color = PcColors.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = PcColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun CustomContributeDialog(
    goalName: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var valueText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PcColors.Surface,
        title = { Text("Aportar em $goalName", color = PcColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it; error = null },
                    label = { Text("Valor do aporte (R$)") },
                    placeholder = { Text("Ex.: 250,00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, color = PcColors.Expense, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = parseCurrencyToCents(valueText)
                if (cents == null) error = "Informe um valor maior que zero."
                else onConfirm(cents)
            }) {
                Text("Aportar", color = PcColors.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = PcColors.TextSecondary)
            }
        },
    )
}
