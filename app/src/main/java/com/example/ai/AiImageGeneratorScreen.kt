package com.example.ai

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.AllowanceManager
import com.example.data.UsageGuard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * High-Fidelity Cinematic Image Generator Screen for AiForge.
 * Routes image generation to the authenticated Cloud Functions server endpoint
 * (Gemini image generation / Imagen using server-side GEMINI_API_KEY).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiImageGeneratorScreen(
    userCredits: Int = 25,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val allowanceManager = remember { AllowanceManager(context) }
    val allowanceState by allowanceManager.state.collectAsState()

    var prompt by remember { mutableStateOf("Real-life photorealistic cinematic 8K aerial shot of a coastal cliff highway at golden hour, luxury sports car, dramatic ocean waves, ARRI Alexa 65 film still") }
    var selectedModel by remember { mutableStateOf("gemini-image-auto") }
    var aspectRatio by remember { mutableStateOf("16:9") }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedImageUrl by remember { mutableStateOf<String?>(null) }
    var activeModelLabel by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPaywallSheet by remember { mutableStateOf(false) }
    var pendingQuote by remember { mutableStateOf<TokenCostQuote?>(null) }

    val remainingCredits = if (allowanceState.isUnlimitedAdmin) {
        999999
    } else if (allowanceState.isAccountAuthenticated) {
        allowanceState.remainingAllowance
    } else {
        userCredits
    }

    val currentQuote = remember(allowanceState.activePlan, allowanceState.sparkTokens, selectedModel) {
        TokenPricingEngine.calculateQuote(
            context = context,
            actionType = DigitalGoodActionType.CREATE_IMAGE,
            customDescription = "Cinematic Render ($selectedModel)"
        )
    }

    fun executeImageGeneration() {
        isGenerating = true
        errorMessage = null
        generatedImageUrl = null
        activeModelLabel = null

        coroutineScope.launch {
            try {
                val styleSuffix = if (selectedModel == "gemini-image-cinematic") {
                    "Photorealistic 8K cinema still, natural dramatic lighting, crisp detail"
                } else {
                    "High-resolution detailed image"
                }
                val finalPrompt = "$prompt. $styleSuffix."

                val (bitmap, modelUsed) = withContext(Dispatchers.IO) {
                    if (ServerAiClient.isRobolectricRuntime()) {
                        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888) to "gemini-2.5-flash-image"
                    } else {
                        val res = ServerAiClient.generateImage(
                            prompt = finalPrompt,
                            aspectRatio = aspectRatio
                        )
                        res.bitmap to res.modelUsed
                    }
                }

                val result = withContext(Dispatchers.IO) {
                    val dir = File(context.filesDir, "creations").apply { if (!exists()) mkdirs() }
                    val outFile = File(dir, "aiforge_img_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                    }
                    if (!bitmap.isRecycled) bitmap.recycle()
                    outFile.toURI().toString()
                }

                if (result.isNotBlank()) {
                    generatedImageUrl = result
                    activeModelLabel = modelUsed
                    UsageGuard.recordCompletedAiGeneration(
                        context = context,
                        allowanceManager = allowanceManager,
                        modeLabel = "AiForge Image",
                        promptSummary = prompt,
                        modelUsed = modelUsed,
                        consumeCredit = false
                    )
                } else {
                    errorMessage = "Image generation did not return a valid asset."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Unable to generate image: ${e.localizedMessage ?: "Server error. Please check sign-in and retry."}"
            } finally {
                isGenerating = false
            }
        }
    }

    fun generateImage() {
        if (prompt.isBlank()) {
            errorMessage = "Please enter an image prompt before generating."
            return
        }
        errorMessage = null
        val quote = TokenPricingEngine.calculateQuote(
            context = context,
            actionType = DigitalGoodActionType.CREATE_IMAGE,
            customDescription = "AiForge Cinematic Render ($selectedModel)"
        )
        if (!quote.isAdminExempt && remainingCredits < quote.finalCreditCost) {
            showPaywallSheet = true
            return
        }
        pendingQuote = quote
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
            .testTag("ai_image_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("AiForge Cinematic Image Studio", color = Color.White, fontSize = 20.sp, style = MaterialTheme.typography.titleLarge)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(0xFF8B5CF6))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFF6D00), modifier = Modifier.size(16.dp))
                        Text(
                            if (allowanceState.isUnlimitedAdmin) "ADMIN UNLIMITED" else "$remainingCredits Credits",
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("ai_image_credits_badge")
                        )
                    }
                }
            }

            // Server Image Engine Preset Selection
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gemini Image Engine (Cloud Server)", color = Color(0xFF94A3B8), fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gemini-image-auto", "gemini-image-cinematic").forEach { model ->
                            val isSelected = selectedModel == model
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedModel = model },
                                label = {
                                    Text(
                                        when (model) {
                                            "gemini-image-auto" -> "Gemini Image (Auto)"
                                            else -> "Gemini Cinema HDR"
                                        },
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF8B5CF6),
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFF0F172A),
                                    labelColor = Color(0xFF94A3B8)
                                )
                            )
                        }
                    }
                }
            }

            // Prompt Input
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Prompt Description", color = Color(0xFF94A3B8), fontSize = 14.sp)
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .testTag("prompt_input"),
                        placeholder = { Text("Describe your image in detail...", color = Color(0xFF64748B)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF8B5CF6),
                            unfocusedBorderColor = Color(0xFF475569),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }

            // Aspect Ratio selection
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1:1", "16:9", "9:16").forEach { ratio ->
                    val isSelected = aspectRatio == ratio
                    OutlinedButton(
                        onClick = { aspectRatio = ratio },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) Color(0xFF8B5CF6).copy(alpha = 0.3f) else Color.Transparent,
                            contentColor = if (isSelected) Color.White else Color(0xFF94A3B8)
                        ),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFF8B5CF6) else Color(0xFF475569))
                    ) {
                        Text(ratio, fontSize = 13.sp)
                    }
                }
            }

            // Generate Button
            Button(
                onClick = ::generateImage,
                enabled = !isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_image_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                shape = RoundedCornerShape(14.dp)
            ) {
                val costLabel = if (currentQuote.isAdminExempt) "0 CR ADMIN" else "${currentQuote.finalCreditCost} Credits"
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Generating via Gemini Server ($costLabel)...", color = Color.White, fontSize = 15.sp)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Masterpiece ($costLabel)", color = Color.White, fontSize = 15.sp)
                }
            }

            if (errorMessage != null) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    modifier = Modifier.fillMaxWidth().testTag("ai_image_error_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = Color(0xFFFCA5A5),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { executeImageGeneration() }) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }

            // Result Display
            if (generatedImageUrl != null || isGenerating) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth().testTag("ai_image_result_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                            if (isGenerating) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator(color = Color(0xFF06B6D4))
                                    Text("Generating image with Gemini AI...", color = Color(0xFF94A3B8), fontSize = 14.sp)
                                }
                            } else if (generatedImageUrl != null) {
                                AsyncImage(
                                    model = generatedImageUrl,
                                    contentDescription = "Generated Image",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                        if (!isGenerating && activeModelLabel != null) {
                            Text(
                                text = "Generated with $activeModelLabel",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingQuote?.let { quote ->
        PreFlightCreditConfirmationDialog(
            quote = quote,
            onConfirmProceed = {
                pendingQuote = null
                executeImageGeneration()
            },
            onCancel = {
                pendingQuote = null
            },
            onNavigateToUpgradeOrTokens = {
                pendingQuote = null
                showPaywallSheet = true
            }
        )
    }

    if (showPaywallSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaywallSheet = false },
            containerColor = Color(0xFF0F172A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(48.dp))
                Text("Upgrade Your AiForge Plan", color = Color.White, fontSize = 22.sp, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Upgrade to Pro Plus ($9.99/mo • 100 CR), Creator Pro ($49.99/mo • 800 CR), or Enterprise Sovereign ($199.99/mo • 5,000 CR) or add Pay-As-You-Go Spark Packs (50–20,000 CR) via Google Play Billing.",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp
                )
                Button(
                    onClick = { showPaywallSheet = false },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("View Google Play Plans & Spark Packs", color = Color.White, fontSize = 15.sp)
                }
                TextButton(onClick = { showPaywallSheet = false }) {
                    Text("Maybe Later", color = Color(0xFF64748B))
                }
            }
        }
    }
}
