package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.liquidGlassPanel

@Composable
fun AutocompleteDropdownCard(
    suggestions: List<AutocompleteTag>,
    tint: Color = LiquidGlassColors.Cyan,
    onSelect: (AutocompleteTag) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp, tint = tint, tintOpacity = 0.06f)
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
    ) {
        suggestions.forEachIndexed { idx, tag ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(tag) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(tag.categoryColor, CircleShape)
                )
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = LiquidGlassColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!tag.antecedentName.isNullOrBlank()) {
                    Text(
                        text = "← ${tag.antecedentName}",
                        fontSize = 11.sp,
                        color = LiquidGlassColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = tag.postCount.toString(),
                    fontSize = 11.sp,
                    color = LiquidGlassColors.TextSecondary
                )
            }
            if (idx < suggestions.lastIndex) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            }
        }
    }
}
