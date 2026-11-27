package cloud.personalcontrol.app.data.local

import android.content.Context
import cloud.personalcontrol.app.data.model.AccountDto
import cloud.personalcontrol.app.data.model.CardDto
import cloud.personalcontrol.app.data.model.CategoryDto
import cloud.personalcontrol.app.data.model.DashboardDto
import cloud.personalcontrol.app.data.model.GoalsOverviewDto
import cloud.personalcontrol.app.data.model.RecurringDto
import cloud.personalcontrol.app.data.model.TransactionDto
import cloud.personalcontrol.app.data.model.UserMeDto
import cloud.personalcontrol.app.data.remote.NetworkModule
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class CachedAppData(
    val month: String = "",
    val user: UserMeDto? = null,
    val dashboard: DashboardDto? = null,
    val transactions: List<TransactionDto> = emptyList(),
    val goalsOverview: GoalsOverviewDto? = null,
    val cards: List<CardDto> = emptyList(),
    val accounts: List<AccountDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val recurring: List<RecurringDto> = emptyList(),
)

class OfflineCache(context: Context) {

    private val cacheFile = File(context.filesDir, "personalcontrol_cache_v1.json")

    @Synchronized
    fun read(): CachedAppData? = runCatching {
        if (!cacheFile.exists()) return null
        val text = cacheFile.readText(Charsets.UTF_8)
        NetworkModule.json.decodeFromString(CachedAppData.serializer(), text)
    }.getOrNull()

    @Synchronized
    fun write(data: CachedAppData) {
        runCatching {
            val encoded = NetworkModule.json.encodeToString(CachedAppData.serializer(), data)
            cacheFile.writeText(encoded, Charsets.UTF_8)
        }
    }

    @Synchronized
    fun clear() {
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }
}
