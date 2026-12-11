package com.example.sell

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.AllowanceManager
import com.example.data.UsageGuard
import com.example.data.UsageGuardDecision
import com.example.data.UsageGuardUpgradeDialog
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Listing(
    val title: String,
    val price: String,
    val tags: String,
    val description: String
)

object ListingWriter {
    private val listingSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clear product title under 70 characters"),
                "price" to Schema.string(description = "Suggested price as decimal string, e.g. 9.99"),
                "tags" to Schema.string(description = "5 comma-separated SEO tags"),
                "description" to Schema.string(description = "Three short sentences explaining what the buyer receives and file format")
            )
        )
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = listingSchema
            }
        )
    }

    suspend fun draft(kind: String, notes: String): Listing = withContext(Dispatchers.IO) {
        val cleanNotes = notes.trim().take(1500)
        val prompt = """
            Write a storefront product listing for a digital creator asset.
            Category: $kind
            Creator notes: $cleanNotes
            Return JSON with keys:
            - title: punchy product title under 70 characters
            - price: realistic USD decimal string without currency symbol (e.g. "9.99")
            - tags: 5 concise comma-separated tags
            - description: 3 clear sentences describing the digital download, compatible apps/printers, and instant file delivery.
        """.trimIndent()

        val resp = withTimeout(60_000L) { model.generateContent(prompt) }
        val raw = resp.text?.trim().orEmpty()
        if (raw.isEmpty()) throw IllegalStateException("AI returned an empty listing response.")
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)
        Listing(
            title = obj.optString("title", "Creator Digital Download").trim().take(80),
            price = obj.optString("price", "9.99").replace("$", "").trim().ifEmpty { "9.99" },
            tags = obj.optString("tags", "$kind, digital download, creative").trim(),
            description = obj.optString("description", cleanNotes.ifEmpty { "High-quality digital creator asset ready for instant download." }).trim()
        )
    }
}

data class SavedCatalogDraft(
    val id: String,
    val title: String,
    val price: String,
    val tags: String,
    val description: String,
    val category: String,
    val fileName: String,
    val savedAtMs: Long
)

object LocalCatalogDraftStore {
    private const val PREFS_NAME = "aiforge_local_sell_catalog_prefs"
    private const val KEY_DRAFTS_JSON = "saved_catalog_drafts_v1"

    fun loadAll(context: Context): List<SavedCatalogDraft> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DRAFTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                SavedCatalogDraft(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Untitled Asset"),
                    price = obj.optString("price", "9.99"),
                    tags = obj.optString("tags", ""),
                    description = obj.optString("description", ""),
                    category = obj.optString("category", "3D print file (STL)"),
                    fileName = obj.optString("fileName", "No file chosen"),
                    savedAtMs = obj.optLong("savedAtMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDraft(context: Context, draft: SavedCatalogDraft): List<SavedCatalogDraft> {
        val current = loadAll(context).filterNot { it.id == draft.id }
        val updated = (listOf(draft) + current).take(25)
        persist(context, updated)
        return updated
    }

    fun deleteDraft(context: Context, id: String): List<SavedCatalogDraft> {
        val updated = loadAll(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, drafts: List<SavedCatalogDraft>) {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("title", d.title)
                    .put("price", d.price)
                    .put("tags", d.tags)
                    .put("description", d.description)
                    .put("category", d.category)
                    .put("fileName", d.fileName)
                    .put("savedAtMs", d.savedAtMs)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DRAFTS_JSON, arr.toString())
            .apply()
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return c.getString(idx) ?: "selected_file"
        }
    }
    return uri.lastPathSegment ?: "selected_file"
}

