package com.example

import com.example.data.CreationEntity
import com.example.data.CreationType
import com.example.editor.TextStyle
import com.example.editor.TimelineClip
import com.example.editor.TimelineProject
import com.example.editor.VisualEffect
import com.example.viewer3d.PresetMeshes
import com.example.viewer3d.Vector3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {

  @Test
  fun `local creation entity stores required metadata including type, prompt, timestamp, and local file path`() {
    val now = System.currentTimeMillis()
    val creation = com.example.data.local.Creation(
      id = 101L,
      title = "Cyber Katana",
      type = "MODEL_3D",
      prompt = "High-poly futuristic blade with glowing runes",
      timestamp = now,
      localFilePath = "/data/user/0/com.aiforge.app/files/creations/blade.stl",
      parameters = "Format: STL | Mesh: Detailed",
      previewColorHex = "#8B5CF6",
      isSynced = true,
      cloudId = "cloud_rec_999"
    )

    assertEquals(101L, creation.id)
    assertEquals("Cyber Katana", creation.title)
    assertEquals("MODEL_3D", creation.type)
    assertEquals("High-poly futuristic blade with glowing runes", creation.prompt)
    assertEquals(now, creation.timestamp)
    assertEquals("/data/user/0/com.aiforge.app/files/creations/blade.stl", creation.localFilePath)
    assertEquals("Format: STL | Mesh: Detailed", creation.parameters)
    assertTrue(creation.isSynced)
    assertEquals("cloud_rec_999", creation.cloudId)
  }

  @Test
  fun `firestore creation maps bidirectionally to local room creation metadata`() {
    val now = System.currentTimeMillis()
    val localCreation = com.example.data.local.Creation(
      id = 42L,
      title = "Neon Mech Drone",
      type = "MODEL_3D",
      prompt = "Armored drone with glowing thrusters",
      timestamp = now,
      localFilePath = "/data/user/0/com.aiforge.app/files/creations/mech.stl",
      parameters = "Format: STL | Mesh: High",
      previewColorHex = "#8B5CF6",
      isSynced = false,
      cloudId = "firestore_doc_777"
    )

    val firestoreModel = com.example.data.firestore.FirestoreCreation.fromRoomCreation(
      roomCreation = localCreation,
      userId = "user_test_123"
    )

    assertEquals("firestore_doc_777", firestoreModel.id)
    assertEquals("user_test_123", firestoreModel.userId)
    assertEquals("Neon Mech Drone", firestoreModel.title)
    assertEquals("MODEL_3D", firestoreModel.type)
    assertEquals("Armored drone with glowing thrusters", firestoreModel.prompt)
    assertEquals(now, firestoreModel.timestamp)
    assertEquals("/data/user/0/com.aiforge.app/files/creations/mech.stl", firestoreModel.localFilePath)

    val mappedBack = firestoreModel.toRoomCreation()
    assertEquals(firestoreModel.title, mappedBack.title)
    assertEquals(firestoreModel.type, mappedBack.type)
    assertEquals(firestoreModel.prompt, mappedBack.prompt)
    assertEquals(firestoreModel.timestamp, mappedBack.timestamp)
    assertEquals(firestoreModel.localFilePath, mappedBack.localFilePath)
    assertTrue(mappedBack.isSynced)
    assertEquals("firestore_doc_777", mappedBack.cloudId)
  }

  @Test
  fun `creation entity stores required metadata including type, prompt, timestamp, and local file path`() {
    val now = System.currentTimeMillis()
    val creation = CreationEntity(
      id = 1L,
      title = "Cyber Cityscape",
      type = CreationType.IMAGE.name,
      prompt = "Futuristic city with neon signs and flying vehicles",
      timestamp = now,
      localFilePath = "/data/user/0/com.aiforge.app/files/creations/city.png",
      parameters = "Aspect: 16:9 | Style: Cyberpunk",
      previewColorHex = "#00F0FF"
    )

    assertEquals(1L, creation.id)
    assertEquals("Cyber Cityscape", creation.title)
    assertEquals("IMAGE", creation.type)
    assertEquals("Futuristic city with neon signs and flying vehicles", creation.prompt)
    assertEquals(now, creation.timestamp)
    assertEquals("/data/user/0/com.aiforge.app/files/creations/city.png", creation.localFilePath)
    assertEquals(creation.localFilePath, creation.assetUri)
    assertEquals("Aspect: 16:9 | Style: Cyberpunk", creation.parameters)
  }

  @Test
  fun `stl preset meshes generate valid facets and ascii stl content`() {
    val drone = PresetMeshes.createDroneMesh()
    assertTrue(drone.facets.isNotEmpty())
    val asciiStl = drone.toAsciiStl()
    assertTrue(asciiStl.startsWith("solid AeroRecon Drone X-4"))
    assertTrue(asciiStl.contains("facet normal"))
    assertTrue(asciiStl.contains("vertex"))
  }

  @Test
  fun `vector3 mathematical operations normalize and rotate correctly`() {
    val v = Vector3(3f, 4f, 0f)
    assertEquals(5f, v.length(), 0.001f)
    val norm = v.normalized()
    assertEquals(1f, norm.length(), 0.001f)

    val rotated = v.rotateX(0f)
    assertEquals(3f, rotated.x, 0.001f)
    assertEquals(4f, rotated.y, 0.001f)
    assertEquals(0f, rotated.z, 0.001f)
  }

  @Test
  fun `timeline project serializes export metadata cleanly`() {
    val clips = listOf(
      TimelineClip("c1", "Neon Alley", "IMAGE", 4.0f, "#00F0FF"),
      TimelineClip("c2", "Orbital Warp", "VIDEO", 6.0f, "#E024C3")
    )
    val project = TimelineProject(
      title = "Cyber-Reel",
      clips = clips,
      activeEffects = setOf(VisualEffect.NEON_BLOOM, VisualEffect.VHS_SCANLINES),
      overlayText = "TEST OVERLAY",
      textStyle = TextStyle.NEON_GLOW
    )

    assertEquals(10.0f, project.totalDurationSeconds, 0.001f)
    val json = project.toJsonString()
    assertTrue(json.contains("Cyber-Reel"))
    assertTrue(json.contains("NEON_BLOOM"))
    assertTrue(json.contains("AiForge_Timeline_Project_Data"))
  }

  @Test
  fun `density state controller toggles modes and exposes stateflow properly`() {
    val controller = com.example.ui.theme.DensityStateController(com.example.ui.theme.UiDensityMode.EXPANDED)
    assertEquals(com.example.ui.theme.UiDensityMode.EXPANDED, controller.mode)
    assertEquals(com.example.ui.theme.UiDensityMode.EXPANDED, controller.modeFlow.value)

    controller.toggleMode()
    assertEquals(com.example.ui.theme.UiDensityMode.COMPACT, controller.mode)
    assertEquals(com.example.ui.theme.UiDensityMode.COMPACT, controller.modeFlow.value)

    controller.applyDensityMode(com.example.ui.theme.UiDensityMode.EXPANDED)
    assertEquals(com.example.ui.theme.UiDensityMode.EXPANDED, controller.mode)
    assertEquals(com.example.ui.theme.UiDensityMode.EXPANDED, controller.modeFlow.value)
  }

  @Test
  fun `pay as you go token packages cover full range from 5 to 500 dollars`() {
    val starter100 = com.example.data.TokenPackage.SPARKS_100
    assertEquals(5.00, starter100.priceUsd, 0.001)
    assertEquals(100, starter100.tokens)

    val pro1200 = com.example.data.TokenPackage.SPARKS_1200
    assertEquals(50.00, pro1200.priceUsd, 0.001)
    assertEquals(1200, pro1200.tokens)

    val sovereign20000 = com.example.data.TokenPackage.SPARKS_20000
    assertEquals(500.00, sovereign20000.priceUsd, 0.001)
    assertEquals(20000, sovereign20000.tokens)
  }

  @Test
  fun `subscription plan tiers feature correct monthly limits and pricing`() {
    val free = com.example.data.SubscriptionPlan.FREE
    assertEquals(5, free.monthlyLimit)
    assertEquals(0.0, free.priceUsd, 0.001)

    val proPlus = com.example.data.SubscriptionPlan.PRO_9_99
    assertEquals(100, proPlus.monthlyLimit)
    assertEquals(9.99, proPlus.priceUsd, 0.001)

    val creatorPro = com.example.data.SubscriptionPlan.CREATOR_PRO_49_99
    assertEquals(800, creatorPro.monthlyLimit)
    assertEquals(49.99, creatorPro.priceUsd, 0.001)

    val enterprise = com.example.data.SubscriptionPlan.ENTERPRISE_199_99
    assertEquals(5000, enterprise.monthlyLimit)
    assertEquals(199.99, enterprise.priceUsd, 0.001)
  }

  @Test
  fun `firebase diagnostic report model captures service reachability latency and statuses`() {
    val item = com.example.diagnostics.DiagnosticItemResult(
      serviceName = "Cloud Firestore",
      isSuccess = true,
      latencyMs = 42L,
      details = "Reachable"
    )
    val report = com.example.diagnostics.FirebaseDiagnosticReport(
      timestamp = 1700000000L,
      isOverallHealthy = true,
      results = listOf(item),
      formattedSummary = "All Firebase systems operational"
    )

    assertTrue(report.isOverallHealthy)
    assertEquals(1, report.results.size)
    assertEquals(42L, report.results.first().latencyMs)
    assertEquals("Cloud Firestore", report.results.first().serviceName)
  }

  @Test
  fun `creation type enum includes avatar for digital asset library storage`() {
    val avatarType = com.example.data.CreationType.AVATAR
    assertEquals("AVATAR", avatarType.name)
    assertEquals("Avatar", avatarType.displayName)
  }

  @Test
  fun `billing diagnostics logger tracks token purchase and subscription activation error codes`() {
    com.example.billing.BillingDiagnosticsLogger.clearLogs()

    com.example.billing.BillingDiagnosticsLogger.logTokenPurchaseEvent(
      productId = "tokens_100",
      stage = "PURCHASE_ERROR",
      responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
      debugMessage = "Requested SKU not published"
    )

    com.example.billing.BillingDiagnosticsLogger.logSubscriptionActivationEvent(
      productId = "plan_pro_9_99",
      stage = "ACTIVATION_COMMITTED",
      responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.OK,
      debugMessage = "Subscription active"
    )

    val entries = com.example.billing.BillingDiagnosticsLogger.logEntries.value
    assertEquals(2, entries.size)

    val subEntry = entries[0]
    assertEquals("plan_pro_9_99", subEntry.productId)
    assertEquals("OK (0)", subEntry.responseCodeName)
    assertEquals(false, subEntry.isError)

    val tokenErrorEntry = entries[1]
    assertEquals("tokens_100", tokenErrorEntry.productId)
    assertEquals("ITEM_UNAVAILABLE (4)", tokenErrorEntry.responseCodeName)
    assertTrue(tokenErrorEntry.isError)
    assertTrue(tokenErrorEntry.remediationHint.contains("Google Play Console"))
  }

  @Test
  fun `starter project catalog provides prebuilt cad and video skeletons with predefined metadata`() {
    val allTemplates = com.example.library.StarterProjectCatalog.templates
    val cadTemplates = allTemplates.filter { it.type == "MODEL_3D" }
    val videoTemplates = allTemplates.filter { it.type == "VIDEO" }

    assertTrue(allTemplates.size >= 6)
    assertTrue(cadTemplates.isNotEmpty())
    assertTrue(videoTemplates.isNotEmpty())

    val firstCad = cadTemplates.first()
    assertEquals("MODEL_3D", firstCad.type)
    assertTrue(firstCad.useCaseBadge.contains("CAD"))
    assertTrue(firstCad.technicalSpecs.contains("STL"))

    val instantiated = firstCad.toRoomCreation(java.io.File("/tmp/creations"))
    assertEquals(firstCad.title, instantiated.title)
    assertEquals("MODEL_3D", instantiated.type)
    assertEquals(firstCad.defaultFolder, instantiated.folderName)
    assertTrue(instantiated.parameters.contains(firstCad.technicalSpecs))
  }

  @Test
  fun `creation folderName maps bidirectionally between local room cache and firestore`() {
    val roomItem = com.example.data.local.Creation(
      id = 77L,
      title = "Batch Moved Asset",
      type = "VIDEO",
      prompt = "Cinematic reel test",
      timestamp = 1710000000L,
      localFilePath = "/tmp/reel.mp4",
      parameters = "Format: MP4 | 1080P",
      previewColorHex = "#F59E0B",
      isSynced = false,
      cloudId = "cloud_folder_test_77",
      folderName = "Video Reels"
    )

    val firestoreDto = com.example.data.firestore.FirestoreCreation.fromRoomCreation(roomItem, "user_99")
    assertEquals("Video Reels", firestoreDto.folderName)

    val roundTrip = firestoreDto.toRoomCreation()
    assertEquals("Video Reels", roundTrip.folderName)
    assertEquals("cloud_folder_test_77", roundTrip.cloudId)
    assertTrue(roundTrip.isSynced)
  }

  @Test
  fun `library sort option organizes assets by date modified, name, and file size deterministically`() {
    val itemA = com.example.data.local.Creation(
      id = 1L,
      title = "Alpha Mech STL",
      type = "MODEL_3D",
      prompt = "Mech",
      timestamp = 1000L
    )
    val itemB = com.example.data.local.Creation(
      id = 2L,
      title = "Zenith Video Reel",
      type = "VIDEO",
      prompt = "Video",
      timestamp = 3000L
    )
    val itemC = com.example.data.local.Creation(
      id = 3L,
      title = "Cyber Portrait",
      type = "IMAGE",
      prompt = "Portrait",
      timestamp = 2000L
    )
    val items = listOf(itemA, itemB, itemC)

    val byNewest = com.example.library.LibrarySortOption.DATE_MODIFIED_DESC.sortCreations(items)
    assertEquals(listOf(2L, 3L, 1L), byNewest.map { it.id })

    val byOldest = com.example.library.LibrarySortOption.DATE_MODIFIED_ASC.sortCreations(items)
    assertEquals(listOf(1L, 3L, 2L), byOldest.map { it.id })

    val byNameAsc = com.example.library.LibrarySortOption.NAME_ASC.sortCreations(items)
    assertEquals(listOf("Alpha Mech STL", "Cyber Portrait", "Zenith Video Reel"), byNameAsc.map { it.title })

    val byNameDesc = com.example.library.LibrarySortOption.NAME_DESC.sortCreations(items)
    assertEquals(listOf("Zenith Video Reel", "Cyber Portrait", "Alpha Mech STL"), byNameDesc.map { it.title })

    val bySizeDesc = com.example.library.LibrarySortOption.FILE_SIZE_DESC.sortCreations(items) { item ->
      when (item.id) {
        1L -> 4_200_000L
        2L -> 15_000_000L
        else -> 1_800_000L
      }
    }
    assertEquals(listOf(2L, 1L, 3L), bySizeDesc.map { it.id })

    val bySizeAsc = com.example.library.LibrarySortOption.FILE_SIZE_ASC.sortCreations(items) { item ->
      when (item.id) {
        1L -> 4_200_000L
        2L -> 15_000_000L
        else -> 1_800_000L
      }
    }
    assertEquals(listOf(3L, 1L, 2L), bySizeAsc.map { it.id })
  }

  @Test
  fun `search history entity stores query, lastUsedAt timestamp, and usage count for autocomplete suggestions`() {
    val entry = com.example.data.local.SearchHistoryEntity(
      query = "Cyberpunk STL",
      lastUsedAt = 1720000000L,
      useCount = 5
    )

    assertEquals("Cyberpunk STL", entry.query)
    assertEquals(1720000000L, entry.lastUsedAt)
    assertEquals(5, entry.useCount)
  }

  @Test
  fun `voice command parser accurately maps speech transcripts to export project, search library, and new avatar actions`() {
    val exportAction = com.example.voice.VoiceCommandController.parseTranscript("Please export project now")
    assertEquals(com.example.voice.VoiceCommandAction.ExportProject, exportAction)

    val searchAction = com.example.voice.VoiceCommandController.parseTranscript("Search library for cyber katana")
    assertTrue(searchAction is com.example.voice.VoiceCommandAction.SearchLibrary)
    assertEquals(
      "cyber katana",
      (searchAction as com.example.voice.VoiceCommandAction.SearchLibrary).query
    )

    val avatarAction = com.example.voice.VoiceCommandController.parseTranscript("Create new avatar")
    assertEquals(com.example.voice.VoiceCommandAction.NewAvatar, avatarAction)

    val cadAction = com.example.voice.VoiceCommandController.parseTranscript("Open 3D STL workspace")
    assertEquals(com.example.voice.VoiceCommandAction.Open3DCad, cadAction)

    val editorAction = com.example.voice.VoiceCommandController.parseTranscript("Open video editor")
    assertEquals(com.example.voice.VoiceCommandAction.OpenVideoEditor, editorAction)
  }

  @Test
  fun `electric blue matrix storm engine locks electric blue cyan and crimson palette across layers`() {
    val engine = com.example.wallpaper.MatrixRainEngine()
    engine.resize(1080, 2400)
    repeat(12) { engine.update(0.25f) }
    val defaultLayers = com.example.wallpaper.DefaultMatrixLayers
    assertEquals(3, defaultLayers.size)
    assertTrue(defaultLayers[0].speed < defaultLayers[1].speed)
    assertTrue(defaultLayers[1].speed < defaultLayers[2].speed)
    assertEquals(0xFF2D7BFF.toInt(), com.example.wallpaper.COLOR_ELECTRIC_BLUE)
  }

  @Test
  fun `autosave project state entity stores 30s background room persistence snapshot`() {
    val autoSave = com.example.data.local.AutoSaveProjectStateEntity(
      workspaceId = com.example.autosave.ProjectAutoSaveController.WORKSPACE_VIDEO_TIMELINE,
      projectTitle = "Cyber-Reel (60 sec Pro)",
      workspaceType = "VIDEO",
      serializedPayloadJson = """{"title":"Cyber-Reel","clips":4}""",
      lastSavedTimestamp = 1730000000L,
      autoSaveCount = 3
    )

    assertEquals("VIDEO_TIMELINE", autoSave.workspaceId)
    assertEquals("VIDEO", autoSave.workspaceType)
    assertEquals(3, autoSave.autoSaveCount)
    assertTrue(autoSave.serializedPayloadJson.contains("Cyber-Reel"))
  }

  @Test
  fun `resource consumption analyzer builds 30-day vico chart dataset with token usage and export frequency insights`() {
    val now = 1_730_000_000_000L
    val sampleCreations = listOf(
      com.example.data.local.Creation(
        id = 1L,
        title = "Exported Mech STL",
        type = "MODEL_3D",
        prompt = "Mech",
        timestamp = now - 3_600_000L,
        parameters = "Exported via Media3 Pipeline"
      ),
      com.example.data.local.Creation(
        id = 2L,
        title = "Exported Cyber Video",
        type = "VIDEO",
        prompt = "Reel",
        timestamp = now - 7_200_000L,
        parameters = "Exported via Media3 Pipeline"
      )
    )

    val summary = com.example.ui.components.ResourceConsumptionAnalyzer.build30DaySummary(
      creations = sampleCreations,
      referenceTimestampMs = now
    )

    assertEquals(30, summary.points.size)
    assertTrue(summary.totalTokens30Days > 0)
    assertTrue(summary.averageDailyTokens > 0)
    assertTrue(summary.totalExports30Days >= 2)
    assertTrue(summary.workflowInsightMessage.isNotBlank())

    val todayPoint = summary.points.last()
    assertEquals(30, todayPoint.dayIndex)
    assertTrue(todayPoint.projectExportsCount >= 2)
  }

  @Test
  fun `bitmap pool manager acquires and releases bitmaps correctly`() {
    val bmp = com.example.media.BitmapPoolManager.acquire(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
    assertTrue(bmp.width == 100)
    assertTrue(bmp.height == 100)
    com.example.media.BitmapPoolManager.release(bmp)
  }

  @Test
  fun `onboarding content provides structured coachmark tour steps`() {
    val steps = com.example.onboarding.OnboardingContent.steps
    assertTrue(steps.isNotEmpty())
    assertEquals("Welcome to AiForge Studio", steps.first().title)
  }

  @Test
  fun `front line free tier bot waterfall routes to free bots first then fails over to fireworks ai and restores on renewal`() {
    val context = org.robolectric.RuntimeEnvironment.getApplication()
    val service = com.example.ai.AiProviderConfigurationService.getInstance(context)

    // 1. Renew all front-line free-tier bots (Gemini Free via Firebase AI Logic, Grok FastAPI)
    val initialDecision = service.renewAllFrontLineFreeBotsNow()
    assertEquals("FRONT_LINE_FREE_TIER", initialDecision.routedTier)
    assertFalse(initialDecision.isFireworksFailoverEngaged)
    assertFalse(initialDecision.keysExposedToClientOrGit)
    assertTrue(initialDecision.remainingFrontLineQuotaTotal > 0)

    // 2. When all front-line free bots finish their usage (0 remaining), Fireworks AI kicks in automatically
    val failoverDecision = service.exhaustFrontLineBotsForFailoverTest()
    assertEquals("FIREWORKS_AI_FAILOVER", failoverDecision.routedTier)
    assertEquals(com.example.ai.AiProviderId.FIREWORKS, failoverDecision.providerId)
    assertTrue(failoverDecision.isFireworksFailoverEngaged)
    assertEquals(0, failoverDecision.remainingFrontLineQuotaTotal)
    assertFalse(failoverDecision.keysExposedToClientOrGit)

    // 3. When front-line bots renew their usage window, routing returns to Front-Line Free-Tier Bots
    val restoredDecision = service.renewAllFrontLineFreeBotsNow()
    assertEquals("FRONT_LINE_FREE_TIER", restoredDecision.routedTier)
    assertFalse(restoredDecision.isFireworksFailoverEngaged)
    assertTrue(restoredDecision.remainingFrontLineQuotaTotal > 0)

    // 4. Verify Host Vault secret masking never exposes raw API keys
    val masked = service.maskSecretForHostVault("fw_secret_live_key_987654321")
    assertFalse(masked.contains("9876543"))
    assertTrue(masked.contains("HOST VAULT LOCKED"))
  }

  @Test
  fun `video extension pricing charges progressively extra credits for 5s 15s 30s and longer cumulative durations`() {
    val context = org.robolectric.RuntimeEnvironment.getApplication()

    val quote5sAt15s = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.VIDEO_EXTEND_CLIP,
      durationSeconds = 5,
      currentTotalDurationSeconds = 15,
      repeatCount = 1
    )
    val quote15sAt15s = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.VIDEO_EXTEND_CLIP,
      durationSeconds = 15,
      currentTotalDurationSeconds = 15,
      repeatCount = 1
    )
    val quote30sAt15s = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.VIDEO_EXTEND_CLIP,
      durationSeconds = 30,
      currentTotalDurationSeconds = 15,
      repeatCount = 1
    )
    val quote30sAt90sRepeated = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.VIDEO_EXTEND_CLIP,
      durationSeconds = 30,
      currentTotalDurationSeconds = 90,
      repeatCount = 2
    )

    assertTrue(quote15sAt15s.durationExtraCredits > quote5sAt15s.durationExtraCredits)
    assertTrue(quote30sAt15s.durationExtraCredits > quote15sAt15s.durationExtraCredits)
    assertTrue(quote30sAt90sRepeated.progressiveLengthSurcharge > quote30sAt15s.progressiveLengthSurcharge)
    assertEquals(60, quote30sAt90sRepeated.durationSeconds)
  }

  @Test
  fun `all 11 integrated capabilities and customer credit charges match subscription tiers and token packages`() {
    val context = org.robolectric.RuntimeEnvironment.getApplication()
    val allowanceManager = com.example.data.AllowanceManager(context)
    allowanceManager.wipeAllAllowanceData()

    // Verify all 11 Token Packages ($2.99 / 50 tokens up to $500.00 / 20,000 tokens)
    assertEquals(11, com.example.data.TokenPackage.entries.size)
    assertEquals(50, com.example.data.TokenPackage.SPARKS_50.tokens)
    assertEquals(20000, com.example.data.TokenPackage.SPARKS_20000.tokens)

    // Verify quotes across integrated capabilities (Music, Game, Maps, Three.js, Voice, Image Edit, Search, Animate Image-to-Video)
    val musicQuote = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.STUDIO_MUSIC_FLOW,
      durationSeconds = 30
    )
    val gameQuote = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.CREATE_AI_GAME
    )
    val mapsQuote = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.GOOGLE_MAPS_WORLD_SYNC
    )
    val threeJsQuote = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.THREE_JS_SCENE
    )
    val animateImgVideoQuote = com.example.billing.TokenPricingEngine.calculateQuote(
      context = context,
      actionType = com.example.billing.DigitalGoodActionType.ANIMATE_IMAGE_TO_VIDEO,
      durationSeconds = 15
    )

    assertTrue(musicQuote.finalCreditCost > 0)
    assertTrue(gameQuote.finalCreditCost >= 12)
    assertTrue(mapsQuote.finalCreditCost >= 4)
    assertTrue(threeJsQuote.finalCreditCost >= 8)
    assertTrue(animateImgVideoQuote.finalCreditCost >= 20)

    // Record customer usage charges and verify per-capability counters and lifetime credit charges
    allowanceManager.recordActionCharge(com.example.billing.DigitalGoodActionType.CREATE_AI_GAME.name, gameQuote.finalCreditCost)
    allowanceManager.recordActionCharge(com.example.billing.DigitalGoodActionType.GOOGLE_MAPS_WORLD_SYNC.name, mapsQuote.finalCreditCost)

    assertEquals(1, allowanceManager.getCapabilityUsageCount(com.example.billing.DigitalGoodActionType.CREATE_AI_GAME.name))
    assertEquals(1, allowanceManager.getCapabilityUsageCount(com.example.billing.DigitalGoodActionType.GOOGLE_MAPS_WORLD_SYNC.name))
    assertEquals(gameQuote.finalCreditCost + mapsQuote.finalCreditCost, allowanceManager.getTotalCreditsCharged())
  }

  @Test
  fun `matrix lightning glass theme tokens use deep obsidian emerald rain cyan lightning and crimson accents`() {
    assertEquals(androidx.compose.ui.graphics.Color(0xFF020705), com.example.ui.theme.BgPrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF020705), com.example.ui.theme.CyberBackground)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF00FF66), com.example.ui.theme.EmeraldAccent)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF00FF66), com.example.ui.theme.MatrixGreen)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF3EF0FF), com.example.ui.theme.CyanPrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF3EF0FF), com.example.ui.theme.ElectricBlue)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF3EF0FF), com.example.ui.theme.ElectricCyan)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFFF4D6D), com.example.ui.theme.ErrorCrimson)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFFF4D6D), com.example.ui.theme.Crimson)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF9C7DFF), com.example.ui.theme.VioletAccent)
    assertTrue(com.example.ui.theme.SurfaceGlass.alpha < 0.30f)
    assertEquals(androidx.compose.ui.graphics.Color(0x881AF288), com.example.ui.theme.OutlineSubtle)
  }

  @Test
  fun `ready made catalog provides music stl and templates with token purchase unlock and real file export`() {
    val context = org.robolectric.RuntimeEnvironment.getApplication()
    val allowance = com.example.data.AllowanceManager(context)
    allowance.wipeAllAllowanceData()
    allowance.bindAccountSession(email = "vault_buyer@aiforge.dev", isLoggedIn = true, isAdmin = false)
    allowance.purchaseTokenPackage(com.example.data.TokenPackage.SPARKS_50)

    val store = com.example.marketplace.ReadyMadeAssetStore.getInstance(context)
    store.clearAllUnlockedForTesting()

    val all = com.example.marketplace.ReadyMadeAssetCatalog.allAssets
    assertEquals(18, all.size)
    assertEquals(6, com.example.marketplace.ReadyMadeAssetCatalog.filterAssets(com.example.marketplace.ReadyMadeAssetCategory.MUSIC).size)
    assertEquals(6, com.example.marketplace.ReadyMadeAssetCatalog.filterAssets(com.example.marketplace.ReadyMadeAssetCategory.STL_3D).size)
    assertEquals(6, com.example.marketplace.ReadyMadeAssetCatalog.filterAssets(com.example.marketplace.ReadyMadeAssetCategory.TEMPLATE).size)

    val musicPack = com.example.marketplace.ReadyMadeAssetCatalog.findById("music_cyber_synthwave_stem")!!
    val stlPack = com.example.marketplace.ReadyMadeAssetCatalog.findById("stl_articulated_dragon_flex")!!
    val tplPack = com.example.marketplace.ReadyMadeAssetCatalog.findById("tpl_viral_product_reel_9_16")!!

    val balanceBefore = allowance.state.value.remainingAllowance
    val musicOutcome = store.purchaseAssetWithTokens(musicPack, allowance)
    assertTrue(musicOutcome is com.example.marketplace.AssetPurchaseOutcome.Unlocked)
    assertEquals(balanceBefore - musicPack.tokenPrice, allowance.state.value.remainingAllowance)
    assertTrue(store.isUnlocked(musicPack.id))

    val stlOutcome = store.purchaseAssetWithTokens(stlPack, allowance)
    assertTrue(stlOutcome is com.example.marketplace.AssetPurchaseOutcome.Unlocked)

    val tplOutcome = store.purchaseAssetWithTokens(tplPack, allowance)
    assertTrue(tplOutcome is com.example.marketplace.AssetPurchaseOutcome.Unlocked)

    // Real file exports: RIFF WAVE audio, ASCII STL solids, and JSON template blueprint
    val wavFile = store.exportAssetToFile(musicPack)
    assertTrue(wavFile.exists() && wavFile.length() > 1000L)
    val wavHeader = wavFile.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII)
    assertEquals("RIFF", wavHeader)

    val stlFile = store.exportAssetToFile(stlPack)
    val stlText = stlFile.readText()
    assertTrue(stlText.startsWith("solid "))
    assertTrue(stlText.contains("facet normal"))
    assertTrue(stlText.contains("endsolid"))

    val jsonFile = store.exportAssetToFile(tplPack)
    assertTrue(jsonFile.readText().contains(tplPack.starterPrompt))
  }

  @Test
  fun `tunnel health monitor classifies online green vs amber high latency and maintenance`() {
    val context = org.robolectric.RuntimeEnvironment.getApplication()
    val monitor = com.example.ai.TunnelHealthMonitor.getInstance(context)
    monitor.setMaintenanceMode(false)

    val healthyApi = com.example.ai.EndpointHealthProbe(
      id = "ai_studio_api",
      title = "AI Studio API / Firebase AI",
      endpointLabel = "https://aiforge-15b38-b15a5.web.app",
      level = com.example.ai.ConnectivityHealthLevel.ONLINE,
      latencyMs = 42L,
      statusDetail = "HTTP 200",
      lastCheckedAtMs = System.currentTimeMillis()
    )
    val healthyWs = com.example.ai.EndpointHealthProbe(
      id = "ws_tunnel",
      title = "FastAPI WebSocket Tunnel",
      endpointLabel = "wss://aiforge-15b38-b15a5.web.app/ws/tunnel",
      level = com.example.ai.ConnectivityHealthLevel.ONLINE,
      latencyMs = 58L,
      statusDetail = "WSS OPEN",
      lastCheckedAtMs = System.currentTimeMillis()
    )
    monitor.injectTelemetrySnapshotForTesting(healthyApi, healthyWs, isMaintenanceOverride = false)
    assertEquals(com.example.ai.ConnectivityHealthLevel.ONLINE, monitor.state.value.overallLevel)
    assertEquals("LIVE 50ms", monitor.state.value.badgeLabel)

    val slowWs = healthyWs.copy(
      level = com.example.ai.ConnectivityHealthLevel.HIGH_LATENCY,
      latencyMs = 940L,
      statusDetail = "High RTT"
    )
    monitor.injectTelemetrySnapshotForTesting(healthyApi, slowWs, isMaintenanceOverride = false)
    assertEquals(com.example.ai.ConnectivityHealthLevel.HIGH_LATENCY, monitor.state.value.overallLevel)
    assertTrue(monitor.state.value.badgeLabel.startsWith("SLOW "))

    monitor.setMaintenanceMode(true)
    assertEquals(com.example.ai.ConnectivityHealthLevel.MAINTENANCE, monitor.state.value.overallLevel)
    assertEquals("MAINT", monitor.state.value.badgeLabel)
    monitor.setMaintenanceMode(false)
  }

  @Test
  fun `customer and admin login support regular email and password auth with no default pin and shared reactive state`() {
    kotlinx.coroutines.runBlocking {
      val context = org.robolectric.RuntimeEnvironment.getApplication()
      // Reset auth, credential, and device vault prefs for a clean test run
      context.getSharedPreferences("aiforge_customer_auth_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
      context.getSharedPreferences("aiforge_admin_vault_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
      context.getSharedPreferences("aiforge_customer_credentials_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
      context.getSharedPreferences("aiforge_device_hardware_vault_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()

      val primaryAuth = com.example.auth.CustomerAuthManager(context)
      val secondaryObserver = com.example.auth.CustomerAuthManager(context)

      // 1. Legacy short default PIN 7777 is rejected
      val legacyPinRes = primaryAuth.loginPortalSessionAwait(
        emailInput = com.example.auth.CustomerAuthManager.ADMIN_EMAIL,
        passwordInput = "7777",
        isAdminPortal = true,
        isCreatingNewAccount = false
      )
      assertTrue(legacyPinRes.isFailure)
      assertFalse(primaryAuth.currentUser.value.isLoggedIn)

      // 2. Admin can register and sign in with regular Email & Password
      val okAdminRes = primaryAuth.loginPortalSessionAwait(
        emailInput = com.example.auth.CustomerAuthManager.ADMIN_EMAIL,
        passwordInput = "OwnerPass2026!",
        isAdminPortal = false,
        isCreatingNewAccount = true
      )
      assertTrue("Unexpected admin setup error: ${okAdminRes.exceptionOrNull()?.message}", okAdminRes.isSuccess)
      val adminSuccessUser = okAdminRes.getOrThrow()
      assertTrue(adminSuccessUser.isAdmin)
      assertTrue(secondaryObserver.currentUser.value.isAdmin)
      assertEquals(com.example.auth.CustomerAuthManager.ADMIN_EMAIL, secondaryObserver.currentUser.value.email)

      // Wrong password for admin is rejected, correct password signs back in
      val wrongAdminPw = primaryAuth.loginPortalSessionAwait(
        emailInput = com.example.auth.CustomerAuthManager.ADMIN_EMAIL,
        passwordInput = "WrongOwnerPass!",
        isAdminPortal = false,
        isCreatingNewAccount = false
      )
      assertTrue(wrongAdminPw.isFailure)

      val adminReLogin = primaryAuth.loginPortalSessionAwait(
        emailInput = com.example.auth.CustomerAuthManager.ADMIN_EMAIL,
        passwordInput = "OwnerPass2026!",
        isAdminPortal = false,
        isCreatingNewAccount = false
      )
      assertTrue(adminReLogin.isSuccess)
      assertTrue(adminReLogin.getOrThrow().isAdmin)

      // 3. Switching directly to a customer registration creates account & notifies secondary observers
      val custRes = primaryAuth.loginPortalSessionAwait(
        emailInput = "buyer_one@gmail.com",
        passwordInput = "SecretPass99!",
        isAdminPortal = false,
        isCreatingNewAccount = true
      )
      assertTrue("Unexpected customer signup error: ${custRes.exceptionOrNull()?.message}", custRes.isSuccess)
      val custUser = custRes.getOrThrow()
      assertFalse(custUser.isAdmin)
      assertEquals("buyer_one@gmail.com", secondaryObserver.currentUser.value.email)

      // 4. Returning sign-in rejects wrong password and succeeds after local reset
      val wrongPwRes = primaryAuth.loginPortalSessionAwait(
        emailInput = "buyer_one@gmail.com",
        passwordInput = "WrongPass123",
        isAdminPortal = false,
        isCreatingNewAccount = false
      )
      assertTrue(wrongPwRes.isFailure)

      val resetRes = primaryAuth.resetCustomerLocalPasswordAwait(
        emailInput = "buyer_one@gmail.com",
        newPasswordInput = "UpdatedPass88!"
      )
      assertTrue(resetRes.isSuccess)

      val reLoginRes = primaryAuth.loginPortalSessionAwait(
        emailInput = "buyer_one@gmail.com",
        passwordInput = "UpdatedPass88!",
        isAdminPortal = false,
        isCreatingNewAccount = false
      )
      assertEquals("buyer_one@gmail.com", reLoginRes.getOrNull()?.email)

      // 5. Device with 0 free gens used allows changing email, while >=1 free gen used locks multi-account farming
      context.getSharedPreferences("aiforge_device_hardware_vault_prefs", android.content.Context.MODE_PRIVATE)
        .edit().putInt("device_free_used_count", 2).commit()
      val secondFreeRes = primaryAuth.loginPortalSessionAwait(
        emailInput = "second_free_user@gmail.com",
        passwordInput = "AnotherPass66!",
        isAdminPortal = false,
        isCreatingNewAccount = true
      )
      assertTrue(secondFreeRes.isFailure)
      val secondFreeErr = secondFreeRes.exceptionOrNull()?.message
      assertNotNull(secondFreeErr)
      assertTrue(secondFreeErr!!.contains("Anti-Double-Account") || secondFreeErr.contains("Device Fingerprint"))

      // Clean up prefs for subsequent tests
      context.getSharedPreferences("aiforge_device_hardware_vault_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
      context.getSharedPreferences("aiforge_customer_auth_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }
  }

  @Test
  fun `max performance preset locks 4k 120fps electric storm and cache cleanup removes temp files`() = kotlinx.coroutines.runBlocking {
    val context = org.robolectric.RuntimeEnvironment.getApplication()

    com.example.ui.theme.CinematicModeState.setMaxVisualAndPerformancePreset()
    assertEquals(com.example.ui.theme.GraphicsRenderProfile.ULTRA_4K_120FPS, com.example.ui.theme.CinematicModeState.graphicsRenderProfile.value)
    assertTrue(com.example.ui.theme.CinematicModeState.isMaxAnimationsEnabled.value)
    assertTrue(com.example.ui.theme.CinematicModeState.animationSpeedMultiplier.value >= 1.4f)
    assertTrue(com.example.ui.theme.CinematicModeState.edgeLightingIntensity.value >= 1.4f)

    // Create a stale temp file inside cacheDir and verify clearAllCachesAndCookies deletes it
    val tmpFile = java.io.File(context.cacheDir, "stale_render_frame.tmp")
    tmpFile.writeText("temp")
    assertTrue(tmpFile.exists())

    val result = com.example.media.AppCacheCleanupManager.clearAllCachesAndCookies(context)
    assertFalse(tmpFile.exists())
    assertTrue(result.filesRemoved >= 1)
    assertTrue(result.summary.contains("WebView cookies"))
  }
}




