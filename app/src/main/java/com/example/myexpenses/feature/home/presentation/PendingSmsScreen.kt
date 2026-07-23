package com.example.myexpenses.feature.home.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.ui.components.CategoryPicker
import com.example.myexpenses.core.ui.haptic.rememberHaptic
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev1
import com.example.myexpenses.core.ui.theme.BgElev3
import com.example.myexpenses.core.ui.theme.BgElev4
import com.example.myexpenses.core.ui.theme.BgElev5
import com.example.myexpenses.core.ui.theme.BorderDefault
import com.example.myexpenses.core.ui.theme.BorderSubtle
import com.example.myexpenses.core.ui.theme.Danger
import com.example.myexpenses.core.ui.theme.InterFamily
import com.example.myexpenses.core.ui.theme.SerifFamily
import com.example.myexpenses.core.ui.theme.Success
import com.example.myexpenses.core.ui.theme.TextFaint
import com.example.myexpenses.core.ui.theme.TextMuted
import com.example.myexpenses.core.ui.theme.TextPrimary
import com.example.myexpenses.core.ui.theme.TextTertiary
import com.example.myexpenses.core.ui.theme.categoryTone
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Pending-SMS staging inbox (design v5 · PENDING_SMS_SCREEN.md). Auto-read bank
 * SMS land here; per item the user sets Expense/Income, picks a category, reads
 * the original SMS, then Accepts (→ transaction) or dismisses. Nothing reaches
 * the ledger until Accepted.
 */
