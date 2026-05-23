package com.example.myexpenses.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.myexpenses.MainActivity
import com.example.myexpenses.R
import com.example.myexpenses.widget.data.DayStats
import com.example.myexpenses.widget.data.WeeklyStats
import com.example.myexpenses.widget.ui.WidgetColorProviders
import com.example.myexpenses.widget.ui.WidgetTokens
import com.example.myexpenses.widget.ui.formatRupees
import kotlinx.coroutines.flow.first
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

class WeeklyStatsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.widgetEntryPoint().weeklyStatsRepository()
        val stats = repository.observe().first()
        provideContent { WeeklyStatsLayout(stats) }
    }
}

@Composable
private fun WeeklyStatsLayout(stats: WeeklyStats) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_tile_bg))
            .cornerRadius(24.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clickable(actionStartActivity(homeIntent(context))),
    ) {
        HeaderRow(streakDays = stats.streakDays)
        Spacer(GlanceModifier.height(8.dp))

        // Bottom-aligned body: the amount text baseline lines up with the chart's
        // 0-line so the eye doesn't have to jump.
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.Bottom,
        ) {
            AmountColumn(
                expense = stats.totalExpense,
                deltaPct = stats.expenseDeltaPct,
                hasData = stats.hasAnyTransactions,
                modifier = GlanceModifier.width(98.dp),
            )
            Spacer(GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                ExpenseBarChart(
                    days = stats.daily,
                    todayIndex = stats.todayIndex,
                    modifier = GlanceModifier.fillMaxWidth().height(52.dp),
                )
                Spacer(GlanceModifier.height(4.dp))
                DayLabels(days = stats.daily, todayIndex = stats.todayIndex)
            }
        }
    }
}

@Composable
private fun HeaderRow(streakDays: Int) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogoMark()
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = "MyEx-pense",
            style = TextStyle(
                color = WidgetColorProviders.textDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
            ),
        )
        Spacer(GlanceModifier.defaultWeight())
        if (streakDays > 0) {
            StreakChip(days = streakDays)
            Spacer(GlanceModifier.width(6.dp))
        }
        AddButton(onClickIntent = addTransactionIntent(context))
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
private fun AddButton(onClickIntent: Intent) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .width(24.dp)
            .height(24.dp)
            .background(WidgetColorProviders.accent)
            .cornerRadius(8.dp)
            .clickable(actionStartActivity(onClickIntent)),
    ) {
        Text(
            text = "+",
            style = TextStyle(
                color = ColorProvider(WidgetTokens.TileBg),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun StreakChip(days: Int) {
    val label = when {
        days >= 30 -> "💎 $days day streak"
        days == 1 -> "🔥 1 day"
        else -> "🔥 $days day streak"
    }
    Box(
        modifier = GlanceModifier
            .background(WidgetColorProviders.streakBg)
            .cornerRadius(999.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = WidgetColorProviders.streakFg,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun AmountColumn(
    expense: Long,
    deltaPct: Int?,
    hasData: Boolean,
    modifier: GlanceModifier = GlanceModifier) {

    Column(modifier = modifier) {
        Text(
            text = "WEEKLY EXPENSE",
            style = TextStyle(
                color = WidgetColorProviders.eyebrow,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(GlanceModifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "₹",
                style = TextStyle(
                    color = WidgetColorProviders.textStrong,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Text(
                text = if (hasData) formatRupees(expense) else "—",
                style = TextStyle(
                    color = WidgetColorProviders.textStrong,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
        Spacer(GlanceModifier.height(4.dp))
        DeltaPill(deltaPct = deltaPct)
    }
}

@Composable
private fun DeltaPill(deltaPct: Int?) {
    val (bg, fg, label) = when {
        deltaPct == null -> Triple(WidgetTokens.DeltaNeutralBg, WidgetTokens.DeltaNeutralFg, "New week")
        deltaPct > 0 -> Triple(WidgetTokens.DeltaUpBg, WidgetTokens.DeltaUpFg, "↑ $deltaPct% vs last wk")
        deltaPct < 0 -> Triple(WidgetTokens.DeltaDownBg, WidgetTokens.DeltaDownFg, "↓ ${-deltaPct}% vs last wk")
        else -> Triple(WidgetTokens.DeltaNeutralBg, WidgetTokens.DeltaNeutralFg, "Flat vs last wk")
    }
    Box(
        modifier = GlanceModifier
            .background(ColorProvider(bg))
            .cornerRadius(999.dp)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(fg),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
            )
        )
    }
}

@Composable
private fun ExpenseBarChart(
    days: List<DayStats>,
    todayIndex: Int,
    modifier: GlanceModifier = GlanceModifier,
) {
    // Use 1.0 as denominator when there's no spend yet, so zero days still
    // render at the min-height tick rather than dividing by zero.
    val maxExpense = days.maxOfOrNull { it.expense }?.takeIf { it > 0 } ?: 1L
    val chartHeight = 52

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEachIndexed { i, day ->
            val ratio = day.expense.toFloat() / maxExpense
            val barDp = (ratio * chartHeight).toInt().coerceAtLeast(if (day.expense > 0) 4 else 2)
            val isToday = i == todayIndex
            val barBg = if (isToday) R.drawable.widget_bar_today else R.drawable.widget_bar_expense
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(chartHeight.dp)
                    .padding(horizontal = 2.dp),
            ) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(barDp.dp)
                        .background(ImageProvider(barBg)),
                ) {}
            }
        }
    }
}

@Composable
private fun DayLabels(days: List<DayStats>, todayIndex: Int) {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        days.forEachIndexed { i, day ->
            val isToday = i == todayIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = day.date.dayOfWeek.getDisplayName(JavaTextStyle.NARROW, Locale.ENGLISH),
                    style = TextStyle(
                        color = if (isToday) WidgetColorProviders.accent else WidgetColorProviders.dayLabel,
                        fontSize = 10.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

// ─── Intents ──────────────────────────────────────────────────────────────────
// Custom actions (not URI deep links) — lets MainActivity dispatch each with
// stack semantics that match what the action means:
//   • OPEN_HOME → popBackStack(Main, inclusive=false): clean return to home.
//   • ADD_TX    → navigate(HomeDetail("new"), launchSingleTop): push on top so
//                 warm taps preserve the user's previous screen for back.
// Cold-launch back-stack correctness (no Splash above target) is handled by
// MainActivity selecting startDestination = Main on any deep-link launch.

const val ACTION_WIDGET_OPEN_HOME = "com.example.myexpenses.widget.OPEN_HOME"
const val ACTION_WIDGET_ADD_TX = "com.example.myexpenses.widget.ADD_TX"

private fun homeIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(ACTION_WIDGET_OPEN_HOME)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

private fun addTransactionIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(ACTION_WIDGET_ADD_TX)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
