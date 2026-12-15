package com.example.passcard.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.passcard.data.PasswordCategories
import com.example.passcard.ui.theme.*

@Composable
internal fun EditCategorySummary(
    selectedCategory: String,
    isZh: Boolean,
    enabled: Boolean,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    Row(
        modifier = modifier.fillMaxWidth().padding(end = Spacing6),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PressableScale(
            onClick = onChoose,
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics { role = Role.Button }
        ) {
            Crossfade(
                targetState = selectedCategory,
                animationSpec = tween(if (touchInput) MotionDuration.Standard else 0, easing = MotionEasing.EnterExit),
                label = "category_selection"
            ) { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(start = Spacing14, top = Spacing10, bottom = Spacing10),
                    horizontalArrangement = Arrangement.spacedBy(Spacing12),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryEmblem(category)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing2)) {
                        Text(
                            text = if (isZh) "分类" else "Category",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = PasswordCategories.label(category, isZh),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = colors.muted)
                }
            }
        }
        PressableScale(
            onClick = onRemove,
            enabled = enabled,
            modifier = Modifier.semantics { role = Role.Button }
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = if (isZh) "移除分类" else "Remove category",
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun EditCategoryChoices(
    categories: List<String>,
    selectedCategory: String,
    isZh: Boolean,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalThemeColors.current
    val cellWidth = (if (isZh) 90.dp else 118.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val selectedIndex = remember(categories, selectedCategory) {
        categories.indexOfFirst { PasswordCategories.matches(it, selectedCategory) }
    }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0))
    val tileShape = RoundedCornerShape(Radius16)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing14)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(cellWidth),
            state = gridState,
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(Spacing10),
            verticalArrangement = Arrangement.spacedBy(Spacing10)
        ) {
            items(categories, key = { it }) { category ->
                val isSelected = PasswordCategories.matches(selectedCategory, category)
                PressableScale(
                    onClick = { onSelect(category) },
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) colors.primaryLight else colors.surfaceVariant, tileShape)
                            .then(if (isSelected) Modifier.border(1.5.dp, colors.primary, tileShape) else Modifier)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing8, vertical = Spacing12),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing6)
                        ) {
                            CategoryEmblem(category)
                            Text(
                                text = PasswordCategories.label(category, isZh),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(Spacing6)
                                    .background(colors.primary, CircleShape)
                                    .padding(Spacing2)
                                    .size(13.dp)
                            )
                        }
                    }
                }
            }
        }
        PressableScale(
            onClick = onCreate,
            modifier = Modifier.semantics { role = Role.Button }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(colors.primaryLight, RoundedCornerShape(Radius14))
                    .padding(Spacing10),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing6, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(20.dp), tint = colors.primary)
                Text(
                    text = if (isZh) "新建分类" else "New category",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary
                )
            }
        }
    }
}

@Composable
private fun CategoryEmblem(category: String) {
    val colors = LocalThemeColors.current
    val (glyph, accent) = when (PasswordCategories.key(category)) {
        "Social Media" -> Icons.Outlined.Groups to colors.blue
        "Work" -> Icons.Outlined.WorkOutline to colors.primary
        "Finance" -> Icons.Outlined.AccountBalance to colors.success
        "Shopping" -> Icons.Outlined.ShoppingBag to colors.warning
        "Entertainment" -> Icons.Outlined.Theaters to colors.cyan
        "AI" -> Icons.Outlined.AutoAwesome to colors.primary
        "Gaming" -> Icons.Outlined.SportsEsports to colors.blue
        "Education" -> Icons.Outlined.School to colors.success
        "Other" -> Icons.Outlined.Widgets to colors.onSurfaceVariant
        else -> Icons.Outlined.LocalOffer to colors.primary
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(accent.copy(alpha = if (colors.isDark) 0.15f else 0.10f), RoundedCornerShape(Radius10)),
        contentAlignment = Alignment.Center
    ) {
        Icon(glyph, null, Modifier.size(19.dp), tint = accent)
    }
}
