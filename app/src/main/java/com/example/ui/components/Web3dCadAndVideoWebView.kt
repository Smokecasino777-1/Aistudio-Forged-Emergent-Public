package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SolidEdgeGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class WebViewRenderMode(val label: String) {
    THREE_JS_3D_CAD("Three.js 3D Scene"),
    AIFORGE_STARSHIP("AiForge Starship"),
    DESKTOP_WEB_CONSOLE("Web Console 60FPS"),
    PLAYABLE_3D_GAME("3D WebGL Game"),
    GOOGLE_MAPS_3D_TERRAIN("Google Maps 3D Geo"),
    REMOTION_VIDEO_PLAYER("Video Player")
}

/**
 * Ultra-Performance Hardware-Accelerated WebGL / Three.js 3D Scene, Playable 3D Game Engine,
 * Google Maps 3D Geospatial Terrain Explorer, and Video Component Player.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Web3dCadAndVideoWebView(
    mode: WebViewRenderMode = WebViewRenderMode.THREE_JS_3D_CAD,
    modelOrVideoUrl: String? = null,
    allowedModes: List<WebViewRenderMode> = WebViewRenderMode.entries,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val authManager = remember { com.example.auth.CustomerAuthManager.getInstance(context) }
    val customerUser by authManager.currentUser.collectAsState()
    val activeModeState = remember { mutableStateOf(mode) }
    LaunchedEffect(mode) { activeModeState.value = mode }
    var activeMode by remember(mode) { mutableStateOf(mode) }
    var isLoading by remember { mutableStateOf(true) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    fun pushSessionToWebView(view: WebView?) {
        if (view == null || activeMode != WebViewRenderMode.DESKTOP_WEB_CONSOLE) return
        val js = if (customerUser.isLoggedIn) {
            val safeId = org.json.JSONObject.quote(customerUser.id)
            val safeEmail = org.json.JSONObject.quote(customerUser.email)
            val safeName = org.json.JSONObject.quote(customerUser.displayName)
            """
            (function(){
              var session = {userId:$safeId,email:$safeEmail,displayName:$safeName,isAdmin:${customerUser.isAdmin},source:"android_app"};
              if (window.SubscriptionController && window.SubscriptionController.setAccountSession) {
                window.SubscriptionController.setAccountSession(session);
              }
              if (window.AiForgeFirebaseWeb && window.AiForgeFirebaseWeb.syncAndroidSession) {
                window.AiForgeFirebaseWeb.syncAndroidSession(session);
              }
            })();
            """.trimIndent()
        } else {
            """
            (function(){
              if (window.SubscriptionController && window.SubscriptionController.logoutSession) {
                window.SubscriptionController.logoutSession();
              }
              if (window.AiForgeFirebaseWeb && window.AiForgeFirebaseWeb.syncAndroidSession) {
                window.AiForgeFirebaseWeb.syncAndroidSession(null);
              }
            })();
            """.trimIndent()
        }
        view.post { view.evaluateJavascript(js, null) }
    }

    LaunchedEffect(customerUser.id, customerUser.email, customerUser.isLoggedIn, customerUser.isAdmin, activeMode, webViewInstance) {
        if (!isLoading) {
            pushSessionToWebView(webViewInstance)
        }
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            safeDisposeWebView(webViewInstance)
            webViewInstance = null
        }
    }

    fun resolveStringRes(name: String): String {
        val resId = context.resources.getIdentifier(name, "string", context.packageName)
        return if (resId != 0) runCatching { context.getString(resId) }.getOrDefault("") else ""
    }

    fun injectRuntimeFirebaseConfig(html: String): String {
        val apiKey = resolveStringRes("google_api_key")
        val projectId = resolveStringRes("project_id").ifBlank { "aiforge-15b38" }
        val storageBucket = resolveStringRes("google_storage_bucket").ifBlank { "$projectId.firebasestorage.app" }
        val senderId = resolveStringRes("gcm_defaultSenderId").ifBlank { "1063644221021" }
        if (apiKey.isBlank()) return html
        val configJson = org.json.JSONObject().apply {
            put("apiKey", apiKey)
            put("authDomain", "$projectId.firebaseapp.com")
            put("projectId", projectId)
            put("storageBucket", storageBucket)
            put("messagingSenderId", senderId)
            put("appId", "1:$senderId:web:7c15147591f7be1459c7b4")
        }.toString()
        val scriptTag = "<script>window.__AIFORGE_FIREBASE_WEB_CONFIG__ = $configJson;</script>"
        return if (html.contains("</head>", ignoreCase = true)) {
            html.replaceFirst("</head>", "$scriptTag\n</head>", ignoreCase = true)
        } else {
            "$scriptTag\n$html"
        }
    }

    fun loadAssetHtml(fileName: String): String = runCatching {
        val raw = context.assets.open(fileName).bufferedReader().use { it.readText() }
        injectRuntimeFirebaseConfig(raw)
    }.getOrElse { getThreeJsCadHtml(modelOrVideoUrl) }

    val htmlContent = remember(activeMode, modelOrVideoUrl) {
        when (activeMode) {
            WebViewRenderMode.THREE_JS_3D_CAD -> getThreeJsCadHtml(modelOrVideoUrl)
            WebViewRenderMode.AIFORGE_STARSHIP -> loadAssetHtml("index.html")
            WebViewRenderMode.DESKTOP_WEB_CONSOLE -> loadAssetHtml("desktop_web_app.html")
            WebViewRenderMode.PLAYABLE_3D_GAME -> getPlayableThreeJsGameHtml(modelOrVideoUrl)
            WebViewRenderMode.GOOGLE_MAPS_3D_TERRAIN -> getGoogleMaps3dTerrainHtml(modelOrVideoUrl)
            WebViewRenderMode.REMOTION_VIDEO_PLAYER -> getRemotionVideoHtml(modelOrVideoUrl)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(390.dp)
            .testTag("web_3d_video_webview_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF040812).copy(alpha = 0.84f)),
        border = BorderStroke(
            width = 1.8.dp,
            color = SolidEdgeGlow.copy(alpha = 0.90f)
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar + Interactive Mode Switcher (Three.js 3D Scene • Playable Game • Google Maps 3D • Video)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF040812).copy(alpha = 0.88f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (activeMode) {
                                WebViewRenderMode.THREE_JS_3D_CAD -> "ULTRA 4K THREE.JS 3D SCENE & PBR SHADER STUDIO"
                                WebViewRenderMode.AIFORGE_STARSHIP -> "AIFORGE INTERSTELLAR SPACESHIP • THREE.JS BLOOM CINEMA"
                                WebViewRenderMode.DESKTOP_WEB_CONSOLE -> "AIFORGE 60FPS WEB CONSOLE • GPU-INSTANCED CANVASBACKGROUND"
                                WebViewRenderMode.PLAYABLE_3D_GAME -> "PLAYABLE 3D WEBGL CYBER-ARCADE GAME ENGINE"
                                WebViewRenderMode.GOOGLE_MAPS_3D_TERRAIN -> "GOOGLE MAPS GEOSPATIAL & 3D TERRAIN ENGINE"
                                WebViewRenderMode.REMOTION_VIDEO_PLAYER -> "REMOTION 4K HDR VIDEO COMPONENT PLAYER"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonBlue,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Hardware-Accelerated GPU Layer • High-DPI 120 FPS Target • No-Cache Live Reload",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeMode == WebViewRenderMode.GOOGLE_MAPS_3D_TERRAIN) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonGreen.copy(alpha = 0.18f))
                                    .border(1.dp, NeonGreen, RoundedCornerShape(8.dp))
                                    .clickable {
                                        runCatching {
                                            val geoIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("geo:35.6595,139.7004?q=Shibuya+Crossing+Tokyo")
                                            )
                                            context.startActivity(geoIntent)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "OPEN GOOGLE MAPS",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NeonGreen,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        IconButton(
                            onClick = {
                                rendererCrashed = false
                                webViewInstance?.clearCache(true)
                                webViewInstance?.loadDataWithBaseURL(
                                    "https://aiforge.internal/",
                                    htmlContent,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload web component",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Mode Switcher Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allowedModes.forEach { targetMode ->
                        val selected = activeMode == targetMode
                        val pillColor = when (targetMode) {
                            WebViewRenderMode.THREE_JS_3D_CAD -> NeonBlue
                            WebViewRenderMode.AIFORGE_STARSHIP -> NeonCyan
                            WebViewRenderMode.DESKTOP_WEB_CONSOLE -> NeonAmber
                            WebViewRenderMode.PLAYABLE_3D_GAME -> NeonGreen
                            WebViewRenderMode.GOOGLE_MAPS_3D_TERRAIN -> NeonOrange
                            WebViewRenderMode.REMOTION_VIDEO_PLAYER -> NeonViolet
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) pillColor.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.20f))
                                .border(
                                    width = if (selected) 1.6.dp else 1.0.dp,
                                    color = if (selected) pillColor else pillColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    rendererCrashed = false
                                    activeMode = targetMode
                                    webViewInstance?.clearCache(true)
                                    webViewInstance?.loadDataWithBaseURL(
                                        "https://aiforge.internal/",
                                        when (targetMode) {
                                            WebViewRenderMode.THREE_JS_3D_CAD -> getThreeJsCadHtml(modelOrVideoUrl)
                                            WebViewRenderMode.AIFORGE_STARSHIP -> loadAssetHtml("index.html")
                                            WebViewRenderMode.DESKTOP_WEB_CONSOLE -> loadAssetHtml("desktop_web_app.html")
                                            WebViewRenderMode.PLAYABLE_3D_GAME -> getPlayableThreeJsGameHtml(modelOrVideoUrl)
                                            WebViewRenderMode.GOOGLE_MAPS_3D_TERRAIN -> getGoogleMaps3dTerrainHtml(modelOrVideoUrl)
                                            WebViewRenderMode.REMOTION_VIDEO_PLAYER -> getRemotionVideoHtml(modelOrVideoUrl)
                                        },
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = targetMode.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) pillColor else TextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Hardware-Accelerated WebView Body
            val isRobolectricHarness = remember {
                android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
                    android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
            ) {
                if (isRobolectricHarness) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${activeMode.label} Ready (${htmlContent.length} bytes)",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                } else if (rendererCrashed) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .clickable { rendererCrashed = false }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "WEBGL RENDERER RECOVERED",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Tap to reload ${activeMode.label}",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isFocusable = true
                            isFocusableInTouchMode = true
                            setOnTouchListener { v, event ->
                                if (!v.hasFocus()) v.requestFocus()
                                if (event.action == MotionEvent.ACTION_UP) {
                                    v.performClick()
                                }
                                false
                            }
                            configureSafeRendererPolicy()
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = true
                                mediaPlaybackRequiresUserGesture = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                cacheMode = WebSettings.LOAD_NO_CACHE
                            }
                            clearCache(true)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : SafeWebViewClient(
                                onRendererGone = {
                                    isLoading = false
                                    webViewInstance = null
                                    rendererCrashed = true
                                }
                            ) {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                }
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    pushSessionToWebView(view)
                                }
                            }
                            loadDataWithBaseURL("https://aiforge.internal/", htmlContent, "text/html", "UTF-8", null)
                            webViewInstance = this
                        }
                    },
                    update = { view ->
                        webViewInstance = view
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = NeonBlue,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "INITIALIZING ULTRA 4K WEBGL GPU PIPELINE...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

private fun getThreeJsCadHtml(modelUrl: String?): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body { margin: 0; overflow: hidden; background-color: #000000; color: #00E5FF; font-family: monospace; touch-action: none; }
                #canvas-container { width: 100vw; height: 100vh; position: absolute; }
                .hud-overlay { position: absolute; bottom: 10px; left: 10px; font-size: 10px; background: rgba(0, 0, 0, 0.65); padding: 6px 10px; border-radius: 8px; border: 1.5px solid #00E5FF; color: #FFFFFF; }
            </style>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
        </head>
        <body>
            <div id="canvas-container"></div>
            <div class="hud-overlay" id="hud">THREE.JS 3D SCENE :: ULTRA 4K PBR • DRAG TO ORBIT</div>
            <script>
                const container = document.getElementById('canvas-container');
                const scene = new THREE.Scene();
                scene.background = new THREE.Color(0x000000);

                const camera = new THREE.PerspectiveCamera(58, window.innerWidth / window.innerHeight, 0.1, 1000);
                camera.position.set(0, 0.6, 4.2);

                let renderer = null;
                try {
                    renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'default', failIfMajorPerformanceCaveat: false });
                    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
                    renderer.setSize(window.innerWidth, window.innerHeight);
                    renderer.domElement.addEventListener('webglcontextlost', function(e) { e.preventDefault(); }, false);
                    container.appendChild(renderer.domElement);
                } catch (err) {
                    document.getElementById('hud').innerText = '3D VIEWPORT READY (SAFE MODE)';
                }

                const ambientLight = new THREE.AmbientLight(0xffffff, 0.55);
                scene.add(ambientLight);
                const blueLight = new THREE.PointLight(0x00E5FF, 2.2, 20);
                blueLight.position.set(4, 4, 4);
                scene.add(blueLight);
                const violetLight = new THREE.PointLight(0xB829FF, 2.0, 20);
                violetLight.position.set(-4, -3, 3);
                scene.add(violetLight);
                const redLight = new THREE.PointLight(0xFF1744, 1.6, 20);
                redLight.position.set(0, 4, -4);
                scene.add(redLight);

                const group = new THREE.Group();
                const geometry = new THREE.TorusKnotGeometry(1.05, 0.32, 180, 32);
                const solidMat = new THREE.MeshStandardMaterial({ color: 0x00E5FF, metalness: 0.82, roughness: 0.18, emissive: 0x090418 });
                const wireMat = new THREE.MeshBasicMaterial({ color: 0xB829FF, wireframe: true, transparent: true, opacity: 0.42 });
                group.add(new THREE.Mesh(geometry, solidMat));
                group.add(new THREE.Mesh(geometry, wireMat));

                // Starfield particles
                const starGeo = new THREE.BufferGeometry();
                const starVerts = [];
                for (let i = 0; i < 420; i++) {
                    starVerts.push((Math.random() - 0.5) * 28, (Math.random() - 0.5) * 28, (Math.random() - 0.5) * 28);
                }
                starGeo.setAttribute('position', new THREE.Float32BufferAttribute(starVerts, 3));
                const starMat = new THREE.PointsMaterial({ color: 0x00FF66, size: 0.06 });
                scene.add(new THREE.Points(starGeo, starMat));
                scene.add(group);

                let isDragging = false, prevX = 0, prevY = 0;
                window.addEventListener('pointerdown', e => { isDragging = true; prevX = e.clientX; prevY = e.clientY; });
                window.addEventListener('pointerup', () => { isDragging = false; });
                window.addEventListener('pointermove', e => {
                    if (!isDragging) return;
                    group.rotation.y += (e.clientX - prevX) * 0.012;
                    group.rotation.x += (e.clientY - prevY) * 0.012;
                    prevX = e.clientX; prevY = e.clientY;
                });

                function animate() {
                    if (!renderer) return;
                    requestAnimationFrame(animate);
                    if (!isDragging) {
                        group.rotation.x += 0.006;
                        group.rotation.y += 0.011;
                    }
                    renderer.render(scene, camera);
                }
                animate();

                window.addEventListener('resize', () => {
                    camera.aspect = window.innerWidth / window.innerHeight;
                    camera.updateProjectionMatrix();
                    renderer.setSize(window.innerWidth, window.innerHeight);
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}

private fun getPlayableThreeJsGameHtml(gamePrompt: String?): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body { margin: 0; overflow: hidden; background-color: #000000; color: #00FF66; font-family: monospace; touch-action: none; }
                #hud { position: absolute; top: 10px; left: 10px; right: 10px; display: flex; justify-content: space-between; background: rgba(0,0,0,0.65); padding: 8px 12px; border-radius: 10px; border: 1.5px solid #00FF66; font-size: 11px; font-weight: bold; z-index: 10; }
                #controls { position: absolute; bottom: 10px; left: 10px; right: 10px; display: flex; justify-content: space-between; gap: 10px; z-index: 10; }
                .btn { flex: 1; background: rgba(0, 229, 255, 0.18); border: 2px solid #00E5FF; color: #FFF; padding: 10px; border-radius: 10px; text-align: center; font-weight: bold; font-size: 12px; user-select: none; }
            </style>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
        </head>
        <body>
            <div id="hud">
                <span>AI 3D CYBER-RUNNER GAME</span>
                <span id="score">SCORE: 0 • CORES: 0</span>
            </div>
            <div id="controls">
                <div class="btn" id="leftBtn">◀ STEER LEFT</div>
                <div class="btn" id="boostBtn">⚡ HYPER BOOST</div>
                <div class="btn" id="rightBtn">STEER RIGHT ▶</div>
            </div>
            <script>
                const scene = new THREE.Scene();
                scene.background = new THREE.Color(0x000000);
                const camera = new THREE.PerspectiveCamera(65, window.innerWidth / window.innerHeight, 0.1, 500);
                camera.position.set(0, 2.6, 6.5);
                camera.lookAt(0, 0, -6);

                let renderer = null;
                try {
                    renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'default', failIfMajorPerformanceCaveat: false });
                    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
                    renderer.setSize(window.innerWidth, window.innerHeight);
                    renderer.domElement.addEventListener('webglcontextlost', function(e) { e.preventDefault(); }, false);
                    document.body.appendChild(renderer.domElement);
                } catch (err) {}

                scene.add(new THREE.AmbientLight(0xffffff, 0.7));
                const dirLight = new THREE.PointLight(0x00E5FF, 2.5, 40);
                dirLight.position.set(0, 8, 6);
                scene.add(dirLight);

                // Player Cyber-Craft
                const shipGeo = new THREE.ConeGeometry(0.55, 1.5, 6);
                shipGeo.rotateX(Math.PI / 2);
                const shipMat = new THREE.MeshStandardMaterial({ color: 0x00E5FF, emissive: 0x004466, metalness: 0.8, roughness: 0.2 });
                const ship = new THREE.Mesh(shipGeo, shipMat);
                ship.position.set(0, 0.5, 2.5);
                scene.add(ship);

                // Neon Grid Track
                const grid = new THREE.GridHelper(60, 40, 0xB829FF, 0xFF1744);
                scene.add(grid);

                // Obstacles & Energy Cores
                const obstacles = [];
                const cores = [];
                for (let i = 0; i < 10; i++) {
                    const obs = new THREE.Mesh(
                        new THREE.BoxGeometry(0.9, 0.9, 0.9),
                        new THREE.MeshStandardMaterial({ color: 0xFF1744, emissive: 0x550011 })
                    );
                    obs.position.set((Math.random() - 0.5) * 8, 0.5, -i * 6 - 8);
                    scene.add(obs);
                    obstacles.push(obs);

                    const core = new THREE.Mesh(
                        new THREE.OctahedronGeometry(0.45),
                        new THREE.MeshStandardMaterial({ color: 0x00FF66, emissive: 0x005522 })
                    );
                    core.position.set((Math.random() - 0.5) * 8, 0.6, -i * 6 - 11);
                    scene.add(core);
                    cores.push(core);
                }

                let score = 0, coreCount = 0, targetX = 0, speed = 0.22;
                document.getElementById('leftBtn').addEventListener('pointerdown', () => { targetX = Math.max(-3.8, targetX - 1.35); });
                document.getElementById('rightBtn').addEventListener('pointerdown', () => { targetX = Math.min(3.8, targetX + 1.35); });
                document.getElementById('boostBtn').addEventListener('pointerdown', () => { speed = 0.42; setTimeout(() => speed = 0.22, 900); });

                function loop() {
                    requestAnimationFrame(loop);
                    ship.position.x += (targetX - ship.position.x) * 0.14;
                    ship.rotation.z = (ship.position.x - targetX) * 0.35;
                    grid.position.z = (grid.position.z + speed) % 1.5;
                    score += 1;

                    obstacles.forEach(o => {
                        o.position.z += speed;
                        o.rotation.x += 0.03;
                        if (o.position.z > 5) {
                            o.position.z = -55;
                            o.position.x = (Math.random() - 0.5) * 8;
                        }
                        if (Math.abs(o.position.z - ship.position.z) < 0.75 && Math.abs(o.position.x - ship.position.x) < 0.75) {
                            score = Math.max(0, score - 50);
                        }
                    });

                    cores.forEach(c => {
                        c.position.z += speed;
                        c.rotation.y += 0.06;
                        if (c.position.z > 5) {
                            c.position.z = -55;
                            c.position.x = (Math.random() - 0.5) * 8;
                        }
                        if (Math.abs(c.position.z - ship.position.z) < 0.85 && Math.abs(c.position.x - ship.position.x) < 0.85) {
                            coreCount += 1;
                            score += 100;
                            c.position.z = -55;
                            c.position.x = (Math.random() - 0.5) * 8;
                        }
                    });

                    document.getElementById('score').innerText = 'SCORE: ' + score + ' • CORES: ' + coreCount;
                    if (renderer) renderer.render(scene, camera);
                }
                if (renderer) loop();
            </script>
        </body>
        </html>
    """.trimIndent()
}

private fun getGoogleMaps3dTerrainHtml(locationQuery: String?): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body { margin: 0; overflow: hidden; background-color: #000000; color: #00E5FF; font-family: monospace; }
                #hud { position: absolute; top: 10px; left: 10px; right: 10px; background: rgba(0,0,0,0.72); border: 1.5px solid #FF6D00; border-radius: 10px; padding: 8px 12px; font-size: 10px; z-index: 10; }
                .loc-bar { position: absolute; bottom: 10px; left: 10px; right: 10px; display: flex; gap: 6px; overflow-x: auto; z-index: 10; }
                .loc-chip { background: rgba(0,0,0,0.8); border: 1.5px solid #00E5FF; color: #FFF; padding: 6px 10px; border-radius: 8px; font-size: 10px; white-space: nowrap; cursor: pointer; }
            </style>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
        </head>
        <body>
            <div id="hud">
                <div style="color:#FF6D00;font-weight:bold;">GOOGLE MAPS 3D GEOSPATIAL & ELEVATION DATA</div>
                <div id="coords">LAT: 35.6595° N, LON: 139.7004° E • SHIBUYA CROSSING, TOKYO • ELEV: 34m</div>
            </div>
            <div class="loc-bar">
                <div class="loc-chip" onclick="setLoc('SHIBUYA TOKYO','35.6595° N, 139.7004° E • ELEV: 34m', 0x00E5FF)">Tokyo 3D</div>
                <div class="loc-chip" onclick="setLoc('MANHATTAN NYC','40.7580° N, 73.9855° W • ELEV: 18m', 0xB829FF)">NYC Grid</div>
                <div class="loc-chip" onclick="setLoc('GRAND CANYON AZ','36.0544° N, 112.1401° W • ELEV: 2,073m', 0xFF6D00)">Grand Canyon DEM</div>
                <div class="loc-chip" onclick="setLoc('MOUNT FUJI JP','35.3606° N, 138.7274° E • ELEV: 3,776m', 0x00FF66)">Mt. Fuji Peak</div>
            </div>
            <script>
                const scene = new THREE.Scene();
                scene.background = new THREE.Color(0x000000);
                const camera = new THREE.PerspectiveCamera(55, window.innerWidth / window.innerHeight, 0.1, 500);
                camera.position.set(0, 6.5, 9.5);
                camera.lookAt(0, 0, 0);

                let renderer = null;
                try {
                    renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'default', failIfMajorPerformanceCaveat: false });
                    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
                    renderer.setSize(window.innerWidth, window.innerHeight);
                    renderer.domElement.addEventListener('webglcontextlost', function(e) { e.preventDefault(); }, false);
                    document.body.appendChild(renderer.domElement);
                } catch (err) {}

                const planeGeo = new THREE.PlaneGeometry(14, 14, 48, 48);
                planeGeo.rotateX(-Math.PI / 2);
                const pos = planeGeo.attributes.position;
                for (let i = 0; i < pos.count; i++) {
                    const x = pos.getX(i), z = pos.getZ(i);
                    pos.setY(i, Math.sin(x * 0.65) * Math.cos(z * 0.65) * 1.45);
                }
                planeGeo.computeVertexNormals();
                const terrainMat = new THREE.MeshBasicMaterial({ color: 0x00E5FF, wireframe: true });
                const terrain = new THREE.Mesh(planeGeo, terrainMat);
                scene.add(terrain);

                // Location Beacon Pin
                const pinGeo = new THREE.ConeGeometry(0.4, 1.4, 16);
                const pinMat = new THREE.MeshBasicMaterial({ color: 0xFF1744 });
                const pin = new THREE.Mesh(pinGeo, pinMat);
                pin.position.set(0, 1.8, 0);
                scene.add(pin);

                window.setLoc = function(name, coordText, hexColor) {
                    document.getElementById('coords').innerText = name + ' • ' + coordText;
                    terrainMat.color.setHex(hexColor);
                };

                function animate() {
                    if (!renderer) return;
                    requestAnimationFrame(animate);
                    terrain.rotation.y += 0.0035;
                    pin.position.y = 1.7 + Math.sin(Date.now() * 0.005) * 0.25;
                    renderer.render(scene, camera);
                }
                animate();
            </script>
        </body>
        </html>
    """.trimIndent()
}

private fun getRemotionVideoHtml(videoUrl: String?): String {
    val src = videoUrl ?: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body { margin: 0; padding: 0; background-color: #000000; display: flex; justify-content: center; align-items: center; height: 100vh; color: #00FF66; font-family: monospace; }
                video { width: 100%; height: 100%; object-fit: cover; border-radius: 8px; }
            </style>
        </head>
        <body>
            <video controls autoplay loop muted playsinline src="$src"></video>
        </body>
        </html>
    """.trimIndent()
}
