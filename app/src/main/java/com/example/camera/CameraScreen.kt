package com.example.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.util.Log
import android.view.SoundEffectConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import com.example.data.sync.CloudSyncManager
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AnimatedCyberButton
import com.example.ui.components.AnimatedNeonBeaconBadge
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun CameraScreen(
    onNavigateBack: () -> Unit,
    onSendToCreate: (capturedPhotoPath: String, promptSuggestion: String) -> Unit,
    onSendToAssistant: (capturedPhotoPath: String) -> Unit,
    creationDao: CreationDao? = null,
    cloudSyncManager: CloudSyncManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Check camera permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            scope.launch {
                snackbarHostState.showSnackbar("Camera permission is required to capture media for AI generation")
            }
        }
    }

    // State for captured media
    var capturedPhotoFile by remember { mutableStateOf<File?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .testTag("camera_screen_root")
    ) {
        if (!hasCameraPermission) {
            // Permission Request Card
            CameraPermissionBanner(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onNavigateBack = onNavigateBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .align(Alignment.Center)
            )
        } else if (capturedPhotoFile != null) {
            // Captured Media Preview & AI Routing
            CapturedMediaPreview(
                photoFile = capturedPhotoFile!!,
                onRetake = {
                    capturedPhotoFile?.delete()
                    capturedPhotoFile = null
                },
                onSendToCreate = { prompt ->
                    val path = capturedPhotoFile?.absolutePath ?: ""
                    onSendToCreate(path, prompt)
                },
                onSendToAssistant = {
                    val path = capturedPhotoFile?.absolutePath ?: ""
                    onSendToAssistant(path)
                },
                onSaveToLibrary = {
                    val file = capturedPhotoFile
                    if (file != null && creationDao != null) {
                        scope.launch {
                            val newCreation = Creation(
                                type = "IMAGE",
                                prompt = "Optical reference capture for neural synthesis",
                                parameters = "CameraX Source: ${file.name} | Res: High-Def",
                                localFilePath = file.absolutePath,
                                title = "Capture ${SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date())}",
                                timestamp = System.currentTimeMillis()
                            )
                            val insertedId = creationDao.insertCreation(newCreation)
                            cloudSyncManager?.refreshCounts()
                            snackbarHostState.showSnackbar("Saved to AiForge Library & queued for cloud sync!")
                        }
                    }
                },
                onNavigateBack = onNavigateBack
            )
        } else {
            // Active CameraX Viewfinder
            CameraXViewfinder(
                isCapturing = isCapturing,
                onPhotoCaptured = { file ->
                    isCapturing = false
                    capturedPhotoFile = file
                },
                onError = { errorMsg ->
                    isCapturing = false
                    scope.launch { snackbarHostState.showSnackbar("Capture error: $errorMsg") }
                },
                onNavigateBack = onNavigateBack,
                onStartCapture = { isCapturing = true }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }
}

/**
 * Camera permission request banner with cyber styling.
 */
@Composable
private fun CameraPermissionBanner(
    onRequestPermission: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.testTag("camera_permission_card"),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                    .border(1.5.dp, NeonCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "NEURAL OPTICAL INPUT",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Text(
                text = "AiForge requires camera authorization to capture live reference photos, textures, and concepts for AI image-to-image synthesis, 3D model prompt generation, and Vision AI analysis.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            AnimatedCyberButton(
                text = "Authorize Camera Access",
                accentColor = NeonCyan,
                onClick = onRequestPermission,
                leadingIcon = {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = CyberBackground,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("authorize_camera_button")
            )

            OutlinedButton(
                onClick = onNavigateBack,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Return to Workspace", fontSize = 12.sp)
            }
        }
    }
}

/**
 * CameraX live viewfinder using AndroidView and ProcessCameraProvider.
 */
@Composable
private fun CameraXViewfinder(
    isCapturing: Boolean,
    onPhotoCaptured: (File) -> Unit,
    onError: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onStartCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isTorchOn by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }

    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var triggerFlash by remember { mutableStateOf(false) }
    val flashAlpha by animateFloatAsState(
        targetValue = if (triggerFlash) 0.85f else 0f,
        animationSpec = tween(durationMillis = 180),
        finishedListener = { if (triggerFlash) triggerFlash = false },
        label = "flash_overlay"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "shutter_ring_anim")
    val shutterPulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shutter_pulse"
    )
    val shutterGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shutter_glow"
    )

    val view = LocalView.current
    val hapticFeedback = LocalHapticFeedback.current
    val shutterSound = remember {
        try {
            MediaActionSound().apply {
                load(MediaActionSound.SHUTTER_CLICK)
            }
        } catch (e: Exception) {
            Log.w("CameraScreen", "MediaActionSound unavailable", e)
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                shutterSound?.release()
            } catch (e: Exception) {
                Log.w("CameraScreen", "Failed to release MediaActionSound", e)
            }
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Camera PreviewView
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    tag = lensFacing
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCapture = capture

                    val cameraSelector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()

                    try {
                        cameraProvider.unbindAll()
                        val camera: Camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            capture
                        )
                        cameraControl = camera.cameraControl
                    } catch (exc: Exception) {
                        Log.e("CameraScreen", "Use case binding failed", exc)
                        onError(exc.localizedMessage ?: "Failed to initialize camera")
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            update = { previewView ->
                if (previewView.tag == lensFacing) return@AndroidView
                previewView.tag = lensFacing
                // When lensFacing changes, rebind camera
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        imageCapture = capture

                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()

                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            capture
                        )
                        cameraControl = camera.cameraControl
                        cameraControl?.enableTorch(isTorchOn)
                    } catch (e: Exception) {
                        Log.e("CameraScreen", "Lens switch update failed", e)
                    }
                }, ContextCompat.getMainExecutor(context))
            },
            modifier = Modifier.fillMaxSize()
        )

        // Screen Flash Effect when shutter button is pressed
        if (flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha))
            )
        }

        // Rule of Thirds Grid Overlay
        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = NeonCyan.copy(alpha = 0.25f)
                val strokeWidth = 1.dp.toPx()

                // Vertical lines (1/3, 2/3)
                drawLine(
                    color = gridColor,
                    start = Offset(size.width / 3f, 0f),
                    end = Offset(size.width / 3f, size.height),
                    strokeWidth = strokeWidth
                )
                drawLine(
                    color = gridColor,
                    start = Offset(size.width * 2f / 3f, 0f),
                    end = Offset(size.width * 2f / 3f, size.height),
                    strokeWidth = strokeWidth
                )

                // Horizontal lines (1/3, 2/3)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height / 3f),
                    end = Offset(size.width, size.height / 3f),
                    strokeWidth = strokeWidth
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height * 2f / 3f),
                    end = Offset(size.width, size.height * 2f / 3f),
                    strokeWidth = strokeWidth
                )
            }
        }

        // Cyber Viewfinder HUD Overlay (Futuristic Reticle & Readout)
        CyberViewfinderHUD(
            lensFacing = lensFacing,
            isTorchOn = isTorchOn
        )

        // Top Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                    .testTag("camera_back_button")
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = NeonCyan)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Torch toggle
                IconButton(
                    onClick = {
                        val next = !isTorchOn
                        isTorchOn = next
                        cameraControl?.enableTorch(next)
                    },
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(
                            1.dp,
                            if (isTorchOn) NeonAmber else CyberBorder,
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Torch",
                        tint = if (isTorchOn) NeonAmber else TextMuted
                    )
                }

                // Grid toggle
                IconButton(
                    onClick = { showGrid = !showGrid },
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(
                            1.dp,
                            if (showGrid) NeonCyan else CyberBorder,
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = "Grid",
                        tint = if (showGrid) NeonCyan else TextMuted
                    )
                }

                // Switch front/back lens
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(1.dp, NeonMagenta.copy(alpha = 0.5f), CircleShape)
                        .testTag("camera_switch_lens_button")
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Lens", tint = NeonMagenta)
                }
            }
        }

        // Bottom Capture Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TAP SHUTTER TO CAPTURE FOR AI",
                fontSize = 12.sp,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                color = NeonCyan,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Visual Shutter Button Overlay with pulsing outer halo ring
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(if (isCapturing) 0.94f else 1.0f)
                    .testTag("camera_shutter_button_overlay"),
                contentAlignment = Alignment.Center
            ) {
                // Outer pulsing halo ring
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .scale(shutterPulseScale)
                        .border(
                            width = 2.dp,
                            color = NeonCyan.copy(alpha = shutterGlowAlpha),
                            shape = CircleShape
                        )
                )

                // High-tech Shutter Button (Internal Storage Capture)
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .border(3.dp, if (isCapturing) NeonMagenta else NeonCyan, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isCapturing) listOf(NeonMagenta, NeonMagenta.copy(alpha = 0.7f))
                                else listOf(Color.White, NeonCyan)
                            )
                        )
                        .clickable(enabled = !isCapturing) {
                            // Immediately trigger subtle shutter sound effect and tactile feedback
                            try {
                                shutterSound?.play(MediaActionSound.SHUTTER_CLICK)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            } catch (e: Exception) {
                                Log.w("CameraScreen", "Shutter sound playback failed", e)
                            }

                            val capture = imageCapture ?: run {
                                onError("Camera capture engine is not ready")
                                return@clickable
                            }

                            triggerFlash = true
                            onStartCapture()
                            // Save captured image to the app's internal directory (context.filesDir)
                            val internalMediaDir = File(context.filesDir, "captures").apply {
                                if (!exists()) mkdirs()
                            }
                            val photoFile = File(
                                internalMediaDir,
                                "aiforge_capture_${System.currentTimeMillis()}.jpg"
                            )
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                            capture.takePicture(
                                outputOptions,
                                cameraExecutor,
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        ContextCompat.getMainExecutor(context).execute {
                                            onPhotoCaptured(photoFile)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        ContextCompat.getMainExecutor(context).execute {
                                            onError(exception.localizedMessage ?: "Capture failed")
                                        }
                                    }
                                }
                            )
                        }
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = Color.Black,
                            strokeWidth = 3.dp
                        )
                    } else {
                        // Concentric cyber reticle inside shutter
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .border(1.5.dp, CyberBackground, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(CyberBackground, CircleShape)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Saves to Internal Storage (/files/captures)",
                fontSize = 12.sp,
                fontFamily = FontFamily.Default,
                color = TextMuted
            )
        }
    }
}

