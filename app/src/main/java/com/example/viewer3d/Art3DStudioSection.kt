package com.example.viewer3d

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ai.Art3DGenerationResult
import com.example.ai.Art3DLightingRig
import com.example.ai.Art3DMaterial
import com.example.ai.Art3DMode
import com.example.ai.CinemaQualityTier
import com.example.billing.TokenCostQuote
import com.example.ui.theme.ChatInputBoxSurface
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

private val TEXT_TO_3D_ART_PRESETS = listOf(
    "Marble Bust" to "Classical museum-grade marble portrait sculpture bust with fine drapery and soft rim glow",
    "Bronze Dragon" to "Intricately sculpted dark patinated bronze dragon head collectible on studio plinth",
    "Cyber Samurai" to "Photorealistic cinematic armored cyber-samurai helmet sculpture, brushed titanium and matte ceramic",
    "Porcelain Owl" to "Ultra-detailed satin glazed porcelain barn owl sculpture with feathered relief texture"
)

private val IMAGE_TO_3D_ART_PRESETS = listOf(
    "Photoreal 3D Relief" to "Sculpt deep realistic 3D relief faithfully preserving all facial and surface detail from the photo",
    "Museum Bronze Cast" to "Transform uploaded photo into a patinated museum bronze sculptural relief with dramatic studio rim lighting",
    "Carrara Marble" to "Carve uploaded photo subject into luminous white Carrara marble gallery relief sculpture"
)

/**
 * Dedicated Text-to-3D Art & Image-to-3D Art Studio tab inside 3D Studio.
 * Keeps photorealistic sculptural PBR 3D Art cleanly separated from engineering STL/CAD printing.
 */
