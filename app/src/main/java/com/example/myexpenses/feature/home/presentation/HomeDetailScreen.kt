package com.example.myexpenses.feature.home.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myexpenses.R
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.EntrySource
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.ui.SoundPlayer
import com.example.myexpenses.core.ui.components.CategoryPicker
import com.example.myexpenses.core.ui.haptic.rememberHaptic
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.AppColors
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev1
import com.example.myexpenses.core.ui.theme.BgElev3
import com.example.myexpenses.core.ui.theme.BgElev4
import com.example.myexpenses.core.ui.theme.BorderDefault
import com.example.myexpenses.core.ui.theme.BorderStrong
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
import java.time.format.DateTimeFormatter

// ─── Entry point — routes to the correct mode ─────────────────────────────────

@Composable
fun HomeDetailScreen(
    transactionId: String,
    onNavigateBack: () -> Unit){
    when (transactionId) {
        "voice" -> VoiceEntryScreen(onNavigateBack = onNavigateBack)
        "new"   -> AddTransactionScreen(onNavigateBack = onNavigateBack)
        else    -> TransactionDetailScreen(transactionId = transactionId, onNavigateBack = onNavigateBack)
    }
}

// ─── Add Transaction — Category Launcher ──────────────────────────────────────
//
// Design §3 (CATEGORY_SYSTEM.md): fixed header · scrolling 4-col grid ·
// sticky footer, so the Save CTA is never pushed off-screen.

@Composable
private fun AddTransactionScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel()){
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFlow.collectAsStateWithLifecycle()
    val selected = viewModel.selectedCategory

    // Auto-select the first tile whenever the grid (re)loads with nothing
    // selected — includes the type-switch reset per the design spec.
    LaunchedEffect(categories) {
        if (viewModel.selectedCategory == null && categories.isNotEmpty()) {
            viewModel.onCategoryChange(categories.first())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .imePadding()){

        // ── Fixed header ──────────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)){
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = TextPrimary)
            }
            Text(
                "Add Transaction",
                fontFamily = SerifFamily,
                fontSize = 22.sp,
                color = TextPrimary,
            )
        }

        // Amount strip + type toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)){
            AmountField(
                value = viewModel.amountText,
                onValueChange = viewModel::onAmountChange,
                modifier = Modifier.weight(1f),
            )
            TypeToggle(
                selected = selectedType,
                onSelect = { type ->
                    haptic.click()
                    viewModel.onTypeChange(type)
                },
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)){
            Text(
                "CATEGORY",
                fontSize = 11.sp,
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted,
                letterSpacing = 1.2.sp,
            )
            Text(
                "${categories.size}",
                fontSize = 11.sp,
                fontFamily = InterFamily,
                color = TextFaint,
            )
        }

        // ── Scrolling grid with bottom fade hint ─────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .drawWithContent {
                    drawContent()
                    // Fade mask hinting more rows below the fold.
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, BgBase),
                            startY = size.height * 0.88f,
                            endY = size.height,
                        ),
                    )
                }){
            CategoryPicker(
                categories = categories,
                selectedId = selected?.id,
                onSelect = {
                    haptic.click()
                    viewModel.onCategoryChange(it)
                },
                columns = 4,
                discSize = 54.dp,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                modifier = Modifier.fillMaxSize(),
            )
        }

        // ── Sticky footer — note + Save ───────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, BgBase, BgBase)))
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()){
            NoteField(
                value = viewModel.note,
                onValueChange = viewModel::onNoteChange,
            )
            Spacer(Modifier.height(10.dp))
            SaveButton(
                selected = selected,
                amountText = viewModel.amountText,
                enabled = viewModel.canSave,
                onClick = {
                    haptic.confirm()
                    viewModel.save {
                        SoundPlayer.playOnce(context, R.raw.faaaa)
                        onNavigateBack()
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier){
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BgElev1)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)){
        Text(
            "₹",
            fontFamily = SerifFamily,
            fontStyle = FontStyle.Italic,
            fontSize = 20.sp,
            color = Accents.Amber,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(Accents.Amber),
            textStyle = TextStyle(
                fontFamily = InterFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                letterSpacing = (-0.5).sp,
            ),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            "0",
                            fontFamily = InterFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextFaint,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun TypeToggle(
    selected: TransactionType,
    onSelect: (TransactionType) -> Unit){
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101010))
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(3.dp)){
        TypePill("Expense", Danger, selected == TransactionType.EXPENSE) {
            onSelect(TransactionType.EXPENSE)
        }
        TypePill("Income", Success, selected == TransactionType.INCOME) {
            onSelect(TransactionType.INCOME)
        }
    }
}