/**
 * Cyberpunk Viewfinder HUD: Corner brackets, center target, and live status readouts.
 */
@Composable
private fun CyberViewfinderHUD(
    lensFacing: Int,
    isTorchOn: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Top-left bracket & status
        Column(modifier = Modifier.align(Alignment.TopStart).padding(top = 70.dp)) {
            Text(
                text = "CAM_X // SENSOR: ${if (lensFacing == CameraSelector.LENS_FACING_BACK) "BACK_ULTRA" else "FRONT_TRUE"}",
                fontSize = 12.sp,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                color = NeonCyan
            )
            Text(
                text = "LIGHTING: ${if (isTorchOn) "TORCH_ACTIVE" else "AUTO_EV"} | FPS: 30",
                fontSize = 12.sp,
                fontFamily = FontFamily.Default,
                color = TextMuted
            )
        }

        // Center reticle
        Box(
            modifier = Modifier
                .size(60.dp)
                .align(Alignment.Center)
                .border(1.dp, NeonCyan.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(NeonCyan, CircleShape)
            )
        }
    }
}

/**
 * Captured Media Review Screen with AI Routing options.
 */
@Composable
private fun CapturedMediaPreview(
    photoFile: File,
    onRetake: () -> Unit,
    onSendToCreate: (prompt: String) -> Unit,
    onSendToAssistant: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var customPrompt by remember {
        mutableStateOf("Photorealistic cyberpunk portrait with volumetric neon lighting based on this capture")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onRetake,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CyberSurfaceHighlight, CircleShape)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Retake", tint = NeonCyan, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "MEDIA CAPTURED",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = FontFamily.Default
                    )
                    Text(
                        text = "${photoFile.name} (${photoFile.length() / 1024} KB)",
                        fontSize = 12.sp,
                        color = TextMuted,
                        fontFamily = FontFamily.Default
                    )
                }
            }

            AnimatedNeonBeaconBadge(text = "AI READY", color = NeonLime)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Captured Photo Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .background(Color.Black)
        ) {
            AsyncImage(
                model = photoFile,
                contentDescription = "Captured Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Cyber watermark / tag
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CAMERAX // NEURAL SOURCE CAPTURE",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Default,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Action Options Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "SELECT AI WORKFLOW",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default,
                    color = NeonMagenta
                )

                // Workflow 1: Send to AI Generator
                ElevatedButton(
                    onClick = { onSendToCreate(customPrompt) },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberBackground
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_to_ai_generator_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Transform with AI Generator", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                // Workflow 2: Vision Analysis with Assistant
                ElevatedButton(
                    onClick = onSendToAssistant,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonViolet,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_to_ai_assistant_button")
                ) {
                    Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyze with AI Assistant", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                // Secondary row: Save to Library & Retake
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveToLibrary,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonLime.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_capture_to_library_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Library", fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = onRetake,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("retake_photo_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retake Photo", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
