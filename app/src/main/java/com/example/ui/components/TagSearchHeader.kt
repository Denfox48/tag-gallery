package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TagEntity
import com.example.ui.FilterUiState
import com.example.ui.TagFilterMode

@Composable
fun TagSearchHeader(
    allTags: List<TagEntity>,
    filterState: FilterUiState,
    resultCount: Int,
    totalCount: Int,
    onQueryChange: (String) -> Unit,
    onCycleTagFilter: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onOpenTagManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHelpBanner by remember { mutableStateOf(false) }
    val horizontalScrollState = rememberScrollState()

    val hasActiveFilter = filterState.includedTagIds.isNotEmpty() ||
            filterState.excludedTagIds.isNotEmpty() ||
            filterState.searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        // Search text input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = filterState.searchQuery,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_text_input"),
                placeholder = {
                    Text(
                        text = "Поиск по имени или +тег -тег...",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Поиск",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (filterState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Очистить",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Help toggle
            IconButton(
                onClick = { showHelpBanner = !showHelpBanner },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Справка по тегам",
                    tint = if (showHelpBanner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Tag manager button
            IconButton(
                onClick = onOpenTagManager,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("open_tag_manager_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Label,
                    contentDescription = "Управление тегами",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Help info explanation
        AnimatedVisibility(
            visible = showHelpBanner,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "💡 Как работает поиск по тегам (+ТЭГ / -ТЭГ):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Нажмите 1 раз:  +ТЭГ (зеленый) — файл ОБЯЗАТЕЛЬНО должен содержать этот тег.\n" +
                               "• Нажмите 2 раза: -ТЭГ (красный) — файл НЕ ДОЛЖЕН содержать этот тег.\n" +
                               "• Нажмите 3 раза: сброс тега.\n" +
                               "• Можно также вводить прямо в строку поиска, например: +природа -зима",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Tag chips carousel
        if (allTags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .horizontalScroll(horizontalScrollState),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allTags.forEach { tag ->
                    val mode = when {
                        filterState.includedTagIds.contains(tag.id) -> TagFilterMode.INCLUDED
                        filterState.excludedTagIds.contains(tag.id) -> TagFilterMode.EXCLUDED
                        else -> TagFilterMode.NEUTRAL
                    }

                    TagChip(
                        tag = tag,
                        filterMode = mode,
                        onClick = { onCycleTagFilter(tag.id) }
                    )
                }
            }
        }

        // Active filter status summary
        if (hasActiveFilter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Показано: $resultCount из $totalCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.testTag("clear_filter_button")
                ) {
                    Text(
                        text = "Сбросить фильтр",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
