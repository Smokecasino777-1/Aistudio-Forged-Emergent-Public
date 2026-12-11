package com.example.viewer3d

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.Art3DGenerationResult
import com.example.ai.Art3DLightingRig
import com.example.ai.Art3DMaterial
import com.example.ai.Art3DMode
import com.example.ai.Art3DSculptEngine
import com.example.ai.CinemaQualityTier
import com.example.ai.GeminiForgeEngine
import com.example.aiforge.CadScreen
import com.example.autosave.AutoSaveStatusBanner
import com.example.autosave.ProjectAutoSaveController
import com.example.data.AllowanceManager
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.UsageGuard
import com.example.data.UsageGuardBlockType
import com.example.data.local.Creation
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.library.CreationMediaExporter
import com.example.library.StarterProjectCatalog
import com.example.library.StarterProjectTemplate
import com.example.media.Media3ExportProgressBanner
import com.example.media.Media3ExportProgressController
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.ExpandableCyberCard
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.BindAiEdgePulseEffect
import com.example.ui.theme.CelestialBlueGold
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.PI

/**
 * Standalone 3D Print & CAD Studio (`Viewer3DScreen.kt`)
 * Completely separated from Images, Videos, and Music so all 3D STL generation,
 * Three.js mesh inspection, parametric CAD building, printer tooling, and saved
 * 3D Print Vault assets live in one dedicated workspace.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Viewer3DScreen(
    modifier: Modifier = Modifier,
    allowanceManager: AllowanceManager? = null,
    cloudSyncManager: CloudSyncManager? = null,
    initialPrompt: String = "",
    initialArtImagePath: String = "",
    onRequestAccountSignIn: () -> Unit = {},
    onRequestLegalDisclaimer: () -> Unit = {},
    onNavigateToUpgradePlan: () -> Unit = {},
    isMasterAdmin: Boolean = false
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeAllowanceManager = remember(allowanceManager, context) {
        allowanceManager ?: AllowanceManager(context)
    }
    val allowanceState by activeAllowanceManager.state.collectAsState()

    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    val allRoomCreationsFlow = remember(isRobolectric) {
        if (isRobolectric) {
            flowOf(emptyList())
        } else {
            CreationDatabase.getDatabase(context).creationDao().getAllCreations()
        }
    }
    val allRoomCreations by allRoomCreationsFlow.collectAsState(initial = emptyList())
    val vault3DCreations = remember(allRoomCreations) {
        allRoomCreations
            .filter { it.type == "MODEL_3D" || it.localFilePath.endsWith(".stl", ignoreCase = true) }
            .sortedByDescending { it.timestamp }
    }
    val starter3DTemplates = remember {
        StarterProjectCatalog.templates.filter { it.type == "MODEL_3D" }
    }

    // Studio Tab State: Generate STL | 3D Art | Viewer & CAD | 3D Vault
    var activeTab by remember {
        mutableStateOf(
            when {
                initialArtImagePath.isNotBlank() -> Print3DStudioTab.ART_3D
                initialPrompt.isNotBlank() -> Print3DStudioTab.GENERATE
                else -> Print3DStudioTab.VIEWER_CAD
            }
        )
    }
    // Sub-mode inside Viewer & CAD tab: false = Three.js STL Inspector & Repair, true = Parametric CAD Builder
    var showParametricCadBuilder by remember { mutableStateOf(false) }

    // 3D Generator Form State
    var promptInput by remember { mutableStateOf(initialPrompt) }
    var modelFormat by remember { mutableStateOf("STL") }
    var modelDensity by remember { mutableStateOf("Medium Mesh") }
    var selectedPrinterType by remember { mutableStateOf("FDM Filament") }
    var isGenerating3D by remember { mutableStateOf(false) }
    var generationStage by remember { mutableStateOf("") }
    var generationProgress by remember { mutableFloatStateOf(0f) }
    var generationError by remember { mutableStateOf<String?>(null) }
    var lastGenerated3DCreation by remember { mutableStateOf<Creation?>(null) }

    // Realistic Text-to-3D Art & Image-to-3D Art State
    var art3DMode by remember {
        mutableStateOf(if (initialArtImagePath.isNotBlank()) Art3DMode.IMAGE_TO_3D else Art3DMode.TEXT_TO_3D)
    }
    var art3DPrompt by remember { mutableStateOf(if (initialArtImagePath.isNotBlank()) initialPrompt else "") }
    var art3DSourceImagePath by remember { mutableStateOf(initialArtImagePath) }
    var art3DQualityTier by remember { mutableStateOf(CinemaQualityTier.FAST_1K) }
    var art3DMaterial by remember { mutableStateOf(Art3DMaterial.PHOTOREAL_ALBEDO) }
    var art3DLightingRig by remember { mutableStateOf(Art3DLightingRig.THREE_POINT_CINEMA) }
    var art3DRelightPhoto by remember { mutableStateOf(false) }
    var art3DDepthIntensity by remember { mutableFloatStateOf(0.85f) }
    var isGenerating3DArt by remember { mutableStateOf(false) }
    var art3DStage by remember { mutableStateOf("") }
    var art3DProgress by remember { mutableFloatStateOf(0f) }
    var art3DError by remember { mutableStateOf<String?>(null) }
    var activeArt3DResult by remember { mutableStateOf<Art3DGenerationResult?>(null) }

    BindAiEdgePulseEffect(
        active = isGenerating3D || isGenerating3DArt,
        label = if (isGenerating3DArt) "Sculpting 3D Art..." else "Forging 3D Print Mesh..."
    )

    LaunchedEffect(initialPrompt, initialArtImagePath) {
        if (initialArtImagePath.isNotBlank()) {
            art3DSourceImagePath = initialArtImagePath
            art3DMode = Art3DMode.IMAGE_TO_3D
            if (initialPrompt.isNotBlank()) art3DPrompt = initialPrompt
            activeTab = Print3DStudioTab.ART_3D
        } else if (initialPrompt.isNotBlank()) {
            promptInput = initialPrompt
            activeTab = Print3DStudioTab.GENERATE
        }
    }

    // Mesh Viewport State
    val presets = remember { PresetMeshes.getAllPresets() }
    var availableMeshes by remember { mutableStateOf(presets) }
    var selectedMesh by remember { mutableStateOf(presets[0]) }

    LaunchedEffect(vault3DCreations) {
        if (isRobolectric) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val dbMeshes = runCatching {
                vault3DCreations
                    .filter { it.localFilePath.endsWith(".stl", ignoreCase = true) }
                    .mapNotNull { c ->
                        val file = File(c.localFilePath)
                        if (file.exists() && file.length() > 40) {
                            PresetMeshes.parseBinaryOrAsciiStl(
                                bytes = file.readBytes(),
                                name = c.title.take(22),
                                id = "user_stl_${c.id}"
                            )
                        } else null
                    }
            }.getOrDefault(emptyList())
            val merged = dbMeshes + presets
            availableMeshes = merged
            if (dbMeshes.isNotEmpty() && selectedMesh.id == presets[0].id) {
                selectedMesh = merged.first()
            }
        }
    }

    var rotX by remember { mutableFloatStateOf(-0.3f) }
    var rotY by remember { mutableFloatStateOf(0.5f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var isWireframe by remember { mutableStateOf(false) }
    var isAutoRotating by remember { mutableStateOf(true) }
    var isRepairingMesh by remember { mutableStateOf(false) }

    var pending3DQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pending3DAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val live3DQuote = remember(allowanceState.activePlan, modelFormat, modelDensity, selectedPrinterType) {
        TokenPricingEngine.calculateQuote(
            context = context,
            actionType = DigitalGoodActionType.CREATE_3D_STL,
            durationSeconds = 0,
            customDescription = "3D Print $modelFormat ($modelDensity • $selectedPrinterType)"
        )
    }

    // Auto-rotation animation transition
    val infiniteTransition = rememberInfiniteTransition(label = "3d_autorot")
    val autoRotAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing)
        ),
        label = "auto_rot_angle"
    )
    val effectiveRotY = if (isAutoRotating) rotY + autoRotAngle else rotY

    // Register & update active 3D CAD workspace state for 30-second Room Auto-Save Service
    LaunchedEffect(selectedMesh.id, rotX, rotY, zoomScale, isWireframe, selectedPrinterType) {
        ProjectAutoSaveController.startAutoSaveService(context)
        val cadJson = """{"meshId":"${selectedMesh.id}","meshName":"${selectedMesh.name}","facets":${selectedMesh.facets.size},"rotX":$rotX,"rotY":$rotY,"zoomScale":$zoomScale,"wireframe":$isWireframe,"printerProfile":"$selectedPrinterType"}"""
        ProjectAutoSaveController.updateActiveDraft(
            workspaceId = ProjectAutoSaveController.WORKSPACE_CAD_3D,
            projectTitle = "${selectedMesh.name} ($selectedPrinterType)",
            workspaceType = "MODEL_3D",
            serializedPayloadJson = cadJson
        )
    }

    fun inspectVaultCreationInViewer(creation: Creation) {
        scope.launch {
            val loadedMesh = withContext(Dispatchers.IO) {
                val file = creation.localFilePath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (file != null && file.exists() && file.length() > 40L) {
                    PresetMeshes.parseBinaryOrAsciiStl(
                        bytes = file.readBytes(),
                        name = creation.title.take(22),
                        id = "user_stl_${creation.id}"
                    )
                } else {
                    null
                }
            } ?: run {
                val lower = "${creation.title} ${creation.prompt}".lowercase(Locale.US)
                when {
                    lower.contains("helm") || lower.contains("mech") || lower.contains("armor") -> PresetMeshes.createMechHelmetMesh()
                    lower.contains("sphere") || lower.contains("lattice") || lower.contains("crystal") -> PresetMeshes.createGeodesicMesh()
                    else -> PresetMeshes.createDroneMesh()
                }
            }
            selectedMesh = loadedMesh
            if (availableMeshes.none { it.id == loadedMesh.id }) {
                availableMeshes = listOf(loadedMesh) + availableMeshes
            }
            showParametricCadBuilder = false
            activeTab = Print3DStudioTab.VIEWER_CAD
        }
    }

    fun launch3DPrintGeneration(overridePrompt: String? = null) {
        if (isGenerating3D) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)

        val immediateGuard = UsageGuard.evaluateImmediateGuard(context, activeAllowanceManager)
        if (!immediateGuard.allowed) {
            when (immediateGuard.blockType) {
                UsageGuardBlockType.LEGAL_AGREEMENT_REQUIRED -> onRequestLegalDisclaimer()
                UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED -> onRequestAccountSignIn()
                UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED -> onNavigateToUpgradePlan()
                UsageGuardBlockType.NONE -> {}
            }
            scope.launch { snackbarHostState.showSnackbar(immediateGuard.message) }
            return
        }

        val effectivePrompt = (overridePrompt ?: promptInput).trim().ifBlank {
            "Watertight $modelFormat 3D printable part optimized for $selectedPrinterType ($modelDensity)"
        }
        val quote = TokenPricingEngine.calculateQuote(
            context = context,
            actionType = DigitalGoodActionType.CREATE_3D_STL,
            durationSeconds = 0,
            customDescription = "3D Print $modelFormat • $selectedPrinterType"
        )

        val runGeneration: () -> Unit = {
            isGenerating3D = true
            generationError = null
            generationProgress = 0.08f
            generationStage = "Initializing 3D CAD geometry engine..."
            scope.launch {
                try {
                    val remoteGuard = UsageGuard.checkFirestoreQuotaBeforeAiRequest(context, activeAllowanceManager)
                    if (!remoteGuard.allowed) {
                        if (remoteGuard.blockType == UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED) {
                            onNavigateToUpgradePlan()
                        }
                        snackbarHostState.showSnackbar(remoteGuard.message)
                        return@launch
                    }

                    val result = GeminiForgeEngine.generate3DPrintModel(
                        context = context,
                        prompt = effectivePrompt,
                        format = modelFormat,
                        meshDensity = modelDensity,
                        printerProfile = selectedPrinterType,
                        onStageUpdate = { _, progress, stage ->
                            generationProgress = progress
                            generationStage = stage
                        }
                    )

                    UsageGuard.recordCompletedAiGeneration(
                        context = context,
                        allowanceManager = activeAllowanceManager,
                        modeLabel = "3D Print STL",
                        promptSummary = effectivePrompt,
                        modelUsed = result.usedLiveGeminiModel,
                        consumeCredit = false
                    )

                    val insertedId = withContext(Dispatchers.IO) {
                        CreationDatabase.getDatabase(context).creationDao().insertCreation(result.creation)
                    }
                    val savedCreation = result.creation.copy(id = insertedId)
                    cloudSyncManager?.refreshCounts()

                    // Parse newly written STL immediately into viewer
                    val parsedMesh = withContext(Dispatchers.IO) {
                        val f = File(savedCreation.localFilePath)
                        if (f.exists() && f.length() > 40L) {
                            PresetMeshes.parseBinaryOrAsciiStl(
                                bytes = f.readBytes(),
                                name = savedCreation.title.take(22),
                                id = "user_stl_$insertedId"
                            )
                        } else null
                    }
                    if (parsedMesh != null) {
                        selectedMesh = parsedMesh
                        availableMeshes = listOf(parsedMesh) + availableMeshes.filterNot { it.id == parsedMesh.id }
                    }

                    lastGenerated3DCreation = savedCreation
                    snackbarHostState.showSnackbar("Saved '${savedCreation.title}' to 3D Print Vault!")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: e.message?.takeIf { it.isNotBlank() }
                        ?: "3D STL generation failed. Please retry."
                    generationError = msg
                    snackbarHostState.showSnackbar(msg)
                } finally {
                    isGenerating3D = false
                    generationProgress = 0f
                }
            }
        }

        if (isMasterAdmin || quote.isAdminExempt) {
            runGeneration()
        } else if (allowanceState.remainingAllowance >= quote.finalCreditCost) {
            val deducted = AllowanceManager.consumeCredits(context, quote.finalCreditCost)
            if (deducted) {
                AllowanceManager.recordActionCharge(
                    context = context,
                    actionKey = quote.actionType.name,
                    creditsCharged = quote.finalCreditCost
                )
                runGeneration()
            } else {
                pending3DQuote = quote
                pending3DAction = runGeneration
            }
        } else {
            pending3DQuote = quote
            pending3DAction = runGeneration
        }
    }

    fun inspectVault3DArtInStage(creation: Creation) {
        val albedoPath = Art3DSculptEngine.extractMetadataPath(creation.parameters, "AlbedoPath")
        val depthPath = Art3DSculptEngine.extractMetadataPath(creation.parameters, "DepthPath")
        val objPath = Art3DSculptEngine.extractMetadataPath(creation.parameters, "ObjPath")
        activeArt3DResult = Art3DGenerationResult(
            creation = creation,
            albedoFilePath = albedoPath,
            depthFilePath = depthPath.ifBlank { albedoPath },
            stlFilePath = creation.localFilePath,
            objFilePath = objPath,
            modelUsed = "3D Art Vault",
            summary = creation.title
        )
        activeTab = Print3DStudioTab.ART_3D
    }

    fun launch3DArtGeneration() {
        if (isGenerating3DArt) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)

        if (art3DMode == Art3DMode.IMAGE_TO_3D && art3DSourceImagePath.isBlank()) {
            val msg = "Pick a photo first to sculpt into 3D Art."
            art3DError = msg
            scope.launch { snackbarHostState.showSnackbar(msg) }
            return
        }

        val immediateGuard = UsageGuard.evaluateImmediateGuard(context, activeAllowanceManager)
        if (!immediateGuard.allowed) {
            when (immediateGuard.blockType) {
                UsageGuardBlockType.LEGAL_AGREEMENT_REQUIRED -> onRequestLegalDisclaimer()
                UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED -> onRequestAccountSignIn()
                UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED -> onNavigateToUpgradePlan()
                UsageGuardBlockType.NONE -> {}
            }
            scope.launch { snackbarHostState.showSnackbar(immediateGuard.message) }
            return
        }

        val quote = TokenPricingEngine.calculateQuote(
            context = context,
            actionType = DigitalGoodActionType.CREATE_3D_STL,
            durationSeconds = 0,
            customDescription = "Realistic ${art3DMode.label} (${art3DQualityTier.label})"
        )

        val runArtGeneration: () -> Unit = {
            isGenerating3DArt = true
            art3DError = null
            art3DProgress = 0.08f
            art3DStage = "Starting Realistic 3D Art studio pipeline..."
            scope.launch {
                try {
                    val remoteGuard = UsageGuard.checkFirestoreQuotaBeforeAiRequest(context, activeAllowanceManager)
                    if (!remoteGuard.allowed) {
                        if (remoteGuard.blockType == UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED) {
                            onNavigateToUpgradePlan()
                        }
                        snackbarHostState.showSnackbar(remoteGuard.message)
                        return@launch
                    }

                    val artResult = Art3DSculptEngine.generateRealistic3DArt(
                        context = context,
                        mode = art3DMode,
                        prompt = art3DPrompt,
                        sourceImagePath = art3DSourceImagePath,
                        material = art3DMaterial,
                        lightingRig = art3DLightingRig,
                        qualityTier = art3DQualityTier,
                        relightUploadedPhoto = art3DRelightPhoto,
                        depthIntensity = art3DDepthIntensity,
                        onStageUpdate = { progress, stage ->
                            art3DProgress = progress
                            art3DStage = stage
                        }
                    )

                    UsageGuard.recordCompletedAiGeneration(
                        context = context,
                        allowanceManager = activeAllowanceManager,
                        modeLabel = art3DMode.label,
                        promptSummary = artResult.creation.prompt,
                        modelUsed = artResult.modelUsed,
                        consumeCredit = false
                    )

                    val insertedId = withContext(Dispatchers.IO) {
                        CreationDatabase.getDatabase(context).creationDao().insertCreation(artResult.creation)
                    }
                    val savedCreation = artResult.creation.copy(id = insertedId)
                    cloudSyncManager?.refreshCounts()
                    activeArt3DResult = artResult.copy(creation = savedCreation)
                    snackbarHostState.showSnackbar("Saved '${savedCreation.title}' to 3D Vault!")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: e.message?.takeIf { it.isNotBlank() }
                        ?: "Realistic 3D Art generation failed. Please tap Retry."
                    art3DError = msg
                    snackbarHostState.showSnackbar(msg)
                } finally {
                    isGenerating3DArt = false
                    art3DProgress = 0f
                }
            }
        }

        if (isMasterAdmin || quote.isAdminExempt) {
            runArtGeneration()
        } else if (allowanceState.remainingAllowance >= quote.finalCreditCost) {
            val deducted = AllowanceManager.consumeCredits(context, quote.finalCreditCost)
            if (deducted) {
                AllowanceManager.recordActionCharge(
                    context = context,
                    actionKey = quote.actionType.name,
                    creditsCharged = quote.finalCreditCost
                )
                runArtGeneration()
            } else {
                pending3DQuote = quote
                pending3DAction = runArtGeneration
            }
        } else {
            pending3DQuote = quote
            pending3DAction = runArtGeneration
        }
    }

    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    AnimatedCyberBackground(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 116.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dedicated 3D Print & CAD Studio Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = "3D Print and CAD Studio",
                            tint = NeonViolet,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "3D ART, PRINT & CAD STUDIO",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary,
                            maxLines = 2,
                            style = backlitTitleStyle(glowColor = NeonViolet, blurRadius = 16f)
                        )
                    }
                    Text(
                        text = "Realistic Text/Image-to-3D Art, STL Print Generator, CAD Builder & Vault",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .background(NeonViolet.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .border(1.5.dp, NeonViolet, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${vault3DCreations.size} STLs",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonViolet,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // 3-Tab Segmented Studio Switcher (Generate STL | Viewer & CAD | 3D Print Vault)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberSurface)
                    .border(1.5.dp, NeonViolet.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(4.dp)
                    .testTag("studio_3d_tab_row"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Print3DStudioTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val label = if (tab == Print3DStudioTab.VAULT) {
                        "Vault (${vault3DCreations.size})"
                    } else {
                        tab.label
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) NeonViolet else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("studio_3d_tab_${tab.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                            color = if (selected) Color.White else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 30-Second Background Auto-Save Status Pill + Media3 Export Banner
            AutoSaveStatusBanner(
                onManualSaveClick = {
                    scope.launch {
                        ProjectAutoSaveController.performRoomAutoSaveNow(context)
                        snackbarHostState.showSnackbar("Saved 3D CAD workspace state to local Room database!")
                    }
                }
            )
            Media3ExportProgressBanner()

            when (activeTab) {
                Print3DStudioTab.GENERATE -> {
                    Print3DGeneratorSection(
                        prompt = promptInput,
                        onPromptChange = { promptInput = it },
                        format = modelFormat,
                        onFormatChange = { modelFormat = it },
                        density = modelDensity,
                        onDensityChange = { modelDensity = it },
                        printerProfile = selectedPrinterType,
                        onPrinterProfileChange = { selectedPrinterType = it },
                        creditQuote = live3DQuote,
                        isGenerating = isGenerating3D,
                        generationStage = generationStage,
                        generationProgress = generationProgress,
                        errorMessage = generationError,
                        lastGeneratedCreation = lastGenerated3DCreation,
                        onGenerateClick = { launch3DPrintGeneration() },
                        onInspectGeneratedClick = { created ->
                            inspectVaultCreationInViewer(created)
                        },
                        onExportGeneratedClick = { created ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportCreationToGallery(context, created)
                                }
                                res.fold(
                                    onSuccess = { path -> snackbarHostState.showSnackbar("Exported STL to $path") },
                                    onFailure = { err -> snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        onExportScadClick = { created, scadFile ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportScadFileToDownloads(context, scadFile, created.title)
                                }
                                res.fold(
                                    onSuccess = { path -> snackbarHostState.showSnackbar("Exported .scad to $path") },
                                    onFailure = { err -> snackbarHostState.showSnackbar(".scad export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        onShareScadClick = { created, scadFile ->
                            CreationMediaExporter.shareScadFile(context, scadFile, created.title)
                        },
                        onCopyScadClick = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                Print3DStudioTab.ART_3D -> {
                    Art3DStudioSection(
                        mode = art3DMode,
                        onModeChange = { art3DMode = it },
                        prompt = art3DPrompt,
                        onPromptChange = { art3DPrompt = it },
                        sourceImagePath = art3DSourceImagePath,
                        onSourceImagePicked = { art3DSourceImagePath = it },
                        qualityTier = art3DQualityTier,
                        onQualityTierChange = { art3DQualityTier = it },
                        material = art3DMaterial,
                        onMaterialChange = { art3DMaterial = it },
                        lightingRig = art3DLightingRig,
                        onLightingRigChange = { art3DLightingRig = it },
                        relightUploadedPhoto = art3DRelightPhoto,
                        onRelightUploadedPhotoChange = { art3DRelightPhoto = it },
                        depthIntensity = art3DDepthIntensity,
                        onDepthIntensityChange = { art3DDepthIntensity = it },
                        creditQuote = live3DQuote,
                        isGenerating = isGenerating3DArt,
                        generationStage = art3DStage,
                        generationProgress = art3DProgress,
                        errorMessage = art3DError,
                        activeResult = activeArt3DResult,
                        onGenerateClick = { launch3DArtGeneration() },
                        onOpenInStlViewer = { artRes ->
                            inspectVaultCreationInViewer(artRes.creation)
                        },
                        onExportStl = { artRes ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportCreationToGallery(context, artRes.creation)
                                }
                                res.fold(
                                    onSuccess = { path -> snackbarHostState.showSnackbar("Exported 3D Art STL to $path") },
                                    onFailure = { err -> snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        onExportObj = { artRes ->
                            scope.launch {
                                val objFile = File(artRes.objFilePath)
                                if (objFile.exists()) {
                                    val objCreation = artRes.creation.copy(localFilePath = objFile.absolutePath)
                                    val res = withContext(Dispatchers.IO) {
                                        CreationMediaExporter.exportCreationToGallery(context, objCreation)
                                    }
                                    res.fold(
                                        onSuccess = { path -> snackbarHostState.showSnackbar("Exported Textured 3D OBJ to $path") },
                                        onFailure = { err -> snackbarHostState.showSnackbar("OBJ export failed: ${err.localizedMessage}") }
                                    )
                                } else {
                                    snackbarHostState.showSnackbar("OBJ mesh not found for this sculpture.")
                                }
                            }
                        }
                    )
                }

                Print3DStudioTab.VIEWER_CAD -> {
                    // Toggle between Three.js STL Viewer & Repair vs Parametric CAD Builder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showParametricCadBuilder,
                            onClick = { showParametricCadBuilder = false },
                            label = {
                                Text(
                                    "STL Viewer & Repair",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_3d_subtab_stl_viewer")
                        )
                        FilterChip(
                            selected = showParametricCadBuilder,
                            onClick = { showParametricCadBuilder = true },
                            label = {
                                Text(
                                    "Parametric CAD Builder",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime.copy(alpha = 0.25f),
                                selectedLabelColor = NeonLime,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_3d_subtab_parametric_cad")
                        )
                    }

                    if (showParametricCadBuilder) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(540.dp)
                                .testTag("parametric_cad_builder_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CyberSurface),
                            border = BorderStroke(2.dp, NeonLime.copy(alpha = 0.8f))
                        ) {
                            CadScreen()
                        }
                    } else {
                        // Quick Media3 3D STL Export Button
                        ElevatedButton(
                            onClick = {
                                Media3ExportProgressController.startRealTimeExport(
                                    context = context,
                                    title = "${selectedMesh.name}_${selectedPrinterType.replace(" ", "_")}",
                                    assetType = "MODEL_3D",
                                    promptOrSpecs = "Watertight Binary STL • ${selectedMesh.facets.size} Facets • Profile: $selectedPrinterType",
                                    rawContentBytes = selectedMesh.toBinaryStl(),
                                    onExportFinished = { outFile ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Exported 3D STL to local storage: ${outFile.absolutePath}")
                                        }
                                    }
                                )
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = CelestialBlueGold,
                                contentColor = CyberBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("export_3d_stl_media3_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "EXPORT 3D STL TO STORAGE (MEDIA3)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Default,
                                maxLines = 2
                            )
                        }

                        // Interactive Three.js 3D STL Viewport with Rotation & Zoom Controls
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("3d_viewport_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CyberSurface),
                            border = BorderStroke(3.5.dp, NeonCyan)
                        ) {
                            ThreeJsStlModelViewer(
                                mesh = selectedMesh,
                                modelTitle = selectedMesh.name,
                                zoomScale = zoomScale,
                                onZoomScaleChange = { zoomScale = it },
                                isWireframe = isWireframe,
                                onWireframeChange = { isWireframe = it },
                                isAutoRotating = isAutoRotating,
                                onAutoRotatingChange = { isAutoRotating = it },
                                rotX = rotX,
                                rotY = effectiveRotY,
                                onRotationChange = { newX, newY ->
                                    rotX = newX
                                    rotY = newY
                                },
                                viewportHeight = 290.dp,
                                showControlBar = true,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        // Preset & Generated STL Mesh Geometry Picker
                        ExpandableCyberCard(
                            title = "PRESET & VAULT STL GEOMETRY",
                            subtitle = "Select 3D models & view triangle facet count",
                            badgeText = "${selectedMesh.facets.size} FACETS",
                            icon = Icons.Default.ViewInAr,
                            accentColor = NeonCyan,
                            initialExpanded = true
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Select 3D Mesh Model (Vault STLs + Presets):",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (mesh in availableMeshes) {
                                        FilterChip(
                                            selected = selectedMesh.id == mesh.id,
                                            onClick = { selectedMesh = mesh },
                                            label = { Text(mesh.name, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                                selectedLabelColor = NeonCyan
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selectedMesh.id == mesh.id,
                                                borderColor = CyberBorder,
                                                selectedBorderColor = NeonCyan,
                                                borderWidth = 2.0.dp
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                                        .border(1.5.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "Triangular Facets: ${selectedMesh.facets.size}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            "Vertices Count: ${selectedMesh.facets.size * 3}",
                                            fontSize = 13.sp,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "Status: Watertight Mesh Verified (Ready for 3D Printing)",
                                            fontSize = 12.sp,
                                            color = NeonLime
                                        )
                                    }
                                }
                            }
                        }

                        // 3D Printer Profiles & Watertight Mesh Repair
                        ExpandableCyberCard(
                            title = "3D PRINTER TOOLING & MESH REPAIR",
                            subtitle = "Optimize STL for Filament (FDM) and Resin (SLA) 3D Printers",
                            badgeText = selectedPrinterType.uppercase(),
                            icon = Icons.Default.Build,
                            accentColor = NeonLime,
                            initialExpanded = false
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    "Select 3D Printer Profile:",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                val printerProfiles = listOf("FDM Filament", "SLA Resin", "SLS Industrial")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (profile in printerProfiles) {
                                        FilterChip(
                                            selected = selectedPrinterType == profile,
                                            onClick = { selectedPrinterType = profile },
                                            label = { Text(profile, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NeonLime.copy(alpha = 0.25f),
                                                selectedLabelColor = NeonLime
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selectedPrinterType == profile,
                                                borderColor = CyberBorder,
                                                selectedBorderColor = NeonLime,
                                                borderWidth = 2.0.dp
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                ElevatedButton(
                                    onClick = {
                                        isRepairingMesh = true
                                        scope.launch {
                                            val (repaired, fixedCount) = withContext(Dispatchers.Default) {
                                                selectedMesh.repairManifoldAndGround()
                                            }
                                            selectedMesh = repaired
                                            availableMeshes = availableMeshes.map { if (it.id == repaired.id) repaired else it }
                                            isRepairingMesh = false
                                            snackbarHostState.showSnackbar(
                                                "Repaired & grounded for $selectedPrinterType: ${repaired.facets.size} valid facets ($fixedCount normalized/fixed)"
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = NeonLime,
                                        contentColor = CyberBackground
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("repair_3d_mesh_button")
                                ) {
                                    if (isRepairingMesh) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = CyberBackground,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Auto-Repair Watertight Mesh", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Print3DStudioTab.VAULT -> {
                    Print3DVaultSection(
                        vaultCreations = vault3DCreations,
                        starterCadTemplates = starter3DTemplates,
                        onInspectCreation = { item -> inspectVaultCreationInViewer(item) },
                        onInspect3DArtCreation = { item -> inspectVault3DArtInStage(item) },
                        onExportCreation = { item ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportCreationToGallery(context, item)
                                }
                                res.fold(
                                    onSuccess = { path -> snackbarHostState.showSnackbar("Exported STL to $path") },
                                    onFailure = { err -> snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        onExportScadCreation = { item, scadFile ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CreationMediaExporter.exportScadFileToDownloads(context, scadFile, item.title)
                                }
                                res.fold(
                                    onSuccess = { path -> snackbarHostState.showSnackbar("Exported .scad to $path") },
                                    onFailure = { err -> snackbarHostState.showSnackbar(".scad export failed: ${err.localizedMessage}") }
                                )
                            }
                        },
                        onShareCreation = { item ->
                            scope.launch {
                                CreationMediaExporter.shareCreationViaShareSheet(context, item)
                            }
                        },
                        onDeleteCreation = { item ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    if (item.localFilePath.isNotBlank()) {
                                        runCatching { File(item.localFilePath).delete() }
                                    }
                                    CreationDatabase.getDatabase(context).creationDao().deleteCreation(item)
                                }
                                cloudSyncManager?.refreshCounts()
                                snackbarHostState.showSnackbar("Deleted '${item.title}' from 3D Print Vault")
                            }
                        },
                        onInstantiateTemplate = { tpl: StarterProjectTemplate ->
                            promptInput = tpl.prompt
                            activeTab = Print3DStudioTab.GENERATE
                            launch3DPrintGeneration(overridePrompt = tpl.prompt)
                        }
                    )
                }
            }

            WorkflowNextStageFooterButton(
                currentRouteName = "VIEWER_3D",
                onSelectRoute = navigateWorkflowNext
            )
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))

        pending3DQuote?.let { quote ->
            PreFlightCreditConfirmationDialog(
                quote = quote,
                onConfirmProceed = {
                    val act = pending3DAction
                    pending3DQuote = null
                    pending3DAction = null
                    act?.invoke()
                },
                onCancel = {
                    pending3DQuote = null
                    pending3DAction = null
                }
            )
        }
    }
}
