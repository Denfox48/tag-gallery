package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TagEntity
import com.example.ui.TagFilterMode

@Composable
fun TagChip(
    tag: TagEntity,
    filterMode: TagFilterMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPrefixInNeutral: Boolean = true
) {
    val tagColor = parseColorSafely(tag.colorHex)

    val backgroundColor by animateColorAsState(
        targetValue = when (filterMode) {
            TagFilterMode.INCLUDED -> Color(0xFF059669) // Emerald
            TagFilterMode.EXCLUDED -> Color(0xFFE11D48) // Rose
            TagFilterMode.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        },
        label = "tag_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when (filterMode) {
            TagFilterMode.INCLUDED -> Color.White
            TagFilterMode.EXCLUDED -> Color.White
            TagFilterMode.NEUTRAL -> MaterialTheme.colorScheme.onSurface
        },
        label = "tag_content"
    )

    val borderColor = when (filterMode) {
        TagFilterMode.INCLUDED -> Color(0xFF34D399)
        TagFilterMode.EXCLUDED -> Color(0xFFFB7185)
        TagFilterMode.NEUTRAL -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .testTag("tag_chip_${tag.id}")
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(
                width = if (filterMode != TagFilterMode.NEUTRAL) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode icon or color dot
            when (filterMode) {
                TagFilterMode.INCLUDED -> {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Включено (+)",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                TagFilterMode.EXCLUDED -> {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Исключено (-)",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                TagFilterMode.NEUTRAL -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tagColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            Text(
                text = when (filterMode) {
                    TagFilterMode.INCLUDED -> "+${tag.name}"
                    TagFilterMode.EXCLUDED -> "-${tag.name}"
                    TagFilterMode.NEUTRAL -> if (showPrefixInNeutral) "#${tag.name}" else tag.name
                },
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = if (filterMode != TagFilterMode.NEUTRAL) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

fun parseColorSafely(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        val parsed = clean.toLong(16)
        if (clean.length == 6) {
            Color(parsed or 0xFF000000)
        } else {
            Color(parsed)
        }
    } catch (e: Exception) {
        Color(0xFF6366F1)
    }
}
