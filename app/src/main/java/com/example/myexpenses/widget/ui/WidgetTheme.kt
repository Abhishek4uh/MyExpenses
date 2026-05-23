package com.example.myexpenses.widget.ui

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev3
import com.example.myexpenses.core.ui.theme.BgElev4
import com.example.myexpenses.core.ui.theme.Danger
import com.example.myexpenses.core.ui.theme.Success
import com.example.myexpenses.core.ui.theme.TextMuted
import com.example.myexpenses.core.ui.theme.TextPrimary
import com.example.myexpenses.core.ui.theme.TextTertiary

object WidgetTokens {
    // Surfaces
    val TileBg = BgBase
    val TileBorder = Color(0xFF1F1F1F)
    val DonutTrack = BgElev3

    // Accents (mapped to app theme)
    val Accent = Accents.Amber
    val Income = Success
    val Expense = Danger

    // Streak pill — precomputed from spec's oklch
    val StreakBg = Color(0xFF5C4A2E)
    val StreakFg = Color(0xFFE8B968)

    // Pills
    val DeltaUpBg = Color(0xFF3A1F1B)
    val DeltaUpFg = Danger
    val DeltaDownBg = Color(0xFF1A2E22)
    val DeltaDownFg = Success
    val DeltaNeutralBg = BgElev4
    val DeltaNeutralFg = TextTertiary

    // Typography colors
    val Eyebrow = Color(0xFF777777)
    val DayLabel = Color(0xFF555555)
    val TextStrong = TextPrimary
    val TextMutedToken = TextMuted
    val TextDim = TextTertiary
}

object WidgetColorProviders {
    val tileBg = ColorProvider(WidgetTokens.TileBg)
    val tileBorder = ColorProvider(WidgetTokens.TileBorder)
    val accent = ColorProvider(WidgetTokens.Accent)
    val income = ColorProvider(WidgetTokens.Income)
    val expense = ColorProvider(WidgetTokens.Expense)
    val streakBg = ColorProvider(WidgetTokens.StreakBg)
    val streakFg = ColorProvider(WidgetTokens.StreakFg)
    val eyebrow = ColorProvider(WidgetTokens.Eyebrow)
    val dayLabel = ColorProvider(WidgetTokens.DayLabel)
    val textStrong = ColorProvider(WidgetTokens.TextStrong)
    val textDim = ColorProvider(WidgetTokens.TextDim)
}