@Composable
fun SellScreen(
    allowanceManager: AllowanceManager,
    onBrowse: () -> Unit,
    onRequestAccountSignIn: () -> Unit,
    onNavigateToUpgrade: () -> Unit = {},
    onUseAsRemixBase: (com.example.marketplace.ReadyMadeAsset) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val categories = listOf("3D print file (STL)", "Image / art", "Video", "Music")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf("No file chosen") }
    var briefNotes by remember { mutableStateOf("") }

    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("9.99") }
    var tags by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    var savedCatalogDrafts by remember { mutableStateOf(LocalCatalogDraftStore.loadAll(context)) }

    var busyMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    var pendingQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var blockedDecision by remember { mutableStateOf<UsageGuardDecision?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedFileName = queryDisplayName(context, uri)
            errorMessage = null
        }
    }

    fun launchAiListingDraft() {
        val listingPromptNotes = briefNotes.ifBlank {
            if (pickedFileName != "No file chosen") "Digital file named $pickedFileName ($selectedCategory)"
            else "Original $selectedCategory digital asset created in AiForge Studio"
        }
        scope.launch {
            busyMessage = "Drafting SEO listing with Gemini..."
            errorMessage = null
            statusMessage = null
            val result = runCatching {
                ListingWriter.draft(selectedCategory, listingPromptNotes)
            }
            busyMessage = null
            result.onSuccess { listing ->
                title = listing.title
                price = listing.price
                tags = listing.tags
                description = listing.description
                statusMessage = "AI drafted listing ready for review!"
                UsageGuard.recordCompletedAiGeneration(
                    context = context,
                    allowanceManager = allowanceManager,
                    modeLabel = "SELL_LISTING",
                    promptSummary = listingPromptNotes.take(120),
                    modelUsed = "gemini-3.8-flash",
                    consumeCredit = false
                )
            }.onFailure { err ->
                errorMessage = err.message ?: "Failed to draft AI listing."
            }
        }
    }

    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .testTag("sell_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CyberSurface,
                border = BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(NeonGreen, NeonBlue, NeonViolet))
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Storefront,
                            contentDescription = "Sell Storefront",
                            tint = NeonGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "CREATOR SELL STUDIO",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2
                            )
                            Text(
                                "AI Listing Writer · Local Catalog Drafts · Social Share Kit",
                                color = NeonBlue,
                                fontSize = 13.sp,
                                maxLines = 2
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = onBrowse,
                        border = BorderStroke(1.dp, NeonBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonBlue),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sell_open_browser_button")
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Browser", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // 1. Choose File & Category
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberSurfaceVariant,
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "1. DIGITAL ASSET & CATEGORY",
                        color = NeonBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(end = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = selectedCategory == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat, fontSize = 13.sp, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonBlue.copy(alpha = 0.22f),
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.Black.copy(alpha = 0.35f),
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = CyberBorder,
                                        selectedBorderColor = NeonBlue
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sell_category_${cat.take(8).replace(" ", "_")}")
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(24.dp)
                                .height(48.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, CyberSurfaceVariant)
                                    )
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            border = BorderStroke(1.dp, NeonViolet),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonViolet),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sell_file_picker_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Pick File", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choose File", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = pickedFileName,
                            color = if (pickedUri != null) NeonGreen else TextSecondary,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. AI Listing Writer
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberSurfaceVariant,
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "2. AI PRODUCT LISTING WRITER",
                        color = NeonViolet,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                    OutlinedTextField(
                        value = briefNotes,
                        onValueChange = { briefNotes = it },
                        textStyle = TextStyle(fontSize = 16.sp),
                        label = { Text("Describe what you're selling (style, print size, license)", color = NeonViolet, fontSize = 14.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sell_brief_input"),
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = CyberBorder,
                            focusedTextColor = NeonBlue,
                            unfocusedTextColor = NeonGreen
                        )
                    )

                    Button(
                        onClick = {
                            val decision = UsageGuard.evaluateImmediateGuard(context, allowanceManager)
                            if (!decision.allowed) {
                                if (decision.blockType == com.example.data.UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED) {
                                    onRequestAccountSignIn()
                                } else {
                                    blockedDecision = decision
                                }
                            } else {
                                pendingQuote = TokenPricingEngine.calculateQuote(
                                    context = context,
                                    actionType = DigitalGoodActionType.CHAT_PROMPT,
                                    customDescription = "AI Storefront Listing Writer"
                                )
                            }
                        },
                        enabled = busyMessage == null,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("sell_write_ai_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Write Listing with AiForge AI", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }

                    val neonInputColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonBlue,
                        unfocusedBorderColor = CyberBorder,
                        focusedTextColor = NeonBlue,
                        unfocusedTextColor = NeonGreen
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        textStyle = TextStyle(fontSize = 16.sp),
                        label = { Text("Product Title", color = NeonBlue, fontSize = 14.sp) },
                        colors = neonInputColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sell_title_input"),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Price (USD)", color = NeonGreen, fontSize = 14.sp) },
                            colors = neonInputColors,
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("sell_price_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Tags", color = NeonViolet, fontSize = 14.sp) },
                            colors = neonInputColors,
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("sell_tags_input"),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        textStyle = TextStyle(fontSize = 16.sp),
                        label = { Text("Buyer Description", color = NeonBlue, fontSize = 14.sp) },
                        colors = neonInputColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sell_description_input"),
                        minLines = 3
                    )
                }
            }

            // Status / Progress / Errors
            busyMessage?.let { msg ->
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = NeonBlue,
                    trackColor = CyberSurface
                )
                Text(msg, color = NeonBlue, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f))
                ) {
                    Text(
                        msg,
                        color = NeonGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.65f))
                ) {
                    Text(
                        msg,
                        color = NeonRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // 3. Local Store Catalog & Saved Product Drafts (Zero Outside Servers)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberSurfaceVariant,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "3. LOCAL CATALOG & PRODUCT DRAFTS",
                        color = NeonGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                    Text(
                        "Save your AI-drafted digital listings directly on-device, reload any saved draft into the editor, or copy formatted catalog specs.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (title.isBlank()) {
                                    errorMessage = "Enter a product title or generate one with Gemini first."
                                    return@Button
                                }
                                errorMessage = null
                                val draft = SavedCatalogDraft(
                                    id = UUID.randomUUID().toString(),
                                    title = title.trim(),
                                    price = price.trim().ifBlank { "9.99" },
                                    tags = tags.trim(),
                                    description = description.trim().ifBlank { briefNotes.trim() },
                                    category = selectedCategory,
                                    fileName = pickedFileName,
                                    savedAtMs = System.currentTimeMillis()
                                )
                                savedCatalogDrafts = LocalCatalogDraftStore.saveDraft(context, draft)
                                statusMessage = "Saved '${draft.title}' to Local Creator Catalog!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("sell_save_local_draft_button")
                        ) {
                            Text("Save Local Draft", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val spec = buildString {
                                    appendLine("TITLE: ${title.ifBlank { "Creator Digital Release" }}")
                                    appendLine("CATEGORY: $selectedCategory")
                                    appendLine("PRICE: $${price.ifBlank { "9.99" }} USD")
                                    if (tags.isNotBlank()) appendLine("TAGS: $tags")
                                    appendLine("ASSET FILE: $pickedFileName")
                                    appendLine()
                                    appendLine(description.ifBlank { briefNotes.ifBlank { "Created with AiForge Studio." } })
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Storefront Spec", spec))
                                statusMessage = "Copied product catalog spec to clipboard."
                            },
                            border = BorderStroke(1.dp, NeonBlue),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("sell_copy_spec_button")
                        ) {
                            Text("Copy Spec", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    if (savedCatalogDrafts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "SAVED DRAFTS (${savedCatalogDrafts.size})",
                                color = NeonBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            savedCatalogDrafts.take(5).forEach { draft ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, CyberBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                draft.title,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${draft.category} • $${draft.price}",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    title = draft.title
                                                    price = draft.price
                                                    tags = draft.tags
                                                    description = draft.description
                                                    selectedCategory = draft.category
                                                    pickedFileName = draft.fileName
                                                    statusMessage = "Loaded draft '${draft.title}'"
                                                }
                                            ) {
                                                Text("Load", color = NeonBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            TextButton(
                                                onClick = {
                                                    savedCatalogDrafts = LocalCatalogDraftStore.deleteDraft(context, draft.id)
                                                }
                                            ) {
                                                Text("Remove", color = NeonRed, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. YouTube & Social Sharing Kit
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyberSurfaceVariant,
                border = BorderStroke(1.dp, NeonOrange.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "4. YOUTUBE, FACEBOOK & INSTAGRAM SHOPS KIT",
                        color = NeonOrange,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                    Text(
                        "Copy formatted title, pricing, hashtags & bio copy, or launch Android's native share sheet directly to YouTube, Instagram, and Facebook.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val summaryCopy = buildString {
                                    appendLine(title.ifBlank { "New $selectedCategory Release" })
                                    appendLine()
                                    appendLine(description.ifBlank { briefNotes.ifBlank { "Created in AiForge Studio." } })
                                    appendLine()
                                    appendLine("Category: $selectedCategory | Suggested Price: $$price USD")
                                    if (tags.isNotBlank()) appendLine("Tags: $tags")
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Creator Listing Copy", summaryCopy))
                                statusMessage = "Copied YouTube & Social listing pack to clipboard."
                            },
                            border = BorderStroke(1.dp, NeonOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sell_youtube_copy_button")
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy YouTube Kit", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        }

                        Button(
                            onClick = {
                                val shareText = buildString {
                                    appendLine(title.ifBlank { "Check out my new $selectedCategory" })
                                    appendLine(description.ifBlank { briefNotes })
                                    if (tags.isNotBlank()) appendLine("#${tags.replace(", ", " #")}")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = if (pickedUri != null) {
                                        context.contentResolver.getType(pickedUri!!) ?: "*/*"
                                    } else {
                                        "text/plain"
                                    }
                                    putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Creator Digital Release" })
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    pickedUri?.let {
                                        putExtra(Intent.EXTRA_STREAM, it)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Creator Asset"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.Black),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sell_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Kit", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    // Expandable Checklist Guide
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showGuide = !showGuide }
                            .padding(vertical = 4.dp)
                            .testTag("sell_guide_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Shopify Digital Downloads & Meta Shops Checklist",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Guide",
                            tint = NeonBlue
                        )
                    }
                    if (showGuide) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("• Install the free Shopify Digital Downloads app in your Admin.", color = TextSecondary, fontSize = 13.sp)
                            Text("• All products pushed from AiForge stay in DRAFT mode until you review price & attach the digital fulfillment asset.", color = TextSecondary, fontSize = 13.sp)
                            Text("• Sync your Shopify catalog to Facebook & Instagram Channel in Shopify Sales Channels to tag products in Reels & Posts.", color = TextSecondary, fontSize = 13.sp)
                            Text("• Pin your Shopify product URL in the first line of your YouTube description & pinned comment.", color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            com.example.marketplace.ReadyMadeTokenVaultSection(
                allowanceManager = allowanceManager,
                onRequestAccountSignIn = onRequestAccountSignIn,
                onNavigateToUpgrade = onNavigateToUpgrade,
                onExportedAssetToSell = { asset, filePath ->
                    val file = java.io.File(filePath)
                    val authority = "${context.packageName}.fileprovider"
                    pickedUri = runCatching {
                        androidx.core.content.FileProvider.getUriForFile(context, authority, file)
                    }.getOrNull() ?: Uri.fromFile(file)
                    pickedFileName = file.name
                    title = asset.title
                    price = asset.suggestedRetailUsd.removePrefix("$")
                    tags = asset.tags.joinToString(", ")
                    description = asset.description
                    briefNotes = asset.starterPrompt
                    selectedCategory = when (asset.category) {
                        com.example.marketplace.ReadyMadeAssetCategory.STL_3D -> "3D print file (STL)"
                        com.example.marketplace.ReadyMadeAssetCategory.MUSIC -> "Music"
                        else -> selectedCategory
                    }
                    statusMessage = "Staged '${file.name}' into Sell Studio!"
                },
                onUseAsRemixBase = { asset ->
                    if (asset.remixTarget == com.example.marketplace.RemixTargetDestination.SELL_DRAFTER) {
                        title = asset.title
                        price = asset.suggestedRetailUsd.removePrefix("$")
                        tags = asset.tags.joinToString(", ")
                        description = asset.description
                        briefNotes = asset.starterPrompt
                        statusMessage = "Loaded '${asset.title}' template into the AI Listing Drafter above!"
                    } else {
                        onUseAsRemixBase(asset)
                    }
                }
            )

            WorkflowNextStageFooterButton(
                currentRouteName = "SELL",
                onSelectRoute = navigateWorkflowNext
            )
        }
    }

    pendingQuote?.let { quote ->
        PreFlightCreditConfirmationDialog(
            quote = quote,
            onConfirmProceed = {
                pendingQuote = null
                launchAiListingDraft()
            },
            onCancel = { pendingQuote = null },
            onNavigateToUpgradeOrTokens = onNavigateToUpgrade
        )
    }

    blockedDecision?.let { decision ->
        UsageGuardUpgradeDialog(
            decision = decision,
            onUpgradePlanClick = {
                blockedDecision = null
                onNavigateToUpgrade()
            },
            onDismiss = { blockedDecision = null }
        )
    }
}
