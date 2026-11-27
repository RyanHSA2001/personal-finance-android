package cloud.personalcontrol.app.data.repository

import android.content.Context
import cloud.personalcontrol.app.data.local.CachedAppData
import cloud.personalcontrol.app.data.local.OfflineCache
import cloud.personalcontrol.app.data.local.TokenStore
import cloud.personalcontrol.app.data.model.AccountDto
import cloud.personalcontrol.app.data.model.ApiErrorResponse
import cloud.personalcontrol.app.data.model.CardDto
import cloud.personalcontrol.app.data.model.CardInvoiceDto
import cloud.personalcontrol.app.data.model.CardTransactionRequest
import cloud.personalcontrol.app.data.model.CategoryDto
import cloud.personalcontrol.app.data.model.DailyBudgetRequest
import cloud.personalcontrol.app.data.model.DashboardDto
import cloud.personalcontrol.app.data.model.GoalContributeRequest
import cloud.personalcontrol.app.data.model.GoalRequest
import cloud.personalcontrol.app.data.model.GoalsOverviewDto
import cloud.personalcontrol.app.data.model.LoginRequest
import cloud.personalcontrol.app.data.model.RecurringApplyResultDto
import cloud.personalcontrol.app.data.model.RecurringDto
import cloud.personalcontrol.app.data.model.RefreshTokenRequest
import cloud.personalcontrol.app.data.model.TransactionDto
import cloud.personalcontrol.app.data.model.TransactionRequest
import cloud.personalcontrol.app.data.model.UserMeDto
import cloud.personalcontrol.app.data.remote.NetworkModule
import cloud.personalcontrol.app.data.remote.PersonalControlApi
import cloud.personalcontrol.app.util.formatMonthLabel
import cloud.personalcontrol.app.widget.MonthlySummaryWidget
import cloud.personalcontrol.app.widget.StreakWidget
import retrofit2.Response
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class ApiException(val statusCode: Int, message: String) : Exception(message)

