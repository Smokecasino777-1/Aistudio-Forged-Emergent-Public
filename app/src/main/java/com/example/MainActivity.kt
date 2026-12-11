package com.example

import android.content.Context
import android.os.Bundle
import com.example.analytics.AnalyticsTracker
import androidx.compose.runtime.CompositionLocalProvider
import com.example.diagnostics.FirebaseDiagnosticsUtility
import com.example.ui.theme.DensityStateController
import com.example.ui.theme.LocalDensityState
import com.example.ui.theme.UiDensityMode
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import com.example.social.SocialHubScreen
import com.example.creator.CreatorZoneDashboardScreen
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.about.AboutScreen
import com.example.about.LegalAgreementManager
import com.example.about.LegalDisclaimer
import com.example.about.PrivacyPolicyScreen
import com.example.about.TermsOfServiceScreen
import com.example.admin.AdminDashboardScreen
import com.example.ai.configureAppCheck
import com.example.ai.AiEnginePowerHubSheet
import com.example.assistant.AssistantMode
import com.example.assistant.AssistantScreen
import com.example.audio.rememberReadAloudManager
import com.example.auth.CustomerAuthManager
import com.example.auth.CustomerLoginSheet
import com.example.auth.CustomerUser
import com.example.billing.SubscriptionManager
import com.example.billing.PurchaseHistoryScreen
import com.example.camera.CameraScreen
import com.example.create.CreateScreen
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.UsageManager
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.data.sync.CloudSyncState
import com.example.editor.VideoEditorScreen
import com.example.library.LibraryScreen
import com.example.limits.LimitsControlSheet
import com.example.profile.ProfileScreen
import com.example.ui.components.AiForgeBottomNavigation
import com.example.ui.components.AiForgeNavigationRail
import com.example.ui.components.AiForgeSideDrawerContent
import com.example.ui.components.AiForgeTopBar
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AppDebuggerSheet
import com.example.ui.components.CompactWorkflowProgressBar
import com.example.ui.components.ErrorBoundary
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.theme.AiForgeTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.autosave.ProjectAutoSaveController
import com.example.media.Media3ExportProgressBanner
import com.example.media.Media3ExportProgressController
import com.example.viewer3d.Viewer3DScreen
import com.example.voice.VoiceCommandAction
import com.example.voice.VoiceCommandBottomSheet
import com.example.studio.AiStudioScreen
import com.example.chat.ChatScreen
import com.example.sell.SellScreen
import com.example.browser.BrowserScreen
import java.util.Locale
import kotlinx.coroutines.launch

import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import com.example.auth.AuthGateScreen
import com.example.billing.BillingScreen
import com.example.home.HomeScreen
import com.example.settings.SettingsScreen

enum class AppNavDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    CREATE("Create", Icons.Default.AutoAwesome),
    AI_STUDIO("Studio", Icons.Default.Movie),
    SELL("Sell", Icons.Default.Storefront),
    BROWSER("Browser", Icons.Default.OpenInBrowser),
    CHAT("Chat AI", Icons.Default.Forum),
    CAMERA("Camera", Icons.Default.CameraAlt),
    VIEWER_3D("3D Print", Icons.Default.ViewInAr),
    EDITOR("Editor", Icons.Default.Movie),
    ASSISTANT("Assistant", Icons.Default.Forum),
    LIBRARY("Library", Icons.Default.FolderSpecial),
    SOCIAL_HUB("Creator Zone", Icons.Default.Groups),
    CREATOR_ZONE("Creator Dashboard", Icons.Default.Analytics),
    PROFILE("Profile", Icons.Default.AccountCircle),
    BILLING("Billing", Icons.Default.AccountBalanceWallet),
    SETTINGS("Settings", Icons.Default.Settings),
    PURCHASE_HISTORY("Purchase History", Icons.Default.Analytics),
    ABOUT("About", Icons.Default.Info),
    PRIVACY_POLICY("Privacy Policy", Icons.Default.VerifiedUser),
    TERMS_OF_SERVICE("Terms of Service", Icons.Default.Gavel),
    ADMIN_DASHBOARD("Admin Console", Icons.Default.AdminPanelSettings),
    UPGRADE_SUBSCRIPTION("Upgrade Hub", Icons.Default.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            configureAppCheck(this, intent)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "App Check initialization failed: ${e.message}", e)
        }
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("aiforge_theme_prefs", Context.MODE_PRIVATE) }
            var currentThemeMode by remember {
                val saved = prefs.getString("theme_mode", AppThemeMode.CYBER_DARK.name) ?: AppThemeMode.CYBER_DARK.name
                val initial = runCatching { AppThemeMode.valueOf(saved) }.getOrDefault(AppThemeMode.CYBER_DARK)
                mutableStateOf(initial)
            }

            ErrorBoundary {
                AiForgeTheme(themeMode = currentThemeMode) {
                    AiForgeApp(
                        currentThemeMode = currentThemeMode,
                        onThemeModeChange = { newMode ->
                            currentThemeMode = newMode
                            prefs.edit().putString("theme_mode", newMode.name).apply()
                        },
                        launchIntent = intent
                    )
                }
            }
        }
    }
}