@Composable
fun Art3DStudioSection(
    mode: Art3DMode,
    onModeChange: (Art3DMode) -> Unit,
    prompt: String,
    onPromptChange: (String) -> Unit,
    sourceImagePath: String,
    onSourceImagePicked: (String) -> Unit,
    qualityTier: CinemaQualityTier,
    onQualityTierChange: (CinemaQualityTier) -> Unit,
    material: Art3DMaterial,
    onMaterialChange: (Art3DMaterial) -> Unit,
    lightingRig: Art3DLightingRig,
    onLightingRigChange: (Art3DLightingRig) -> Unit,
    relightUploadedPhoto: Boolean,
    onRelightUploadedPhotoChange: (Boolean) -> Unit,
    depthIntensity: Float,
    onDepthIntensityChange: (Float) -> Unit,
    creditQuote: TokenCostQuote,
    isGenerating: Boolean,
    generationStage: String,
    generationProgress: Float,
    errorMessage: String?,
    activeResult: Art3DGenerationResult?,
    onGenerateClick: () -> Unit,
    onOpenInStlViewer: (Art3DGenerationResult) -> Unit,
    onExportStl: (Art3DGenerationResult) -> Unit,
    onExportObj: (Art3DGenerationResult) -> Unit
) {
    val context = LocalContext.current
    var autoRotateStage by remember { mutableStateOf(true) }
    var show2DRender by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (`PickVisualMedia`) for Image-to-3D Art
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dest = File(context.cacheDir, "art3d_photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                if (dest.exists() && dest.length() > 0L) {
                    onSourceImagePicked(dest.absolutePath)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("art3d_studio_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Generator Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("art3d_generator_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.8.dp, NeonCyan.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REALISTIC 3D ART & IMAGE-TO-3D",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonCyan
                        )
                        Text(
                            text = "Photorealistic PBR 3D sculptures & photo-to-3D depth art (separate from CAD/STL)",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(NeonLime.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .border(1.dp, NeonLime.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (creditQuote.isAdminExempt) "0 CR ADMIN" else "${creditQuote.finalCreditCost} CR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonLime
                        )
                    }
                }

                // Text-to-3D Art vs Image-to-3D Art Mode Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberBackground)
                        .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Art3DMode.entries.forEach { m ->
                        val selected = mode == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) NeonCyan else Color.Transparent)
                                .clickable { onModeChange(m) }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("art3d_mode_${m.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = m.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                color = if (selected) CyberBackground else TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Image-to-3D Photo Picker Area
                if (mode == Art3DMode.IMAGE_TO_3D) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (sourceImagePath.isNotBlank()) NeonLime else NeonCyan.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    if (sourceImagePath.isNotBlank() && File(sourceImagePath).exists()) {
                                        AsyncImage(
                                            model = File(sourceImagePath),
                                            contentDescription = "Selected photo for Image-to-3D Art",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, NeonLime, RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Photo Loaded for 3D Sculpt",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = NeonLime
                                            )
                                            Text(
                                                text = File(sourceImagePath).name,
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Pick any photo to sculpt in 3D",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Zero-permission Photo Picker • Portrait, object, or artwork",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }

                                if (sourceImagePath.isNotBlank()) {
                                    IconButton(
                                        onClick = { onSourceImagePicked("") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear selected photo",
                                            tint = NeonRed
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.2.dp, NeonCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("art3d_pick_photo_button")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (sourceImagePath.isBlank()) "Pick Photo for Image-to-3D" else "Change Photo",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Studio PBR Relighting",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Re-render photo under clean studio sculpture lighting before 3D depth",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = relightUploadedPhoto,
                                    onCheckedChange = onRelightUploadedPhotoChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = CyberBackground,
                                        checkedTrackColor = NeonCyan
                                    ),
                                    modifier = Modifier.testTag("art3d_relight_switch")
                                )
                            }
                        }
                    }
                }

                // Quality Tier Selector (Fast 1K Default / Pro Cinema 2K / Pro Cinema 4K)
                Text(
                    text = "Studio Render Quality Tier",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CinemaQualityTier.entries.forEach { tier ->
                        val selected = qualityTier == tier
                        val tint = if (tier == CinemaQualityTier.FAST_1K) NeonLime else NeonAmber
                        FilterChip(
                            selected = selected,
                            onClick = { onQualityTierChange(tier) },
                            label = { Text(tier.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tint.copy(alpha = 0.22f),
                                selectedLabelColor = tint,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("art3d_tier_${tier.name}")
                        )
                    }
                }

                // Quick Art Presets
                val presets = if (mode == Art3DMode.IMAGE_TO_3D) IMAGE_TO_3D_ART_PRESETS else TEXT_TO_3D_ART_PRESETS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, presetPrompt) ->
                        FilterChip(
                            selected = prompt == presetPrompt,
                            onClick = { onPromptChange(presetPrompt) },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Prompt Input
                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    textStyle = TextStyle(fontSize = 15.sp),
                    label = {
                        Text(
                            text = if (mode == Art3DMode.IMAGE_TO_3D) {
                                "Optional sculpting direction (e.g., museum bronze relief, crisp portrait depth)..."
                            } else {
                                "Describe your realistic 3D character, bust, collectible, or art sculpture..."
                            },
                            fontSize = 13.sp,
                            color = NeonCyan
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ChatInputBoxSurface,
                        unfocusedContainerColor = ChatInputBoxSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonLime,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberBorder
                    ),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("art3d_prompt_input")
                )

                // Material Finish Chips
                Text(
                    text = "PBR Material Finish",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Art3DMaterial.entries.forEach { mat ->
                        val selected = material == mat
                        FilterChip(
                            selected = selected,
                            onClick = { onMaterialChange(mat) },
                            label = { Text(mat.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                                selectedLabelColor = NeonViolet,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("art3d_material_${mat.name}")
                        )
                    }
                }

                // Primary Generate Button
                ElevatedButton(
                    onClick = onGenerateClick,
                    enabled = !isGenerating,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("art3d_generate_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CyberBackground,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = generationStage.ifBlank { "Sculpting Realistic 3D Art..." },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (mode == Art3DMode.IMAGE_TO_3D) {
                                "SCULPT PHOTO TO 3D ART (${qualityTier.badge})"
                            } else {
                                "GENERATE REALISTIC 3D ART (${qualityTier.badge})"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (isGenerating) {
                    LinearProgressIndicator(
                        progress = { generationProgress.coerceIn(0.06f, 1f) },
                        color = NeonLime,
                        trackColor = CyberSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NeonRed.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("art3d_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorMessage,
                                fontSize = 12.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onGenerateClick,
                                border = BorderStroke(1.dp, NeonCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Interactive PBR 3D Sculpture Stage & Export Controls (shown when 3D Art is generated or loaded from Vault)
        if (activeResult != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("art3d_result_stage_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.8.dp, NeonLime.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INTERACTIVE 3D PBR SCULPTURE STAGE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonLime,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = activeResult.creation.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilterChip(
                            selected = show2DRender,
                            onClick = { show2DRender = !show2DRender },
                            label = {
                                Text(
                                    text = if (show2DRender) "Show 3D Mesh" else "2D Render",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("art3d_toggle_2d_3d_button")
                        )
                    }

                    ThreeJs3DArtViewer(
                        albedoFilePath = activeResult.albedoFilePath,
                        depthFilePath = activeResult.depthFilePath,
                        modelTitle = activeResult.creation.title,
                        depthScale = depthIntensity,
                        material = material,
                        lightingRig = lightingRig,
                        autoRotate = autoRotateStage,
                        showReferenceRender = show2DRender,
                        viewportHeight = 300.dp
                    )

                    // Live Relief Depth Slider + Turntable Toggle
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3D Relief Depth: ${(depthIntensity * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Turntable", fontSize = 12.sp, color = TextSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = autoRotateStage,
                                    onCheckedChange = { autoRotateStage = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = CyberBackground,
                                        checkedTrackColor = NeonLime
                                    )
                                )
                            }
                        }
                        Slider(
                            value = depthIntensity,
                            onValueChange = { onDepthIntensityChange(it.coerceIn(0.25f, 1.45f)) },
                            valueRange = 0.25f..1.45f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonLime,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = CyberBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("art3d_depth_slider")
                        )
                    }

                    // Live Studio Lighting Rig Switcher
                    Text(
                        text = "Live 3-Point Studio Lighting Rig",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Art3DLightingRig.entries.forEach { rig ->
                            val selected = lightingRig == rig
                            FilterChip(
                                selected = selected,
                                onClick = { onLightingRigChange(rig) },
                                label = { Text(rig.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonAmber.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonAmber,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("art3d_light_${rig.name}")
                            )
                        }
                    }

                    // Action Buttons: Open STL Viewer | Export STL | Export Textured OBJ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevatedButton(
                            onClick = { onOpenInStlViewer(activeResult) },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("art3d_open_stl_viewer_button")
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("STL Viewer", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportStl(activeResult) },
                            border = BorderStroke(1.dp, NeonLime),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("art3d_export_stl_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export STL", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportObj(activeResult) },
                            border = BorderStroke(1.dp, NeonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("art3d_export_obj_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export OBJ", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
