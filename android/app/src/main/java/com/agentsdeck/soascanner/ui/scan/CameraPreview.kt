package com.agentsdeck.soascanner.ui.scan

import android.os.SystemClock
import android.util.Size
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * CameraX Preview + ImageAnalysis + ML Kit Barcode Scanning (bundled, offline).
 * Analyzer berjalan terus (continuous scan); debounce barcode sama dilakukan di sini.
 * Tap layar kamera = fokus ke titik itu (perlu untuk barcode kecil / jarak dekat).
 */
@Composable
fun CameraPreview(
    onBarcode: (String) -> Unit,
    debounceMs: Int,
    paused: Boolean,
    torchOn: Boolean,
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val barcodeHandler = rememberUpdatedState(onBarcode)
    val debounceState = rememberUpdatedState(debounceMs)
    val pausedState = rememberUpdatedState(paused)
    val torchState = rememberUpdatedState(torchOn)
    val errorState = rememberUpdatedState(onError)
    var camera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(lifecycleOwner) {
        val scanner = try {
            BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_CODE_93,
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_ITF,
                        Barcode.FORMAT_CODABAR,
                        Barcode.FORMAT_QR_CODE
                    )
                    .build()
            )
        } catch (e: Exception) {
            errorState.value("Pemindai: ${e.message ?: "tidak bisa disiapkan"}")
            null
        }
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val debouncer = BarcodeDebouncer()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(1920, 1080))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analysisExecutor) { proxy ->
                    val mediaImage = proxy.image
                    if (mediaImage == null || pausedState.value || scanner == null) {
                        proxy.close()
                        return@setAnalyzer
                    }
                    val inputImage = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
                    try {
                        scanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                val now = SystemClock.elapsedRealtime()
                                for (barcode in barcodes) {
                                    val value = barcode.rawValue?.trim().orEmpty()
                                    if (value.isEmpty()) continue
                                    if (debouncer.accept(value, now, debounceState.value)) {
                                        barcodeHandler.value(value)
                                    }
                                }
                            }
                            .addOnCompleteListener { proxy.close() }
                    } catch (e: Exception) {
                        proxy.close()
                        errorState.value("Pemindai: ${e.message ?: "gagal memproses frame"}")
                    }
                }
                provider?.unbindAll()
                val bound = provider?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
                camera = bound
                previewView.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        try {
                            val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            bound?.cameraControl?.startFocusAndMetering(action)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                try {
                    bound?.cameraControl?.enableTorch(torchState.value)
                } catch (_: Exception) {
                }
            } catch (e: Exception) {
                errorState.value(e.message ?: "Kamera tidak bisa dibuka.")
            }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            try {
                previewView.setOnTouchListener(null)
                camera?.cameraControl?.enableTorch(false)
            } catch (_: Exception) {
            }
            try {
                provider?.unbindAll()
            } catch (_: Exception) {
            }
            scanner?.close()
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(torchOn) {
        try {
            camera?.cameraControl?.enableTorch(torchOn)
        } catch (_: Exception) {
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
