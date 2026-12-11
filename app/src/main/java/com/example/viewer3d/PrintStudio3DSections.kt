package com.example.viewer3d

import android.content.Context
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.Art3DSculptEngine
import com.example.billing.TokenCostQuote
import com.example.data.local.Creation
import com.example.library.StarterProjectTemplate
import com.example.ui.components.GlassCard
import com.example.ui.theme.ChatInputBoxSurface
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Ink
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Print3DStudioTab(val label: String) {
    GENERATE("Generate STL"),
    ART_3D("3D Art"),
    VIEWER_CAD("Viewer & CAD"),
    VAULT("3D Vault")
}

private val QUICK_3D_PRINT_PRESETS = listOf(
    "Mech Helmet" to "Articulated cybernetic tactical helmet bust with beveled visor and flat display pedestal, watertight STL",
    "Recon Drone" to "Aerodynamic delta-wing recon drone airframe with twin ducted thruster pods, printable FDM STL",
    "Desk Stand" to "Support-free hexagonal weighted controller and smartphone desk stand with rear cable channel, STL",
    "Gear Coupling" to "Precision 8-tooth planetary spur gear coupling with central hub collar, 0.2mm tolerance STL",
    "Rocket Fin" to "Display-scale orbital booster rocket with four swept stabilizer fins and flared nozzle, watertight STL"
)

internal fun parseScadFileFromParameters(parameters: String): File? {
    val rawPath = Regex("""ScadPath:\s*([^|]+)""")
        .find(parameters)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        .orEmpty()
    if (rawPath.isBlank()) return null
    val f = File(rawPath)
    return if (f.exists() && f.length() > 0L) f else null
}