@Composable
private fun TypePill(
    label: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit){
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(200),
        label = "type_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) accent else TextMuted,
        animationSpec = tween(200),
        label = "type_fg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)){
        Text(
            label,
            fontSize = 12.sp,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun NoteField(
    value: String,
    onValueChange: (String) -> Unit){
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        cursorBrush = SolidColor(Accents.Amber),
        textStyle = TextStyle(
            fontFamily = InterFamily,
            fontSize = 13.sp,
            color = TextPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BgElev1)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        "Add a note (optional)",
                        fontFamily = InterFamily,
                        fontSize = 13.sp,
                        color = TextFaint,
                    )
                }
                inner()
            }
        },
    )
}

@Composable
private fun SaveButton(
    selected: Category?,
    amountText: String,
    enabled: Boolean,
    onClick: () -> Unit){
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Accents.Amber,
            contentColor = BgBase,
            disabledContainerColor = AppColors.PrimaryContainer,
            disabledContentColor = AppColors.TextDisabled,
        )){
        selected?.let { cat ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(BgBase.copy(alpha = 0.18f))){
                Text(cat.emoji, fontSize = 15.sp)
            }
            Spacer(Modifier.size(10.dp))
        }
        Text(
            text = if (amountText.isBlank()) "Save" else "Save · ₹$amountText",
            fontSize = 15.sp,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

// ─── Transaction Detail (existing transaction) ────────────────────────────────

@Composable
private fun TransactionDetailScreen(
    transactionId: String,
    onNavigateBack: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val transaction by viewModel.getTransactionById(transactionId).collectAsStateWithLifecycle(null)
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BgElev1,
            title = { Text("Delete Transaction?", color = TextPrimary, fontFamily = InterFamily) },
            text = { Text("This action cannot be undone.", color = TextTertiary, fontFamily = InterFamily) },
            confirmButton = {
                TextButton(onClick = {
                    transaction?.let { viewModel.deleteTransaction(it.id) }
                    onNavigateBack()
                }) { Text("Delete", color = Danger, fontFamily = InterFamily) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = TextTertiary, fontFamily = InterFamily)
                }
            }
        )
    }

    if (showEditDialog) {
        transaction?.let { tx ->
            val categories by viewModel.categoriesFor(tx.type)
                .collectAsStateWithLifecycle(emptyList())
            EditTransactionSheet(
                initial = tx,
                categories = categories,
                onDismiss = { showEditDialog = false },
                onSave = { updated ->
                    viewModel.updateTransaction(updated)
                    showEditDialog = false
                }
            )
        }
    }

    val tx = transaction ?: run {
        Box(Modifier.fillMaxSize().background(BgBase))
        return
    }

    val tone       = remember(tx.category.tone) { categoryTone(tx.category.tone) }
    val sign       = if (tx.type == TransactionType.INCOME) "+" else "−"
    val amountStr  = String.format("%.0f", tx.amount)
    val dateStr    = tx.dateTime.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
    val timeStr    = tx.dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // ─── Hero ─────────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(tone.bg.copy(alpha = 0.75f), Color.Transparent)
                        )
                    )
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BgBase.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tone.bg)
                    ) {
                        Text(tx.category.emoji, fontSize = 26.sp)
                    }
                    Text(
                        tx.category.label,
                        fontSize = 12.sp,
                        fontFamily = InterFamily,
                        color = TextTertiary,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "$sign₹",
                            fontFamily = SerifFamily,
                            fontSize = 22.sp,
                            fontStyle = FontStyle.Italic,
                            color = tone.fg,
                            modifier = Modifier.padding(bottom = 10.dp, end = 2.dp)
                        )
                        Text(
                            amountStr,
                            fontFamily = InterFamily,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            letterSpacing = (-1.5).sp
                        )
                    }
                    Text(
                        "$dateStr · $timeStr",
                        fontSize = 12.sp,
                        fontFamily = InterFamily,
                        color = TextTertiary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ─── Detail rows ──────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(BgElev1)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            ) {
                DetailRow(label = "CATEGORY", value = "${tx.category.emoji}  ${tx.category.label}", icon = "📂")
                HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
                DetailRow(label = "NOTE", value = tx.note.ifBlank { "—" }, icon = "📝")
                HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
                DetailRow(
                    label = "SOURCE",
                    value = when (tx.source) {
                        EntrySource.MANUAL -> "Manual entry"
                        EntrySource.VOICE  -> "Voice entry"
                        EntrySource.SMS    -> "Auto-read from SMS"
                    },
                    icon = when (tx.source) {
                        EntrySource.MANUAL -> "✏️"
                        EntrySource.VOICE  -> "🎙️"
                        EntrySource.SMS    -> "📩"
                    }
                )
            }

            // ─── Original SMS (auto-read only) ─────────────────────────────────
            if (tx.source == EntrySource.SMS && !tx.smsBody.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                OriginalSmsCard(
                    body = tx.smsBody!!,
                    sender = tx.sender,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            // ─── Actions ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgElev3)
                        .border(1.dp, BorderDefault, RoundedCornerShape(14.dp))
                        .clickable { showEditDialog = true }
                ) {
                    Text(
                        "Edit",
                        fontSize = 14.sp,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Danger.copy(alpha = 0.12f))
                        .border(1.dp, Danger.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .clickable { showDeleteDialog = true }
                ) {
                    Text(
                        "Delete",
                        fontSize = 14.sp,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        color = Danger
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Expandable "Original message" card — shown only for SMS-sourced transactions
 * that retained their raw body (design §7). Manual/voice never render this.
 */
@Composable
private fun OriginalSmsCard(
    body: String,
    sender: String?,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BgElev1)
            .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BgElev4),
            ) {
                Text("📩", fontSize = 15.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "ORIGINAL MESSAGE",
                    fontSize = 10.sp,
                    fontFamily = InterFamily,
                    color = TextMuted,
                    letterSpacing = 0.8.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    sender?.takeIf { it.isNotBlank() } ?: "SMS",
                    fontSize = 14.sp,
                    fontFamily = InterFamily,
                    color = TextPrimary,
                )
            }
            Text(if (expanded) "▲" else "▼", fontSize = 10.sp, color = TextMuted)
        }
        if (expanded) {
            Spacer(Modifier.height(12.dp))
            Text(
                body,
                fontSize = 13.sp,
                fontFamily = InterFamily,
                color = TextTertiary,
                lineHeight = 19.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgBase)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Parsed on-device · never leaves your phone",
                fontSize = 10.sp,
                fontFamily = InterFamily,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, icon: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BgElev4)
        ) {
            Text(icon, fontSize = 15.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 10.sp,
                fontFamily = InterFamily,
                color = TextMuted,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                fontSize = 14.sp,
                fontFamily = InterFamily,
                color = TextPrimary
            )
        }
    }
}

