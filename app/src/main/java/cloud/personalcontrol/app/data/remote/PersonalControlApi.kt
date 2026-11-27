package cloud.personalcontrol.app.data.remote

import cloud.personalcontrol.app.data.model.AccountDto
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
import cloud.personalcontrol.app.data.model.LoginResponse
import cloud.personalcontrol.app.data.model.RecurringApplyResultDto
import cloud.personalcontrol.app.data.model.RecurringDto
import cloud.personalcontrol.app.data.model.RefreshTokenRequest
import cloud.personalcontrol.app.data.model.TransactionDto
import cloud.personalcontrol.app.data.model.TransactionRequest
import cloud.personalcontrol.app.data.model.UserMeDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PersonalControlApi {

    // ---------- Auth ----------

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): Response<LoginResponse>

    @POST("auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequest): Response<Unit>

    @GET("auth/me")
    suspend fun me(): Response<UserMeDto>

    // ---------- Finance ----------

    @GET("dashboard")
    suspend fun getDashboard(@Query("month") month: String): Response<DashboardDto>

    @GET("accounts")
    suspend fun getAccounts(): Response<List<AccountDto>>

    @GET("categories")
    suspend fun getCategories(): Response<List<CategoryDto>>

    @GET("transactions")
    suspend fun getTransactions(
        @Query("month") month: String,
        @Query("limit") limit: Int = 200,
    ): Response<List<TransactionDto>>

    @POST("transactions")
    suspend fun createTransaction(@Body request: TransactionRequest): Response<Unit>

    @DELETE("transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): Response<Unit>

    // ---------- Goals & Daily Streak ----------

    @GET("goals/overview")
    suspend fun getGoalsOverview(
        @Query("month") month: String,
        @Query("today") today: String,
    ): Response<GoalsOverviewDto>

    @POST("goals")
    suspend fun createGoal(@Body request: GoalRequest): Response<Unit>

    @POST("goals/{id}/contribute")
    suspend fun contributeGoal(
        @Path("id") id: String,
        @Body request: GoalContributeRequest,
    ): Response<Unit>

    @PUT("goals/daily-budget")
    suspend fun upsertDailyBudget(@Body request: DailyBudgetRequest): Response<Unit>

    // ---------- Recurring (Contas Fixas) ----------

    @GET("recurring")
    suspend fun getRecurring(@Query("month") month: String): Response<List<RecurringDto>>

    @POST("recurring/apply")
    suspend fun applyRecurringAll(@Query("month") month: String): Response<RecurringApplyResultDto>

    @POST("recurring/{id}/apply")
    suspend fun applyRecurringOne(
        @Path("id") id: String,
        @Query("month") month: String,
    ): Response<RecurringApplyResultDto>

    // ---------- Cards ----------

    @GET("cards")
    suspend fun getCards(@Query("includeArchived") includeArchived: Boolean = false): Response<List<CardDto>>

    @GET("cards/{id}/invoice")
    suspend fun getCardInvoice(
        @Path("id") cardId: String,
        @Query("month") month: String,
    ): Response<CardInvoiceDto>

    @POST("cards/{id}/transactions")
    suspend fun createCardTransaction(
        @Path("id") cardId: String,
        @Body request: CardTransactionRequest,
    ): Response<Unit>
}
