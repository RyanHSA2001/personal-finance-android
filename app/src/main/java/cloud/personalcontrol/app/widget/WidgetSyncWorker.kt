package cloud.personalcontrol.app.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cloud.personalcontrol.app.PersonalControlApp
import cloud.personalcontrol.app.util.currentYearMonth
import cloud.personalcontrol.app.util.todayIso
import java.util.concurrent.TimeUnit

class WidgetSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PersonalControlApp ?: return Result.success()
        if (!app.tokenStore.isLoggedIn.value) return Result.success()

        val month = currentYearMonth()
        val today = todayIso()

        val dash = app.repository.getDashboard(month)
        val goals = app.repository.getGoalsOverview(month, today)

        return if (dash.isSuccess || goals.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "personalcontrol_widget_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WidgetSyncWorker>(30, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