@Composable
fun Print3DGeneratorSection(
    prompt: String,
    onPromptChange: (String) -> Unit,
    format: String,
    onFormatChange: (String) -> Unit,
    density: String,
    onDensityChange: (String) -> Unit,
    printerProfile: String,
    onPrinterProfileChange: (String) -> Unit,
    creditQuote: TokenCostQuote,
    isGenerating: Boolean,
    generationStage: String,
    generationProgress: Float,
    errorMessage: String?,
    lastGeneratedCreation: Creation?,
    onGenerateClick: () -> Unit,
    onInspectGeneratedClick: (Creation) -> Unit,
    onExportGeneratedClick: (Creation) -> Unit,
    onExportScadClick: ((Creation, File) -> Unit)? = null,
    onShareScadClick: ((Creation, File) -> Unit)? = null,
    onCopyScadClick: ((String) -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("print3d_generator_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.8.dp, NeonViolet.copy(alpha = 0.85f))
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
                            text = "AI 3D PRINT & STL GENERATOR",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonViolet
                        )
                        Text(
                            text = "Dedicated CAD/STL pipeline — completely separate from Images & Videos",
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

                // Quick 3D Printable Presets
                Text(
                    text = "Quick 3D Printable Presets",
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
                    QUICK_3D_PRINT_PRESETS.forEach { (presetLabel, presetPrompt) ->
                        FilterChip(
                            selected = prompt == presetPrompt,
                            onClick = { onPromptChange(presetPrompt) },
                            label = {
                                Text(
                                    text = presetLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                                selectedLabelColor = NeonViolet,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("print3d_preset_${presetLabel.replace(" ", "_")}")
                        )
                    }
                }

                // 3D Model Prompt Field
                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    textStyle = TextStyle(fontSize = 15.sp),
                    label = {
                        Text(
                            "Describe 3D printable part, enclosure, figurine, or CAD geometry...",
                            fontSize = 13.sp,
                            color = NeonViolet
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ChatInputBoxSurface,
                        unfocusedContainerColor = ChatInputBoxSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonLime,
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = CyberBorder
                    ),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print3d_prompt_input")
                )

                // Printer Profile Selector
                Text(
                    text = "Target 3D Printer Profile",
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
                    listOf("FDM Filament", "SLA Resin", "SLS Industrial").forEach { profile ->
                        val selected = printerProfile == profile
                        FilterChip(
                            selected = selected,
                            onClick = { onPrinterProfileChange(profile) },
                            label = { Text(profile, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime.copy(alpha = 0.22f),
                                selectedLabelColor = NeonLime,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Export Format & Polygon Density
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("STL", "OBJ", "GLTF").forEach { fmt ->
                        val selected = format == fmt
                        FilterChip(
                            selected = selected,
                            onClick = { onFormatChange(fmt) },
                            label = { Text(fmt, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonViolet,
                                selectedLabelColor = Color.White,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Low Poly (Fast)", "Medium Mesh", "High Detail (0.12mm)").forEach { d ->
                        val selected = density == d
                        FilterChip(
                            selected = selected,
                            onClick = { onDensityChange(d) },
                            label = { Text(d, fontSize = 12.sp) },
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

                // Primary Generate 3D STL Button
                ElevatedButton(
                    onClick = onGenerateClick,
                    enabled = !isGenerating,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonViolet,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("print3d_generate_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = generationStage.ifBlank { "Generating Watertight STL..." },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GENERATE 3D $format (${if (creditQuote.isAdminExempt) "0 CR ADMIN" else "${creditQuote.finalCreditCost} CREDITS"})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (isGenerating) {
                    LinearProgressIndicator(
                        progress = { generationProgress.coerceIn(0.05f, 1f) },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("print3d_error_banner"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1018)),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonRed)
                    ) {
                        Text(
                            text = errorMessage,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Freshly Generated 3D Print Result Banner with Live In-App 3D Preview & Download
        if (lastGeneratedCreation != null) {
            val previewMesh by produceState<Mesh3D?>(
                initialValue = null,
                lastGeneratedCreation.id,
                lastGeneratedCreation.localFilePath
            ) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val f = lastGeneratedCreation.localFilePath.takeIf { it.isNotBlank() }?.let { File(it) }
                    if (f != null && f.exists() && f.length() > 40L) {
                        PresetMeshes.parseBinaryOrAsciiStl(
                            bytes = f.readBytes(),
                            name = lastGeneratedCreation.title.take(24),
                            id = "gen_stl_${lastGeneratedCreation.id}"
                        )
                    } else null
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("print3d_generated_result_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, NeonLime)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = NeonLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BINARY STL READY • 3D PRINT VAULT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonLime,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = lastGeneratedCreation.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    previewMesh?.let { mesh ->
                        var inlineRotX by remember(mesh.id) { mutableFloatStateOf(-0.35f) }
                        var inlineRotY by remember(mesh.id) { mutableFloatStateOf(0.55f) }
                        var inlineZoom by remember(mesh.id) { mutableFloatStateOf(1.0f) }
                        var inlineWireframe by remember(mesh.id) { mutableStateOf(false) }
                        var inlineAutoRot by remember(mesh.id) { mutableStateOf(true) }
                        ThreeJsStlModelViewer(
                            mesh = mesh,
                            modelTitle = mesh.name,
                            zoomScale = inlineZoom,
                            onZoomScaleChange = { inlineZoom = it },
                            isWireframe = inlineWireframe,
                            onWireframeChange = { inlineWireframe = it },
                            isAutoRotating = inlineAutoRot,
                            onAutoRotatingChange = { inlineAutoRot = it },
                            rotX = inlineRotX,
                            rotY = inlineRotY,
                            onRotationChange = { rx, ry ->
                                inlineRotX = rx
                                inlineRotY = ry
                            },
                            viewportHeight = 230.dp,
                            showControlBar = true,
                            modifier = Modifier.testTag("print3d_inline_stl_preview")
                        )
                    }

                    Text(
                        text = lastGeneratedCreation.parameters,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevatedButton(
                            onClick = { onInspectGeneratedClick(lastGeneratedCreation) },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Full 3D Viewer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onExportGeneratedClick(lastGeneratedCreation) },
                            border = BorderStroke(1.dp, NeonLime),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("print3d_download_stl_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download .STL", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Companion OpenSCAD (.scad) Parametric Script Card
            val scadFile = remember(lastGeneratedCreation.id, lastGeneratedCreation.parameters) {
                parseScadFileFromParameters(lastGeneratedCreation.parameters)
            }
            val scadCode = remember(scadFile?.absolutePath) {
                if (scadFile != null) {
                    runCatching { scadFile.readText() }.getOrDefault("")
                } else {
                    ""
                }
            }
            if (scadFile != null && scadCode.isNotBlank()) {
                val clipboardManager = LocalClipboardManager.current
                var copiedScad by remember(scadFile.absolutePath) { mutableStateOf(false) }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print3d_openscad_card"),
                    accent = ElectricCyan
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "OPENSCAD (.SCAD) PARAMETRIC SCRIPT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = ElectricCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(ElectricBlue.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .border(1.dp, ElectricBlue.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "STL + SCAD",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ElectricCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp, max = 190.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.copy(alpha = 0.92f))
                            .border(1.dp, ElectricBlue.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = scadCode,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary,
                            modifier = Modifier.testTag("print3d_openscad_code_preview")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(scadCode))
                                copiedScad = true
                                onCopyScadClick?.invoke("Copied .scad parametric script to clipboard!")
                            },
                            border = BorderStroke(1.dp, ElectricCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("print3d_copy_scad_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copiedScad) "Copied" else "Copy .scad", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (onExportScadClick != null) {
                            ElevatedButton(
                                onClick = { onExportScadClick(lastGeneratedCreation, scadFile) },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("print3d_export_scad_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export .scad", fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        if (onShareScadClick != null) {
                            IconButton(
                                onClick = { onShareScadClick(lastGeneratedCreation, scadFile) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .testTag("print3d_share_scad_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share .scad file",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Print3DVaultSection(
    vaultCreations: List<Creation>,
    starterCadTemplates: List<StarterProjectTemplate>,
    onInspectCreation: (Creation) -> Unit,
    onInspect3DArtCreation: ((Creation) -> Unit)? = null,
    onExportCreation: (Creation) -> Unit,
    onExportScadCreation: ((Creation, File) -> Unit)? = null,
    onShareCreation: (Creation) -> Unit,
    onDeleteCreation: (Creation) -> Unit,
    onInstantiateTemplate: (StarterProjectTemplate) -> Unit
) {
    var vaultFilter by remember { mutableStateOf("ALL") }
    val filteredVaultCreations = remember(vaultCreations, vaultFilter) {
        when (vaultFilter) {
            "PRINTS" -> vaultCreations.filterNot { Art3DSculptEngine.is3DArtCreation(it) }
            "ART" -> vaultCreations.filter { Art3DSculptEngine.is3DArtCreation(it) }
            else -> vaultCreations
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("print3d_vault_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Vault Header Summary
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, NeonViolet.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderSpecial,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "3D STUDIO VAULT (${vaultCreations.size} MODELS)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = "Private home for 3D STL prints, CAD files & Realistic 3D Art — separate from Media Library",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Clean Filter Pills: All | 3D Prints | 3D Art
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All (${vaultCreations.size})", "PRINTS" to "3D Prints", "ART" to "3D Art").forEach { (key, label) ->
                val selected = vaultFilter == key
                val tint = if (key == "ART") NeonCyan else NeonViolet
                FilterChip(
                    selected = selected,
                    onClick = { vaultFilter = key },
                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tint.copy(alpha = 0.24f),
                        selectedLabelColor = tint,
                        containerColor = CyberSurfaceVariant,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vault_3d_filter_$key")
                )
            }
        }

        if (filteredVaultCreations.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = if (vaultFilter == "ART") "No saved 3D Art sculptures yet" else "No saved 3D STL prints yet",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (vaultFilter == "ART") {
                            "Create a photorealistic Text-to-3D or Image-to-3D sculpture in the 3D Art tab."
                        } else {
                            "Generate a 3D model in the Generate STL tab or load a printable starter blueprint below."
                        },
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        } else {
            filteredVaultCreations.forEach { item ->
                val isArtItem = Art3DSculptEngine.is3DArtCreation(item)
                val fileSizeLabel = File(item.localFilePath).let { f ->
                    if (f.exists() && f.length() > 0L) {
                        val kb = (f.length() / 1024L).coerceAtLeast(1L)
                        if (isArtItem) "$kb KB • 3D ART (STL+OBJ)" else "$kb KB • .STL"
                    } else {
                        if (isArtItem) "3D Art Sculpture" else "STL Blueprint"
                    }
                }
                val dateLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(item.timestamp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print3d_vault_item_${item.id}"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$fileSizeLabel • $dateLabel",
                                    fontSize = 11.sp,
                                    color = NeonLime,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            IconButton(
                                onClick = { onDeleteCreation(item) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete 3D Print ${item.title}",
                                    tint = NeonRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = item.prompt,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ElevatedButton(
                                onClick = {
                                    if (isArtItem && onInspect3DArtCreation != null) {
                                        onInspect3DArtCreation(item)
                                    } else {
                                        onInspectCreation(item)
                                    }
                                },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = if (isArtItem) NeonCyan else NeonViolet,
                                    contentColor = if (isArtItem) CyberBackground else Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isArtItem) "3D Art Stage" else "View 3D",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { onExportCreation(item) },
                                border = BorderStroke(1.dp, NeonLime),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onShareCreation(item) },
                                border = BorderStroke(1.dp, NeonCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share STL", modifier = Modifier.size(16.dp))
                            }
                        }
                        val itemScadFile = remember(item.id, item.parameters) {
                            parseScadFileFromParameters(item.parameters)
                        }
                        if (itemScadFile != null && onExportScadCreation != null) {
                            OutlinedButton(
                                onClick = { onExportScadCreation(item, itemScadFile) },
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("vault_export_scad_button_${item.id}")
                            ) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export OpenSCAD (.scad)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 3D Printable Starter Blueprints (relocated exclusively from Media Library into 3D Print Vault)
        if (starterCadTemplates.isNotEmpty()) {
            Text(
                text = "STARTER 3D PRINT BLUEPRINTS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = NeonLime,
                fontFamily = FontFamily.Monospace
            )
            starterCadTemplates.forEach { tpl ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print3d_starter_template_${tpl.id}"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.useCaseBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonViolet,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = tpl.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = tpl.technicalSpecs,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onInstantiateTemplate(tpl) },
                            border = BorderStroke(1.dp, NeonLime),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
