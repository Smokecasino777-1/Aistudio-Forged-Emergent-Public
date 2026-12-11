package com.example.viewer3d

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ai.Art3DLightingRig
import com.example.ai.Art3DMaterial
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interactive Three.js WebGL PBR 3D Art & Image-to-3D Stage.
 *
 * Takes a photorealistic albedo render (or user photograph) + a matching grayscale depth map,
 * displaces a dense 3D mesh with real studio PBR normals, materials (Photoreal Texture, Cinema
 * Bronze, Sculpted Marble, Satin Ceramic, Digital Clay), and 3-point lighting rigs with smooth
 * touch orbit drag & pinch zoom.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun ThreeJs3DArtViewer(
    albedoFilePath: String,
    depthFilePath: String,
    modelTitle: String,
    depthScale: Float = 0.85f,
    material: Art3DMaterial = Art3DMaterial.PHOTOREAL_ALBEDO,
    lightingRig: Art3DLightingRig = Art3DLightingRig.THREE_POINT_CINEMA,
    autoRotate: Boolean = true,
    showReferenceRender: Boolean = false,
    viewportHeight: Dp = 300.dp,
    modifier: Modifier = Modifier
) {
    val isRobolectric = remember {
        runCatching {
            Build.FINGERPRINT?.contains("robolectric", ignoreCase = true) == true ||
                Build.MODEL?.contains("robolectric", ignoreCase = true) == true
        }.getOrDefault(false)
    }

    val encodedPair by produceState<Pair<String, String>?>(
        initialValue = null,
        albedoFilePath,
        depthFilePath,
        isRobolectric,
        showReferenceRender
    ) {
        if (isRobolectric || showReferenceRender || albedoFilePath.isBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val albedoB64 = encodeScaledPngBase64(albedoFilePath, maxDim = 640) ?: return@withContext null
            val depthB64 = encodeScaledPngBase64(depthFilePath, maxDim = 256) ?: albedoB64
            albedoB64 to depthB64
        }
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var rendererCrashed by remember { mutableStateOf(false) }

    LaunchedEffect(pageLoaded, depthScale, material, lightingRig, autoRotate) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (pageLoaded) {
            val js = String.format(
                Locale.US,
                "window.setArtOptions && window.setArtOptions(%.3f, '%s', '%s', %b);",
                depthScale.coerceIn(0.15f, 1.6f),
                material.jsKey,
                lightingRig.jsKey,
                autoRotate
            )
            wv.evaluateJavascript(js, null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            safeDisposeWebView(webViewRef)
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(viewportHeight)
            .clip(RoundedCornerShape(14.dp))
            .background(CyberBackground)
            .border(2.dp, NeonCyan.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .testTag("threejs_3d_art_viewport"),
        contentAlignment = Alignment.Center
    ) {
        when {
            showReferenceRender && albedoFilePath.isNotBlank() && File(albedoFilePath).exists() -> {
                AsyncImage(
                    model = File(albedoFilePath),
                    contentDescription = "Photorealistic 3D Art studio render for $modelTitle",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            isRobolectric || rendererCrashed || encodedPair == null -> {
                RobolectricOrLoadingArtStage(
                    modelTitle = modelTitle,
                    material = material,
                    lightingRig = lightingRig
                )
            }

            else -> {
                val (albedoB64, depthB64) = encodedPair!!
                val htmlContent = remember(albedoB64, depthB64) {
                    buildThreeJs3DArtHtml(
                        albedoBase64 = albedoB64,
                        depthBase64 = depthB64,
                        initialDepthScale = depthScale,
                        initialMaterialKey = material.jsKey,
                        initialLightKey = lightingRig.jsKey,
                        initialAutoRotate = autoRotate
                    )
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            configureSafeRendererPolicy()
                            setBackgroundColor(AndroidColor.parseColor("#060A17"))
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            webChromeClient = WebChromeClient()
                            webViewClient = object : SafeWebViewClient(
                                onRendererGone = {
                                    pageLoaded = false
                                    webViewRef = null
                                    rendererCrashed = true
                                }
                            ) {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageLoaded = true
                                }
                            }
                            setOnTouchListener { v, _ ->
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                false
                            }
                            webViewRef = this
                            loadDataWithBaseURL("https://aiforge.local/", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    update = { wv ->
                        if (wv.tag != albedoFilePath) {
                            wv.tag = albedoFilePath
                            pageLoaded = false
                            wv.loadDataWithBaseURL("https://aiforge.local/", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top HUD Pill Overlay
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                        text = if (showReferenceRender) "STUDIO HERO RENDER" else "PBR 3D SCULPT • ${material.label.uppercase(Locale.US)}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.65f))
            ) {
                Text(
                    text = if (showReferenceRender) "2D VIEW" else "DRAG TO ORBIT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonLime,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun RobolectricOrLoadingArtStage(
    modelTitle: String,
    material: Art3DMaterial,
    lightingRig: Art3DLightingRig
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF14213D), CyberSurface, CyberBackground)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = minOf(size.width, size.height) * 0.28f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.65f), NeonViolet.copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = modelTitle.ifBlank { "3D Art Sculpture" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "${material.label} • ${lightingRig.label}",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}

private fun encodeScaledPngBase64(filePath: String, maxDim: Int): String? {
    val file = File(filePath)
    if (!file.exists() || file.length() <= 0L) return null
    val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val scaled = try {
        val w = raw.width.coerceAtLeast(1)
        val h = raw.height.coerceAtLeast(1)
        if (w <= maxDim && h <= maxDim) {
            raw
        } else {
            val ratio = maxDim.toFloat() / max(w, h).toFloat()
            Bitmap.createScaledBitmap(raw, (w * ratio).toInt().coerceAtLeast(32), (h * ratio).toInt().coerceAtLeast(32), true)
        }
    } catch (_: Exception) {
        raw
    }
    val baos = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.PNG, 90, baos)
    if (scaled !== raw && !scaled.isRecycled) scaled.recycle()
    if (!raw.isRecycled) raw.recycle()
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
}

private fun buildThreeJs3DArtHtml(
    albedoBase64: String,
    depthBase64: String,
    initialDepthScale: Float,
    initialMaterialKey: String,
    initialLightKey: String,
    initialAutoRotate: Boolean
): String {
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no"/>
<style>
  html, body { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background:#060a17; touch-action:none; }
  canvas { display:block; width:100%; height:100%; }
</style>
<script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>
</head>
<body>
<canvas id="stage"></canvas>
<script>
(function() {
  const ALBEDO_URI = "data:image/png;base64,$albedoBase64";
  const DEPTH_URI = "data:image/png;base64,$depthBase64";
  let depthScale = ${String.format(Locale.US, "%.3f", initialDepthScale)};
  let matKey = "$initialMaterialKey";
  let lightKey = "$initialLightKey";
  let autoRotate = $initialAutoRotate;

  const canvas = document.getElementById("stage");

  function renderOffline2DFallback() {
    const ctx = canvas.getContext("2d");
    const img = new Image();
    img.onload = function() {
      canvas.width = window.innerWidth * (window.devicePixelRatio || 1);
      canvas.height = window.innerHeight * (window.devicePixelRatio || 1);
      ctx.fillStyle = "#060a17";
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      const scale = Math.min(canvas.width / img.width, canvas.height / img.height) * 0.9;
      const dw = img.width * scale, dh = img.height * scale;
      ctx.drawImage(img, (canvas.width - dw) / 2, (canvas.height - dh) / 2, dw, dh);
    };
    img.src = ALBEDO_URI;
  }

  if (typeof THREE === "undefined") {
    renderOffline2DFallback();
    return;
  }

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ canvas: canvas, antialias: false, alpha: false, powerPreference: 'default', failIfMajorPerformanceCaveat: false });
    canvas.addEventListener('webglcontextlost', function(e) {
      e.preventDefault();
      renderOffline2DFallback();
    }, false);
  } catch (e) {
    renderOffline2DFallback();
    return;
  }
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
  renderer.setSize(window.innerWidth, window.innerHeight);
  renderer.outputEncoding = THREE.sRGBEncoding;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.15;

  const scene = new THREE.Scene();
  scene.background = new THREE.Color(0x060a17);

  const camera = new THREE.PerspectiveCamera(36, window.innerWidth / window.innerHeight, 0.1, 100);
  camera.position.set(0, 0.15, 4.1);

  const ambientLight = new THREE.AmbientLight(0xffffff, 0.55);
  const keyLight = new THREE.DirectionalLight(0xfff4e0, 1.65);
  keyLight.position.set(3.2, 3.8, 4.2);
  const rimLight = new THREE.DirectionalLight(0x00f0ff, 1.15);
  rimLight.position.set(-3.4, 2.0, -2.6);
  const fillLight = new THREE.DirectionalLight(0x8b5cf6, 0.65);
  fillLight.position.set(0.0, -2.8, 2.4);
  scene.add(ambientLight, keyLight, rimLight, fillLight);

  const pivot = new THREE.Group();
  scene.add(pivot);

  // Subtle dark brushed studio backing slab so orbiting reveals solid sculptural thickness
  const backingGeo = new THREE.BoxGeometry(2.38, 2.38, 0.18);
  const backingMat = new THREE.MeshStandardMaterial({ color: 0x0d1424, metalness: 0.4, roughness: 0.65 });
  const backingMesh = new THREE.Mesh(backingGeo, backingMat);
  backingMesh.position.z = -0.10;
  pivot.add(backingMesh);

  // Subtle turntable pedestal ring below
  const ringGeo = new THREE.CylinderGeometry(1.52, 1.62, 0.12, 48);
  const ringMat = new THREE.MeshStandardMaterial({ color: 0x111a2e, metalness: 0.65, roughness: 0.35 });
  const pedestal = new THREE.Mesh(ringGeo, ringMat);
  pedestal.position.y = -1.36;
  pivot.add(pedestal);

  const SEG = 104;
  const sculptGeo = new THREE.PlaneGeometry(2.34, 2.34, SEG, SEG);
  let depthPixels = null;
  let depthW = 0, depthH = 0;

  const texLoader = new THREE.TextureLoader();
  const albedoTex = texLoader.load(ALBEDO_URI);
  albedoTex.encoding = THREE.sRGBEncoding;

  const sculptMat = new THREE.MeshStandardMaterial({
    map: albedoTex,
    roughness: 0.42,
    metalness: 0.08,
    side: THREE.DoubleSide
  });

  const sculptMesh = new THREE.Mesh(sculptGeo, sculptMat);
  pivot.add(sculptMesh);

  function applyDepthDisplacement() {
    if (!depthPixels || depthW <= 0 || depthH <= 0) return;
    const pos = sculptGeo.attributes.position;
    const maxZ = 0.62 * depthScale;
    for (let i = 0; i < pos.count; i++) {
      const col = i % (SEG + 1);
      const row = Math.floor(i / (SEG + 1));
      const u = col / SEG;
      const v = row / SEG;
      const px = Math.min(depthW - 1, Math.max(0, Math.floor(u * (depthW - 1))));
      const py = Math.min(depthH - 1, Math.max(0, Math.floor(v * (depthH - 1))));
      const idx = (py * depthW + px) * 4;
      const lum = depthPixels[idx] / 255.0;
      // Smooth edge feathering so sculpture seamlessly seats into backing slab
      const edgeX = Math.min(u, 1 - u);
      const edgeY = Math.min(v, 1 - v);
      const borderFade = Math.min(1.0, Math.min(edgeX, edgeY) * 14.0);
      pos.setZ(i, lum * maxZ * borderFade);
    }
    pos.needsUpdate = true;
    sculptGeo.computeVertexNormals();
  }

  function applyMaterialPreset(key) {
    matKey = key;
    if (key === "bronze") {
      sculptMat.map = null;
      sculptMat.color.setHex(0xb8844c);
      sculptMat.metalness = 0.86;
      sculptMat.roughness = 0.28;
    } else if (key === "marble") {
      sculptMat.map = null;
      sculptMat.color.setHex(0xf1efe9);
      sculptMat.metalness = 0.04;
      sculptMat.roughness = 0.24;
    } else if (key === "ceramic") {
      sculptMat.map = null;
      sculptMat.color.setHex(0xd8e4ef);
      sculptMat.metalness = 0.12;
      sculptMat.roughness = 0.16;
    } else if (key === "clay") {
      sculptMat.map = null;
      sculptMat.color.setHex(0xc88f76);
      sculptMat.metalness = 0.02;
      sculptMat.roughness = 0.78;
    } else {
      sculptMat.map = albedoTex;
      sculptMat.color.setHex(0xffffff);
      sculptMat.metalness = 0.08;
      sculptMat.roughness = 0.42;
    }
    sculptMat.needsUpdate = true;
  }

  function applyLightingRig(key) {
    lightKey = key;
    if (key === "sunset") {
      ambientLight.intensity = 0.45;
      keyLight.color.setHex(0xff9b54); keyLight.intensity = 1.9;
      rimLight.color.setHex(0xff4d6d); rimLight.intensity = 1.2;
      fillLight.color.setHex(0x3a86ff); fillLight.intensity = 0.6;
    } else if (key === "neon") {
      ambientLight.intensity = 0.35;
      keyLight.color.setHex(0x00f0ff); keyLight.intensity = 1.75;
      rimLight.color.setHex(0xff00aa); rimLight.intensity = 1.55;
      fillLight.color.setHex(0x8b5cf6); fillLight.intensity = 0.9;
    } else if (key === "museum") {
      ambientLight.intensity = 0.72;
      keyLight.color.setHex(0xfffaf0); keyLight.intensity = 1.45;
      rimLight.color.setHex(0xdbeafe); rimLight.intensity = 0.7;
      fillLight.color.setHex(0xfef3c7); fillLight.intensity = 0.55;
    } else {
      ambientLight.intensity = 0.55;
      keyLight.color.setHex(0xfff4e0); keyLight.intensity = 1.65;
      rimLight.color.setHex(0x00f0ff); rimLight.intensity = 1.15;
      fillLight.color.setHex(0x8b5cf6); fillLight.intensity = 0.65;
    }
  }

  const depthImg = new Image();
  depthImg.onload = function() {
    const off = document.createElement("canvas");
    off.width = Math.min(256, depthImg.width || 256);
    off.height = Math.min(256, depthImg.height || 256);
    const octx = off.getContext("2d");
    octx.drawImage(depthImg, 0, 0, off.width, off.height);
    depthW = off.width;
    depthH = off.height;
    depthPixels = octx.getImageData(0, 0, depthW, depthH).data;
    applyDepthDisplacement();
  };
  depthImg.src = DEPTH_URI;

  applyMaterialPreset(matKey);
  applyLightingRig(lightKey);

  // Smooth touch & pointer orbit + pinch zoom
  let rotY = 0.28, rotX = -0.10, camDist = 4.1;
  let dragging = false, lastX = 0, lastY = 0, lastPinch = 0;

  canvas.addEventListener("pointerdown", function(e) {
    dragging = true;
    lastX = e.clientX; lastY = e.clientY;
  });
  window.addEventListener("pointermove", function(e) {
    if (!dragging) return;
    const dx = e.clientX - lastX;
    const dy = e.clientY - lastY;
    lastX = e.clientX; lastY = e.clientY;
    rotY += dx * 0.011;
    rotX = Math.max(-0.95, Math.min(0.95, rotX + dy * 0.009));
  });
  window.addEventListener("pointerup", function() { dragging = false; });

  canvas.addEventListener("touchmove", function(e) {
    if (e.touches.length === 2) {
      const dx = e.touches[0].clientX - e.touches[1].clientX;
      const dy = e.touches[0].clientY - e.touches[1].clientY;
      const dist = Math.sqrt(dx * dx + dy * dy);
      if (lastPinch > 0) {
        camDist = Math.max(2.2, Math.min(7.5, camDist - (dist - lastPinch) * 0.008));
      }
      lastPinch = dist;
    }
  }, { passive: true });
  canvas.addEventListener("touchend", function() { lastPinch = 0; });

  window.setArtOptions = function(newDepth, newMat, newLight, newAutoRot) {
    const depthChanged = Math.abs(depthScale - newDepth) > 0.005;
    depthScale = newDepth;
    if (depthChanged) applyDepthDisplacement();
    applyMaterialPreset(newMat);
    applyLightingRig(newLight);
    autoRotate = !!newAutoRot;
  };

  window.resetArtCamera = function() {
    rotY = 0.28; rotX = -0.10; camDist = 4.1;
  };

  window.addEventListener("resize", function() {
    camera.aspect = window.innerWidth / window.innerHeight;
    camera.updateProjectionMatrix();
    renderer.setSize(window.innerWidth, window.innerHeight);
  });

  let tick = 0;
  function animate() {
    requestAnimationFrame(animate);
    if (autoRotate && !dragging) {
      tick += 0.012;
      pivot.rotation.y = rotY + Math.sin(tick) * 0.42;
    } else {
      pivot.rotation.y = rotY;
    }
    pivot.rotation.x = rotX;
    camera.position.z = camDist;
    renderer.render(scene, camera);
  }
  animate();
})();
</script>
</body>
</html>
    """.trimIndent()
}
