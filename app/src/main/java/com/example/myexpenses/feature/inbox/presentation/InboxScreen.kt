package com.example.myexpenses.feature.inbox.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myexpenses.core.common.ExpenseCategory
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.common.categoriesFor
import com.example.myexpenses.core.ui.haptic.rememberHaptic
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev1
import com.example.myexpenses.core.ui.theme.BgElev3
import com.example.myexpenses.core.ui.theme.BgElev4
import com.example.myexpenses.core.ui.theme.BorderSubtle
import com.example.myexpenses.core.ui.theme.Danger
import com.example.myexpenses.core.ui.theme.InterFamily
import com.example.myexpenses.core.ui.theme.SerifFamily
import com.example.myexpenses.core.ui.theme.Spacing
import com.example.myexpenses.core.ui.theme.Success
import com.example.myexpenses.core.ui.theme.TextMuted
import com.example.myexpenses.core.ui.theme.TextPrimary
import com.example.myexpenses.core.ui.theme.TextTertiary
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.core.graphics.toColorInt

@Composable
fun InboxScreen(
    onNavigateBack: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel()){

    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()){
        //Header — plain back icon (matches Add/Voice screens), no count chip.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(start = Spacing.sm, end = Spacing.lg, top = Spacing.xs, bottom = Spacing.xs)) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = TextPrimary)
            }
            Text("Inbox", fontFamily = SerifFamily, fontSize = 24.sp, color = TextPrimary)
        }

        if (pending.isEmpty()) {
            EmptyState()
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = Spacing.lg, end = Spacing.lg, top = Spacing.xs,
                bottom = Spacing.huge + bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            item("sub") {
                Text(
                    "Confirm to save, or dismiss to ignore.",
                    fontFamily = InterFamily, fontSize = 12.sp, color = TextTertiary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            items(pending, key = { it.id }) { p ->
                PendingCard(
                    pending = p,
                    onConfirm = { type, cat -> viewModel.confirm(p, type, cat) },
                    onReject = { viewModel.dismiss(p) },
                )
            }
        }
    }
}

// ─── Confirm card (pending SMS) ────────────────────────────────────────────────

@Composable
private fun PendingCard(
    pending: PendingSmsTransaction,
    onConfirm: (TransactionType, ExpenseCategory) -> Unit,
    onReject: () -> Unit) {
    val haptic = rememberHaptic()
    var type by remember(pending.id) { mutableStateOf(pending.parsedType ?: TransactionType.EXPENSE) }
    var category by remember(pending.id) { mutableStateOf(pending.suggestedCategory ?: ExpenseCategory.MISCELLANEOUS) }
    var expanded by remember(pending.id) { mutableStateOf(false) }

    Card {
        CardHeader(
            title = cleanSender(pending.senderName),
            dateTime = pending.receivedAt,
            amount = pending.parsedAmount,
            trailing = { TypeBadge(type) },
        )
        MessageBody(pending.rawSmsBody)

        // Collapsed summary row — tap to reveal the type toggle + category palette.
        CategorySummaryRow(category = category, expanded = expanded) { haptic.click(); expanded = !expanded }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.padding(top = Spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TypePill("Expense", type == TransactionType.EXPENSE) { haptic.click(); type = TransactionType.EXPENSE; category = ExpenseCategory.MISCELLANEOUS }
                    TypePill("Income", type == TransactionType.INCOME) { haptic.click(); type = TransactionType.INCOME; category = ExpenseCategory.OTHER_INCOME }
                }
                // Picking a category collapses the panel back — one tap, done.
                CategoryFlow(type = type, selected = category) { haptic.click(); category = it; expanded = false }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ActionButton("Dismiss", Color.Transparent, Danger, bordered = true, modifier = Modifier.weight(1f)) { haptic.reject(); onReject() }
            ActionButton("Confirm", Accents.Green, BgBase, bordered = false, modifier = Modifier.weight(1f)) { haptic.click(); onConfirm(type, category) }
        }
    }
}

/** Collapsed category row: shows the chosen category + a chevron that flips when open. */
@Composable
private fun CategorySummaryRow(category: ExpenseCategory, expanded: Boolean, onToggle: () -> Unit) {
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BgElev3)
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text("Category", fontFamily = InterFamily, fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.weight(1f))
        Text("${category.emoji} ${category.displayName}", fontFamily = InterFamily, fontSize = 12.sp, color = TextPrimary)
        Icon(
            Icons.Outlined.ExpandMore, contentDescription = null, tint = TextMuted,
            modifier = Modifier.size(16.dp).rotate(chevron),
        )
    }
}

