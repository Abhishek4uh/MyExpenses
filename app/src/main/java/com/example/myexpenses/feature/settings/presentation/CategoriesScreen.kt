package com.example.myexpenses.feature.settings.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.ui.haptic.rememberHaptic
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.core.ui.theme.BgElev1
import com.example.myexpenses.core.ui.theme.BgElev3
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
import kotlinx.coroutines.launch

/**
 * Settings ▸ Categories — manage the category library (design §6).
 *
 * Expense/Income segmented toggle · tone-tile list · defaults LOCKED ·
 * custom rows deletable · dashed "Add category" button opening a bottom
 * sheet with an emoji grid + auto-CAPS label field.
 */
@Composable
fun CategoriesScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()){
    val haptic = rememberHaptic()
    val all by viewModel.categories.collectAsStateWithLifecycle()
    var selectedType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var showAddSheet by remember { mutableStateOf(false) }

    val visible = remember(all, selectedType) { all.filter { it.type == selectedType } }

    if (showAddSheet) {
        AddCategorySheet(
            type = selectedType,
            onAdd = { label, emoji -> viewModel.addCategory(selectedType, label, emoji) },
            onDismiss = { showAddSheet = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()){

        // ── Top bar ───────────────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)){
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = TextPrimary)
            }
            Column {
                Text(
                    "Categories",
                    fontFamily = SerifFamily,
                    fontSize = 22.sp,
                    color = TextPrimary,
                )
                Text(
                    "${all.size} total · ${all.count { it.isCustom }} custom",
                    fontSize = 11.sp,
                    fontFamily = InterFamily,
                    color = TextTertiary,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // ── Type toggle — coral / green per the design ────────────────────────
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101010))
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(3.dp)){
            SegPill(
                label = "Expense",
                accent = Danger,
                active = selectedType == TransactionType.EXPENSE,
                modifier = Modifier.weight(1f),
            ) {
                haptic.click()
                selectedType = TransactionType.EXPENSE
            }
            SegPill(
                label = "Income",
                accent = Success,
                active = selectedType == TransactionType.INCOME,
                modifier = Modifier.weight(1f),
            ) {
                haptic.click()
                selectedType = TransactionType.INCOME
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── List ──────────────────────────────────────────────────────────────
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()){
            items(visible, key = { it.id }) { category ->
                CategoryManageRow(
                    category = category,
                    onDelete = {
                        haptic.reject()
                        viewModel.deleteCategory(category.id)
                    },
                )
            }
            item(key = "add_button") {
                AddCategoryButton(
                    type = selectedType,
                    onClick = {
                        haptic.click()
                        showAddSheet = true
                    },
                )
            }
        }
    }
}

@Composable
private fun SegPill(
    label: String,
    accent: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit){
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(200),
        label = "seg_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) accent else TextMuted,
        animationSpec = tween(200),
        label = "seg_fg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)){
        Text(
            label,
            fontSize = 13.sp,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun CategoryManageRow(
    category: Category,
    onDelete: () -> Unit){
    val tone = remember(category.tone) { categoryTone(category.tone) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BgElev1)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)){
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tone.bg)){
            Text(category.emoji, fontSize = 18.sp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                category.label,
                fontSize = 13.sp,
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                letterSpacing = 0.4.sp,
            )
            Text(
                if (category.isCustom) "Custom" else "Default",
                fontSize = 10.sp,
                fontFamily = InterFamily,
                color = TextMuted,
            )
        }
        if (category.isCustom) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Danger.copy(alpha = 0.12f))
                    .clickable(onClick = onDelete)){
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete ${category.label}",
                    tint = Danger,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BgElev3)
                    .padding(horizontal = 8.dp, vertical = 4.dp)){
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = TextFaint,
                    modifier = Modifier.size(10.dp),
                )
                Text(
                    "LOCKED",
                    fontSize = 9.sp,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = TextFaint,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

@Composable
private fun AddCategoryButton(
    type: TransactionType,
    onClick: () -> Unit){
    val dashColor = TextFaint
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    ),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                )
            }
            .padding(vertical = 14.dp),
    ){
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.Add, null, tint = TextTertiary, modifier = Modifier.size(16.dp))
        Text(
            "Add ${if (type == TransactionType.EXPENSE) "expense" else "income"} category",
            fontSize = 13.sp,
            fontFamily = InterFamily,
            fontWeight = FontWeight.Medium,
            color = TextTertiary,
        )
        Spacer(Modifier.weight(1f))
    }
}

// ─── Add sheet — emoji grid + CAPS field ─────────────────────────────────────

private val EMOJI_CHOICES = listOf(
    "🍜", "☕", "🍺", "🎮", "📚", "✈️", "⛽", "🐶", "👶", "🎁",
    "💍", "🧾", "🚗", "🏋️", "🎵", "📱", "🧹", "🌱", "⚽", "🎨",
    "💊", "🧳", "🏖️", "🖥️", "👕", "💇", "🎫", "🪙", "📦", "🏷️",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCategorySheet(
    type: TransactionType,
    onAdd: suspend (label: String, emoji: String) -> Boolean,
    onDismiss: () -> Unit){
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(EMOJI_CHOICES.first()) }
    var duplicateError by remember { mutableStateOf(false) }
    val accent = if (type == TransactionType.EXPENSE) Danger else Success

    val enabled = label.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgElev1,
    ){
        // navigationBarsPadding + imePadding (in that order) so the sticky
        // footer rises cleanly above the keyboard without double-counting insets.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // ── Scrolling content ─────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    "New ${if (type == TransactionType.EXPENSE) "expense" else "income"} category",
                    fontFamily = SerifFamily,
                    fontSize = 20.sp,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(16.dp))

                Text(
                    "PICK AN ICON",
                    fontSize = 10.sp,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(10.dp))
                // Non-lazy grid (FlowRow) so it nests inside the verticalScroll.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 6,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    EMOJI_CHOICES.forEach { choice ->
                        val selected = emoji == choice
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (selected) accent.copy(alpha = 0.16f) else BgElev3)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    haptic.click()
                                    emoji = choice
                                }){
                            Text(choice, fontSize = 19.sp)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    "NAME",
                    fontSize = 10.sp,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = label,
                    onValueChange = {
                        // Library rule: labels live in CAPS — enforce as-you-type.
                        label = it.uppercase().take(24)
                        duplicateError = false
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 0.6.sp,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgElev3)
                        .border(
                            1.dp,
                            if (duplicateError) Danger else BorderSubtle,
                            RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        Box {
                            if (label.isEmpty()) {
                                Text(
                                    "E.G. PET CARE",
                                    fontFamily = InterFamily,
                                    fontSize = 16.sp,
                                    color = TextFaint,
                                    letterSpacing = 0.6.sp,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (duplicateError) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "That category already exists",
                        fontSize = 11.sp,
                        fontFamily = InterFamily,
                        color = Danger,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // ── Sticky footer — always-visible Add CTA ────────────────────────
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 18.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (enabled) Accents.Amber else BgElev3)
                    .clickable(enabled = enabled) {
                        scope.launch {
                            val added = onAdd(label, emoji)
                            if (added) {
                                haptic.confirm()
                                onDismiss()
                            } else {
                                haptic.reject()
                                duplicateError = true
                            }
                        }
                    },
            ) {
                Text(
                    "Add $emoji ${label.ifBlank { "category" }}",
                    fontSize = 14.sp,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) BgBase else TextMuted,
                )
            }
        }
    }
}
