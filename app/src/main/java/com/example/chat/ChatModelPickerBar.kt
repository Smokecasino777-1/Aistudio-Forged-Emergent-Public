package com.example.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ChatModelOption
import com.example.ai.ChatModelProvider
import com.example.ai.GeminiChatModelTier
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private fun providerAccent(provider: ChatModelProvider): Color = when (provider) {
    ChatModelProvider.NVIDIA -> NeonLime
    ChatModelProvider.OLLAMA_CLOUD -> NeonCyan
    ChatModelProvider.GEMINI -> NeonMagenta
}

@Composable
fun ChatModelPickerBar(
    selectedModel: ChatModelOption,
    onSelectModel: (ChatModelOption) -> Unit,
    selectedGeminiTier: GeminiChatModelTier,
    onSelectGeminiTier: (GeminiChatModelTier) -> Unit,
    useGoogleSearch: Boolean,
    onToggleGoogleSearch: () -> Unit,
    useGoogleMaps: Boolean,
    onToggleGoogleMaps: () -> Unit,
    showDeployBackendCard: Boolean,
    onToggleDeployBackendCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val accentColor = providerAccent(selectedModel.provider)
    val activeModelIdDisplay = if (selectedModel == ChatModelOption.GEMINI) {
        selectedGeminiTier.modelId
    } else {
        selectedModel.modelId
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary Model Picker Dropdown Trigger
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = CyberSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.DropdownList,
                        onClickLabel = stringResource(R.string.chat_model_picker_content_description)
                    ) {
                        menuExpanded = !menuExpanded
                    }
                    .testTag("chat_model_picker_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                                .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    selectedModel.acceptsImages -> Icons.Default.Image
                                    selectedModel.isFast -> Icons.Default.Bolt
                                    selectedModel.provider == ChatModelProvider.OLLAMA_CLOUD -> Icons.Default.Cloud
                                    selectedModel.provider == ChatModelProvider.GEMINI -> Icons.Default.AutoAwesome
                                    else -> Icons.Default.Memory
                                },
                                contentDescription = stringResource(R.string.chat_model_picker_content_description),
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = selectedModel.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(5.dp))
                                        .border(0.8.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = selectedModel.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Text(
                                text = "${selectedModel.provider.displayName} • $activeModelIdDisplay",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = if (menuExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.chat_model_picker_content_description),
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 360.dp)
                    .background(CyberSurface)
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                    .testTag("chat_model_picker_menu")
            ) {
                ChatModelProvider.entries.forEachIndexed { groupIdx, provider ->
                    if (groupIdx > 0) {
                        HorizontalDivider(color = CyberBorder.copy(alpha = 0.5f))
                    }
                    val groupColor = providerAccent(provider)
                    Text(
                        text = when (provider) {
                            ChatModelProvider.NVIDIA -> "NVIDIA • SERVER-SIDE"
                            ChatModelProvider.OLLAMA_CLOUD -> "OLLAMA CLOUD • SERVER-SIDE"
                            ChatModelProvider.GEMINI -> "FIREBASE FALLBACK • GEMINI"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = groupColor,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )

                    ChatModelOption.entries
                        .filter { it.provider == provider }
                        .forEach { option ->
                            val isSelected = option == selectedModel
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = option.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (isSelected) groupColor else TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (option.badge.isNotBlank()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .background(groupColor.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = option.badge,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = groupColor
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = option.modelId,
                                                fontSize = 10.sp,
                                                color = TextMuted,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = groupColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    onSelectModel(option)
                                    menuExpanded = false
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .background(if (isSelected) groupColor.copy(alpha = 0.10f) else Color.Transparent)
                                    .testTag("chat_model_option_${option.name}")
                            )
                        }
                }
            }
        }

        // Quick-Select Model Chips + Gemini Grounding Toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChatModelOption.entries.forEach { option ->
                val chipColor = providerAccent(option.provider)
                val isSelected = selectedModel == option
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectModel(option) },
                    label = {
                        Text(
                            text = if (option == ChatModelOption.GEMINI) "Gemini (Fallback)" else option.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("chat_model_chip_${option.name}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipColor,
                        selectedLabelColor = CyberBackground,
                        containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = CyberBorder,
                        selectedBorderColor = chipColor,
                        borderWidth = 1.5.dp
                    )
                )
            }

            if (selectedModel == ChatModelOption.GEMINI) {
                GeminiChatModelTier.entries.forEach { tier ->
                    FilterChip(
                        selected = selectedGeminiTier == tier,
                        onClick = { onSelectGeminiTier(tier) },
                        label = {
                            Text(
                                text = "${tier.displayLabel} (${tier.badge})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("chat_model_${tier.name}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonLime,
                            selectedLabelColor = CyberBackground,
                            containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedGeminiTier == tier,
                            borderColor = CyberBorder,
                            selectedBorderColor = NeonLime,
                            borderWidth = 1.5.dp
                        )
                    )
                }
            }

            FilterChip(
                selected = useGoogleSearch,
                onClick = onToggleGoogleSearch,
                label = { Text("googleSearch", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("chat_tool_google_search"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonCyan,
                    selectedLabelColor = CyberBackground,
                    containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                    labelColor = TextPrimary
                )
            )

            FilterChip(
                selected = useGoogleMaps,
                onClick = onToggleGoogleMaps,
                label = { Text("googleMaps", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("chat_tool_google_maps"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonAmber,
                    selectedLabelColor = CyberBackground,
                    containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                    labelColor = TextPrimary
                )
            )

            OutlinedButton(
                onClick = onToggleDeployBackendCard,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                border = BorderStroke(1.5.dp, NeonCyan),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    if (showDeployBackendCard) "Hide Deploy Host" else "Cloud Deploy Host",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
