package cloud.personalcontrol.app.data.model

import kotlinx.serialization.Serializable

// ---------- Auth ----------

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String,
)

@Serializable
data class LoginResponse(
    val accessToken: String,
    val expiresAtUtc: String,
    val sessionId: String,
    val isAdmin: Boolean = false,
    val refreshToken: String? = null,
)

@Serializable
data class UserMeDto(
    val id: String? = null,
    val email: String? = null,
    val name: String? = null,
    val sessionId: String? = null,
    val isAdmin: Boolean = false,
)

@Serializable
data class ApiErrorResponse(
    val error: String? = null,
)

// ---------- Finance ----------

@Serializable
data class AccountDto(
    val id: String,
    val name: String,
    val kind: String,
    val initialBalanceCents: Long,
    val balanceCents: Long,
    val projectedBalanceCents: Long,
    val includeInOverview: Boolean = true,
)

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val kind: String,
    val color: String,
)

@Serializable
data class TransactionRequest(
    val type: String,
    val amountCents: Long,
    val description: String?,
    val occurredOn: String,
    val accountId: String,
    val categoryId: String?,
    val transferAccountId: String? = null,
)

@Serializable
data class TransactionDto(
    val id: String,
    val type: String,
    val amountCents: Long,
    val description: String,
    val occurredOn: String,
    val accountId: String,
    val accountName: String,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryColor: String? = null,
    val transferAccountId: String? = null,
    val transferAccountName: String? = null,
)

@Serializable
data class BudgetDto(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val categoryColor: String,
    val monthlyLimitCents: Long,
    val spentCents: Long,
)

@Serializable
data class CategorySpendDto(
    val categoryId: String? = null,
    val name: String,
    val color: String,
    val amountCents: Long,
)

@Serializable
data class MonthTrendDto(
    val month: String,
    val incomeCents: Long,
    val expenseCents: Long,
)

@Serializable
data class DashboardDto(
    val month: String,
    val totalBalanceCents: Long,
    val projectedBalanceCents: Long,
    val monthIncomeCents: Long,
    val monthAccountExpenseCents: Long,
    val monthExpenseCents: Long,
    val monthNetCents: Long,
    val monthCardInvoicesCents: Long,
    val openCardInvoicesCents: Long,
    val accounts: List<AccountDto> = emptyList(),
    val expenseByCategory: List<CategorySpendDto> = emptyList(),
    val monthlyTrend: List<MonthTrendDto> = emptyList(),
    val budgets: List<BudgetDto> = emptyList(),
    val recentTransactions: List<TransactionDto> = emptyList(),
)

// ---------- Goals & Daily Streak ----------

@Serializable
data class GoalDto(
    val id: String,
    val name: String,
    val kind: String,
    val targetCents: Long,
    val currentCents: Long,
    val effectiveCents: Long,
    val progressPercent: Int,
    val deadline: String? = null,
    val color: String,
)

@Serializable
data class GoalRequest(
    val name: String,
    val kind: String,
    val targetCents: Long,
    val currentCents: Long = 0,
    val deadline: String? = null,
    val color: String? = "#a78bfa",
)

@Serializable
data class GoalContributeRequest(
    val deltaCents: Long,
)

@Serializable
data class DailyBudgetRequest(
    val dailyLimitCents: Long,
    val includeCardPurchases: Boolean,
)

@Serializable
data class DailySpendDayDto(
    val date: String,
    val dayOfMonth: Int,
    val spentCents: Long,
    val status: String,
)

@Serializable
data class DailyBudgetSummaryDto(
    val dailyLimitCents: Long? = null,
    val includeCardPurchases: Boolean = true,
    val todaySpentCents: Long = 0,
    val currentStreak: Int = 0,
    val bestStreakInMonth: Int = 0,
    val daysWithinLimit: Int = 0,
    val daysExceeded: Int = 0,
    val daysElapsed: Int = 0,
    val days: List<DailySpendDayDto> = emptyList(),
)

@Serializable
data class GoalsOverviewDto(
    val month: String,
    val today: String,
    val monthIncomeCents: Long,
    val monthAccountExpenseCents: Long,
    val monthCardInvoicesCents: Long,
    val monthExpenseCents: Long,
    val monthNetCents: Long,
    val goals: List<GoalDto> = emptyList(),
    val dailyBudget: DailyBudgetSummaryDto,
)

// ---------- Cards ----------

@Serializable
data class CardDto(
    val id: String,
    val name: String,
    val kind: String,
    val brand: String,
    val issuer: String,
    val last4: String? = null,
    val color: String,
    val creditLimitCents: Long? = null,
    val usedLimitCents: Long = 0,
    val availableLimitCents: Long = 0,
    val closingDay: Int? = null,
    val dueDay: Int? = null,
    val defaultPaymentAccountId: String? = null,
    val defaultPaymentAccountName: String? = null,
    val linkedAccountId: String? = null,
    val linkedAccountName: String? = null,
    val linkedAccountBalanceCents: Long? = null,
    val currentInvoiceMonth: String? = null,
    val currentInvoiceCents: Long = 0,
    val currentInvoiceStatus: String? = null,
    val isArchived: Boolean = false,
)

@Serializable
data class CardTransactionRequest(
    val type: String = "purchase",
    val totalAmountCents: Long,
    val description: String?,
    val occurredOn: String,
    val categoryId: String?,
    val installments: Int = 1,
    val firstBillingMonth: String? = null,
)

@Serializable
data class CardTransactionDto(
    val id: String,
    val cardId: String,
    val type: String,
    val amountCents: Long,
    val description: String,
    val occurredOn: String,
    val billingMonth: String,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryColor: String? = null,
    val installmentGroupId: String? = null,
    val installmentNumber: Int = 1,
    val installmentTotal: Int = 1,
)

@Serializable
data class CardInvoicePaymentDto(
    val id: String,
    val amountCents: Long,
    val paidOn: String,
    val accountId: String? = null,
    val accountName: String? = null,
)

@Serializable
data class CardInvoiceDto(
    val cardId: String,
    val cardName: String,
    val billingMonth: String,
    val closingDate: String,
    val dueDate: String,
    val status: String,
    val totalCents: Long,
    val paidAmountCents: Long? = null,
    val remainingCents: Long,
    val paidOn: String? = null,
    val paymentAccountId: String? = null,
    val paymentAccountName: String? = null,
    val payments: List<CardInvoicePaymentDto> = emptyList(),
    val items: List<CardTransactionDto> = emptyList(),
)

// ---------- Recurring (Contas Fixas) ----------

@Serializable
data class RecurringDto(
    val id: String,
    val name: String,
    val type: String,
    val amountCents: Long,
    val dayOfMonth: Int,
    val accountId: String,
    val accountName: String,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryColor: String? = null,
    val appliedInMonth: Boolean = false,
)

@Serializable
data class RecurringApplyResultDto(
    val applied: Int,
    val skipped: Int,
)
