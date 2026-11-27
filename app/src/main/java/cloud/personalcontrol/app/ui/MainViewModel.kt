package cloud.personalcontrol.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cloud.personalcontrol.app.data.local.CachedAppData
import cloud.personalcontrol.app.data.model.AccountDto
import cloud.personalcontrol.app.data.model.CardDto
import cloud.personalcontrol.app.data.model.CardInvoiceDto
import cloud.personalcontrol.app.data.model.CardTransactionRequest
import cloud.personalcontrol.app.data.model.CategoryDto
import cloud.personalcontrol.app.data.model.DashboardDto
import cloud.personalcontrol.app.data.model.GoalRequest
import cloud.personalcontrol.app.data.model.GoalsOverviewDto
import cloud.personalcontrol.app.data.model.RecurringDto
import cloud.personalcontrol.app.data.model.TransactionDto
import cloud.personalcontrol.app.data.model.TransactionRequest
import cloud.personalcontrol.app.data.model.UserMeDto
import cloud.personalcontrol.app.data.repository.PersonalControlRepository
import cloud.personalcontrol.app.util.currentYearMonth
import cloud.personalcontrol.app.util.shiftMonth
import cloud.personalcontrol.app.util.todayIso
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val selectedMonth: String = currentYearMonth(),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val user: UserMeDto? = null,
    val dashboard: DashboardDto? = null,
    val transactions: List<TransactionDto> = emptyList(),
    val goalsOverview: GoalsOverviewDto? = null,
    val cards: List<CardDto> = emptyList(),
    val accounts: List<AccountDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val recurring: List<RecurringDto> = emptyList(),
    val showQuickAdd: Boolean = false,
    val isSubmittingQuickAdd: Boolean = false,
    val selectedInvoice: CardInvoiceDto? = null,
    val isLoadingInvoice: Boolean = false,
    val biometricLockEnabled: Boolean = false,
)