@Composable
fun PendingSmsScreen(
    onNavigateBack: () -> Unit,
    viewModel: PendingSmsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1800)
            toast = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BgBase)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // ── App bar ───────────────────────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pending SMS", fontFamily = SerifFamily, fontSize = 22.sp, color = TextPrimary)
                    Text(
                        if (state.items.isEmpty()) "All clear" else "${state.items.size} read · tap to review",
                        fontSize = 11.sp,
                        fontFamily = InterFamily,
                        color = TextTertiary,
                    )
                }
                ScanButton(scanning = state.isScanning) {
                    haptic.click()
                    viewModel.scan()
                }
            }

            // ── Utility row (count + Clear all) ───────────────────────────────
            if (state.items.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        "${state.items.size} PENDING",
                        fontSize = 11.sp,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = TextFaint,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(Danger.copy(alpha = 0.12f))
                            .border(1.dp, Danger.copy(alpha = 0.3f), RoundedCornerShape(100.dp))
                            .clickable {
                                haptic.reject()
                                viewModel.clearAll()
                                expandedId = null
                                toast = "Inbox cleared"
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = Danger, modifier = Modifier.size(14.dp))
                        Text("Clear all", fontSize = 12.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, color = Danger)
                    }
                }
            }

            // ── List / empty state ────────────────────────────────────────────
            if (state.items.isEmpty() && !state.isLoading) {
                EmptyInbox(onScan = { haptic.click(); viewModel.scan() })
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        InboxItem(
                            item = item,
                            expanded = expandedId == item.id,
                            categories = if (item.type == TransactionType.EXPENSE) state.expenseCategories else state.incomeCategories,
                            onToggle = { expandedId = if (expandedId == item.id) null else item.id },
                            onType = { viewModel.setType(item.id, it) },
                            onMap = { cat -> viewModel.map(item.id, cat) },
                            onAccept = {
                                haptic.confirm()
                                viewModel.accept(item)
                                expandedId = null
                                toast = "Added to transactions"
                            },
                            onDismiss = {
                                haptic.reject()
                                viewModel.dismiss(item.id)
                                if (expandedId == item.id) expandedId = null
                                toast = "Dismissed"
                            },
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }

        // ── Toast ─────────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(BgElev5)
                    .border(1.dp, BorderDefault, RoundedCornerShape(100.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Accents.Amber))
                Text(toast.orEmpty(), fontSize = 12.5.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun ScanButton(scanning: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "scan")
    val rot by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_rot",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BgElev3)
            .border(1.dp, BorderDefault, RoundedCornerShape(10.dp))
            .clickable(enabled = !scanning, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(
            Icons.Outlined.Sync,
            contentDescription = "Scan",
            tint = if (scanning) Accents.Amber else TextTertiary,
            modifier = Modifier.size(14.dp).then(if (scanning) Modifier.rotate(rot) else Modifier),
        )
        Text(
            if (scanning) "Scanning…" else "Scan",
            fontSize = 12.sp,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
            color = if (scanning) Accents.Amber else TextTertiary,
        )
    }
}

@Composable
private fun InboxItem(
    item: PendingItemUi,
    expanded: Boolean,
    categories: List<Category>,
    onToggle: () -> Unit,
    onType: (TransactionType) -> Unit,
    onMap: (Category?) -> Unit,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isExpense = item.type == TransactionType.EXPENSE
    var smsOpen by remember(item.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (expanded) BgElev1 else Color.Transparent),
    ) {
        androidx.compose.material3.HorizontalDivider(color = Color(0xFF111111), thickness = 1.dp)

        // Collapsed row (no MAP pill in v5)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (item.category != null) {
                val tone = categoryTone(item.category.tone)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(tone.bg),
                ) { Text(item.category.emoji, fontSize = 17.sp) }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Accents.Amber.copy(alpha = 0.18f)),
                ) { Text("🏷️", fontSize = 15.sp) }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.merchant,
                        fontSize = 14.sp,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${if (isExpense) "−" else "+"} ₹${formatAmount(item.amount)}",
                        fontSize = 14.sp,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpense) TextPrimary else Success,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${item.sender} · ${item.time}", fontSize = 11.sp, fontFamily = InterFamily, color = TextMuted, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        null,
                        tint = TextFaint,
                        modifier = Modifier.size(16.dp).rotate(if (expanded) 180f else 0f),
                    )
                }
            }
        }

        // Expanded panel
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                // 1. Expense/Income toggle (full width — no account chip)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgElev3)
                        .border(1.dp, BorderDefault, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                ) {
                    TypeSeg("Expense", Danger, isExpense, Modifier.weight(1f)) { onType(TransactionType.EXPENSE) }
                    TypeSeg("Income", Success, !isExpense, Modifier.weight(1f)) { onType(TransactionType.INCOME) }
                }

                Spacer(Modifier.height(12.dp))

                // 2. Category grid — always visible, filtered by effective type
                Text(
                    "PICK A CATEGORY",
                    fontSize = 10.sp,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                CategoryPicker(
                    categories = categories,
                    selectedId = item.category?.id,
                    onSelect = onMap,
                    columns = 5,
                    discSize = 34.dp,
                    scrollable = false,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                )

                Spacer(Modifier.height(12.dp))

                // 3. Original SMS card — always visible, 2-line clamp (tap to expand)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgBase)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                        .clickable { smsOpen = !smsOpen }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("📩", fontSize = 11.sp)
                        Text(
                            item.sender,
                            fontSize = 10.sp,
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Bold,
                            color = TextTertiary,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = TextFaint, modifier = Modifier.size(12.dp).rotate(if (smsOpen) 180f else 0f))
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        item.rawSms,
                        fontSize = 11.sp,
                        fontFamily = InterFamily,
                        color = Color(0xFF9A9A9A),
                        lineHeight = 16.5.sp,
                        maxLines = if (smsOpen) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 4. Accept + delete
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val canAccept = item.mapped
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (canAccept) Accents.Amber else BgElev4)
                            .clickable(enabled = canAccept, onClick = onAccept),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Check, null, tint = if (canAccept) BgBase else TextMuted, modifier = Modifier.size(15.dp))
                            Text("Accept", fontSize = 13.sp, fontFamily = InterFamily, fontWeight = FontWeight.Bold, color = if (canAccept) BgBase else TextMuted)
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Danger.copy(alpha = 0.14f))
                            .border(1.dp, Danger.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, "Dismiss", tint = Danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeSeg(
    label: String,
    accent: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(180),
        label = "seg_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) accent else TextMuted,
        animationSpec = tween(180),
        label = "seg_fg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(if (active) Modifier.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(label, fontSize = 12.sp, fontFamily = InterFamily, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun EmptyInbox(onScan: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = 80.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Accents.Amber.copy(alpha = 0.14f)),
        ) {
            Icon(Icons.Rounded.Check, null, tint = Accents.Amber, modifier = Modifier.size(28.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("All caught up", fontSize = 16.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text("No pending SMS to review.", fontSize = 13.sp, fontFamily = InterFamily, color = TextTertiary)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(BgElev3)
                .border(1.dp, BorderDefault, RoundedCornerShape(12.dp))
                .clickable(onClick = onScan)
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Outlined.Sync, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
            Text("Scan for new messages", fontSize = 13.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, color = TextTertiary)
        }
        Spacer(Modifier.weight(1.4f))
    }
}

private fun formatAmount(amount: Double): String =
    String.format(Locale.getDefault(), "%,.0f", amount)