@Composable
fun AiForgeApp(
    currentThemeMode: AppThemeMode = AppThemeMode.CYBER_DARK,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    launchIntent: android.content.Intent? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val allowanceManager = remember { AllowanceManager(context) }
    val allowanceState by allowanceManager.state.collectAsState()
    val readAloudManager = rememberReadAloudManager()

    val googleBillingManager = remember { com.example.billing.GoogleBillingManager(context, allowanceManager) }
    val revenueCatBillingManager = remember { com.example.billing.RevenueCatBillingManager(context, allowanceManager) }
    val subscriptionManager: SubscriptionManager = viewModel(
        factory = SubscriptionManager.provideFactory(
            context = context,
            allowanceManager = allowanceManager,
            googleBillingManager = googleBillingManager,
            revenueCatBillingManager = revenueCatBillingManager
        )
    )

    val customerAuthManager = remember { CustomerAuthManager(context) }
    val customerUser by customerAuthManager.currentUser.collectAsState()
    LaunchedEffect(customerUser.isLoggedIn, customerUser.id) {
        val activeFirebaseUid = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        }.getOrNull()
        val resolvedUid = activeFirebaseUid ?: customerUser.id.takeIf { customerUser.isLoggedIn && it.isNotBlank() }
        subscriptionManager.syncRevenueCatUser(resolvedUid)
    }
    androidx.compose.runtime.DisposableEffect(subscriptionManager) {
        val firebaseAuth = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance() }.getOrNull()
        val authListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
            subscriptionManager.syncRevenueCatUser(auth.currentUser?.uid)
        }
        firebaseAuth?.addAuthStateListener(authListener)
        onDispose {
            firebaseAuth?.removeAuthStateListener(authListener)
        }
    }
    val legalState by LegalAgreementManager.state.collectAsState()

    val onboardingManager = remember { com.example.onboarding.OnboardingManager(context) }
    val hasSeenOnboarding by onboardingManager.hasSeenOnboarding.collectAsState(initial = true)
    var showOnboardingTour by remember(hasSeenOnboarding) { mutableStateOf(!hasSeenOnboarding) }
    val isRobolectricHarness = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    var isInitialSurfaceSynced by remember { mutableStateOf(isRobolectricHarness) }
    var isStartupFrameReady by remember { mutableStateOf(isRobolectricHarness) }

    val densityController = remember { DensityStateController(UiDensityMode.EXPANDED) }

    LaunchedEffect(Unit) {
        // Yield across initial choreographer frames so SurfaceSyncGroup finishes smoothly without lag
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        isInitialSurfaceSynced = true
        androidx.compose.runtime.withFrameNanos { }
        isStartupFrameReady = true
        com.example.ui.theme.CinematicModeState.setMaxVisualAndPerformancePreset()
        if (!isRobolectricHarness) {
            customerAuthManager.attemptAutoSignIn(context)
        }
        ProjectAutoSaveController.startAutoSaveService(context)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { LegalAgreementManager.initialize(context) }
            runCatching { AnalyticsTracker.init(context) }
            runCatching { com.example.media.AppCacheCleanupManager.pruneStaleCaches(context) }
            if (customerAuthManager.isAuthenticatedMasterAdmin()) {
                runCatching { FirebaseDiagnosticsUtility.runFullDiagnostics(context) }
            }
        }
    }

    LaunchedEffect(customerUser.id, customerUser.email, customerUser.isLoggedIn, customerUser.isAdmin) {
        val isVerifiedOwner = customerAuthManager.isAuthenticatedMasterAdmin()
        allowanceManager.bindAccountSession(
            email = customerUser.email,
            isLoggedIn = customerUser.isLoggedIn,
            isAdmin = isVerifiedOwner
        )
        if (customerUser.isLoggedIn) {
            if (legalState.isConfirmed) {
                LegalAgreementManager.syncAgreementToFirestore(
                    context = context,
                    uid = customerUser.id,
                    email = customerUser.email
                )
            }
            UsageManager.syncUsageFromFirestore(
                context = context,
                userId = customerUser.id,
                email = customerUser.email,
                monthlyLimit = allowanceManager.state.value.activePlan.monthlyLimit,
                onSynced = {
                    allowanceManager.refreshState()
                }
            )
        }
    }

    val creationDao = remember { CreationDatabase.getDatabase(context).creationDao() }
    val cloudSyncManager = remember { CloudSyncManager(context, creationDao) }
    val syncState by cloudSyncManager.syncState.collectAsState()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppNavDestination.HOME.name
    val currentDestination = AppNavDestination.entries.find { it.name == currentRoute } ?: AppNavDestination.HOME

    var passedPromptToCreate by remember { mutableStateOf("") }
    var passedPromptTo3DPrint by remember { mutableStateOf("") }
    var passedArtImagePathTo3D by remember { mutableStateOf("") }
    var passedMediaPathToCreate by remember { mutableStateOf("") }
    var assistantInitialMode by remember { mutableStateOf(AssistantMode.CREATIVE) }
    var showCustomerLoginSheet by remember { mutableStateOf(false) }
    var showGlobalLimitsControlSheet by remember { mutableStateOf(false) }
    var showAiPowerHubSheet by remember { mutableStateOf(false) }
    var showAppDebuggerSheet by remember { mutableStateOf(false) }
    var showConnectivityDiagnosticsSheet by remember { mutableStateOf(false) }
    var showLegalDisclaimerModal by remember { mutableStateOf(false) }
    var showVoiceCommandSheet by remember { mutableStateOf(false) }
    val tunnelHealthMonitor = remember { com.example.ai.TunnelHealthMonitor.getInstance(context) }
    val tunnelHealthState by tunnelHealthMonitor.state.collectAsState()
    val isMasterAdminActive = remember(customerUser) {
        customerAuthManager.isAuthenticatedMasterAdmin()
    }

    LaunchedEffect(isMasterAdminActive) {
        if (!isMasterAdminActive) {
            tunnelHealthMonitor.stopPeriodicMonitoring()
            showConnectivityDiagnosticsSheet = false
            showGlobalLimitsControlSheet = false
        }
    }
    var isChromeVisible by remember { mutableStateOf(true) }
    var isAssistantFullscreen by remember { mutableStateOf(false) }
    var isSplitWorkspaceActive by remember { mutableStateOf(false) }
    var splitRatio by remember { mutableFloatStateOf(0.46f) }

    LaunchedEffect(currentRoute) {
        isChromeVisible = true
        if (currentDestination != AppNavDestination.ASSISTANT) {
            isAssistantFullscreen = false
        }
    }

    val chromeNestedScrollConnection = remember(currentDestination, isAssistantFullscreen) {
        object : NestedScrollConnection {
            private var accumulatedDelta = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isAssistantFullscreen) return Offset.Zero
                // Reset accumulator on direction reversal for responsive yet jitter-free chrome hiding
                if ((accumulatedDelta > 0f && available.y < 0f) || (accumulatedDelta < 0f && available.y > 0f)) {
                    accumulatedDelta = 0f
                }
                accumulatedDelta += available.y
                if (accumulatedDelta < -64f) {
                    isChromeVisible = false
                    accumulatedDelta = 0f
                } else if (accumulatedDelta > 48f) {
                    isChromeVisible = true
                    accumulatedDelta = 0f
                }
                return Offset.Zero
            }
        }
    }

    val navigateToRoute: (String) -> Unit = { routeName ->
        isSplitWorkspaceActive = false
        navController.navigate(routeName) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val handleVoiceAction: (VoiceCommandAction) -> Unit = { action ->
        when (action) {
            is VoiceCommandAction.ExportProject -> {
                val activeDraft = ProjectAutoSaveController.status.value
                val exportTitle = activeDraft.projectTitle
                val exportType = activeDraft.workspaceType.ifBlank {
                    if (currentDestination == AppNavDestination.VIEWER_3D) "MODEL_3D" else "VIDEO"
                }
                Media3ExportProgressController.startRealTimeExport(
                    context = context,
                    title = exportTitle,
                    assetType = exportType,
                    promptOrSpecs = "Voice Command Triggered Export • Media3 Pipeline",
                    rawContentBytes = activeDraft.serializedPayloadJson.toByteArray()
                )
            }
            is VoiceCommandAction.SearchLibrary -> {
                navigateToRoute(AppNavDestination.LIBRARY.name)
            }
            is VoiceCommandAction.NewAvatar -> {
                passedPromptToCreate = "Full-body 4K cinematic AI Avatar with bluish-gold rim lighting"
                navController.navigate(AppNavDestination.CREATE.name) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
            is VoiceCommandAction.Open3DCad -> {
                navController.navigate(AppNavDestination.VIEWER_3D.name) { launchSingleTop = true }
            }
            is VoiceCommandAction.OpenVideoEditor -> {
                navController.navigate(AppNavDestination.EDITOR.name) { launchSingleTop = true }
            }
            is VoiceCommandAction.Unrecognized -> {}
        }
    }

    var unauthenticatedLegalRoute by remember { mutableStateOf<AppNavDestination?>(null) }
    LaunchedEffect(customerUser.isLoggedIn) {
        if (customerUser.isLoggedIn) {
            unauthenticatedLegalRoute = null
        }
    }

    if (isStartupFrameReady && !customerUser.isLoggedIn) {
        when (unauthenticatedLegalRoute) {
            AppNavDestination.PRIVACY_POLICY -> {
                PrivacyPolicyScreen(onNavigateBack = { unauthenticatedLegalRoute = null })
            }
            AppNavDestination.TERMS_OF_SERVICE -> {
                TermsOfServiceScreen(onNavigateBack = { unauthenticatedLegalRoute = null })
            }
            else -> {
                AuthGateScreen(
                    authManager = customerAuthManager,
                    onAuthenticated = { user ->
                        if (user.isAdmin) {
                            allowanceManager.bindAccountSession(
                                email = CustomerAuthManager.ADMIN_EMAIL,
                                isLoggedIn = true,
                                isAdmin = true
                            )
                            allowanceManager.setAdminUnlimitedAccess(true)
                            allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                        }
                    },
                    onAdminActivated = {
                        allowanceManager.bindAccountSession(
                            email = CustomerAuthManager.ADMIN_EMAIL,
                            isLoggedIn = true,
                            isAdmin = true
                        )
                        allowanceManager.setAdminUnlimitedAccess(true)
                        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                    },
                    onOpenPrivacyPolicy = { unauthenticatedLegalRoute = AppNavDestination.PRIVACY_POLICY },
                    onOpenTermsOfService = { unauthenticatedLegalRoute = AppNavDestination.TERMS_OF_SERVICE }
                )
            }
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.76f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = com.example.ui.theme.CyberDrawerSurface,
                drawerContentColor = TextPrimary,
                drawerTonalElevation = 0.dp,
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight()
                    .background(com.example.ui.theme.CyberDrawerSurface)
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.45f))
                    .testTag("main_side_navigation_drawer")
            ) {
                if (drawerState.isOpen || drawerState.isAnimationRunning || isStartupFrameReady) {
                    AiForgeSideDrawerContent(
                        customerUser = customerUser,
                        syncState = syncState,
                        currentDestination = currentDestination,
                        currentThemeMode = currentThemeMode,
                        onThemeModeChange = onThemeModeChange,
                        authManager = customerAuthManager,
                        onToggleCloudSync = { enabled: Boolean ->
                            cloudSyncManager.setCloudSyncEnabled(enabled)
                        },
                        onGoogleSignInClick = {
                            customerAuthManager.signInWithGoogle(
                                activityContext = context,
                                onAuthSuccess = {
                                    scope.launch { drawerState.close() }
                                },
                                onAuthError = {}
                            )
                        },
                        onManageSessionClick = {
                            scope.launch { drawerState.close() }
                            showCustomerLoginSheet = true
                        },
                        onAccountSettingsClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(AppNavDestination.SETTINGS.name) {
                                launchSingleTop = true
                            }
                        },
                        onSignOutClick = {
                            customerAuthManager.logout()
                        },
                        onNavigateToDestination = { dest: AppNavDestination ->
                            scope.launch { drawerState.close() }
                            navController.navigate(dest.name) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onCloseDrawer = {
                            scope.launch { drawerState.close() }
                        }
                    )
                }
            }
        }
    ) {
        CompositionLocalProvider(
            LocalDensityState provides densityController,
            LocalNavigateWorkflowNext provides navigateToRoute
        ) {
            AnimatedCyberBackground {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0.dp),
                topBar = {
                    AnimatedVisibility(
                        visible = isChromeVisible && !isAssistantFullscreen,
                        enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
                        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(180))
                    ) {
                        AiForgeTopBar(
                            currentDestination = currentDestination,
                            customerUser = customerUser,
                            remainingAllowance = allowanceState.remainingAllowance,
                            maxAllowance = allowanceState.maxAllowance,
                            isUnlimitedAdmin = allowanceState.isUnlimitedAdmin ||
                                (customerUser.isLoggedIn &&
                                    customerUser.isAdmin &&
                                    customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)),
                            isSplitWorkspaceActive = isSplitWorkspaceActive,
                            currentThemeMode = currentThemeMode,
                            onThemeModeChange = onThemeModeChange,
                            tunnelHealthState = tunnelHealthState,
                            onConnectivityBadgeClick = {
                                if (isMasterAdminActive) {
                                    tunnelHealthMonitor.probeNow()
                                    showConnectivityDiagnosticsSheet = true
                                }
                            },
                            onToggleSplitWorkspace = {
                                isSplitWorkspaceActive = !isSplitWorkspaceActive
                            },
                            onNavigateDestination = { dest ->
                                isSplitWorkspaceActive = false
                                navController.navigate(dest.name) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onMenuClick = {
                                scope.launch {
                                    if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                }
                            },
                            onProfileClick = {
                                navController.navigate(AppNavDestination.PROFILE.name) {
                                    launchSingleTop = true
                                }
                            },
                            onBillingClick = {
                                isSplitWorkspaceActive = false
                                navController.navigate(AppNavDestination.BILLING.name) {
                                    launchSingleTop = true
                                }
                            },
                            onSettingsClick = {
                                isSplitWorkspaceActive = false
                                navController.navigate(AppNavDestination.SETTINGS.name) {
                                    launchSingleTop = true
                                }
                            },
                            onAdminConsoleClick = {
                                navController.navigate(AppNavDestination.ADMIN_DASHBOARD.name) {
                                    launchSingleTop = true
                                }
                            },
                            onLoginClick = { showCustomerLoginSheet = true },
                            onLogoClick = {
                                isSplitWorkspaceActive = false
                                navController.navigate(AppNavDestination.HOME.name) {
                                    popUpTo(AppNavDestination.HOME.name) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            onCameraClick = {
                                isSplitWorkspaceActive = false
                                navController.navigate(AppNavDestination.CAMERA.name) {
                                    launchSingleTop = true
                                }
                            },
                            onLimitsPillClick = {
                                if (isMasterAdminActive) {
                                    showGlobalLimitsControlSheet = true
                                } else {
                                    isSplitWorkspaceActive = false
                                    navController.navigate(AppNavDestination.BILLING.name) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onAiPowerHubClick = {
                                if (customerUser.isLoggedIn && customerUser.isAdmin &&
                                    customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
                                ) {
                                    showAiPowerHubSheet = true
                                }
                            },
                            onAppDebuggerClick = {
                                if (customerUser.isLoggedIn && customerUser.isAdmin &&
                                    customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
                                ) {
                                    showAppDebuggerSheet = true
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useBottomNav = maxWidth < 600.dp
                        AnimatedVisibility(
                            visible = !isAssistantFullscreen && useBottomNav,
                            enter = expandVertically(animationSpec = tween(160)) + fadeIn(animationSpec = tween(160)),
                            exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(160))
                        ) {
                            AiForgeBottomNavigation(
                                currentDestination = currentDestination,
                                onDestinationSelected = { dest: AppNavDestination ->
                                    isSplitWorkspaceActive = false
                                    navController.navigate(dest.name) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(
                            if (!isChromeVisible || isAssistantFullscreen) WindowInsets.statusBars else WindowInsets(0.dp)
                        )
                        .nestedScroll(chromeNestedScrollConnection)
                ) {
                    val useNavRail = maxWidth >= 600.dp && !isAssistantFullscreen
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            AiForgeNavigationRail(
                                currentDestination = currentDestination,
                                onDestinationSelected = { dest: AppNavDestination ->
                                    isSplitWorkspaceActive = false
                                    navController.navigate(dest.name) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Media3ExportProgressBanner()

                            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (!isInitialSurfaceSynced) {
                                Box(modifier = Modifier.fillMaxSize())
                            } else if (isSplitWorkspaceActive) {
                                val useSideBySide = maxWidth >= 600.dp
                                val isAssetsSplit = currentDestination == AppNavDestination.LIBRARY
                                val firstTabTitle = if (isAssetsSplit) "Assets" else "Chat"
                                val secondTabTitle = if (isAssetsSplit) "Preview" else "Editor"

                                val firstPane: @Composable () -> Unit = {
                                    if (isAssetsSplit) {
                                        LibraryScreen(
                                            cloudSyncManager = cloudSyncManager,
                                            readAloudManager = readAloudManager,
                                            onNavigateTo3DViewer = {
                                                isSplitWorkspaceActive = false
                                                navController.navigate(AppNavDestination.VIEWER_3D.name) { launchSingleTop = true }
                                            },
                                            onNavigateToVideoEditor = {
                                                isSplitWorkspaceActive = false
                                                navController.navigate(AppNavDestination.EDITOR.name) { launchSingleTop = true }
                                            },
                                            onNavigateToCreateWithPrompt = { prompt, mediaPath ->
                                                isSplitWorkspaceActive = false
                                                passedPromptToCreate = prompt
                                                passedMediaPathToCreate = mediaPath
                                                navController.navigate(AppNavDestination.CREATE.name) { launchSingleTop = true }
                                            }
                                        )
                                    } else {
                                        AssistantScreen(
                                            allowanceManager = allowanceManager,
                                            readAloudManager = readAloudManager,
                                            initialMode = assistantInitialMode,
                                            isFullscreen = false,
                                            onToggleFullscreen = { isSplitWorkspaceActive = false },
                                            onNavigateToCreate = { prompt ->
                                                isSplitWorkspaceActive = false
                                                passedPromptToCreate = prompt
                                                navController.navigate(AppNavDestination.CREATE.name) { launchSingleTop = true }
                                            },
                                            onRequestAccountSignIn = { showCustomerLoginSheet = true },
                                            onRequestLegalDisclaimer = { showLegalDisclaimerModal = true },
                                            onNavigateToUpgradePlan = {
                                                isSplitWorkspaceActive = false
                                                navController.navigate(AppNavDestination.PROFILE.name) { launchSingleTop = true }
                                            },
                                            isMasterAdmin = isMasterAdminActive
                                        )
                                    }
                                }

                                val secondPane: @Composable () -> Unit = {
                                    VideoEditorScreen()
                                }

                                if (useSideBySide) {
                                    val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("adaptive_side_by_side_workspace")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(splitRatio)
                                                .fillMaxHeight()
                                        ) {
                                            firstPane()
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(16.dp)
                                                .fillMaxHeight()
                                                .background(CyberSurface)
                                                .draggable(
                                                    orientation = Orientation.Horizontal,
                                                    state = rememberDraggableState { delta ->
                                                        splitRatio = (splitRatio + delta / totalWidthPx).coerceIn(0.28f, 0.72f)
                                                    }
                                                )
                                                .testTag("workspace_split_divider"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(NeonCyan)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f - splitRatio)
                                                .fillMaxHeight()
                                        ) {
                                            secondPane()
                                        }
                                    }
                                } else {
                                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("adaptive_two_tab_workspace")
                                    ) {
                                        TabRow(
                                            selectedTabIndex = pagerState.currentPage,
                                            containerColor = CyberSurface,
                                            contentColor = NeonCyan,
                                            indicator = { tabPositions ->
                                                if (pagerState.currentPage < tabPositions.size) {
                                                    TabRowDefaults.SecondaryIndicator(
                                                        modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                                        color = NeonCyan
                                                    )
                                                }
                                            }
                                        ) {
                                            listOf(firstTabTitle, secondTabTitle).forEachIndexed { idx, tabLabel ->
                                                Tab(
                                                    selected = pagerState.currentPage == idx,
                                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("split_tab_$idx"),
                                                    text = {
                                                        Text(
                                                            text = tabLabel,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        HorizontalPager(
                                            state = pagerState,
                                            modifier = Modifier.weight(1f).fillMaxWidth()
                                        ) { page ->
                                            if (page == 0) firstPane() else secondPane()
                                        }
                                    }
                                }
                            } else {
                            ErrorBoundary {
                                NavHost(
                                    navController = navController,
                                    startDestination = AppNavDestination.HOME.name,
                                    modifier = Modifier.fillMaxSize(),
                            enterTransition = {
                                fadeIn(animationSpec = tween(durationMillis = 180)) +
                                    slideInHorizontally(animationSpec = tween(durationMillis = 180)) { fullWidth -> fullWidth / 12 }
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(durationMillis = 150)) +
                                    slideOutHorizontally(animationSpec = tween(durationMillis = 150)) { fullWidth -> -fullWidth / 12 }
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(durationMillis = 180)) +
                                    slideInHorizontally(animationSpec = tween(durationMillis = 180)) { fullWidth -> -fullWidth / 12 }
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(durationMillis = 150)) +
                                    slideOutHorizontally(animationSpec = tween(durationMillis = 150)) { fullWidth -> fullWidth / 12 }
                            }
                        ) {
                        // Home Dashboard Destination
                        composable(AppNavDestination.HOME.name) {
                            HomeScreen(
                                customerUser = customerUser,
                                allowanceManager = allowanceManager,
                                cloudSyncManager = cloudSyncManager,
                                creationDao = creationDao,
                                onNavigateToCreate = {
                                    navigateToRoute(AppNavDestination.CREATE.name)
                                },
                                onNavigateToAssistant = {
                                    navigateToRoute(AppNavDestination.ASSISTANT.name)
                                },
                                onNavigateToStudio = {
                                    navigateToRoute(AppNavDestination.AI_STUDIO.name)
                                },
                                onNavigateTo3DViewer = {
                                    navController.navigate(AppNavDestination.VIEWER_3D.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToVideoEditor = {
                                    navController.navigate(AppNavDestination.EDITOR.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToLibrary = {
                                    navigateToRoute(AppNavDestination.LIBRARY.name)
                                },
                                onNavigateToBilling = {
                                    navController.navigate(AppNavDestination.BILLING.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToSettings = {
                                    navController.navigate(AppNavDestination.SETTINGS.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Creative Workspace Destination
                        composable(AppNavDestination.CREATE.name) {
                            CreateScreen(
                                allowanceManager = allowanceManager,
                                cloudSyncManager = cloudSyncManager,
                                readAloudManager = readAloudManager,
                                initialPrompt = passedPromptToCreate,
                                initialReferenceMedia = passedMediaPathToCreate,
                                onNavigateToAssistantWithCode = {
                                    assistantInitialMode = AssistantMode.CODE
                                    navController.navigate(AppNavDestination.ASSISTANT.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateTo3DViewer = {
                                    passedArtImagePathTo3D = ""
                                    navController.navigate(AppNavDestination.VIEWER_3D.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onSendImageTo3DArt = { imagePath, prompt ->
                                    passedArtImagePathTo3D = imagePath
                                    passedPromptTo3DPrint = prompt
                                    navController.navigate(AppNavDestination.VIEWER_3D.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToLibrary = {
                                    navController.navigate(AppNavDestination.LIBRARY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToVideoEditor = {
                                    navController.navigate(AppNavDestination.EDITOR.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToCamera = {
                                    navController.navigate(AppNavDestination.CAMERA.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onRequestAccountSignIn = {
                                    showCustomerLoginSheet = true
                                },
                                onRequestLegalDisclaimer = {
                                    showLegalDisclaimerModal = true
                                },
                                onNavigateToUpgradePlan = {
                                    navController.navigate(AppNavDestination.BILLING.name) {
                                        launchSingleTop = true
                                    }
                                },
                                isMasterAdmin = isMasterAdminActive
                            )
                        }

                        // AI Studio Destination (30s Max Gen Video & Music Studio)
                        composable(AppNavDestination.AI_STUDIO.name) {
                            AiStudioScreen(
                                onNavigateToLibrary = {
                                    navController.navigate(AppNavDestination.LIBRARY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToVideoEditor = {
                                    navController.navigate(AppNavDestination.EDITOR.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateTo3DViewer = {
                                    navController.navigate(AppNavDestination.VIEWER_3D.name) {
                                        launchSingleTop = true
                                    }
                                },
                                isMasterAdmin = isMasterAdminActive
                            )
                        }

                        // Camera Preview & Capture Destination
                        composable(AppNavDestination.CAMERA.name) {
                            CameraScreen(
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.CREATE.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onSendToCreate = { photoPath, prompt ->
                                    passedMediaPathToCreate = photoPath
                                    passedPromptToCreate = prompt
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onSendToAssistant = { _ ->
                                    assistantInitialMode = AssistantMode.CREATIVE
                                    navController.navigate(AppNavDestination.ASSISTANT.name) {
                                        launchSingleTop = true
                                    }
                                },
                                creationDao = creationDao,
                                cloudSyncManager = cloudSyncManager
                            )
                        }

                        // Gallery / Library Destination
                        composable(AppNavDestination.LIBRARY.name) {
                            LibraryScreen(
                                cloudSyncManager = cloudSyncManager,
                                readAloudManager = readAloudManager,
                                onNavigateTo3DViewer = {
                                    navController.navigate(AppNavDestination.VIEWER_3D.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToVideoEditor = {
                                    navController.navigate(AppNavDestination.EDITOR.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToCreateWithPrompt = { prompt, mediaPath ->
                                    passedPromptToCreate = prompt
                                    passedMediaPathToCreate = mediaPath
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Social Media Creator Zone & Marketplace Destination
                        composable(AppNavDestination.SOCIAL_HUB.name) {
                            SocialHubScreen(
                                readAloudManager = readAloudManager,
                                subscriptionManager = subscriptionManager,
                                onNavigateToCreateWithPrompt = { prompt ->
                                    passedPromptToCreate = prompt
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Creator Zone Analytics Dashboard Destination
                        composable(AppNavDestination.CREATOR_ZONE.name) {
                            CreatorZoneDashboardScreen(
                                allowanceManager = allowanceManager,
                                subscriptionManager = subscriptionManager,
                                readAloudManager = readAloudManager,
                                onNavigateToSocialHub = {
                                    navController.navigate(AppNavDestination.SOCIAL_HUB.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToUpgradePlan = {
                                    navController.navigate(AppNavDestination.PROFILE.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Standalone 3D Art, Print & CAD Studio Destination
                        composable(AppNavDestination.VIEWER_3D.name) {
                            Viewer3DScreen(
                                allowanceManager = allowanceManager,
                                cloudSyncManager = cloudSyncManager,
                                initialPrompt = passedPromptTo3DPrint,
                                initialArtImagePath = passedArtImagePathTo3D,
                                onRequestAccountSignIn = {
                                    showCustomerLoginSheet = true
                                },
                                onRequestLegalDisclaimer = {
                                    showLegalDisclaimerModal = true
                                },
                                onNavigateToUpgradePlan = {
                                    navController.navigate(AppNavDestination.PROFILE.name) {
                                        launchSingleTop = true
                                    }
                                },
                                isMasterAdmin = isMasterAdminActive
                            )
                        }

                        // Video Editor Destination
                        composable(AppNavDestination.EDITOR.name) {
                            VideoEditorScreen()
                        }

                        // Creator Sell & Shopify Storefront Destination
                        composable(AppNavDestination.SELL.name) {
                            SellScreen(
                                allowanceManager = allowanceManager,
                                onBrowse = {
                                    navController.navigate(AppNavDestination.BROWSER.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onRequestAccountSignIn = {
                                    showCustomerLoginSheet = true
                                },
                                onNavigateToUpgrade = {
                                    navController.navigate(AppNavDestination.UPGRADE_SUBSCRIPTION.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onUseAsRemixBase = { asset ->
                                    val targetRoute = when (asset.remixTarget) {
                                        com.example.marketplace.RemixTargetDestination.VIEWER_3D -> {
                                            passedPromptTo3DPrint = asset.starterPrompt
                                            AppNavDestination.VIEWER_3D.name
                                        }
                                        com.example.marketplace.RemixTargetDestination.AI_STUDIO_MUSIC -> {
                                            passedPromptToCreate = asset.starterPrompt
                                            AppNavDestination.AI_STUDIO.name
                                        }
                                        else -> {
                                            passedPromptToCreate = asset.starterPrompt
                                            AppNavDestination.CREATE.name
                                        }
                                    }
                                    navController.navigate(targetRoute) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // In-App AI Browser Destination
                        composable(AppNavDestination.BROWSER.name) {
                            BrowserScreen(
                                allowanceManager = allowanceManager,
                                onRequestAccountSignIn = {
                                    showCustomerLoginSheet = true
                                },
                                onNavigateToUpgrade = {
                                    navController.navigate(AppNavDestination.UPGRADE_SUBSCRIPTION.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // AI Assistant Destination
                        composable(AppNavDestination.ASSISTANT.name) {
                            AssistantScreen(
                                allowanceManager = allowanceManager,
                                readAloudManager = readAloudManager,
                                initialMode = assistantInitialMode,
                                isFullscreen = isAssistantFullscreen,
                                onToggleFullscreen = {
                                    isAssistantFullscreen = !isAssistantFullscreen
                                },
                                onNavigateToCreate = { prompt ->
                                    isAssistantFullscreen = false
                                    passedPromptToCreate = prompt
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onRequestAccountSignIn = {
                                    showCustomerLoginSheet = true
                                },
                                onRequestLegalDisclaimer = {
                                    showLegalDisclaimerModal = true
                                },
                                onNavigateToUpgradePlan = {
                                    isAssistantFullscreen = false
                                    navController.navigate(AppNavDestination.PROFILE.name) {
                                        launchSingleTop = true
                                    }
                                },
                                isMasterAdmin = isMasterAdminActive
                            )
                        }

                        // Conversational Chat Destination
                        composable(AppNavDestination.CHAT.name) {
                            ChatScreen(
                                allowanceManager = allowanceManager,
                                readAloudManager = readAloudManager,
                                onNavigateToCreateWithPrompt = { prompt ->
                                    passedPromptToCreate = prompt
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                isMasterAdmin = isMasterAdminActive
                            )
                        }

                        // Purchase & Billing History Destination
                        composable(AppNavDestination.PURCHASE_HISTORY.name) {
                            PurchaseHistoryScreen(
                                subscriptionManager = subscriptionManager,
                                onBuyMoreClick = {
                                    navController.navigate(AppNavDestination.UPGRADE_SUBSCRIPTION.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Upgrade & Subscription Hub Destination
                        composable(AppNavDestination.UPGRADE_SUBSCRIPTION.name) {
                            com.example.billing.UpgradeSubscriptionScreen(
                                subscriptionManager = subscriptionManager,
                                googleBillingManager = googleBillingManager,
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.CREATE.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNavigateToHistory = {
                                    navController.navigate(AppNavDestination.PURCHASE_HISTORY.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Billing & Plans Destination
                        composable(AppNavDestination.BILLING.name) {
                            BillingScreen(
                                subscriptionManager = subscriptionManager,
                                allowanceManager = allowanceManager,
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.HOME.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNavigateToHistory = {
                                    navController.navigate(AppNavDestination.PURCHASE_HISTORY.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Settings Hub Destination
                        composable(AppNavDestination.SETTINGS.name) {
                            SettingsScreen(
                                authManager = customerAuthManager,
                                allowanceManager = allowanceManager,
                                cloudSyncManager = cloudSyncManager,
                                currentThemeMode = currentThemeMode,
                                onThemeModeChange = onThemeModeChange,
                                isMasterAdmin = isMasterAdminActive,
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.HOME.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNavigateToProfile = {
                                    navController.navigate(AppNavDestination.PROFILE.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToBilling = {
                                    navController.navigate(AppNavDestination.BILLING.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToPurchaseHistory = {
                                    navController.navigate(AppNavDestination.PURCHASE_HISTORY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToAbout = {
                                    navController.navigate(AppNavDestination.ABOUT.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToPrivacyPolicy = {
                                    navController.navigate(AppNavDestination.PRIVACY_POLICY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToTermsOfService = {
                                    navController.navigate(AppNavDestination.TERMS_OF_SERVICE.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToAdminDashboard = {
                                    navController.navigate(AppNavDestination.ADMIN_DASHBOARD.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Profile & Google Play Console Destination
                        composable(AppNavDestination.PROFILE.name) {
                            ProfileScreen(
                                allowanceManager = allowanceManager,
                                authManager = customerAuthManager,
                                cloudSyncManager = cloudSyncManager,
                                subscriptionManager = subscriptionManager,
                                onNavigateToAbout = {
                                    navController.navigate(AppNavDestination.ABOUT.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToPrivacyPolicy = {
                                    navController.navigate(AppNavDestination.PRIVACY_POLICY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToTermsOfService = {
                                    navController.navigate(AppNavDestination.TERMS_OF_SERVICE.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToAdminDashboard = {
                                    navController.navigate(AppNavDestination.ADMIN_DASHBOARD.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToPurchaseHistory = {
                                    navController.navigate(AppNavDestination.PURCHASE_HISTORY.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // About, Licenses & Legal Destination
                        composable(AppNavDestination.ABOUT.name) {
                            AboutScreen(
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.CREATE.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNavigateToPrivacyPolicy = {
                                    navController.navigate(AppNavDestination.PRIVACY_POLICY.name) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToTermsOfService = {
                                    navController.navigate(AppNavDestination.TERMS_OF_SERVICE.name) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Dedicated Privacy Policy Screen (Linked from About & Profile)
                        composable(AppNavDestination.PRIVACY_POLICY.name) {
                            PrivacyPolicyScreen(
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.ABOUT.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        // Dedicated Terms of Service Screen (Linked from About & Profile)
                        composable(AppNavDestination.TERMS_OF_SERVICE.name) {
                            TermsOfServiceScreen(
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(AppNavDestination.ABOUT.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        // Role-Based Admin Console Destination (Strictly jraycwalker@gmail.com only)
                        composable(AppNavDestination.ADMIN_DASHBOARD.name) {
                            val isMasterAdmin = remember(customerUser) {
                                customerAuthManager.isAuthenticatedMasterAdmin()
                            }
                            if (isMasterAdmin) {
                                AdminDashboardScreen(
                                    authManager = customerAuthManager,
                                    allowanceManager = allowanceManager,
                                    cloudSyncManager = cloudSyncManager,
                                    subscriptionManager = subscriptionManager,
                                    onOpenLoginSheet = {
                                        showCustomerLoginSheet = true
                                    },
                                    onNavigateBackToCustomerWorkspace = {
                                        if (!navController.popBackStack()) {
                                            navController.navigate(AppNavDestination.PROFILE.name) {
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    navController.navigate(AppNavDestination.CREATE.name) {
                                        popUpTo(AppNavDestination.CREATE.name) { inclusive = true }
                                    }
                                }
                            }
                        }
                    }
                            }
                        }
                    }
                    }
                    }

                    // Bottom-right collapsible Voice Studio Mic FAB (opens Live / Transcribe / Voice in BottomSheet)
                    if (!isAssistantFullscreen && currentDestination != AppNavDestination.ASSISTANT) {
                        FloatingActionButton(
                            onClick = { showVoiceCommandSheet = true },
                            containerColor = CyberSurfaceHighlight,
                            contentColor = NeonCyan,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 16.dp)
                                .size(56.dp)
                                .border(1.5.dp, NeonCyan, CircleShape)
                                .testTag("voice_fab_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Open Voice Commands & Live Audio",
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                if (showVoiceCommandSheet) {
                    VoiceCommandBottomSheet(
                        onDismiss = { showVoiceCommandSheet = false },
                        onCommandTriggered = handleVoiceAction
                    )
                }
                    }

                // Account Login BottomSheet
                if (showCustomerLoginSheet) {
                    CustomerLoginSheet(
                        authManager = customerAuthManager,
                        onDismiss = { showCustomerLoginSheet = false },
                        onAdminActivated = {
                            allowanceManager.bindAccountSession(
                                email = CustomerAuthManager.ADMIN_EMAIL,
                                isLoggedIn = true,
                                isAdmin = true
                            )
                            allowanceManager.setAdminUnlimitedAccess(true)
                            allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                            navController.navigate(AppNavDestination.ADMIN_DASHBOARD.name) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                val isOwnerAdminSession = remember(customerUser) {
                    customerAuthManager.isAuthenticatedMasterAdmin()
                }

                if (showGlobalLimitsControlSheet && isOwnerAdminSession) {
                    LimitsControlSheet(
                        allowanceManager = allowanceManager,
                        readAloudManager = readAloudManager,
                        onOpenAccountSignIn = { showCustomerLoginSheet = true },
                        onDismiss = { showGlobalLimitsControlSheet = false }
                    )
                }

                if (showAiPowerHubSheet && isOwnerAdminSession) {
                    AiEnginePowerHubSheet(
                        onDismiss = { showAiPowerHubSheet = false }
                    )
                }

                if (showConnectivityDiagnosticsSheet && isOwnerAdminSession) {
                    com.example.ui.components.ConnectivityDiagnosticsSheet(
                        healthState = tunnelHealthState,
                        onProbeNow = { tunnelHealthMonitor.probeNow() },
                        onReconnectTunnel = { tunnelHealthMonitor.reconnectTunnelNow() },
                        onToggleMaintenance = { enabled -> tunnelHealthMonitor.setMaintenanceMode(enabled) },
                        onShowAiPowerHub = { showAiPowerHubSheet = true },
                        onDismiss = { showConnectivityDiagnosticsSheet = false }
                    )
                }

                if (showAppDebuggerSheet && isOwnerAdminSession) {
                    AppDebuggerSheet(
                        readAloudManager = readAloudManager,
                        onNavigateToChat = {
                            navController.navigate(AppNavDestination.CHAT.name) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateToAssistant = {
                            navController.navigate(AppNavDestination.ASSISTANT.name) {
                                launchSingleTop = true
                            }
                        },
                        onDismiss = { showAppDebuggerSheet = false }
                    )
                }

                // First-Launch LegalDisclaimer Modal (shown only after Frame #1 and local prefs check)
                val isInspectingLegalScreen = currentDestination == AppNavDestination.PRIVACY_POLICY ||
                    currentDestination == AppNavDestination.TERMS_OF_SERVICE
                if (isStartupFrameReady && !legalState.isConfirmed && showLegalDisclaimerModal && !isInspectingLegalScreen) {
                    LegalDisclaimer(
                        userId = customerUser.id,
                        userEmail = customerUser.email,
                        onOpenPrivacyPolicy = {
                            navController.navigate(AppNavDestination.PRIVACY_POLICY.name) {
                                launchSingleTop = true
                            }
                        },
                        onOpenTermsOfService = {
                            navController.navigate(AppNavDestination.TERMS_OF_SERVICE.name) {
                                launchSingleTop = true
                            }
                        },
                        onAccepted = {
                            showLegalDisclaimerModal = false
                            allowanceManager.refreshState()
                        }
                    )
                }

                // First-Launch Interactive CoachMark Onboarding Tour
                if (showOnboardingTour) {
                    com.example.onboarding.OnboardingCoachMarkOverlay(
                        onDismiss = {
                            showOnboardingTour = false
                            scope.launch {
                                onboardingManager.setHasSeenOnboarding(true)
                            }
                        }
                    )
                }
            }
        }
    }
}
}