class MainViewModel(
    private val repository: PersonalControlRepository,
) : ViewModel() {

    val isLoggedIn: StateFlow<Boolean> = repository.tokenStore.isLoggedIn

    private val _uiState = MutableStateFlow(
        MainUiState(biometricLockEnabled = repository.tokenStore.isBiometricLockEnabled())
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _loginLoading = MutableStateFlow(false)
    val loginLoading: StateFlow<Boolean> = _loginLoading.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    val lastAccountId: String? get() = repository.tokenStore.getLastAccountId()
    val lastCardId: String? get() = repository.tokenStore.getLastCardId()

    init {
        viewModelScope.launch {
            isLoggedIn.collect { loggedIn ->
                if (loggedIn) {
                    restoreOfflineCache()
                    refreshAll()
                } else {
                    _uiState.value = MainUiState(
                        biometricLockEnabled = repository.tokenStore.isBiometricLockEnabled()
                    )
                }
            }
        }
    }

    private fun restoreOfflineCache() {
        val cached = repository.loadOfflineSnapshot() ?: return
        _uiState.update { current ->
            current.copy(
                user = cached.user ?: current.user,
                dashboard = cached.dashboard ?: current.dashboard,
                transactions = cached.transactions.ifEmpty { current.transactions },
                goalsOverview = cached.goalsOverview ?: current.goalsOverview,
                cards = cached.cards.ifEmpty { current.cards },
                accounts = cached.accounts.ifEmpty { current.accounts },
                categories = cached.categories.ifEmpty { current.categories },
                recurring = cached.recurring.ifEmpty { current.recurring },
            )
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        repository.tokenStore.setBiometricLockEnabled(enabled)
        _uiState.update {
            it.copy(
                biometricLockEnabled = enabled,
                snackbarMessage = if (enabled) "Bloqueio por biometria ativado." else "Bloqueio por biometria desativado.",
            )
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginError.value = "Informe e-mail e senha."
            return
        }
        viewModelScope.launch {
            _loginLoading.value = true
            _loginError.value = null
            val result = repository.login(email, password)
            _loginLoading.value = false
            result.onFailure { err ->
                _loginError.value = err.message ?: "Não foi possível entrar."
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun changeMonth(deltaMonths: Long) {
        val next = shiftMonth(_uiState.value.selectedMonth, deltaMonths)
        _uiState.update { it.copy(selectedMonth = next) }
        refreshAll()
    }

    fun openQuickAdd() {
        _uiState.update { it.copy(showQuickAdd = true) }
    }

    fun closeQuickAdd() {
        _uiState.update { it.copy(showQuickAdd = false) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun refreshAll() {
        val month = _uiState.value.selectedMonth
        val today = todayIso()
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            coroutineScope {
                val meDef = async { repository.getMe() }
                val dashDef = async { repository.getDashboard(month) }
                val txDef = async { repository.getTransactions(month) }
                val goalsDef = async { repository.getGoalsOverview(month, today) }
                val cardsDef = async { repository.getCards() }
                val accountsDef = async { repository.getAccounts() }
                val categoriesDef = async { repository.getCategories() }
                val recurringDef = async { repository.getRecurring(month) }

                val me = meDef.await()
                val dash = dashDef.await()
                val tx = txDef.await()
                val goals = goalsDef.await()
                val cards = cardsDef.await()
                val accounts = accountsDef.await()
                val categories = categoriesDef.await()
                val recurring = recurringDef.await()

                val firstError = listOf(dash, tx, goals, cards, accounts, categories)
                    .firstNotNullOfOrNull { it.exceptionOrNull()?.message }

                _uiState.update { current ->
                    val updated = current.copy(
                        isRefreshing = false,
                        errorMessage = firstError,
                        user = me.getOrNull() ?: current.user,
                        dashboard = dash.getOrNull() ?: current.dashboard,
                        transactions = tx.getOrNull() ?: current.transactions,
                        goalsOverview = goals.getOrNull() ?: current.goalsOverview,
                        cards = cards.getOrNull() ?: current.cards,
                        accounts = accounts.getOrNull() ?: current.accounts,
                        categories = categories.getOrNull() ?: current.categories,
                        recurring = recurring.getOrNull() ?: current.recurring,
                    )
                    if (month == currentYearMonth() && dash.isSuccess) {
                        repository.saveOfflineSnapshot(
                            CachedAppData(
                                month = month,
                                user = updated.user,
                                dashboard = updated.dashboard,
                                transactions = updated.transactions,
                                goalsOverview = updated.goalsOverview,
                                cards = updated.cards,
                                accounts = updated.accounts,
                                categories = updated.categories,
                                recurring = updated.recurring,
                            )
                        )
                    }
                    updated
                }
            }
        }
    }

    fun submitAccountTransaction(
        type: String,
        amountCents: Long,
        description: String,
        occurredOn: String,
        accountId: String,
        categoryId: String?,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingQuickAdd = true) }
            val result = repository.createTransaction(
                TransactionRequest(
                    type = type,
                    amountCents = amountCents,
                    description = description.ifBlank { null },
                    occurredOn = occurredOn,
                    accountId = accountId,
                    categoryId = categoryId,
                )
            )
            _uiState.update { it.copy(isSubmittingQuickAdd = false) }
            result.onSuccess {
                _uiState.update { it.copy(showQuickAdd = false, snackbarMessage = "Lançamento salvo!") }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao salvar lançamento.") }
            }
        }
    }

    fun submitCardPurchase(
        cardId: String,
        amountCents: Long,
        description: String,
        occurredOn: String,
        categoryId: String?,
        installments: Int,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingQuickAdd = true) }
            val result = repository.createCardTransaction(
                cardId = cardId,
                request = CardTransactionRequest(
                    type = "purchase",
                    totalAmountCents = amountCents,
                    description = description.ifBlank { null },
                    occurredOn = occurredOn,
                    categoryId = categoryId,
                    installments = installments.coerceIn(1, 48),
                )
            )
            _uiState.update { it.copy(isSubmittingQuickAdd = false) }
            result.onSuccess {
                _uiState.update { it.copy(showQuickAdd = false, snackbarMessage = "Compra no cartão salva!") }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao salvar compra no cartão.") }
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Lançamento removido.") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.message ?: "Não foi possível excluir.") }
                }
        }
    }

    fun applyRecurringOne(id: String) {
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            repository.applyRecurringOne(id, month)
                .onSuccess { res ->
                    val msg = if (res.applied > 0) "Conta fixa lançada no mês!" else "Já estava lançada neste mês."
                    _uiState.update { it.copy(snackbarMessage = msg) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao lançar conta fixa.") }
                }
        }
    }

    fun applyRecurringAll() {
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            repository.applyRecurringAll(month)
                .onSuccess { res ->
                    val msg = if (res.applied > 0) "${res.applied} conta(s) fixa(s) lançada(s)!" else "Todas já estão lançadas neste mês."
                    _uiState.update { it.copy(snackbarMessage = msg) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao lançar contas fixas.") }
                }
        }
    }

    fun saveDailyBudget(limitCents: Long, includeCardPurchases: Boolean) {
        viewModelScope.launch {
            repository.upsertDailyBudget(limitCents, includeCardPurchases)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Limite diário atualizado!") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao salvar limite diário.") }
                }
        }
    }

    fun createGoal(name: String, kind: String, targetCents: Long) {
        viewModelScope.launch {
            repository.createGoal(
                GoalRequest(
                    name = name.trim(),
                    kind = kind,
                    targetCents = targetCents,
                    currentCents = 0L,
                    color = "#a78bfa",
                )
            ).onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Meta criada!") }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao criar meta.") }
            }
        }
    }

    fun contributeGoal(goalId: String, deltaCents: Long) {
        viewModelScope.launch {
            repository.contributeGoal(goalId, deltaCents)
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Aporte registrado!") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = err.message ?: "Erro ao registrar aporte.") }
                }
        }
    }

    fun openCardInvoice(cardId: String) {
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInvoice = true) }
            repository.getCardInvoice(cardId, month)
                .onSuccess { invoice ->
                    _uiState.update { it.copy(isLoadingInvoice = false, selectedInvoice = invoice) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingInvoice = false,
                            snackbarMessage = err.message ?: "Não foi possível carregar a fatura.",
                        )
                    }
                }
        }
    }

    fun closeCardInvoice() {
        _uiState.update { it.copy(selectedInvoice = null) }
    }

    companion object {
        fun factory(repository: PersonalControlRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository) as T
                }
            }
    }
}
