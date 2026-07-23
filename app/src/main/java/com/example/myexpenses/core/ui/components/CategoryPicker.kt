package com.example.myexpenses.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.ui.theme.Accents
import com.example.myexpenses.core.ui.theme.InterFamily
import com.example.myexpenses.core.ui.theme.TextPrimary
import com.example.myexpenses.core.ui.theme.TextTertiary
import com.example.myexpenses.core.ui.theme.categoryTone

/**
 * The single category-picker used across Add, Edit, and the Pending-SMS inbox
 * (design §3 / §5). Stateless — the caller passes an already type-filtered
 * [categories] list (each screen has its own `observeByType` flow), so this
 * stays free of Hilt/repository dependencies.
 *
 * @param columns 4 for the full Add screen, 5 for compact inline surfaces.
 * @param discSize emoji-disc diameter — scale down (≈34.dp) at 5 columns.
 */
@Composable
fun CategoryPicker(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    discSize: Dp = 54.dp,
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        userScrollEnabled = scrollable,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(if (discSize < 44.dp) 10.dp else 14.dp),
        modifier = modifier,
    ) {
        items(categories, key = { it.id }) { category ->
            CategoryTile(
                category = category,
                selected = selectedId == category.id,
                discSize = discSize,
                emojiSize = (discSize.value * 0.4f).sp,
                labelSize = if (discSize < 44.dp) 7.5.sp else 8.5.sp,
                onClick = { onSelect(category) },
            )
        }
    }
}

@Composable
private fun CategoryTile(
    category: Category,
    selected: Boolean,
    discSize: Dp,
    emojiSize: TextUnit,
    labelSize: TextUnit,
    onClick: () -> Unit,
) {
    val tone = remember(category.tone) { categoryTone(category.tone) }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tile_scale",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (selected) Modifier.shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = Accents.Amber.copy(alpha = 0.6f),
                        spotColor = Accents.Amber.copy(alpha = 0.8f),
                    ) else Modifier
                )
                .clip(CircleShape)
                .background(tone.bg)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Accents.Amber else Color.Transparent,
                    shape = CircleShape,
                ),
        ) {
            Text(category.emoji, fontSize = emojiSize)
        }
        Text(
            category.label,
            fontSize = labelSize,
            fontFamily = InterFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) TextPrimary else TextTertiary,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