class PersonalControlRepository(
    private val appContext: Context,
    private val api: PersonalControlApi,
    val tokenStore: TokenStore,
    val offlineCache: OfflineCache,
) {

    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        val response = api.login(LoginRequest(email.trim(), password))
        if (response.code() == 401) {
            throw ApiException(401, "E-mail ou senha incorretos.")
        }
        val body = unwrap(response)
        tokenStore.saveTokens(body.accessToken, body.refreshToken)
    }

    suspend fun logout() {
        val refreshToken = tokenStore.getRefreshToken()
        if (!refreshToken.isNullOrBlank()) {
            runCatching { api.logout(RefreshTokenRequest(refreshToken)) }
        }
        offlineCache.clear()
        tokenStore.clearTokens()
    }

    suspend fun getMe(): Result<UserMeDto> = runCatching { unwrap(api.me()) }

    suspend fun getDashboard(month: String): Result<DashboardDto> = runCatching {
        val dto = unwrap(api.getDashboard(month))
        val current = tokenStore.getWidgetSnapshot()
        tokenStore.saveWidgetSnapshot(
            current.copy(
                totalBalanceCents = dto.totalBalanceCents,
                monthIncomeCents = dto.monthIncomeCents,
                monthExpenseCents = dto.monthExpenseCents,
                monthNetCents = dto.monthNetCents,
                monthLabel = formatMonthLabel(dto.month),
                updatedAtText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            )
        )
        refreshWidgets()
        dto
    }

    suspend fun getAccounts(): Result<List<AccountDto>> = runCatching { unwrap(api.getAccounts()) }

    suspend fun getCategories(): Result<List<CategoryDto>> = runCatching { unwrap(api.getCategories()) }

    suspend fun getTransactions(month: String): Result<List<TransactionDto>> = runCatching {
        unwrap(api.getTransactions(month))
    }

    suspend fun createTransaction(request: TransactionRequest): Result<Unit> = runCatching {
        unwrapUnit(api.createTransaction(request))
        tokenStore.saveLastAccountId(request.accountId)
    }

    suspend fun deleteTransaction(id: String): Result<Unit> = runCatching {
        unwrapUnit(api.deleteTransaction(id))
    }

    suspend fun getGoalsOverview(month: String, today: String): Result<GoalsOverviewDto> = runCatching {
        val dto = unwrap(api.getGoalsOverview(month, today))
        val current = tokenStore.getWidgetSnapshot()
        tokenStore.saveWidgetSnapshot(
            current.copy(
                todaySpentCents = dto.dailyBudget.todaySpentCents,
                dailyLimitCents = dto.dailyBudget.dailyLimitCents,
                currentStreak = dto.dailyBudget.currentStreak,
                bestStreakInMonth = dto.dailyBudget.bestStreakInMonth,
                daysWithinLimit = dto.dailyBudget.daysWithinLimit,
                daysElapsed = dto.dailyBudget.daysElapsed,
                updatedAtText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            )
        )
        refreshWidgets()
        dto
    }

    suspend fun createGoal(request: GoalRequest): Result<Unit> = runCatching {
        unwrapUnit(api.createGoal(request))
    }

    suspend fun contributeGoal(goalId: String, deltaCents: Long): Result<Unit> = runCatching {
        unwrapUnit(api.contributeGoal(goalId, GoalContributeRequest(deltaCents)))
    }

    suspend fun upsertDailyBudget(limitCents: Long, includeCardPurchases: Boolean): Result<Unit> = runCatching {
        unwrapUnit(api.upsertDailyBudget(DailyBudgetRequest(limitCents, includeCardPurchases)))
    }

    suspend fun getRecurring(month: String): Result<List<RecurringDto>> = runCatching {
        unwrap(api.getRecurring(month))
    }

    suspend fun applyRecurringAll(month: String): Result<RecurringApplyResultDto> = runCatching {
        unwrap(api.applyRecurringAll(month))
    }

    suspend fun applyRecurringOne(id: String, month: String): Result<RecurringApplyResultDto> = runCatching {
        unwrap(api.applyRecurringOne(id, month))
    }

    suspend fun getCards(): Result<List<CardDto>> = runCatching { unwrap(api.getCards()) }

    suspend fun getCardInvoice(cardId: String, month: String): Result<CardInvoiceDto> = runCatching {
        unwrap(api.getCardInvoice(cardId, month))
    }

    suspend fun createCardTransaction(cardId: String, request: CardTransactionRequest): Result<Unit> = runCatching {
        unwrapUnit(api.createCardTransaction(cardId, request))
        tokenStore.saveLastCardId(cardId)
    }

    fun saveOfflineSnapshot(data: CachedAppData) = offlineCache.write(data)

    fun loadOfflineSnapshot(): CachedAppData? = offlineCache.read()

    private suspend fun refreshWidgets() {
        runCatching { StreakWidget.refreshAll(appContext) }
        runCatching { MonthlySummaryWidget.refreshAll(appContext) }
    }

    private fun <T> unwrap(response: Response<T>): T {
        if (response.isSuccessful) {
            return response.body() ?: throw ApiException(response.code(), "Resposta vazia do servidor.")
        }
        throw parseError(response)
    }

    private fun unwrapUnit(response: Response<Unit>) {
        if (!response.isSuccessful) {
            throw parseError(response)
        }
    }

    private fun parseError(response: Response<*>): ApiException {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = raw?.let {
            runCatching { NetworkModule.json.decodeFromString(ApiErrorResponse.serializer(), it) }.getOrNull()
        }
        val message = parsed?.error ?: when (response.code()) {
            401 -> "Sua sessão expirou. Entre novamente."
            403 -> "Acesso negado."
            404 -> "Recurso não encontrado."
            else -> "Erro ao comunicar com o servidor (${response.code()})."
        }
        return ApiException(response.code(), message)
    }
}
