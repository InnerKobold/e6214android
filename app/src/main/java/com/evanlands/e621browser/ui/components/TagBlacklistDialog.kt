package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.network.E621ApiClient
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagBlacklistDialog(
    settings: AppSettingsState,
    apiClient: E621ApiClient,
    onSetEnabled: (Boolean) -> Unit,
    onAddTags: (String) -> Int,
    onRemoveTag: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<AutocompleteTag>>(emptyList()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(inputText) {
        val lastToken = inputText.split(Regex("[\\s,]+")).lastOrNull().orEmpty()
        val prefix = if (lastToken.startsWith("-") && lastToken.length > 1) {
            lastToken.drop(1)
        } else {
            lastToken
        }
        if (prefix.length < 2 || prefix.contains(":") || prefix.contains("*")) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(250)
        suggestions = runCatching { apiClient.autocompleteTags(prefix).take(6) }.getOrDefault(emptyList())
    }

    fun submitInput() {
        val added = onAddTags(inputText)
        if (added > 0) {
            feedbackMessage = "Added $added rule${if (added == 1) "" else "s"} to blacklist"
            inputText = ""
            suggestions = emptyList()
        } else if (inputText.isNotBlank()) {
            feedbackMessage = "Already blacklisted or invalid input"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .heightIn(max = 680.dp)
                    .liquidGlassPanel(cornerRadius = 22.dp, tint = LiquidGlassColors.Red, tintOpacity = 0.05f)
            ) {
                LiquidGlassCanvasBackground()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Block,
                            contentDescription = null,
                            tint = LiquidGlassColors.Red,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            "Tag Blacklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${settings.blacklistedTags.size} rule${if (settings.blacklistedTags.size == 1) "" else "s"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LiquidGlassColors.TextSecondary
                        )
                        LiquidGlassPillButton(onClick = onDismiss, isProminent = true, tint = LiquidGlassColors.Cyan) {
                            Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Enable/Disable toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Hide blacklisted posts",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (settings.blacklistEnabled) {
                                    "Any post matching these tags is hidden across grids"
                                } else {
                                    "Blacklist paused — hidden posts are temporarily shown"
                                },
                                fontSize = 11.sp,
                                color = LiquidGlassColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.blacklistEnabled,
                            onCheckedChange = onSetEnabled
                        )
                    }

                    // Add tag input + autocomplete
                    Box {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .liquidGlassCapsule(isActive = inputText.isNotEmpty(), tint = LiquidGlassColors.Red)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (inputText.isEmpty()) {
                                            Text(
                                                "Add tag or rule (e.g. feral rating:e)…",
                                                fontSize = 12.sp,
                                                color = LiquidGlassColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = inputText,
                                            onValueChange = {
                                                inputText = it
                                                feedbackMessage = null
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                                            cursorBrush = SolidColor(LiquidGlassColors.Red),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { submitInput() }),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (inputText.isNotEmpty()) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Clear",
                                            tint = LiquidGlassColors.TextSecondary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    inputText = ""
                                                    suggestions = emptyList()
                                                }
                                        )
                                    }
                                }

                                LiquidGlassPillButton(
                                    onClick = { submitInput() },
                                    enabled = inputText.isNotBlank(),
                                    isProminent = true,
                                    tint = LiquidGlassColors.Red,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Text(
                                "Separate multiple tags with commas. Space-separated tokens hide posts matching all tokens (supports -negation, rating:e, *wildcards).",
                                fontSize = 10.sp,
                                color = LiquidGlassColors.TextSecondary
                            )

                            feedbackMessage?.let { msg ->
                                Text(msg, fontSize = 11.sp, color = LiquidGlassColors.Cyan)
                            }
                        }

                        if (suggestions.isNotEmpty()) {
                            AutocompleteDropdownCard(
                                suggestions = suggestions,
                                tint = LiquidGlassColors.Red,
                                onSelect = { tag ->
                                    val tokens = inputText.split(" ").toMutableList()
                                    if (tokens.isEmpty()) {
                                        inputText = tag.name
                                    } else {
                                        val last = tokens.removeAt(tokens.lastIndex)
                                        val negPrefix = if (last.startsWith("-")) "-" else ""
                                        tokens.add(negPrefix + tag.name)
                                        inputText = tokens.joinToString(" ")
                                    }
                                    suggestions = emptyList()
                                },
                                modifier = Modifier.padding(top = 46.dp)
                            )
                        }
                    }

                    // Active blacklist rules
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Blacklisted Tags",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LiquidGlassColors.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.blacklistedTags.isNotEmpty()) {
                            LiquidGlassPillButton(
                                onClick = {
                                    onClearAll()
                                    feedbackMessage = "Cleared all blacklisted tags"
                                },
                                tint = LiquidGlassColors.Red,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text("Clear All", fontSize = 11.sp)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 90.dp, max = 260.dp)
                            .liquidGlassPanel(cornerRadius = 14.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        if (settings.blacklistedTags.isEmpty()) {
                            Text(
                                "No tags blacklisted yet. Add tags above or tap any tag inside a post inspector.",
                                fontSize = 12.sp,
                                color = LiquidGlassColors.TextSecondary,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (rule in settings.blacklistedTags) {
                                    Row(
                                        modifier = Modifier
                                            .liquidGlassCapsule(isActive = settings.blacklistEnabled, tint = LiquidGlassColors.Red)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = rule,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (settings.blacklistEnabled) Color.White else LiquidGlassColors.TextSecondary
                                        )
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove $rule",
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onRemoveTag(rule) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
