package cloud.personalcontrol.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cloud.personalcontrol.app.data.model.AccountDto
import cloud.personalcontrol.app.data.model.CardDto
import cloud.personalcontrol.app.data.model.CategoryDto
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.parseCurrencyToCents
import cloud.personalcontrol.app.util.todayIso

private enum class QuickAddMode(val label: String) {
    EXPENSE("Despesa"),
    INCOME("Receita"),
    CARD("Cartão"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    accounts: List<AccountDto>,
    cards: List<CardDto>,
    categories: List<CategoryDto>,
    defaultAccountId: String?,
    defaultCardId: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitAccount: (type: String, amountCents: Long, description: String, occurredOn: String, accountId: String, categoryId: String?) -> Unit,
    onSubmitCard: (cardId: String, amountCents: Long, description: String, occurredOn: String, categoryId: String?, installments: Int) -> Unit,
) {
    val creditCards = remember(cards) { cards.filter { it.kind == "credit" && !it.isArchived } }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember { mutableStateOf(QuickAddMode.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedAccountId by remember(accounts, defaultAccountId) {
        mutableStateOf(
            accounts.firstOrNull { it.id == defaultAccountId }?.id ?: accounts.firstOrNull()?.id
        )
    }
    var selectedCardId by remember(creditCards, defaultCardId) {
        mutableStateOf(
            creditCards.firstOrNull { it.id == defaultCardId }?.id ?: creditCards.firstOrNull()?.id
        )
    }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var installments by remember { mutableIntStateOf(1) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filteredCategories = remember(categories, mode) {
        val kind = if (mode == QuickAddMode.INCOME) "income" else "expense"
        categories.filter { it.kind == kind }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = PcColors.Primary.copy(alpha = 0.24f),
        selectedLabelColor = PcColors.Primary,
        containerColor = PcColors.SurfaceElevated,
        labelColor = PcColors.TextSecondary,
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PcColors.Primary,
        unfocusedBorderColor = PcColors.Border,
        focusedLabelColor = PcColors.Primary,
        unfocusedLabelColor = PcColors.TextSecondary,
        focusedTextColor = PcColors.TextPrimary,
        unfocusedTextColor = PcColors.TextPrimary,
        cursorColor = PcColors.Primary,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PcColors.Surface,
        contentColor = PcColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Lançamento rápido",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PcColors.TextPrimary,
            )

            // Seletor Despesa / Receita / Cartão
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickAddMode.entries.forEach { item ->
                    val enabled = item != QuickAddMode.CARD || creditCards.isNotEmpty()
                    FilterChip(
                        selected = mode == item,
                        onClick = {
                            if (enabled) {
                                mode = item
                                selectedCategoryId = null
                                validationError = null
                            }
                        },
                        enabled = enabled,
                        label = { Text(item.label) },
                        colors = chipColors,
                    )
                }
            }

            // Valor em R$
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Valor (R$)") },
                placeholder = { Text("0,00") },
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            // Descrição
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição (opcional)") },
                placeholder = { Text("Ex.: Almoço, Uber, Mercado...") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            // Conta ou Cartão
            if (mode == QuickAddMode.CARD) {
                Text("Cartão de crédito", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    creditCards.forEach { card ->
                        FilterChip(
                            selected = selectedCardId == card.id,
                            onClick = { selectedCardId = card.id },
                            label = { Text(card.name) },
                            colors = chipColors,
                        )
                    }
                }

                Text("Parcelas", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 6, 12).forEach { count ->
                        FilterChip(
                            selected = installments == count,
                            onClick = { installments = count },
                            label = { Text("${count}x") },
                            colors = chipColors,
                        )
                    }
                }
            } else {
                Text("Conta", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = { selectedAccountId = acc.id },
                            label = { Text(acc.name) },
                            colors = chipColors,
                        )
                    }
                }
            }

            // Chips de categoria em 1 toque
            if (filteredCategories.isNotEmpty()) {
                Text("Categoria", color = PcColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(cat.name) },
                            colors = chipColors,
                        )
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = PcColors.Expense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val cents = parseCurrencyToCents(amountText)
                    if (cents == null) {
                        validationError = "Informe um valor válido maior que zero."
                        return@Button
                    }
                    val today = todayIso()
                    if (mode == QuickAddMode.CARD) {
                        val cardId = selectedCardId
                        if (cardId == null) {
                            validationError = "Selecione um cartão de crédito."
                            return@Button
                        }
                        onSubmitCard(cardId, cents, description, today, selectedCategoryId, installments)
                    } else {
                        val accountId = selectedAccountId
                        if (accountId == null) {
                            validationError = "Selecione uma conta."
                            return@Button
                        }
                        val type = if (mode == QuickAddMode.INCOME) "income" else "expense"
                        onSubmitAccount(type, cents, description, today, accountId, selectedCategoryId)
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PcColors.Primary,
                    contentColor = PcColors.OnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = PcColors.OnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text("Salvar lançamento", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }
    }
}
