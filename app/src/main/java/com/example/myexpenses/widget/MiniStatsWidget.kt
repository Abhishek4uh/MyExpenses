package com.example.myexpenses.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.first
import androidx.glance.background
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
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
import com.example.myexpenses.MainActivity
import com.example.myexpenses.R
import com.example.myexpenses.widget.data.WeeklyStats
import com.example.myexpenses.widget.ui.DonutBitmapRenderer
import com.example.myexpenses.widget.ui.WidgetColorProviders
import com.example.myexpenses.widget.ui.WidgetTokens
import com.example.myexpenses.widget.ui.formatRupeesCompact

class MiniStatsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.widgetEntryPoint().weeklyStatsRepository()
        val stats = repository.observe().first()
        provideContent { MiniStatsLayout(stats) }
    }
}

@Composable
private fun MiniStatsLayout(stats: WeeklyStats) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_tile_bg))
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(
                actionStartActivity(
                    Intent(context, MainActivity::class.java)
                        .setAction(ACTION_WIDGET_OPEN_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
            LogoMark()
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = "THIS WEEK",
                style = TextStyle(
                    color = WidgetColorProviders.eyebrow,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    DonutBitmapRenderer.render(
                        income = stats.totalIncome,
                        expense = stats.totalExpense,
                        sizePx = DONUT_SIZE_PX,
                    )
                ),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize(),
            )
            CenterLabel(net = stats.netBalance, hasData = stats.hasAnyTransactions)
        }
        Spacer(GlanceModifier.height(6.dp))
        LegendRow()
    }
}

@Composable
private fun LogoMark() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .width(22.dp)
            .height(22.dp)
            .background(WidgetColorProviders.accent)
            .cornerRadius(6.dp),
    ) {
        Text(
            text = "₹",
            style = TextStyle(
                color = ColorProvider(WidgetTokens.TileBg),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun CenterLabel(net: Long, hasData: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "NET",
            style = TextStyle(
                color = WidgetColorProviders.eyebrow,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = if (hasData) formatRupeesCompact(net) else "₹—",
            style = TextStyle(
                color = WidgetColorProviders.textStrong,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun LegendRow() {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Dot(WidgetColorProviders.income)
        Spacer(GlanceModifier.width(4.dp))
        Text(
            text = "Inc",
            style = TextStyle(color = WidgetColorProviders.textDim, fontSize = 9.sp),
        )
        Spacer(GlanceModifier.defaultWeight())
        Dot(WidgetColorProviders.expense)
        Spacer(GlanceModifier.width(4.dp))
        Text(
            text = "Exp",
            style = TextStyle(color = WidgetColorProviders.textDim, fontSize = 9.sp),
        )
    }
}

@Composable
private fun Dot(color: ColorProvider) {
    Box(
        modifier = GlanceModifier
            .width(6.dp)
            .height(6.dp)
            .background(color)
            .cornerRadius(3.dp),
    ) {}
}

private const val DONUT_SIZE_PX = 220
