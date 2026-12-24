package com.example.offlineinventoy.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

/**
 * Full-screen offline barcode & QR scanner using CameraX LifecycleCameraController
 * and ML Kit MlKitAnalyzer. Works on phones and tablets in portrait or landscape.
 */
@Composable
fun BarcodeScannerDialog(
    title: String = "Scan Barcode",
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            if (!hasCameraPermission) {
                CameraPermissionFallback(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onDismiss = onDismiss
                )
            } else {
                CameraScannerContent(
                    title = title,
                    onBarcodeScanned = onBarcodeScanned,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Camera permission required",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Grant camera access to scan product barcodes offline using your device camera.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
            Button(onClick = onRequestPermission) {
                Text("Allow Camera")
            }
        }
    }
}

@Composable
private fun CameraScannerContent(
    title: String,
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val currentOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)

    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_AZTEC,
                Barcode.FORMAT_PDF417
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
    }

    var isTorchOn by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var canSwitchCamera by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var detectedBox by remember { mutableStateOf<Rect?>(null) }
    var hasEmittedResult by remember { mutableStateOf(false) }

    var isInitialized by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, controller, scanner) {
        controller.setImageAnalysisAnalyzer(
            mainExecutor,
            MlKitAnalyzer(
                listOf(scanner),
                ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                mainExecutor
            ) { result ->
                if (hasEmittedResult) return@MlKitAnalyzer

                val barcodes = result?.getValue(scanner).orEmpty()
                val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                if (match != null) {
                    detectedBox = match.boundingBox
                    val raw = match.rawValue?.trim().orEmpty()
                    if (raw.isNotEmpty()) {
                        hasEmittedResult = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnBarcodeScanned(raw)
                    }
                } else {
                    detectedBox = null
                }
            }
        )

        val initFuture = controller.initializationFuture
        initFuture.addListener(
            {
                try {
                    val hasBack = controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                    val hasFront = controller.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                    canSwitchCamera = hasBack && hasFront

                    when {
                        !hasBack && hasFront -> {
                            useFrontCamera = true
                            controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                        !hasBack && !hasFront -> {
                            cameraError = "No camera found on this device."
                        }
                        else -> {
                            controller.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        }
                    }

                    hasFlash = controller.cameraInfo?.hasFlashUnit() == true
                    isInitialized = true
                } catch (_: Exception) {
                    cameraError = "Unable to initialize camera."
                }
            },
            mainExecutor
        )

        try {
            controller.bindToLifecycle(lifecycleOwner)
        } catch (_: Exception) {
            cameraError = "Unable to bind camera to lifecycle."
        }

        onDispose {
            try {
                controller.enableTorch(false)
            } catch (_: Exception) {
            }
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            scanner.close()
        }
    }

    LaunchedEffect(useFrontCamera, isInitialized) {
        if (!isInitialized || cameraError != null) return@LaunchedEffect
        val selector = if (useFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        try {
            if (controller.hasCamera(selector)) {
                controller.cameraSelector = selector
                isTorchOn = false
                controller.enableTorch(false)
                hasFlash = controller.cameraInfo?.hasFlashUnit() == true
            }
        } catch (_: Exception) {
            // Keep existing selector if camera switch fails on this hardware
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (cameraError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = cameraError!!,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Button(onClick = onDismiss) {
                    Text("Close")
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        this.controller = controller
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Reticle + live MlKitAnalyzer bounding box overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameWidth = size.width * 0.72f
                val frameHeight = minOf(size.height * 0.34f, frameWidth * 0.65f)
                val left = (size.width - frameWidth) / 2f
                val top = (size.height - frameHeight) / 2f

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(left, top),
                    size = Size(frameWidth, frameHeight),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )

                detectedBox?.let { rect ->
                    drawRect(
                        color = Color(0xFF4CAF50),
                        topLeft = Offset(rect.left.toFloat(), rect.top.toFloat()),
                        size = Size(rect.width().toFloat(), rect.height().toFloat()),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.semantics(mergeDescendants = true) {}
            ) {
                Text("Close", color = Color.White)
            }
        }

        // Bottom hint & hardware controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Point the camera at a barcode or QR code",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasFlash) {
                    OutlinedButton(
                        onClick = {
                            val next = !isTorchOn
                            isTorchOn = next
                            controller.enableTorch(next)
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) {}
                    ) {
                        Text(
                            text = if (isTorchOn) "Flash On" else "Flash Off",
                            color = Color.White
                        )
                    }
                }
                if (canSwitchCamera) {
                    OutlinedButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) {}
                    ) {
                        Text(
                            text = if (useFrontCamera) "Back Camera" else "Front Camera",
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