// ─── Card header: icon avatar · title · time · amount ──────────────────────────

@Composable
private fun CardHeader(
    title: String,
    dateTime: LocalDateTime,
    amount: Double?,
    trailing: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Accents.Amber.copy(alpha = 0.14f))) {
            Icon(Icons.Outlined.Sms, contentDescription = null, tint = Accents.Amber, modifier = Modifier.size(16.dp))
        }
        Column(
            modifier = Modifier.weight(1f)){
            Text(
                text = title,
                fontFamily = InterFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(dateTime.short(), fontFamily = InterFamily, fontSize = 11.sp, color = TextMuted)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("₹" + formatAmount(amount), fontFamily = SerifFamily, fontSize = 18.sp, color = TextPrimary)
            trailing?.invoke()
        }
    }
}

/** Quoted SMS body — accent bar + muted text, capped at two lines. */
@Composable
private fun MessageBody(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(BgElev3),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(Accents.Amber.copy(alpha = 0.55f)),
        )
        Text(
            text = text,
            fontFamily = InterFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = TextTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

/** Strips the DLT operator prefix ("AD-HDFCBK" -> "HDFCBK") for a clean title. */
private fun cleanSender(sender: String): String =
    if (sender.contains('-')) sender.substringAfter('-') else sender

/** Red pill for Expense, green pill for Income. */
@Composable
private fun TypeBadge(type: TransactionType) {
    val isIncome = type == TransactionType.INCOME
    val color = if (isIncome) Success else Danger
    Text(
        text = if (isIncome) "Income" else "Expense",
        fontFamily = InterFamily,
        fontSize = 10.sp,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

// ─── Shared bits ───────────────────────────────────────────────────────────────

/** Wrapping (multi-line) palette of small category chips — no horizontal scroll. */
@Composable
private fun CategoryFlow(type: TransactionType, selected: ExpenseCategory?, onPick: (ExpenseCategory) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),   // very small gap between rows
        modifier = Modifier.fillMaxWidth()) {
        categoriesFor(type).forEach { cat ->
            CatChip(cat, selected = cat == selected) { onPick(cat) }
        }
    }
}

@Composable
private fun CatChip(category: ExpenseCategory, selected: Boolean, onClick: () -> Unit) {
    val accent = remember(category) {
        runCatching {
            Color(category.colorHex.toColorInt())
        }.getOrDefault(Accents.Amber)
    }
    // FIXED height — an emoji's glyph box is taller than its font size, which is
    // what was inflating each wrapped row. Pinning the height to 28dp makes rows
    // sit tight together regardless of the emoji.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent.copy(alpha = 0.20f) else BgElev4)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent else Color.Transparent,
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(start = 7.dp, end = 11.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = if (selected) 0.32f else 0.16f)),
        ) {
            Text(category.emoji, fontSize = 10.sp, lineHeight = 10.sp)
        }
        Text(
            text = category.displayName,
            fontSize = 11.sp,
            fontFamily = InterFamily,
            maxLines = 1,
            color = if (selected) TextPrimary else TextTertiary,
        )
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(BgElev1)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content,
    )
}

@Composable
private fun TypePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        fontFamily = InterFamily, fontSize = 12.sp,
        color = if (selected) BgBase else TextTertiary,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Accents.Amber else BgElev4)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 6.dp),
    )
}

@Composable
private fun ActionButton(label: String, container: Color, content: Color, bordered: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .then(if (bordered) Modifier.border(1.dp, content.copy(alpha = 0.5f), RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) { Text(label, fontFamily = InterFamily, fontSize = 13.sp, color = content) }
}

@Composable
private fun EmptyState(){
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()) {
        Icon(Icons.Outlined.Inbox, null, tint = TextMuted, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(Spacing.md))
        Text("Inbox zero", fontFamily = SerifFamily, fontSize = 18.sp, color = TextPrimary)
        Spacer(Modifier.height(Spacing.xs))
        Text("Nothing to confirm or categorize.", fontFamily = InterFamily, fontSize = 12.sp, color = TextTertiary)
    }
}

private val INBOX_DT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM · h:mm a")
private fun LocalDateTime.short(): String = format(INBOX_DT)
private fun formatAmount(amount: Double?): String =
    if (amount == null) "0" else String.format("%,.2f", amount)
