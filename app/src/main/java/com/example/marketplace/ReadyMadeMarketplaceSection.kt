package com.example.marketplace

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.AllowanceManager
import com.example.ui.components.EdgeGlowCard
import com.example.ui.components.PrismHoverContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SolidEdgeGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReadyMadeTokenVaultSection(
    allowanceManager: AllowanceManager,
    onRequestAccountSignIn: () -> Unit,
    onNavigateToUpgrade: () -> Unit,
    onExportedAssetToSell: (asset: ReadyMadeAsset, filePath: String) -> Unit = { _, _ -> },
    onUseAsRemixBase: (asset: ReadyMadeAsset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store = remember { ReadyMadeAssetStore.getInstance(context) }
    val unlockedIds by store.unlockedIds.collectAsState()
    val previewingId by store.previewingAssetId.collectAsState()
    val allowanceState by allowanceManager.state.collectAsState()

    var selectedCategory by remember { mutableStateOf(ReadyMadeAssetCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var pendingPurchaseAsset by remember { mutableStateOf<ReadyMadeAsset?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            store.stopAudioPreview()
        }
    }

    val filteredAssets = remember(selectedCategory, searchQuery) {
        ReadyMadeAssetCatalog.filterAssets(selectedCategory, searchQuery)
    }

    EdgeGlowCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ready_made_token_vault_section"),
        glowColor = NeonCyan,
        secondaryGlowColor = NeonViolet,
        backgroundAlpha = 0.34f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "READY-MADE MUSIC, 3D STL & TEMPLATES VAULT",
                        color = NeonCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Buy pre-made tracks, printable STL meshes & project templates with Forge Tokens—export immediately or remix as a starter base.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberSurfaceHighlight,
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = if (allowanceState.isUnlimitedAdmin) "OWNER" else "${allowanceState.remainingAllowance} CR",
                        color = NeonGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReadyMadeAssetCategory.entries.forEach { cat ->
                    val count = remember(cat) { ReadyMadeAssetCatalog.filterAssets(cat).size }
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                "${cat.label} ($count)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = CyberSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = CyberBorder,
                            selectedBorderColor = NeonCyan
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vault_filter_${cat.name}")
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search synthwave, dragon STL, Shopify reels...", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberBorder,
                    focusedContainerColor = CyberBackground.copy(alpha = 0.55f),
                    unfocusedContainerColor = CyberBackground.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_search_input")
            )

            feedbackBanner?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = msg,
                        color = NeonGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .testTag("vault_feedback_banner")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredAssets.forEach { asset ->
                    val isOwned = unlockedIds.contains(asset.id) || allowanceState.isUnlimitedAdmin
                    val accent = when (asset.category) {
                        ReadyMadeAssetCategory.MUSIC -> NeonCyan
                        ReadyMadeAssetCategory.STL_3D -> NeonGreen
                        ReadyMadeAssetCategory.TEMPLATE -> NeonViolet
                        ReadyMadeAssetCategory.ALL -> NeonBlue
                    }
                    val icon = when (asset.category) {
                        ReadyMadeAssetCategory.MUSIC -> Icons.Default.LibraryMusic
                        ReadyMadeAssetCategory.STL_3D -> Icons.Default.ViewInAr
                        else -> Icons.Default.AutoAwesome
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CyberSurfaceVariant,
                        border = BorderStroke(
                            width = 1.4.dp,
                            color = SolidEdgeGlow.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_asset_card_${asset.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = asset.category.label,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = asset.subBadge,
                                            color = accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = asset.title,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isOwned) NeonGreen.copy(alpha = 0.18f) else NeonOrange.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, if (isOwned) NeonGreen else NeonOrange)
                                ) {
                                    Text(
                                        text = if (isOwned) "UNLOCKED" else "${asset.tokenPrice} TOKENS",
                                        color = if (isOwned) NeonGreen else NeonAmber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = asset.description,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "${asset.specsSummary} • Value ~${asset.suggestedRetailUsd}",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (asset.category == ReadyMadeAssetCategory.MUSIC) {
                                    val isPlaying = previewingId == asset.id
                                    OutlinedButton(
                                        onClick = { store.toggleMusicPreview(asset) },
                                        border = BorderStroke(1.dp, NeonCyan),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("vault_preview_${asset.id}")
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Stop Preview" else "Play Preview",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isPlaying) "Stop" else "Audition", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!isOwned) {
                                    PrismHoverContainer(
                                        hoverTitle = "Unlock with ${asset.tokenPrice} Forge Tokens",
                                        accentColor = accent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Button(
                                            onClick = { pendingPurchaseAsset = asset },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("vault_buy_button_${asset.id}")
                                        ) {
                                            Text(
                                                text = "Buy Ready-Made (${asset.tokenPrice} Tokens)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val file = store.exportAssetToFile(asset)
                                                onExportedAssetToSell(asset, file.absolutePath)
                                                val authority = "${context.packageName}.fileprovider"
                                                val uri = runCatching {
                                                    FileProvider.getUriForFile(context, authority, file)
                                                }.getOrNull()
                                                if (uri != null) {
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "*/*"
                                                        putExtra(Intent.EXTRA_SUBJECT, "${asset.title} (${asset.fileExtension.uppercase()})")
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Export Ready-Made Asset"))
                                                }
                                                feedbackBanner = "Exported ${file.name} (${file.length()} bytes) & staged for Sell listing!"
                                            }.onFailure { err ->
                                                feedbackBanner = "Export notice: ${err.message}"
                                            }
                                        },
                                        border = BorderStroke(1.dp, NeonGreen),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("vault_export_button_${asset.id}")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Export .${asset.fileExtension.uppercase()}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val file = store.exportAssetToFile(asset)
                                            onExportedAssetToSell(asset, file.absolutePath)
                                            onUseAsRemixBase(asset)
                                            feedbackBanner = "Loaded '${asset.title}' as an editable Remix Base!"
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonViolet,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("vault_remix_button_${asset.id}")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remix Base", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingPurchaseAsset?.let { asset ->
        Dialog(
            onDismissRequest = { pendingPurchaseAsset = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF060A14),
                border = BorderStroke(
                    1.6.dp,
                    SolidEdgeGlow.copy(alpha = 0.90f)
                ),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(16.dp)
                    .testTag("vault_purchase_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Unlock Ready-Made Pack?",
                        color = NeonCyan,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = asset.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Cost: ${asset.tokenPrice} Forge Tokens • Includes instant .${asset.fileExtension.uppercase()} export & commercial Remix Base access.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { pendingPurchaseAsset = null }) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                pendingPurchaseAsset = null
                                when (val outcome = store.purchaseAssetWithTokens(asset, allowanceManager)) {
                                    is AssetPurchaseOutcome.Unlocked -> {
                                        val file = store.exportAssetToFile(asset)
                                        onExportedAssetToSell(asset, file.absolutePath)
                                        feedbackBanner = "Unlocked '${asset.title}' for ${outcome.tokensSpent} tokens! Ready to Export or Remix."
                                    }
                                    is AssetPurchaseOutcome.AlreadyOwned -> {
                                        feedbackBanner = "'${asset.title}' is already unlocked in your Vault."
                                    }
                                    is AssetPurchaseOutcome.RequiresSignIn -> {
                                        feedbackBanner = "Sign in to your AiForge account to unlock ready-made packs with tokens."
                                        onRequestAccountSignIn()
                                    }
                                    is AssetPurchaseOutcome.InsufficientTokens -> {
                                        feedbackBanner = "Need ${outcome.needed} tokens (have ${outcome.available}). Opening Forge Token packs."
                                        onNavigateToUpgrade()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vault_confirm_purchase_button")
                        ) {
                            Text("Unlock (${asset.tokenPrice} Tokens)", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
