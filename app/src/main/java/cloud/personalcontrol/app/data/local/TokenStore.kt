package cloud.personalcontrol.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WidgetSnapshot(
    val todaySpentCents: Long = 0L,
    val dailyLimitCents: Long? = null,
    val currentStreak: Int = 0,
    val bestStreakInMonth: Int = 0,
    val daysWithinLimit: Int = 0,
    val daysElapsed: Int = 0,
    val totalBalanceCents: Long = 0L,
    val monthIncomeCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val monthNetCents: Long = 0L,
    val monthLabel: String = "",
    val updatedAtText: String = "",
)

class TokenStore(context: Context) {

    private val securePrefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrElse {
        context.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val appPrefs: SharedPreferences =
        context.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)

    private val _isLoggedIn = MutableStateFlow(!getRefreshToken().isNullOrBlank() || !getAccessToken().isNullOrBlank())
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    @Synchronized
    fun saveTokens(accessToken: String, refreshToken: String?) {
        securePrefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            if (!refreshToken.isNullOrBlank()) {
                putString(KEY_REFRESH_TOKEN, refreshToken)
            }
            apply()
        }
        _isLoggedIn.value = true
    }

    @Synchronized
    fun getAccessToken(): String? = securePrefs.getString(KEY_ACCESS_TOKEN, null)

    @Synchronized
    fun getRefreshToken(): String? = securePrefs.getString(KEY_REFRESH_TOKEN, null)

    @Synchronized
    fun clearTokens() {
        securePrefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .apply()
        _isLoggedIn.value = false
    }

    fun isBiometricLockEnabled(): Boolean = appPrefs.getBoolean(KEY_BIOMETRIC_LOCK, false)

    fun setBiometricLockEnabled(enabled: Boolean) {
        appPrefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
    }

    fun saveLastAccountId(id: String) {
        appPrefs.edit().putString(KEY_LAST_ACCOUNT_ID, id).apply()
    }

    fun getLastAccountId(): String? = appPrefs.getString(KEY_LAST_ACCOUNT_ID, null)

    fun saveLastCardId(id: String) {
        appPrefs.edit().putString(KEY_LAST_CARD_ID, id).apply()
    }

    fun getLastCardId(): String? = appPrefs.getString(KEY_LAST_CARD_ID, null)

    fun saveWidgetSnapshot(snapshot: WidgetSnapshot) {
        appPrefs.edit()
            .putLong(KEY_WIDGET_TODAY_SPENT, snapshot.todaySpentCents)
            .putLong(KEY_WIDGET_DAILY_LIMIT, snapshot.dailyLimitCents ?: -1L)
            .putInt(KEY_WIDGET_STREAK, snapshot.currentStreak)
            .putInt(KEY_WIDGET_BEST_STREAK, snapshot.bestStreakInMonth)
            .putInt(KEY_WIDGET_DAYS_OK, snapshot.daysWithinLimit)
            .putInt(KEY_WIDGET_DAYS_ELAPSED, snapshot.daysElapsed)
            .putLong(KEY_WIDGET_BALANCE, snapshot.totalBalanceCents)
            .putLong(KEY_WIDGET_INCOME, snapshot.monthIncomeCents)
            .putLong(KEY_WIDGET_EXPENSE, snapshot.monthExpenseCents)
            .putLong(KEY_WIDGET_NET, snapshot.monthNetCents)
            .putString(KEY_WIDGET_MONTH_LABEL, snapshot.monthLabel)
            .putString(KEY_WIDGET_UPDATED_AT, snapshot.updatedAtText)
            .apply()
    }

    fun getWidgetSnapshot(): WidgetSnapshot {
        val rawLimit = appPrefs.getLong(KEY_WIDGET_DAILY_LIMIT, -1L)
        return WidgetSnapshot(
            todaySpentCents = appPrefs.getLong(KEY_WIDGET_TODAY_SPENT, 0L),
            dailyLimitCents = if (rawLimit > 0L) rawLimit else null,
            currentStreak = appPrefs.getInt(KEY_WIDGET_STREAK, 0),
            bestStreakInMonth = appPrefs.getInt(KEY_WIDGET_BEST_STREAK, 0),
            daysWithinLimit = appPrefs.getInt(KEY_WIDGET_DAYS_OK, 0),
            daysElapsed = appPrefs.getInt(KEY_WIDGET_DAYS_ELAPSED, 0),
            totalBalanceCents = appPrefs.getLong(KEY_WIDGET_BALANCE, 0L),
            monthIncomeCents = appPrefs.getLong(KEY_WIDGET_INCOME, 0L),
            monthExpenseCents = appPrefs.getLong(KEY_WIDGET_EXPENSE, 0L),
            monthNetCents = appPrefs.getLong(KEY_WIDGET_NET, 0L),
            monthLabel = appPrefs.getString(KEY_WIDGET_MONTH_LABEL, "") ?: "",
            updatedAtText = appPrefs.getString(KEY_WIDGET_UPDATED_AT, "") ?: "",
        )
    }

    private companion object {
        const val SECURE_PREFS_NAME = "personalcontrol_secure_auth"
        const val FALLBACK_PREFS_NAME = "personalcontrol_auth_fallback"
        const val APP_PREFS_NAME = "personalcontrol_prefs"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"
        const val KEY_LAST_ACCOUNT_ID = "last_account_id"
        const val KEY_LAST_CARD_ID = "last_card_id"
        const val KEY_WIDGET_TODAY_SPENT = "widget_today_spent"
        const val KEY_WIDGET_DAILY_LIMIT = "widget_daily_limit"
        const val KEY_WIDGET_STREAK = "widget_streak"
        const val KEY_WIDGET_BEST_STREAK = "widget_best_streak"
        const val KEY_WIDGET_DAYS_OK = "widget_days_ok"
        const val KEY_WIDGET_DAYS_ELAPSED = "widget_days_elapsed"
        const val KEY_WIDGET_BALANCE = "widget_balance"
        const val KEY_WIDGET_INCOME = "widget_income"
        const val KEY_WIDGET_EXPENSE = "widget_expense"
        const val KEY_WIDGET_NET = "widget_net"
        const val KEY_WIDGET_MONTH_LABEL = "widget_month_label"
        const val KEY_WIDGET_UPDATED_AT = "widget_updated_at"
    }
}
