package com.example.myexpenses.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myexpenses.core.ui.haptic.rememberHaptic
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev1
import com.example.myexpenses.core.ui.theme.BgElev3
import com.example.myexpenses.core.ui.theme.BorderSubtle
import com.example.myexpenses.core.ui.theme.Danger
import com.example.myexpenses.core.ui.theme.InterFamily
import com.example.myexpenses.core.ui.theme.Success
import com.example.myexpenses.core.ui.theme.TextMuted
import com.example.myexpenses.core.ui.theme.TextPrimary
import com.example.myexpenses.core.ui.theme.TextTertiary
import com.example.myexpenses.widget.WidgetVariant
import androidx.compose.foundation.Canvas

@Composable
fun WidgetChooserDialog(
    onDismiss: () -> Unit,
    onAdd: (WidgetVariant) -> Unit,
) {
    val haptic = rememberHaptic()
    var selected by remember { mutableStateOf(WidgetVariant.Weekly4x2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElev1,
        title = {
            Text(
                "Home screen widget",
                color = TextPrimary,
                fontFamily = InterFamily,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column {
                Text(
                    "Pick a style for your home screen.",
                    color = TextTertiary,
                    fontFamily = InterFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    VariantCard(
                        modifier = Modifier.weight(1f),
                        title = "Weekly",
                        size = "4×2",
                        subtitle = "Bar chart + streak",
                        selected = selected == WidgetVariant.Weekly4x2,
                        onSelect = { selected = WidgetVariant.Weekly4x2 },
                        preview = { WeeklyMiniature() },
                    )
                    VariantCard(
                        modifier = Modifier.weight(1f),
                        title = "Mini",
                        size = "2×2",
                        subtitle = "Donut + balance",
                        selected = selected == WidgetVariant.Mini2x2,
                        onSelect = { selected = WidgetVariant.Mini2x2 },
                        preview = { MiniMiniature() },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "To remove a widget later, long-press it on your home screen.",
                    color = TextMuted,
                    fontFamily = InterFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.click()
                    onAdd(selected)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accents.Amber,
                    contentColor = BgBase,
                ),
                shape = RoundedCornerShape(10.dp),
            ) { Text("Add to home", fontFamily = InterFamily) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now", color = TextMuted, fontFamily = InterFamily)
            }
        },
    )
}

@Composable
private fun VariantCard(
    modifier: Modifier,
    title: String,
    size: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val haptic = rememberHaptic()
    val border = if (selected) Accents.Amber else BorderSubtle
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BgBase)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = {
                // tick() — light "selection changed" cue; less heavy than click()
                // since picking a variant isn't a commit, just a preview switch.
                haptic.tick()
                onSelect()
            })
            .padding(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            RadioDot(selected = selected)
            Spacer(Modifier.width(6.dp))
            Text(
                title,
                color = TextPrimary,
                fontFamily = InterFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                size,
                color = TextMuted,
                fontFamily = InterFamily,
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BgElev1),
            contentAlignment = Alignment.Center,
        ) { preview() }
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            color = TextTertiary,
            fontFamily = InterFamily,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .border(1.5.dp, if (selected) Accents.Amber else TextMuted, CircleShape),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Accents.Amber),
            )
        }
    }
}

/** Stylized preview of the 4×2 widget — 7 bars, today highlighted in amber. */
@Composable
private fun WeeklyMiniature() {
    val heights = listOf(0.30f, 0.55f, 0.20f, 0.70f, 0.40f, 0.85f, 0.50f)
    val todayIdx = 6
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(48.dp),
    ) {
        heights.forEachIndexed { i, h ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((48 * h).dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(if (i == todayIdx) Accents.Amber else Danger),
            )
        }
    }
}

/** Stylized preview of the 2×2 widget — donut with income/expense arcs. */
@Composable
private fun MiniMiniature() {
    Canvas(modifier = Modifier.size(48.dp)) {
        val stroke = 7f
        val inset = stroke / 2f
        val rect = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        // Track
        drawArc(
            color = BgElev3,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = rect,
            style = Stroke(width = stroke),
        )
        // Income (40%)
        drawArc(
            color = Success,
            startAngle = -90f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = topLeft,
            size = rect,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Expense (60%)
        drawArc(
            color = Danger,
            startAngle = 54f,
            sweepAngle = 216f,
            useCenter = false,
            topLeft = topLeft,
            size = rect,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

