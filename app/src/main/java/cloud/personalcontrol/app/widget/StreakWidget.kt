package cloud.personalcontrol.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import cloud.personalcontrol.app.MainActivity
import cloud.personalcontrol.app.data.local.TokenStore
import cloud.personalcontrol.app.data.local.WidgetSnapshot
import cloud.personalcontrol.app.util.formatCents

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

class StreakWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = TokenStore(context).getWidgetSnapshot()
        provideContent {
            StreakWidgetContent(snapshot)
        }
    }

    companion object {
        val KEY_OPEN_QUICK_ADD = ActionParameters.Key<Boolean>(MainActivity.EXTRA_OPEN_QUICK_ADD)

        suspend fun refreshAll(context: Context) {
            StreakWidget().updateAll(context)
        }
    }
}

@Composable
private fun StreakWidgetContent(snapshot: WidgetSnapshot) {
    val bgColor = ColorProvider(Color(0xFF0E0C1A))
    val pillBg = ColorProvider(Color(0xFF1F1A36))
    val primaryColor = ColorProvider(Color(0xFFA78BFA))
    val onPrimary = ColorProvider(Color(0xFF0B0A12))
    val textPrimary = ColorProvider(Color(0xFFF5F3FF))
    val textSecondary = ColorProvider(Color(0xFFA39EC0))
    val okColor = ColorProvider(Color(0xFF34D399))
    val overColor = ColorProvider(Color(0xFFF87171))
    val warnColor = ColorProvider(Color(0xFFFBBF24))
    val trackColor = ColorProvider(Color(0xFF262140))

    val limit = snapshot.dailyLimitCents
    val withinLimit = limit == null || snapshot.todaySpentCents <= limit
    val statusColor = if (withinLimit) okColor else overColor
    val progress = if (limit != null && limit > 0L) {
        (snapshot.todaySpentCents.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val openAppAction = actionStartActivity<MainActivity>()
    val openQuickAddAction = actionStartActivity<MainActivity>(
        actionParametersOf(StreakWidget.KEY_OPEN_QUICK_ADD to true)
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .clickable(openAppAction)
            .padding(16.dp),
    ) {
        // Topo: marca + badge de streak
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PersonalControl",
                style = TextStyle(
                    color = primaryColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(pillBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "🔥 ${snapshot.currentStreak}d streak",
                    style = TextStyle(
                        color = warnColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Spacer(GlanceModifier.defaultWeight())

        // Centro: gasto de hoje + barra de progresso do limite
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = if (limit != null) "Gasto de hoje • ${if (withinLimit) "No limite" else "Acima"}" else "Gasto de hoje",
                    style = TextStyle(
                        color = textSecondary,
                        fontSize = 11.sp,
                    ),
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = formatCents(snapshot.todaySpentCents),
                    style = TextStyle(
                        color = statusColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            if (limit != null) {
                Text(
                    text = "de ${formatCents(limit)}",
                    style = TextStyle(
                        color = textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
        }

        if (limit != null && limit > 0L) {
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .cornerRadius(4.dp),
                color = statusColor,
                backgroundColor = trackColor,
            )
        }

        Spacer(GlanceModifier.defaultWeight())

        // Rodapé: saldo + botão + Lançar
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Saldo: ${formatCents(snapshot.totalBalanceCents)}",
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                if (snapshot.updatedAtText.isNotBlank()) {
                    Text(
                        text = "Atualizado às ${snapshot.updatedAtText}",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 10.sp,
                        ),
                    )
                }
            }

            Spacer(GlanceModifier.width(10.dp))

            Box(
                modifier = GlanceModifier
                    .background(primaryColor)
                    .cornerRadius(14.dp)
                    .clickable(openQuickAddAction)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+ Lançar",
                    style = TextStyle(
                        color = onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}
