package com.nanami.koishi.feature.tools.qr_tool.scan

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.KoishiTheme
import com.nanami.koishi.core.util.LocaleHelper
import java.util.concurrent.Executors

class QrScanActivity : ComponentActivity() {

    companion object {
        const val EXTRA_RESULT_TEXT = "extra_qr_result_text"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KoishiTheme {
                QrScanScreen(
                    onBack = { finish() },
                    onResultFilled = { scannedText ->
                        val intent = Intent().apply {
                            putExtra(EXTRA_RESULT_TEXT, scannedText)
                        }
                        setResult(RESULT_OK, intent)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun QrScanScreen(
    onBack: () -> Unit,
    onResultFilled: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionDeniedMessage = stringResource(R.string.qr_scan_permission_denied)
    val qrNotFoundMessage = stringResource(R.string.qr_scan_no_qr_in_image)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, permissionDeniedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var isTorchEnabled by remember { mutableStateOf(false) }
    var cameraControl: Camera? by remember { mutableStateOf(null) }
    var scanResult by remember { mutableStateOf<String?>(null) }
    var cachedScanResult by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(scanResult) {
        if (scanResult != null) {
            cachedScanResult = scanResult.orEmpty()
        }
    }

    val barcodeScanner = remember {
        try {
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            BarcodeScanning.getClient(options)
        } catch (e: Throwable) {
            cameraError = context.getString(
                R.string.qr_scan_init_error,
                e.localizedMessage ?: e.javaClass.simpleName
            )
            null
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val scanner = barcodeScanner
            if (scanner == null) {
                Toast.makeText(
                    context,
                    context.getString(R.string.qr_scan_engine_not_ready),
                    Toast.LENGTH_SHORT
                ).show()
                return@rememberLauncherForActivityResult
            }
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val first = barcodes.firstOrNull()?.rawValue
                        if (!first.isNullOrBlank()) {
                            triggerVibration(context)
                            scanResult = first
                        } else {
                            Toast.makeText(context, qrNotFoundMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, qrNotFoundMessage, Toast.LENGTH_SHORT).show()
                    }
            } catch (e: Exception) {
                Toast.makeText(context, qrNotFoundMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                barcodeScanner?.close()
            } catch (_: Throwable) {}
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission && cameraError == null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            if (barcodeScanner != null) {
                                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                    processImageProxy(imageProxy, barcodeScanner) { result ->
                                        if (!isProcessing && scanResult == null) {
                                            isProcessing = true
                                            triggerVibration(ctx)
                                            scanResult = result
                                        }
                                    }
                                }
                            }

                            val selector = when {
                                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                else -> null
                            }

                            if (selector != null) {
                                cameraProvider.unbindAll()
                                val cam = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    selector,
                                    preview,
                                    imageAnalysis
                                )
                                cameraControl = cam
                            } else {
                                cameraError = ctx.getString(R.string.qr_scan_no_camera)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            cameraError = ctx.getString(R.string.qr_scan_camera_error, e.localizedMessage ?: "")
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                }
            )

            ScanOverlayView(modifier = Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KlickText(
                    text = cameraError ?: stringResource(R.string.qr_scan_permission_denied),
                    color = Color.White,
                    style = KlickTextStyle.BodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(spacing.gutterLg))
                if (cameraError == null) {
                    KlickButton(
                        text = stringResource(R.string.qr_scan_grant_permission),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Yellow,
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KlickIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
                size = 42.dp,
                shape = CircleShape,
                backgroundColor = colors.surface,
                onClick = onBack
            )

            KlickText(
                text = stringResource(R.string.qr_scan_title),
                style = KlickTextStyle.HeadlineMedium,
                color = Color.White
            )

            KlickIconButton(
                icon = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                contentDescription = stringResource(R.string.qr_scan_flashlight),
                size = 42.dp,
                shape = CircleShape,
                backgroundColor = if (isTorchEnabled) colors.accents.yellow else colors.surface,
                onClick = {
                    val target = !isTorchEnabled
                    cameraControl?.cameraControl?.enableTorch(target)
                    isTorchEnabled = target
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KlickButton(
                text = stringResource(R.string.qr_scan_gallery),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Yellow,
                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                onClick = { galleryLauncher.launch("image/*") }
            )
        }

        ScanResultBottomSheet(
            visible = scanResult != null,
            resultText = scanResult ?: cachedScanResult,
            onDismiss = {
                scanResult = null
                isProcessing = false
            },
            onFillTool = {
                val resolved = scanResult ?: cachedScanResult
                if (resolved.isNotBlank()) {
                    onResultFilled(resolved)
                }
            }
        )
    }
}

@Composable
fun ScanOverlayView(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laserProgress"
    )
    val primaryColor = KlickTheme.colors.accents.yellow

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val boxSizeDp = minOf(360.dp, maxWidth * 0.72f, maxHeight * 0.58f).coerceAtLeast(200.dp)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(boxSizeDp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val boxSize = size.width
                    val cornerLen = 28.dp.toPx()
                    val cornerStroke = 4.dp.toPx()

                    drawRect(
                        color = primaryColor.copy(alpha = 0.35f),
                        topLeft = Offset.Zero,
                        size = Size(boxSize, boxSize),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    drawLine(primaryColor, Offset(0f, 0f), Offset(cornerLen, 0f), cornerStroke)
                    drawLine(primaryColor, Offset(0f, 0f), Offset(0f, cornerLen), cornerStroke)
                    drawLine(primaryColor, Offset(boxSize, 0f), Offset(boxSize - cornerLen, 0f), cornerStroke)
                    drawLine(primaryColor, Offset(boxSize, 0f), Offset(boxSize, cornerLen), cornerStroke)
                    drawLine(primaryColor, Offset(0f, boxSize), Offset(cornerLen, boxSize), cornerStroke)
                    drawLine(primaryColor, Offset(0f, boxSize), Offset(0f, boxSize - cornerLen), cornerStroke)
                    drawLine(primaryColor, Offset(boxSize, boxSize), Offset(boxSize - cornerLen, boxSize), cornerStroke)
                    drawLine(primaryColor, Offset(boxSize, boxSize), Offset(boxSize, boxSize - cornerLen), cornerStroke)

                    val laserY = boxSize * laserFraction
                    val gradientBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.85f),
                            primaryColor,
                            primaryColor.copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    )
                    drawLine(
                        brush = gradientBrush,
                        start = Offset(6.dp.toPx(), laserY),
                        end = Offset(boxSize - 6.dp.toPx(), laserY),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            KlickText(
                text = stringResource(R.string.qr_scan_tip),
                color = Color.White.copy(alpha = 0.85f),
                style = KlickTextStyle.BodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
fun ScanResultBottomSheet(
    visible: Boolean,
    resultText: String,
    onDismiss: () -> Unit,
    onFillTool: () -> Unit
) {
    val context = LocalContext.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copiedMessage = stringResource(R.string.qr_scan_copied)
    val isUrl = resultText.startsWith("http://", ignoreCase = true) ||
        resultText.startsWith("https://", ignoreCase = true)

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.qr_scan_result_title),
        footer = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    KlickButton(
                        text = stringResource(R.string.qr_scan_btn_copy),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("QR", resultText))
                            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                        }
                    )

                    if (isUrl) {
                        KlickButton(
                            text = stringResource(R.string.qr_scan_btn_open_url),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.OpenInBrowser,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(resultText))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, e.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }

                KlickButton(
                    text = stringResource(R.string.qr_scan_btn_fill_tool),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Yellow,
                    leadingIcon = Icons.Rounded.Edit,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onFillTool
                )
            }
        }
    ) {
        KlickSurface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp, max = 180.dp),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.canvas,
            shadowEnabled = false,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            KlickText(
                text = resultText,
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
private fun processImageProxy(
    imageProxy: ImageProxy,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onSuccess: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        try {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val first = barcodes.firstOrNull()?.rawValue
                    if (!first.isNullOrBlank()) {
                        onSuccess(first)
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } catch (_: Exception) {
            imageProxy.close()
        }
    } else {
        imageProxy.close()
    }
}

private fun triggerVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(50)
        }
    } catch (_: Exception) {}
}
