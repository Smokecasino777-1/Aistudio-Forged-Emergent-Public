package com.example.viewer3d

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Build
import android.util.Base64
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import com.example.ui.components.SafeWebViewClient
import com.example.ui.components.configureSafeRendererPolicy
import com.example.ui.components.safeDisposeWebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Three.js WebGL 3D STL Model Viewer Component.
 *
 * Displays ASCII and Binary `.stl` files via Three.js (`THREE.WebGLRenderer`, custom
 * `STLLoader` binary + ASCII geometry parser, PBR lighting, and print-bed grid) with:
 * - Touch/pointer orbit rotation & pinch/wheel zoom inside the 3D viewport
 * - Dedicated Rotation (Rotate Left / Rotate Right / Auto-Rotate), Zoom In / Out / Slider,
 *   Wireframe toggle, and Reset Camera controls
 * - Offline Canvas-2D WebGL fallback inside the WebView if WebGL/CDN is unreachable, plus
 *   a fast native Compose Canvas fallback when running under Robolectric JVM tests.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeJsStlModelViewer(
    mesh: Mesh3D? = null,
    stlFilePath: String = "",
    stlBytes: ByteArray? = null,
    modelTitle: String = mesh?.name ?: "STL 3D Model",
    zoomScale: Float = 1.0f,
    onZoomScaleChange: ((Float) -> Unit)? = null,
    isWireframe: Boolean = false,
    onWireframeChange: ((Boolean) -> Unit)? = null,
    isAutoRotating: Boolean = true,
    onAutoRotatingChange: ((Boolean) -> Unit)? = null,
    rotX: Float = -0.3f,
    rotY: Float = 0.5f,
    onRotationChange: ((Float, Float) -> Unit)? = null,
    viewportHeight: Dp = 290.dp,
    showControlBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    var internalZoom by remember { mutableFloatStateOf(zoomScale.coerceIn(0.4f, 3.0f)) }
    var internalWireframe by remember { mutableStateOf(isWireframe) }
    var internalAutoRotate by remember { mutableStateOf(isAutoRotating) }
    var internalRotX by remember { mutableFloatStateOf(rotX) }
    var internalRotY by remember { mutableFloatStateOf(rotY) }

    LaunchedEffect(zoomScale) { internalZoom = zoomScale.coerceIn(0.4f, 3.0f) }
    LaunchedEffect(isWireframe) { internalWireframe = isWireframe }
    LaunchedEffect(isAutoRotating) { internalAutoRotate = isAutoRotating }
    LaunchedEffect(rotX) { internalRotX = rotX }
    LaunchedEffect(rotY) { internalRotY = rotY }

    val effectiveZoom = if (onZoomScaleChange != null) zoomScale.coerceIn(0.4f, 3.0f) else internalZoom
    val effectiveWireframe = if (onWireframeChange != null) isWireframe else internalWireframe
    val effectiveAutoRotate = if (onAutoRotatingChange != null) isAutoRotating else internalAutoRotate
    val effectiveRotX = if (onRotationChange != null) rotX else internalRotX
    val effectiveRotY = if (onRotationChange != null) rotY else internalRotY

    fun updateZoom(newZoom: Float) {
        val clamped = newZoom.coerceIn(0.4f, 3.0f)
        internalZoom = clamped
        onZoomScaleChange?.invoke(clamped)
    }

    fun updateWireframe(enabled: Boolean) {
        internalWireframe = enabled
        onWireframeChange?.invoke(enabled)
    }

    fun updateAutoRotate(enabled: Boolean) {
        internalAutoRotate = enabled
        onAutoRotatingChange?.invoke(enabled)
    }

    fun updateRotation(newX: Float, newY: Float) {
        internalRotX = newX
        internalRotY = newY
        onRotationChange?.invoke(newX, newY)
    }

    val isRobolectric = remember {
        runCatching {
            Build.FINGERPRINT?.contains("robolectric", ignoreCase = true) == true ||
                Build.MODEL?.contains("robolectric", ignoreCase = true) == true
        }.getOrDefault(false)
    }

    // Resolve STL raw bytes (supports Binary & ASCII .stl files as well as in-memory Mesh3D)
    val resolvedStlBytes = remember(mesh?.id, mesh?.facets?.size, stlFilePath, stlBytes) {
        when {
            stlBytes != null && stlBytes.isNotEmpty() -> stlBytes
            stlFilePath.isNotBlank() && File(stlFilePath).let { it.exists() && it.length() > 32L } -> {
                runCatching { File(stlFilePath).readBytes() }.getOrNull()
                    ?: (mesh ?: PresetMeshes.createDroneMesh()).toAsciiStl().toByteArray(Charsets.UTF_8)
            }
            mesh != null -> mesh.toAsciiStl().toByteArray(Charsets.UTF_8)
            else -> PresetMeshes.createDroneMesh().toAsciiStl().toByteArray(Charsets.UTF_8)
        }
    }

    val fallbackMesh = remember(mesh?.id, mesh?.facets?.size, stlFilePath, resolvedStlBytes.size) {
        mesh ?: runCatching {
            PresetMeshes.parseBinaryOrAsciiStl(resolvedStlBytes, name = modelTitle)
        }.getOrElse { PresetMeshes.createDroneMesh() }
    }

    val stlBase64 = remember(resolvedStlBytes) {
        Base64.encodeToString(resolvedStlBytes, Base64.NO_WRAP)
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webPageReady by remember { mutableStateOf(false) }
    var rendererCrashed by remember { mutableStateOf(false) }

    fun evalJs(script: String) {
        webViewRef?.post {
            runCatching { webViewRef?.evaluateJavascript(script, null) }
        }
    }

    // Push STL mesh payload whenever the selected STL changes or WebView finishes loading
    LaunchedEffect(webPageReady, stlBase64) {
        if (webPageReady && !isRobolectric) {
            evalJs("window.stlViewerApi && window.stlViewerApi.loadStlBase64('$stlBase64');")
            evalJs("window.stlViewerApi && window.stlViewerApi.setZoom(${String.format(Locale.US, "%.3f", effectiveZoom)});")
            evalJs("window.stlViewerApi && window.stlViewerApi.setWireframe($effectiveWireframe);")
            evalJs("window.stlViewerApi && window.stlViewerApi.setAutoRotate($effectiveAutoRotate);")
        }
    }

    LaunchedEffect(webPageReady, effectiveZoom) {
        if (webPageReady && !isRobolectric) {
            evalJs("window.stlViewerApi && window.stlViewerApi.setZoom(${String.format(Locale.US, "%.3f", effectiveZoom)});")
        }
    }

    LaunchedEffect(webPageReady, effectiveWireframe) {
        if (webPageReady && !isRobolectric) {
            evalJs("window.stlViewerApi && window.stlViewerApi.setWireframe($effectiveWireframe);")
        }
    }

    LaunchedEffect(webPageReady, effectiveAutoRotate) {
        if (webPageReady && !isRobolectric) {
            evalJs("window.stlViewerApi && window.stlViewerApi.setAutoRotate($effectiveAutoRotate);")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.evaluateJavascript("window.stlViewerApi && window.stlViewerApi.dispose();", null)
                }
                safeDisposeWebView(wv)
            }
            webViewRef = null
        }
    }

    val viewerHtml = remember { buildThreeJsStlViewerHtml() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threejs_stl_viewer_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(viewportHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF060A17))
                .border(1.5.dp, NeonCyan.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
        ) {
            if (isRobolectric || rendererCrashed) {
                // Fast native Canvas fallback in JVM Robolectric tests or if Chromium WebView renderer exited
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                updateAutoRotate(false)
                                updateRotation(
                                    (effectiveRotX + dragAmount.y * 0.01f).coerceIn(-1.4f, 1.4f),
                                    effectiveRotY + dragAmount.x * 0.012f
                                )
                            }
                        }
                        .testTag("threejs_stl_fallback_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = Color(0xFF060A17))
                        val gridSize = 8
                        for (i in 0..gridSize) {
                            val lineX = size.width * (i.toFloat() / gridSize)
                            drawLine(
                                color = Color.White.copy(alpha = 0.06f),
                                start = Offset(lineX, 0f),
                                end = Offset(lineX, size.height),
                                strokeWidth = 1f
                            )
                        }
                        renderStlMesh(
                            scope = this,
                            mesh = fallbackMesh,
                            rotX = effectiveRotX,
                            rotY = effectiveRotY,
                            scale = effectiveZoom,
                            isWireframe = effectiveWireframe,
                            primaryColor = NeonCyan,
                            secondaryColor = NeonMagenta
                        )
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            configureSafeRendererPolicy()
                            setBackgroundColor(AndroidColor.parseColor("#060A17"))
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                cacheMode = WebSettings.LOAD_DEFAULT
                                allowFileAccess = false
                                allowContentAccess = false
                                builtInZoomControls = false
                                displayZoomControls = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : SafeWebViewClient(
                                onRendererGone = {
                                    webPageReady = false
                                    webViewRef = null
                                    rendererCrashed = true
                                }
                            ) {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    webPageReady = true
                                    view?.evaluateJavascript(
                                        "window.stlViewerApi && window.stlViewerApi.loadStlBase64('$stlBase64');",
                                        null
                                    )
                                }
                            }
                            // Prevent parent vertical scroll from hijacking 3D orbit drag gestures
                            setOnTouchListener { v, event ->
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                false
                            }
                            loadDataWithBaseURL(
                                "https://aiforge.local/",
                                viewerHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("threejs_stl_webview")
                )
            }

            // Top-left Three.js STL Engine & Model Badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color(0xCC070C1B), RoundedCornerShape(8.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ViewInAr,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "THREE.JS STL • ${modelTitle.take(18).uppercase()}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Top-right Live Zoom Percentage Pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(Color(0xCC070C1B), RoundedCornerShape(8.dp))
                    .border(1.dp, NeonViolet.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${(effectiveZoom * 100f).roundToInt()}% ZOOM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonLime,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("stl_viewer_zoom_badge")
                )
            }

            // Bottom-left Interactive Gesture Hint
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(Color(0xB3070C1B), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Drag to Rotate • Pinch / Buttons to Zoom",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }

        if (showControlBar) {
            Surface(
                color = CyberSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stl_viewer_controls_bar")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Rotation, Wireframe & Reset Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                updateAutoRotate(false)
                                updateRotation(effectiveRotX, effectiveRotY - 0.35f)
                                evalJs("window.stlViewerApi && window.stlViewerApi.nudgeRotation(-0.35, 0);")
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_rotate_left_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.RotateLeft,
                                contentDescription = "Rotate model left",
                                tint = NeonCyan
                            )
                        }

                        IconButton(
                            onClick = {
                                updateAutoRotate(false)
                                updateRotation(effectiveRotX, effectiveRotY + 0.35f)
                                evalJs("window.stlViewerApi && window.stlViewerApi.nudgeRotation(0.35, 0);")
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_rotate_right_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                contentDescription = "Rotate model right",
                                tint = NeonCyan
                            )
                        }

                        IconButton(
                            onClick = { updateAutoRotate(!effectiveAutoRotate) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_autorotate_button")
                        ) {
                            Icon(
                                imageVector = if (effectiveAutoRotate) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (effectiveAutoRotate) "Pause auto-rotation" else "Start auto-rotation",
                                tint = if (effectiveAutoRotate) NeonLime else TextPrimary
                            )
                        }

                        IconButton(
                            onClick = { updateWireframe(!effectiveWireframe) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_wireframe_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = if (effectiveWireframe) "Switch to solid shading" else "Switch to wireframe mode",
                                tint = if (effectiveWireframe) NeonMagenta else TextSecondary
                            )
                        }

                        IconButton(
                            onClick = {
                                updateZoom(1.0f)
                                updateRotation(-0.3f, 0.5f)
                                updateAutoRotate(true)
                                evalJs("window.stlViewerApi && window.stlViewerApi.resetCamera();")
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset 3D camera",
                                tint = NeonLime
                            )
                        }
                    }

                    // Zoom Controls Row (Zoom Out button + Smooth Slider + Zoom In button)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { updateZoom(effectiveZoom - 0.25f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomOut,
                                contentDescription = "Zoom out 3D model",
                                tint = NeonCyan
                            )
                        }

                        Slider(
                            value = effectiveZoom,
                            onValueChange = { updateZoom(it) },
                            valueRange = 0.4f..3.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonLime,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = CyberBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stl_viewer_zoom_slider")
                        )

                        IconButton(
                            onClick = { updateZoom(effectiveZoom + 0.25f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stl_viewer_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Zoom in 3D model",
                                tint = NeonCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildThreeJsStlViewerHtml(): String = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no" />
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body {
      width: 100%; height: 100%; overflow: hidden;
      background: radial-gradient(circle at 50% 35%, #121B36 0%, #060A17 75%);
      touch-action: none;
      user-select: none;
      -webkit-user-select: none;
    }
    #viewport {
      width: 100%; height: 100%;
      position: relative;
      opacity: 0;
      transition: opacity 0.35s ease;
    }
    #viewport.ready { opacity: 1; }
    canvas { display: block; width: 100%; height: 100%; }
  </style>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
</head>
<body>
  <div id="viewport"></div>
  <script>
    (function() {
      const container = document.getElementById('viewport');
      let state = {
        rotX: 0.32,
        rotY: 0.55,
        targetRotX: 0.32,
        targetRotY: 0.55,
        zoom: 1.0,
        targetZoom: 1.0,
        autoRotate: true,
        wireframe: false,
        disposed: false
      };

      let renderer = null, scene = null, camera = null, modelGroup = null, currentMesh = null;
      let fallbackCanvas = null, fallbackCtx = null, fallbackTris = [];
      let rafId = null;

      function base64ToArrayBuffer(b64) {
        const binaryStr = atob(b64);
        const len = binaryStr.length;
        const bytes = new Uint8Array(len);
        for (let i = 0; i < len; i++) bytes[i] = binaryStr.charCodeAt(i);
        return bytes.buffer;
      }

      // Universal Binary + ASCII STL Parser -> { positions: Float32Array, normals: Float32Array }
      function parseStlBuffer(buffer) {
        const view = new DataView(buffer);
        const byteLen = buffer.byteLength;
        let isBinary = false;
        if (byteLen > 84) {
          const triCount = view.getUint32(80, true);
          if (triCount > 0 && triCount < 500000 && 84 + triCount * 50 === byteLen) {
            isBinary = true;
          }
        }
        if (isBinary) {
          const triCount = view.getUint32(80, true);
          const positions = new Float32Array(triCount * 9);
          const normals = new Float32Array(triCount * 9);
          let offset = 84;
          for (let i = 0; i < triCount; i++) {
            const nx = view.getFloat32(offset, true);
            const ny = view.getFloat32(offset + 4, true);
            const nz = view.getFloat32(offset + 8, true);
            offset += 12;
            for (let v = 0; v < 3; v++) {
              const idx = i * 9 + v * 3;
              positions[idx] = view.getFloat32(offset, true);
              positions[idx + 1] = view.getFloat32(offset + 4, true);
              positions[idx + 2] = view.getFloat32(offset + 8, true);
              normals[idx] = nx;
              normals[idx + 1] = ny;
              normals[idx + 2] = nz;
              offset += 12;
            }
            offset += 2;
          }
          return { positions, normals };
        }

        // ASCII STL parser
        const text = new TextDecoder('utf-8').decode(buffer);
        const lines = text.split(/\r?\n/);
        const posArr = [];
        const normArr = [];
        let curNormal = [0, 0, 1];
        let curVerts = [];
        for (let i = 0; i < lines.length; i++) {
          const line = lines[i].trim();
          if (line.startsWith('facet normal')) {
            const p = line.split(/\s+/);
            if (p.length >= 5) {
              curNormal = [parseFloat(p[2]) || 0, parseFloat(p[3]) || 0, parseFloat(p[4]) || 1];
            }
          } else if (line.startsWith('vertex')) {
            const p = line.split(/\s+/);
            if (p.length >= 4) {
              curVerts.push([parseFloat(p[1]) || 0, parseFloat(p[2]) || 0, parseFloat(p[3]) || 0]);
            }
          } else if (line.startsWith('endfacet')) {
            if (curVerts.length >= 3) {
              for (let v = 0; v < 3; v++) {
                posArr.push(curVerts[v][0], curVerts[v][1], curVerts[v][2]);
                normArr.push(curNormal[0], curNormal[1], curNormal[2]);
              }
            }
            curVerts = [];
          }
        }
        return {
          positions: new Float32Array(posArr),
          normals: new Float32Array(normArr)
        };
      }

      function initThree() {
        if (typeof window.THREE === 'undefined') return false;
        try {
          renderer = new THREE.WebGLRenderer({ antialias: false, alpha: true, powerPreference: 'default', failIfMajorPerformanceCaveat: false });
          renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
          renderer.setSize(container.clientWidth || 360, container.clientHeight || 280);
          renderer.domElement.addEventListener('webglcontextlost', function(e) {
            e.preventDefault();
            renderer = null;
            initFallback2D();
          }, false);
          container.innerHTML = '';
          container.appendChild(renderer.domElement);

          scene = new THREE.Scene();
          camera = new THREE.PerspectiveCamera(42, (container.clientWidth || 360) / (container.clientHeight || 280), 0.1, 100);
          camera.position.set(0, 0.7, 4.2);
          camera.lookAt(0, 0, 0);

          const ambient = new THREE.AmbientLight(0x88ccff, 0.65);
          scene.add(ambient);

          const keyLight = new THREE.DirectionalLight(0x00f0ff, 1.35);
          keyLight.position.set(4, 6, 5);
          scene.add(keyLight);

          const rimLight = new THREE.DirectionalLight(0xd946ef, 0.95);
          rimLight.position.set(-5, 3, -4);
          scene.add(rimLight);

          const fillLight = new THREE.PointLight(0x39ff14, 0.45, 20);
          fillLight.position.set(0, -3, 3);
          scene.add(fillLight);

          const grid = new THREE.GridHelper(6, 14, 0x00f0ff, 0x1e293b);
          grid.position.y = -1.25;
          grid.material.opacity = 0.35;
          grid.material.transparent = true;
          scene.add(grid);

          modelGroup = new THREE.Group();
          scene.add(modelGroup);
          return true;
        } catch (e) {
          renderer = null;
          return false;
        }
      }

      function initFallback2D() {
        container.innerHTML = '';
        fallbackCanvas = document.createElement('canvas');
        fallbackCanvas.width = container.clientWidth || 360;
        fallbackCanvas.height = container.clientHeight || 280;
        container.appendChild(fallbackCanvas);
        fallbackCtx = fallbackCanvas.getContext('2d');
      }

      function setGeometryFromParsed(parsed) {
        if (!parsed || parsed.positions.length < 9) return;

        // Normalize & center coordinates
        let minX = Infinity, minY = Infinity, minZ = Infinity;
        let maxX = -Infinity, maxY = -Infinity, maxZ = -Infinity;
        for (let i = 0; i < parsed.positions.length; i += 3) {
          const x = parsed.positions[i], y = parsed.positions[i + 1], z = parsed.positions[i + 2];
          if (x < minX) minX = x; if (x > maxX) maxX = x;
          if (y < minY) minY = y; if (y > maxY) maxY = y;
          if (z < minZ) minZ = z; if (z > maxZ) maxZ = z;
        }
        const cx = (minX + maxX) * 0.5;
        const cy = (minY + maxY) * 0.5;
        const cz = (minZ + maxZ) * 0.5;
        const maxSpan = Math.max(maxX - minX, maxY - minY, maxZ - minZ, 0.001);
        const normScale = 2.2 / maxSpan;

        const centeredPos = new Float32Array(parsed.positions.length);
        for (let i = 0; i < parsed.positions.length; i += 3) {
          centeredPos[i] = (parsed.positions[i] - cx) * normScale;
          centeredPos[i + 1] = (parsed.positions[i + 1] - cy) * normScale;
          centeredPos[i + 2] = (parsed.positions[i + 2] - cz) * normScale;
        }

        if (renderer && scene && modelGroup) {
          if (currentMesh) {
            modelGroup.remove(currentMesh);
            if (currentMesh.geometry) currentMesh.geometry.dispose();
            if (currentMesh.material) currentMesh.material.dispose();
            currentMesh = null;
          }
          const geom = new THREE.BufferGeometry();
          geom.setAttribute('position', new THREE.BufferAttribute(centeredPos, 3));
          geom.computeVertexNormals();

          const mat = new THREE.MeshStandardMaterial({
            color: 0x00e5ff,
            emissive: 0x101830,
            metalness: 0.42,
            roughness: 0.28,
            flatShading: true,
            wireframe: state.wireframe,
            side: THREE.DoubleSide
          });
          currentMesh = new THREE.Mesh(geom, mat);
          modelGroup.add(currentMesh);
        } else {
          // Populate 2D canvas projection triangles for offline fallback
          fallbackTris = [];
          for (let i = 0; i < centeredPos.length; i += 9) {
            fallbackTris.push([
              [centeredPos[i], centeredPos[i + 1], centeredPos[i + 2]],
              [centeredPos[i + 3], centeredPos[i + 4], centeredPos[i + 5]],
              [centeredPos[i + 6], centeredPos[i + 7], centeredPos[i + 8]]
            ]);
          }
        }
        container.classList.add('ready');
      }

      function renderFallbackFrame() {
        if (!fallbackCtx || !fallbackCanvas) return;
        const w = fallbackCanvas.width, h = fallbackCanvas.height;
        fallbackCtx.clearRect(0, 0, w, h);
        const scale = Math.min(w, h) * 0.34 * state.zoom;
        const cosX = Math.cos(state.rotX), sinX = Math.sin(state.rotX);
        const cosY = Math.cos(state.rotY), sinY = Math.sin(state.rotY);

        function proj(v) {
          const x1 = v[0] * cosY + v[2] * sinY;
          const z1 = -v[0] * sinY + v[2] * cosY;
          const y2 = v[1] * cosX - z1 * sinX;
          const z2 = v[1] * sinX + z1 * cosX;
          const d = 4.2 / Math.max(1.2, 4.2 - z2);
          return [w * 0.5 + x1 * scale * d, h * 0.5 - y2 * scale * d, z2];
        }

        const projected = fallbackTris.map(tri => {
          const p0 = proj(tri[0]), p1 = proj(tri[1]), p2 = proj(tri[2]);
          return { p0, p1, p2, z: (p0[2] + p1[2] + p2[2]) / 3 };
        }).sort((a, b) => a.z - b.z);

        for (let i = 0; i < projected.length; i++) {
          const t = projected[i];
          fallbackCtx.beginPath();
          fallbackCtx.moveTo(t.p0[0], t.p0[1]);
          fallbackCtx.lineTo(t.p1[0], t.p1[1]);
          fallbackCtx.lineTo(t.p2[0], t.p2[1]);
          fallbackCtx.closePath();
          if (state.wireframe) {
            fallbackCtx.strokeStyle = 'rgba(0, 229, 255, 0.85)';
            fallbackCtx.lineWidth = 1.2;
            fallbackCtx.stroke();
          } else {
            const shade = Math.max(0.25, Math.min(1, 0.55 + t.z * 0.25));
            fallbackCtx.fillStyle = 'rgba(' + Math.round(shade * 20) + ',' + Math.round(160 * shade) + ',' + Math.round(235 * shade) + ',0.9)';
            fallbackCtx.fill();
            fallbackCtx.strokeStyle = 'rgba(184, 41, 255, 0.35)';
            fallbackCtx.lineWidth = 0.8;
            fallbackCtx.stroke();
          }
        }
      }

      // Pointer Drag Orbit Rotation + Pinch-to-Zoom + Wheel Zoom
      let dragging = false, lastX = 0, lastY = 0, lastPinchDist = 0;
      container.addEventListener('pointerdown', (e) => {
        dragging = true;
        lastX = e.clientX;
        lastY = e.clientY;
        state.autoRotate = false;
      });
      window.addEventListener('pointermove', (e) => {
        if (!dragging) return;
        const dx = e.clientX - lastX;
        const dy = e.clientY - lastY;
        lastX = e.clientX;
        lastY = e.clientY;
        state.targetRotY += dx * 0.012;
        state.targetRotX = Math.max(-1.45, Math.min(1.45, state.targetRotX + dy * 0.012));
      });
      window.addEventListener('pointerup', () => { dragging = false; });
      container.addEventListener('wheel', (e) => {
        e.preventDefault();
        const factor = e.deltaY > 0 ? 0.9 : 1.1;
        state.targetZoom = Math.max(0.4, Math.min(3.0, state.targetZoom * factor));
      }, { passive: false });
      container.addEventListener('touchmove', (e) => {
        if (e.touches && e.touches.length === 2) {
          const dx = e.touches[0].clientX - e.touches[1].clientX;
          const dy = e.touches[0].clientY - e.touches[1].clientY;
          const dist = Math.hypot(dx, dy);
          if (lastPinchDist > 0) {
            state.targetZoom = Math.max(0.4, Math.min(3.0, state.targetZoom * (dist / lastPinchDist)));
          }
          lastPinchDist = dist;
        }
      }, { passive: true });
      container.addEventListener('touchend', () => { lastPinchDist = 0; });

      function animate() {
        if (state.disposed) return;
        rafId = requestAnimationFrame(animate);
        if (state.autoRotate && !dragging) {
          state.targetRotY += 0.012;
        }
        state.rotX += (state.targetRotX - state.rotX) * 0.16;
        state.rotY += (state.targetRotY - state.rotY) * 0.16;
        state.zoom += (state.targetZoom - state.zoom) * 0.16;

        if (renderer && scene && camera && modelGroup) {
          modelGroup.rotation.x = state.rotX;
          modelGroup.rotation.y = state.rotY;
          camera.position.z = 4.2 / state.zoom;
          camera.position.y = 0.7 / state.zoom;
          camera.lookAt(0, 0, 0);
          renderer.render(scene, camera);
        } else {
          renderFallbackFrame();
        }
      }

      window.addEventListener('resize', () => {
        const w = container.clientWidth || 360;
        const h = container.clientHeight || 280;
        if (renderer && camera) {
          camera.aspect = w / h;
          camera.updateProjectionMatrix();
          renderer.setSize(w, h);
        } else if (fallbackCanvas) {
          fallbackCanvas.width = w;
          fallbackCanvas.height = h;
        }
      });

      const hasWebGl = initThree();
      if (!hasWebGl) initFallback2D();
      animate();

      window.stlViewerApi = {
        loadStlBase64: function(b64) {
          try {
            const buf = base64ToArrayBuffer(b64);
            const parsed = parseStlBuffer(buf);
            setGeometryFromParsed(parsed);
          } catch (err) {
            console.error('STL parse error:', err);
          }
        },
        setZoom: function(z) {
          state.targetZoom = Math.max(0.4, Math.min(3.0, parseFloat(z) || 1.0));
        },
        nudgeRotation: function(dy, dx) {
          state.autoRotate = false;
          state.targetRotY += (parseFloat(dy) || 0);
          state.targetRotX = Math.max(-1.45, Math.min(1.45, state.targetRotX + (parseFloat(dx) || 0)));
        },
        setAutoRotate: function(enabled) {
          state.autoRotate = !!enabled;
        },
        setWireframe: function(enabled) {
          state.wireframe = !!enabled;
          if (currentMesh && currentMesh.material) {
            currentMesh.material.wireframe = state.wireframe;
          }
        },
        resetCamera: function() {
          state.targetRotX = 0.32;
          state.targetRotY = 0.55;
          state.targetZoom = 1.0;
          state.autoRotate = true;
        },
        dispose: function() {
          state.disposed = true;
          if (rafId) cancelAnimationFrame(rafId);
          if (currentMesh) {
            if (currentMesh.geometry) currentMesh.geometry.dispose();
            if (currentMesh.material) currentMesh.material.dispose();
          }
          if (renderer) renderer.dispose();
        }
      };
    })();
  </script>
</body>
</html>
""".trimIndent()