// ─── Edit Transaction — Bottom Sheet ───────────────────────────────────────────
//
// Design-system styled sheet (reuses AmountField · CategoryPicker · NoteField ·
// SaveButton from the Add flow) so Edit and Add feel identical. Replaces the old
// AlertDialog, which cropped the category grid.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionSheet(
    initial: Transaction,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val haptic = rememberHaptic()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf(String.format("%.0f", initial.amount)) }
    var note by remember { mutableStateOf(initial.note) }
    var selectedCategory by remember { mutableStateOf(initial.category) }
    val canSave = amountText.toDoubleOrNull()?.let { it > 0 } == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgElev1,
        dragHandle = { BottomSheetDefaults.DragHandle(color = BorderStrong) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Text(
                "Edit transaction",
                fontFamily = SerifFamily,
                fontSize = 22.sp,
                color = TextPrimary,
            )
            Spacer(Modifier.height(16.dp))

            SheetLabel("AMOUNT")
            Spacer(Modifier.height(8.dp))
            AmountField(
                value = amountText,
                onValueChange = { v ->
                    if (v.isEmpty() || v.matches(Regex("""^\d{0,10}(\.\d{0,2})?$"""))) {
                        amountText = v
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))

            SheetLabel("CATEGORY")
            Spacer(Modifier.height(10.dp))
            CategoryPicker(
                categories = categories,
                selectedId = selectedCategory.id,
                onSelect = {
                    haptic.click()
                    selectedCategory = it
                },
                columns = 5,
                discSize = 44.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
            )

            Spacer(Modifier.height(18.dp))

            SheetLabel("NOTE")
            Spacer(Modifier.height(8.dp))
            NoteField(value = note, onValueChange = { note = it })

            Spacer(Modifier.height(20.dp))

            SaveButton(
                selected = selectedCategory,
                amountText = amountText,
                enabled = canSave,
                onClick = {
                    val newAmount = amountText.toDoubleOrNull() ?: return@SaveButton
                    haptic.confirm()
                    onSave(
                        initial.copy(
                            amount = newAmount,
                            category = selectedCategory,
                            note = note.trim(),
                        )
                    )
                },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        color = TextMuted,
        letterSpacing = 1.2.sp,
    )
}
