package com.example.marketplace

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.example.data.AllowanceManager
import com.example.viewer3d.Facet
import com.example.viewer3d.Mesh3D
import com.example.viewer3d.PresetMeshes
import com.example.viewer3d.Vector3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

sealed interface AssetPurchaseOutcome {
    data class Unlocked(val asset: ReadyMadeAsset, val tokensSpent: Int) : AssetPurchaseOutcome
    data class AlreadyOwned(val asset: ReadyMadeAsset) : AssetPurchaseOutcome
    data class InsufficientTokens(val asset: ReadyMadeAsset, val needed: Int, val available: Int) : AssetPurchaseOutcome
    data class RequiresSignIn(val asset: ReadyMadeAsset) : AssetPurchaseOutcome
}

data class ReadyMadePurchaseReceipt(
    val assetId: String,
    val title: String,
    val category: String,
    val tokensSpent: Int,
    val timestampMs: Long
)

class ReadyMadeAssetStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("aiforge_ready_made_vault_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _unlockedIds = MutableStateFlow(loadUnlockedIds())
    val unlockedIds: StateFlow<Set<String>> = _unlockedIds.asStateFlow()

    private val _receipts = MutableStateFlow(loadReceipts())
    val receipts: StateFlow<List<ReadyMadePurchaseReceipt>> = _receipts.asStateFlow()

    private val _previewingAssetId = MutableStateFlow<String?>(null)
    val previewingAssetId: StateFlow<String?> = _previewingAssetId.asStateFlow()

    private var previewJob: Job? = null
    private var activeTrack: AudioTrack? = null

    private fun loadUnlockedIds(): Set<String> {
        return prefs.getStringSet("unlocked_asset_ids", emptySet())?.toSet() ?: emptySet()
    }

    private fun loadReceipts(): List<ReadyMadePurchaseReceipt> {
        val raw = prefs.getString("purchase_receipts_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                ReadyMadePurchaseReceipt(
                    assetId = obj.optString("assetId"),
                    title = obj.optString("title"),
                    category = obj.optString("category"),
                    tokensSpent = obj.optInt("tokensSpent", 0),
                    timestampMs = obj.optLong("timestampMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistState(ids: Set<String>, receipts: List<ReadyMadePurchaseReceipt>) {
        val arr = JSONArray()
        receipts.take(40).forEach { r ->
            arr.put(JSONObject().apply {
                put("assetId", r.assetId)
                put("title", r.title)
                put("category", r.category)
                put("tokensSpent", r.tokensSpent)
                put("timestampMs", r.timestampMs)
            })
        }
        prefs.edit()
            .putStringSet("unlocked_asset_ids", ids)
            .putString("purchase_receipts_json", arr.toString())
            .apply()
    }

    fun isUnlocked(assetId: String): Boolean = _unlockedIds.value.contains(assetId)

    /**
     * Purchases a ready-made Music, 3D STL, or Starter Template pack using the user's Forge Credits/Tokens.
     * Admin/Owner accounts bypass token limits cleanly while still recording unlock ownership.
     */
    fun purchaseAssetWithTokens(
        asset: ReadyMadeAsset,
        allowanceManager: AllowanceManager
    ): AssetPurchaseOutcome {
        if (_unlockedIds.value.contains(asset.id)) {
            return AssetPurchaseOutcome.AlreadyOwned(asset)
        }
        val state = allowanceManager.state.value
        val isOwner = state.isUnlimitedAdmin ||
            (state.isAccountAuthenticated && state.currentAccountEmail.equals("jraycwalker@gmail.com", ignoreCase = true))
        if (!isOwner && !state.isAccountAuthenticated) {
            return AssetPurchaseOutcome.RequiresSignIn(asset)
        }
        if (!isOwner && state.remainingAllowance < asset.tokenPrice) {
            return AssetPurchaseOutcome.InsufficientTokens(
                asset = asset,
                needed = asset.tokenPrice,
                available = state.remainingAllowance
            )
        }

        val deducted = allowanceManager.consumeCredits(asset.tokenPrice)
        if (!deducted) {
            return AssetPurchaseOutcome.InsufficientTokens(
                asset = asset,
                needed = asset.tokenPrice,
                available = allowanceManager.state.value.remainingAllowance
            )
        }

        val nextIds = _unlockedIds.value + asset.id
        val spent = if (isOwner) 0 else asset.tokenPrice
        val receipt = ReadyMadePurchaseReceipt(
            assetId = asset.id,
            title = asset.title,
            category = asset.category.name,
            tokensSpent = spent,
            timestampMs = System.currentTimeMillis()
        )
        val nextReceipts = listOf(receipt) + _receipts.value
        _unlockedIds.value = nextIds
        _receipts.value = nextReceipts
        persistState(nextIds, nextReceipts)
        return AssetPurchaseOutcome.Unlocked(asset, spent)
    }

    /**
     * Generates the genuine local export file (.wav, .stl, or .json) for any unlocked pack.
     */
    fun exportAssetToFile(asset: ReadyMadeAsset): File {
        val outDir = File(appContext.filesDir, "ready_made_exports").apply { mkdirs() }
        val safeId = asset.id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(outDir, "${safeId}.${asset.fileExtension}")
        val bytes = when (asset.category) {
            ReadyMadeAssetCategory.MUSIC -> synthesizeWavBytes(asset.musicRecipe ?: MusicSynthRecipe(120, 220.0, listOf(0, 4, 7, 12)), durationSeconds = 4)
            ReadyMadeAssetCategory.STL_3D -> buildMeshForAsset(asset).toAsciiStl().toByteArray(Charsets.UTF_8)
            else -> buildTemplateBlueprintJson(asset).toByteArray(Charsets.UTF_8)
        }
        file.writeBytes(bytes)
        return file
    }

    fun buildMeshForAsset(asset: ReadyMadeAsset): Mesh3D {
        val recipe = asset.stlRecipe
        return when (recipe?.presetKey) {
            "drone" -> PresetMeshes.createDroneMesh().copy(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe.dimensionsMm,
                estimatedWeightGrams = recipe.weightGrams
            )
            "controller_dock" -> buildBoxyStandMesh(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe.dimensionsMm,
                weightGrams = recipe.weightGrams
            )
            "desk_caddy" -> buildSteppedTrayMesh(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe.dimensionsMm,
                weightGrams = recipe.weightGrams
            )
            "dragon" -> buildSegmentedSpineMesh(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe.dimensionsMm,
                weightGrams = recipe.weightGrams
            )
            "samurai_bust" -> buildSculptedHelmMesh(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe.dimensionsMm,
                weightGrams = recipe.weightGrams
            )
            else -> PresetMeshes.createMechHelmetMesh().copy(
                id = asset.id,
                name = asset.title,
                description = asset.description,
                dimensionsMm = recipe?.dimensionsMm ?: "185 x 74 x 52 mm",
                estimatedWeightGrams = recipe?.weightGrams ?: 61.5f
            )
        }
    }

    fun buildTemplateBlueprintJson(asset: ReadyMadeAsset): String {
        return JSONObject().apply {
            put("brand", "AiForge — Forged With Intelligence • Made By AI")
            put("assetId", asset.id)
            put("title", asset.title)
            put("category", asset.category.name)
            put("badge", asset.subBadge)
            put("specs", asset.specsSummary)
            put("tokenPrice", asset.tokenPrice)
            put("suggestedRetailUsd", asset.suggestedRetailUsd)
            put("tags", JSONArray(asset.tags))
            put("starterPrompt", asset.starterPrompt)
            put("remixTarget", asset.remixTarget.name)
            put("license", "Commercial Creator & Remix Ready")
        }.toString(2)
    }

    fun toggleMusicPreview(asset: ReadyMadeAsset) {
        if (_previewingAssetId.value == asset.id) {
            stopAudioPreview()
            return
        }
        stopAudioPreview()
        _previewingAssetId.value = asset.id
        val isRobo = Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
        if (isRobo) return

        previewJob = scope.launch {
            runCatching {
                val sampleRate = 22050
                val recipe = asset.musicRecipe ?: MusicSynthRecipe(120, 220.0, listOf(0, 3, 7, 12))
                val pcm = synthesizePcm16(recipe, sampleRate = sampleRate, durationSeconds = 3)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                activeTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(3100L)
            }
            if (_previewingAssetId.value == asset.id) {
                stopAudioPreview()
            }
        }
    }

    fun stopAudioPreview() {
        previewJob?.cancel()
        previewJob = null
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        _previewingAssetId.value = null
    }

    fun synthesizeWavBytes(recipe: MusicSynthRecipe, sampleRate: Int = 44100, durationSeconds: Int = 4): ByteArray {
        val pcm = synthesizePcm16(recipe, sampleRate, durationSeconds)
        val dataBytes = pcm.size * 2
        val baos = ByteArrayOutputStream(44 + dataBytes)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()
        baos.write(header)
        val body = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            body.putShort(sample)
        }
        baos.write(body.array())
        return baos.toByteArray()
    }

    private fun synthesizePcm16(
        recipe: MusicSynthRecipe,
        sampleRate: Int,
        durationSeconds: Int
    ): ShortArray {
        val totalSamples = sampleRate * durationSeconds
        val out = ShortArray(totalSamples)
        val stepDurationSec = 60.0 / recipe.bpm.coerceIn(60, 180) / 2.0
        val samplesPerStep = (sampleRate * stepDurationSec).toInt().coerceAtLeast(1)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val stepIdx = i / samplesPerStep
            val stepOffsetSec = (i % samplesPerStep).toDouble() / sampleRate
            val semitone = recipe.scaleSemitones[stepIdx % recipe.scaleSemitones.size]
            val leadHz = recipe.rootHz * 2.0.pow(semitone / 12.0)
            val bassHz = recipe.rootHz * recipe.subBassRatio

            val stepEnv = exp(-stepOffsetSec * (4.0 - recipe.brightness * 1.5))
            val masterEnv = if (i > totalSamples - sampleRate / 4) {
                (totalSamples - i).toDouble() / (sampleRate / 4)
            } else {
                1.0
            }

            val lead = (sin(2.0 * PI * leadHz * t) * 0.55 +
                sin(2.0 * PI * leadHz * 2.0 * t) * (0.20 * recipe.brightness)) * stepEnv
            val sub = sin(2.0 * PI * bassHz * t) * 0.32
            val fifth = sin(2.0 * PI * (recipe.rootHz * 1.5) * t) * 0.14
            val mixed = ((lead + sub + fifth) * masterEnv).coerceIn(-0.95, 0.95)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun addQuad(facets: MutableList<Facet>, a: Vector3, b: Vector3, c: Vector3, d: Vector3) {
        facets.add(Facet(a, b, c))
        facets.add(Facet(a, c, d))
    }

    private fun appendBox(
        facets: MutableList<Facet>,
        cx: Float,
        cy: Float,
        cz: Float,
        hx: Float,
        hy: Float,
        hz: Float
    ) {
        val p000 = Vector3(cx - hx, cy - hy, cz - hz)
        val p001 = Vector3(cx - hx, cy - hy, cz + hz)
        val p010 = Vector3(cx - hx, cy + hy, cz - hz)
        val p011 = Vector3(cx - hx, cy + hy, cz + hz)
        val p100 = Vector3(cx + hx, cy - hy, cz - hz)
        val p101 = Vector3(cx + hx, cy - hy, cz + hz)
        val p110 = Vector3(cx + hx, cy + hy, cz - hz)
        val p111 = Vector3(cx + hx, cy + hy, cz + hz)
        addQuad(facets, p001, p101, p111, p011)
        addQuad(facets, p100, p000, p010, p110)
        addQuad(facets, p011, p111, p110, p010)
        addQuad(facets, p000, p100, p101, p001)
        addQuad(facets, p101, p100, p110, p111)
        addQuad(facets, p000, p001, p011, p010)
    }

    private fun buildBoxyStandMesh(
        id: String,
        name: String,
        description: String,
        dimensionsMm: String,
        weightGrams: Float
    ): Mesh3D {
        val facets = mutableListOf<Facet>()
        appendBox(facets, 0f, -0.55f, 0f, 1.0f, 0.14f, 0.85f)
        appendBox(facets, 0f, 0.05f, -0.15f, 0.28f, 0.55f, 0.25f)
        appendBox(facets, -0.55f, 0.45f, 0.18f, 0.14f, 0.18f, 0.42f)
        appendBox(facets, 0.55f, 0.45f, 0.18f, 0.14f, 0.18f, 0.42f)
        appendBox(facets, 0f, 0.35f, 0.10f, 0.72f, 0.08f, 0.32f)
        return Mesh3D(id, name, description, facets, "AiForge CAD Vault", weightGrams, dimensionsMm)
    }

    private fun buildSteppedTrayMesh(
        id: String,
        name: String,
        description: String,
        dimensionsMm: String,
        weightGrams: Float
    ): Mesh3D {
        val facets = mutableListOf<Facet>()
        appendBox(facets, 0f, -0.4f, 0f, 1.15f, 0.12f, 0.75f)
        appendBox(facets, -0.7f, -0.05f, -0.35f, 0.38f, 0.26f, 0.30f)
        appendBox(facets, 0f, 0.05f, -0.35f, 0.32f, 0.36f, 0.30f)
        appendBox(facets, 0.7f, 0.15f, -0.35f, 0.38f, 0.46f, 0.30f)
        appendBox(facets, 0f, -0.18f, 0.42f, 1.05f, 0.10f, 0.24f)
        return Mesh3D(id, name, description, facets, "AiForge CAD Vault", weightGrams, dimensionsMm)
    }

    private fun buildSegmentedSpineMesh(
        id: String,
        name: String,
        description: String,
        dimensionsMm: String,
        weightGrams: Float
    ): Mesh3D {
        val facets = mutableListOf<Facet>()
        for (i in 0..8) {
            val z = -1.3f + i * 0.32f
            val scale = 1.0f - (i - 4).let { kotlin.math.abs(it) } * 0.09f
            val y = sin(i * 0.55f) * 0.18f
            appendBox(facets, 0f, y, z, 0.36f * scale, 0.24f * scale, 0.13f)
            appendBox(facets, 0f, y + 0.22f * scale, z, 0.08f, 0.16f * scale, 0.07f)
        }
        // Wing fins
        appendBox(facets, -0.65f, 0.12f, 0.1f, 0.48f, 0.05f, 0.35f)
        appendBox(facets, 0.65f, 0.12f, 0.1f, 0.48f, 0.05f, 0.35f)
        return Mesh3D(id, name, description, facets, "AiForge CAD Vault", weightGrams, dimensionsMm)
    }

    private fun buildSculptedHelmMesh(
        id: String,
        name: String,
        description: String,
        dimensionsMm: String,
        weightGrams: Float
    ): Mesh3D {
        val facets = mutableListOf<Facet>()
        // Pedestal
        appendBox(facets, 0f, -0.85f, 0f, 0.75f, 0.16f, 0.75f)
        // Neck & Helm Core
        appendBox(facets, 0f, -0.45f, 0f, 0.38f, 0.25f, 0.38f)
        appendBox(facets, 0f, 0.25f, 0f, 0.62f, 0.52f, 0.60f)
        // Visor crest & Oni horns
        appendBox(facets, 0f, 0.38f, 0.52f, 0.54f, 0.12f, 0.15f)
        appendBox(facets, -0.45f, 0.92f, 0.25f, 0.11f, 0.32f, 0.11f)
        appendBox(facets, 0.45f, 0.92f, 0.25f, 0.11f, 0.32f, 0.11f)
        return Mesh3D(id, name, description, facets, "AiForge CAD Vault", weightGrams, dimensionsMm)
    }

    fun clearAllUnlockedForTesting() {
        _unlockedIds.value = emptySet()
        _receipts.value = emptyList()
        prefs.edit().clear().apply()
    }

    companion object {
        @Volatile
        private var INSTANCE: ReadyMadeAssetStore? = null

        fun getInstance(context: Context): ReadyMadeAssetStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ReadyMadeAssetStore(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
