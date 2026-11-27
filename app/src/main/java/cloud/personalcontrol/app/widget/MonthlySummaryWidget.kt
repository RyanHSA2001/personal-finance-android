package cloud.personalcontrol.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import cloud.personalcontrol.app.util.formatSignedCents

class MonthlySummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthlySummaryWidget()
}

class MonthlySummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = TokenStore(context).getWidgetSnapshot()
        provideContent {
            MonthlySummaryWidgetContent(snapshot)
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            MonthlySummaryWidget().updateAll(context)
        }
    }
}

@Composable
private fun MonthlySummaryWidgetContent(snapshot: WidgetSnapshot) {
    val bgColor = ColorProvider(Color(0xFF0E0C1A))
    val surfaceColor = ColorProvider(Color(0xFF1A162E))
    val primaryColor = ColorProvider(Color(0xFFA78BFA))
    val onPrimary = ColorProvider(Color(0xFF0B0A12))
    val textPrimary = ColorProvider(Color(0xFFF5F3FF))
    val textSecondary = ColorProvider(Color(0xFFA39EC0))
    val incomeColor = ColorProvider(Color(0xFF34D399))
    val expenseColor = ColorProvider(Color(0xFFF87171))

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
        // Topo
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = if (snapshot.monthLabel.isNotBlank()) "Resumo • ${snapshot.monthLabel}" else "Resumo do mês",
                    style = TextStyle(
                        color = primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = formatCents(snapshot.totalBalanceCents),
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Box(
                modifier = GlanceModifier
                    .background(primaryColor)
                    .cornerRadius(14.dp)
                    .clickable(openQuickAddAction)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = onPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Spacer(GlanceModifier.height(4.dp))

        Text(
            text = "Saldo do mês: ${formatSignedCents(snapshot.monthNetCents)}",
            style = TextStyle(
                color = if (snapshot.monthNetCents >= 0L) incomeColor else expenseColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
        )

        Spacer(GlanceModifier.defaultWeight())

        // Mini cards de Receitas e Despesas
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(surfaceColor)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text("Receitas", style = TextStyle(color = textSecondary, fontSize = 10.sp))
                Text(
                    text = formatCents(snapshot.monthIncomeCents),
                    style = TextStyle(color = incomeColor, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(surfaceColor)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text("Despesas", style = TextStyle(color = textSecondary, fontSize = 10.sp))
                Text(
                    text = formatCents(snapshot.monthExpenseCents),
                    style = TextStyle(color = expenseColor, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
