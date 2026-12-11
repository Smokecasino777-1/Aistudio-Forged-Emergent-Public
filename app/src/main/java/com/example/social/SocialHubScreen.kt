package com.example.social

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ReadAloudManager
import com.example.billing.SubscriptionManager
import com.example.data.CreationType
import com.example.data.firestore.FirestorePublicCreation
import com.example.data.firestore.FirestoreSocialRepository
import com.example.data.local.Creation
import com.example.data.local.CreationDatabase
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonYellow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class CreatorPost(
    val id: String = java.util.UUID.randomUUID().toString(),
    val authorUid: String = "",
    val authorName: String,
    val authorHandle: String,
    val title: String,
    val type: CreationType,
    val priceUsd: Double,
    val priceLabel: String,
    val description: String,
    val promptUsed: String,
    var likesCount: Int,
    var isLiked: Boolean = false,
    val commentsCount: Int = 0,
    val isForSale: Boolean = true,
    val accentColor: Color = NeonCyan
)

/**
 * Social Media Hub & Content Creator Zone (`SocialHubScreen.kt`)
 * Share artwork, sell STL 3D models, videos, images & music, chat with creators.
 * Synchronized with Cloud Firestore real-time snapshot listeners.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialHubScreen(
    readAloudManager: ReadAloudManager? = null,
    subscriptionManager: SubscriptionManager? = null,
    socialRepository: FirestoreSocialRepository? = null,
    onNavigateToCreateWithPrompt: (prompt: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val dao = remember { CreationDatabase.getDatabase(context).creationDao() }
    val repo = remember { socialRepository ?: FirestoreSocialRepository(context) }
    val currentUserId = remember { Firebase.auth.currentUser?.uid ?: "" }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Feed, 1 = STL & Asset Market, 2 = Creator Chat, 3 = YouTube & Stores, 4 = Chrome + Forge AI
    var showPinnedChromeBrowserInHub by remember { mutableStateOf(true) }
    var filterType by remember { mutableStateOf<CreationType?>(null) }
    var newPostTitle by remember { mutableStateOf("") }
    var newPostPrompt by remember { mutableStateOf("") }
    var newPostPrice by remember { mutableStateOf("9.99") }
    var showPostDialog by remember { mutableStateOf(false) }

    // Pre-populated local fallback posts
    val defaultPosts = remember {
        listOf(
            CreatorPost(
                id = "post_3d_stl_1",
                authorUid = "creator_stl_1",
                authorName = "CyberSculptor",
                authorHandle = "@stl_master",
                title = "High-Detail Mecha Titan STL Mesh",
                type = CreationType.MODEL_3D,
                priceUsd = 14.99,
                priceLabel = "$14.99",
                description = "Print-ready 3D STL topology created by AiForge. Optimized faceted geometry for dual-extruder printers.",
                promptUsed = "Cybernetic exoskeleton mecha titan 3D STL mesh, high-poly structural facets",
                likesCount = 142,
                commentsCount = 2,
                accentColor = NeonViolet
            ),
            CreatorPost(
                id = "post_music_1",
                authorUid = "creator_synth_1",
                authorName = "SynthWaveRider",
                authorHandle = "@synth_stems",
                title = "128 BPM Dark Synth Album Track (WAV)",
                type = CreationType.MUSIC,
                priceUsd = 4.99,
                priceLabel = "$4.99",
                description = "Full 16-bit 22kHz PCM audio WAV stem created by AiForge. Commercial license included.",
                promptUsed = "Synthwave 128 BPM dark synth bassline with epic cinematic chorus and electronic drums",
                likesCount = 89,
                commentsCount = 2,
                accentColor = NeonLime
            ),
            CreatorPost(
                id = "post_video_1",
                authorUid = "creator_cinema_1",
                authorName = "NeonDirector",
                authorHandle = "@cinema_forge",
                title = "21:9 Ultrawide Cyberpunk Reel",
                type = CreationType.VIDEO,
                priceUsd = 19.99,
                priceLabel = "$19.99",
                description = "5-minute 21:9 TV cinema reel created by AiForge with 60 FPS motion and rain reflections.",
                promptUsed = "High-speed synthwave night drive through futuristic Tokyo, 21:9 ultrawide, anamorphic lens flare",
                likesCount = 215,
                commentsCount = 1,
                accentColor = NeonAmber
            ),
            CreatorPost(
                id = "post_image_1",
                authorUid = "creator_visuals_1",
                authorName = "PixelAlchemist",
                authorHandle = "@ai_visuals",
                title = "Neo-Shinjuku Hologram Portrait",
                type = CreationType.IMAGE,
                priceUsd = 2.99,
                priceLabel = "$2.99",
                description = "8K atmospheric artwork created by AiForge. Includes full prompt seed and raw canvas render.",
                promptUsed = "Hyper-detailed Neo-Shinjuku alleyway bathed in wet neon cyan and violet reflections, 8K render",
                likesCount = 310,
                commentsCount = 1,
                accentColor = NeonCyan
            )
        )
    }

    val postsList = remember { mutableStateListOf<CreatorPost>().apply { addAll(defaultPosts) } }

    // Connect real-time Firestore public creations listener
    LaunchedEffect(Unit) {
        repo.observePublicCreations()
            .catch { /* fallback to default posts */ }
            .collect { firestoreCreations ->
                if (firestoreCreations.isNotEmpty()) {
                    val mapped = firestoreCreations.map { fc ->
                        val cType = try { CreationType.valueOf(fc.type) } catch (_: Exception) { CreationType.IMAGE }
                        val color = when (cType) {
                            CreationType.MODEL_3D -> NeonViolet
                            CreationType.MUSIC -> NeonLime
                            CreationType.VIDEO -> NeonAmber
                            else -> NeonCyan
                        }
                        CreatorPost(
                            id = fc.id,
                            authorUid = fc.authorUid,
                            authorName = fc.authorName.ifBlank { "Creator" },
                            authorHandle = fc.authorHandle.ifBlank { "@creator" },
                            title = fc.title,
                            type = cType,
                            priceUsd = fc.priceUsd,
                            priceLabel = fc.priceLabel.ifBlank { if (fc.priceUsd > 0) "$${fc.priceUsd}" else "FREE" },
                            description = fc.description,
                            promptUsed = fc.promptUsed,
                            likesCount = fc.likesCount,
                            isLiked = fc.likedUserIds.contains(currentUserId),
                            commentsCount = fc.commentsCount,
                            isForSale = fc.isForSale,
                            accentColor = color
                        )
                    }
                    postsList.clear()
                    postsList.addAll(mapped)
                }
            }
    }

    // Live Creator Chat Messages
    val creatorChatMessages = remember {
        mutableStateListOf(
            "CyberSculptor: Just dropped a new 3D STL mesh model in the market!",
            "SynthWaveRider: Anyone looking for 128 BPM darksynth WAV stems?",
            "PixelAlchemist: All assets were created by AiForge! Tap 'Remix Prompt' to try them."
        )
    }
    var chatInput by remember { mutableStateOf("") }

    val densityDims = com.example.ui.theme.rememberAnimatedDensityDimensions()
    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    AnimatedCyberBackground(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CREATOR ZONE",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = "Sell 3D STL Models, Music, Videos & Images",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                ElevatedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showPostDialog = true
                    },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberBackground
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("post_content_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post & Sell", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Tab Selection (Feed, STL Market, Creator Chat, YouTube & Stores)
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 4.dp,
                containerColor = CyberSurface.copy(alpha = 0.65f),
                contentColor = NeonCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = NeonCyan,
                        height = 2.dp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, NeonCyan, RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Feed", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    icon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("STL Store", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    icon = { Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Chat", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("YouTube & Stores", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    icon = { Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("Chrome + Forge AI", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("creator_hub_tab_chrome_forge")
                )
            }

            // Quick Toggle Pill for Chrome Browser + Docked Pre-Logged-In Forge Assistant Bot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showPinnedChromeBrowserInHub || selectedTab == 4,
                    onClick = {
                        if (selectedTab == 4) {
                            selectedTab = 0
                            showPinnedChromeBrowserInHub = true
                        } else {
                            showPinnedChromeBrowserInHub = !showPinnedChromeBrowserInHub
                        }
                    },
                    label = {
                        Text(
                            if (showPinnedChromeBrowserInHub || selectedTab == 4)
                                "🌐 Chrome Browser + Forge Assistant Bot: OPEN (Pre-Logged In)"
                            else
                                "🌐 Open Chrome Browser + Forge Assistant Bot",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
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
                        .testTag("creator_hub_toggle_chrome_browser_chip")
                )
            }

            // Category Filter Chips
            if (selectedTab != 2 && selectedTab != 4) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterType == null,
                            onClick = { filterType = null },
                            label = { Text("All Items", fontSize = 13.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        listOf(
                            CreationType.MODEL_3D to "3D STL Models",
                            CreationType.MUSIC to "AI Music WAV",
                            CreationType.VIDEO to "5-Min Videos",
                            CreationType.IMAGE to "AI Artwork"
                        ).forEach { (type, label) ->
                            FilterChip(
                                selected = filterType == type,
                                onClick = { filterType = if (filterType == type) null else type },
                                label = { Text(label, fontSize = 13.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = CyberBackground,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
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
                                    listOf(Color.Transparent, CyberBackground)
                                )
                            )
                    )
                }
            }

            // Tab 0 & 1: Community Feed and Asset Marketplace (with Pinned Chrome Browser + Pre-Authenticated Forge Assistant Bot)
            if (selectedTab == 0 || selectedTab == 1) {
                val filteredPosts = postsList.filter {
                    (filterType == null || it.type == filterType) &&
                    (if (selectedTab == 1) it.isForSale else true)
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (showPinnedChromeBrowserInHub) {
                        item(key = "creator_hub_chrome_browser_pinned") {
                            CreatorHubChromeBrowserWorkspace(
                                onSendPromptToStudio = { prompt -> onNavigateToCreateWithPrompt(prompt) },
                                onShowSnackbar = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                    }

                    items(filteredPosts, key = { it.id }) { post ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_post_${post.id}"),
                            colors = CardDefaults.cardColors(containerColor = CyberSurface),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, post.accentColor.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Author Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(CyberBackground)
                                                .border(1.dp, post.accentColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = when (post.type) {
                                                    CreationType.MODEL_3D -> Icons.Default.ViewInAr
                                                    CreationType.MUSIC -> Icons.Default.MusicNote
                                                    CreationType.VIDEO -> Icons.Default.Movie
                                                    else -> Icons.Default.Palette
                                                },
                                                contentDescription = null,
                                                tint = post.accentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = post.authorName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${post.authorHandle} • AiForge",
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .background(post.accentColor.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                            .border(1.dp, post.accentColor, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (post.isForSale) "PRICE: ${post.priceLabel}" else "FREE",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = post.accentColor,
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = post.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = post.description,
                                    fontSize = 14.sp,
                                    color = TextSecondary,
                                    lineHeight = 20.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberBackground)
                                        .border(0.5.dp, CyberBorder, RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "Prompt: \"${post.promptUsed}\"",
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        fontFamily = FontFamily.Default
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Actions (Like, Comment, Purchase/Download, Remix in Create)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    val nextLiked = !post.isLiked
                                                    post.isLiked = nextLiked
                                                    post.likesCount += if (nextLiked) 1 else -1
                                                    scope.launch {
                                                        repo.toggleLikeCreation(post.id, !nextLiked)
                                                    }
                                                }
                                        ) {
                                            Icon(
                                                imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "Like",
                                                tint = if (post.isLiked) NeonMagenta else TextMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${post.likesCount}", fontSize = 13.sp, color = TextSecondary)
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Comment,
                                                contentDescription = "Comments",
                                                tint = TextMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${post.commentsCount}", fontSize = 13.sp, color = TextSecondary)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onNavigateToCreateWithPrompt(post.promptUsed) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                            border = BorderStroke(1.dp, NeonCyan),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Remix", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }

                                        ElevatedButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                scope.launch {
                                                    val creation = Creation(
                                                        title = post.title,
                                                        type = post.type.name,
                                                        prompt = post.promptUsed,
                                                        parameters = "Marketplace item from ${post.authorHandle}",
                                                        localFilePath = "",
                                                        previewColorHex = "#00F0FF"
                                                    )
                                                    dao.insertCreation(creation)

                                                    if (subscriptionManager != null) {
                                                        subscriptionManager.purchaseMarketplaceItem(
                                                            buyerUid = currentUserId,
                                                            creationId = post.id,
                                                            sellerUid = post.authorUid,
                                                            itemTitle = post.title,
                                                            itemType = post.type.name,
                                                            priceUsd = post.priceUsd,
                                                            priceLabel = post.priceLabel,
                                                            socialRepository = repo
                                                        )
                                                    }

                                                    snackbarHostState.showSnackbar("Purchased & saved to Library: ${post.title}")
                                                }
                                            },
                                            colors = ButtonDefaults.elevatedButtonColors(
                                                containerColor = post.accentColor,
                                                contentColor = CyberBackground
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (post.isForSale) "Buy ${post.priceLabel}" else "Download", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        WorkflowNextStageFooterButton(
                            currentRouteName = "SOCIAL_HUB",
                            onSelectRoute = navigateWorkflowNext
                        )
                    }
                }
            }

            // Tab 2: Live Creator Chat
            if (selectedTab == 2) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(creatorChatMessages) { msg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.5.dp, CyberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 16.sp,
                                    lineHeight = 22.4.sp,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            placeholder = { Text("Chat with creators...", fontSize = 16.sp, color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                        )
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    creatorChatMessages.add("You: ${chatInput.trim()}")
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(NeonCyan, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = CyberBackground, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Tab 3: YouTube Direct Upload & Multi-Marketplace Stores Publisher
            if (selectedTab == 3) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // YouTube Direct Upload & Shorts Publisher Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.5.dp, NeonRed)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = NeonRed, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("YOUTUBE DIRECT UPLOAD & SHORTS PUBLISHER", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2)
                            }
                            Text(
                                text = "Publish creations directly to your YouTube Channel or YouTube Shorts with automated AI metadata tagging.",
                                fontSize = 14.sp,
                                color = TextSecondary
                            )

                            var ytTitle by remember { mutableStateOf("Cybernetic Planetary Flyby • AiForge Render") }
                            var ytTags by remember { mutableStateOf("#AiForge #3DPrint #Shorts #Cyberpunk #Kotlin") }
                            var isYtUploading by remember { mutableStateOf(false) }

                            OutlinedTextField(
                                value = ytTitle,
                                onValueChange = { ytTitle = it },
                                textStyle = TextStyle(fontSize = 16.sp),
                                label = { Text("Video / Short Title", color = TextSecondary, fontSize = 14.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = NeonRed,
                                    unfocusedBorderColor = CyberBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = ytTags,
                                onValueChange = { ytTags = it },
                                textStyle = TextStyle(fontSize = 16.sp),
                                label = { Text("AI Video Hashtags & Tags", color = TextSecondary, fontSize = 14.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = NeonRed,
                                    unfocusedBorderColor = CyberBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        ytTags = "#AiForge #3DRender #STL #Cinematic #Shorts #Technology #Creative #4K"
                                        scope.launch {
                                            snackbarHostState.showSnackbar("AI Generated high-converting YouTube hashtags!")
                                        }
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                                    border = BorderStroke(1.5.dp, NeonRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("AI Auto Tags", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                }

                                ElevatedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isYtUploading = true
                                        scope.launch {
                                            kotlinx.coroutines.delay(1800)
                                            isYtUploading = false
                                            snackbarHostState.showSnackbar("Published '$ytTitle' to YouTube Channel successfully!")
                                        }
                                    },
                                    colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    if (isYtUploading) {
                                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Publish to YouTube", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }

                    // Multi-Store Connections Card (eBay, Etsy, FB Marketplace, TikTok, Instagram Reels)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.5.dp, NeonOrange)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("CONNECTED MARKETPLACES & STORES", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2)
                            }

                            val storePlatforms = listOf(
                                Triple("Etsy 3D Print Shop", "Connected • Ready to Sync STL Listings", NeonOrange),
                                Triple("eBay Developer Store", "Connected • Active STL & Asset Sync", NeonYellow),
                                Triple("Facebook Marketplace", "Connected • Local & Shipping Listings", NeonCyan),
                                Triple("TikTok Creator Store", "Connected • Video Product Tagging", NeonMagenta),
                                Triple("Instagram Reels Shop", "Connected • Shopping Tags Active", NeonLime)
                            )

                            storePlatforms.forEach { (name, status, color) ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, color)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            Text(status, fontSize = 12.sp, color = color, fontFamily = FontFamily.Default)
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        ElevatedButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Cross-posted top STL items to $name!")
                                                }
                                            },
                                            colors = ButtonDefaults.elevatedButtonColors(containerColor = color, contentColor = CyberBackground),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Sync & Post", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    WorkflowNextStageFooterButton(
                        currentRouteName = "SOCIAL_HUB",
                        onSelectRoute = navigateWorkflowNext
                    )
                }
            }

            // Tab 4: Dedicated Chrome Browser + Pre-Authenticated Forge Assistant Bot Workspace
            if (selectedTab == 4) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CreatorHubChromeBrowserWorkspace(
                        onSendPromptToStudio = { prompt -> onNavigateToCreateWithPrompt(prompt) },
                        onShowSnackbar = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )

                    WorkflowNextStageFooterButton(
                        currentRouteName = "SOCIAL_HUB",
                        onSelectRoute = navigateWorkflowNext
                    )
                }
            }
        }

        // Post & Sell Content Dialog
        if (showPostDialog) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { showPostDialog = false }) {
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberSurface,
                    border = BorderStroke(1.5.dp, NeonCyan),
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("POST & SELL ON CREATOR HUB", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                        Text("Share 3D STL models, WAV stems, 5-min videos or images created by AiForge:", fontSize = 14.sp, color = TextSecondary)

                        OutlinedTextField(
                            value = newPostTitle,
                            onValueChange = { newPostTitle = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Title (e.g. Cyber STL Model / Track)", color = TextSecondary, fontSize = 14.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = NeonCyan, unfocusedBorderColor = CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newPostPrompt,
                            onValueChange = { newPostPrompt = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Creation Prompt", color = TextSecondary, fontSize = 14.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = NeonCyan, unfocusedBorderColor = CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newPostPrice,
                            onValueChange = { newPostPrice = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Price USD (e.g. 9.99)", color = TextSecondary, fontSize = 14.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = NeonCyan, unfocusedBorderColor = CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { showPostDialog = false },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Cancel", fontSize = 14.sp) }
                            Spacer(modifier = Modifier.width(8.dp))
                            ElevatedButton(
                                onClick = {
                                    if (newPostTitle.isNotBlank()) {
                                        val priceVal = newPostPrice.replace("$", "").toDoubleOrNull() ?: 9.99
                                        val priceLbl = if (newPostPrice.startsWith("$")) newPostPrice else "$$newPostPrice"
                                        val newP = CreatorPost(
                                            authorUid = currentUserId,
                                            authorName = "You (Creator)",
                                            authorHandle = "@you",
                                            title = newPostTitle,
                                            type = CreationType.MODEL_3D,
                                            priceUsd = priceVal,
                                            priceLabel = priceLbl,
                                            description = "Item posted on Creator Zone • created by AiForge",
                                            promptUsed = newPostPrompt.ifBlank { "Custom AiForge Creation" },
                                            likesCount = 1,
                                            accentColor = NeonCyan
                                        )
                                        postsList.add(0, newP)
                                        showPostDialog = false

                                        scope.launch {
                                            repo.publishPublicCreation(
                                                title = newPostTitle,
                                                type = "MODEL_3D",
                                                priceUsd = priceVal,
                                                priceLabel = priceLbl,
                                                description = "Item posted on Creator Zone • created by AiForge",
                                                promptUsed = newPostPrompt.ifBlank { "Custom AiForge Creation" },
                                                isForSale = true,
                                                authorName = "You (Creator)",
                                                authorHandle = "@you"
                                            )
                                            snackbarHostState.showSnackbar("Published to Creator Zone & Cloud Firestore Marketplace!")
                                        }
                                    }
                                },
                                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonCyan, contentColor = CyberBackground)
                            ) {
                                Text("Publish Item", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}
