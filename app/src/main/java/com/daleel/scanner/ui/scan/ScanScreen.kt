package com.daleel.scanner.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.daleel.scanner.R
import com.daleel.scanner.data.HistoryEntry
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.ui.components.ScoreBadge
import com.daleel.scanner.ui.theme.DaleelColors
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ScanScreen(
    lastScanned: HistoryEntry?,
    onBarcode: (String, ProductKind) -> Unit,
    onOpenEntry: (HistoryEntry) -> Unit,
    onAiPhoto: (ProductKind) -> Unit,
) {
    val context = LocalContext.current
    var kind by rememberSaveable { mutableStateOf(ProductKind.FOOD) }
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA) }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(DaleelColors.CameraDark)) {
        if (hasPermission) {
            CameraPreview(kind = kind, onBarcode = onBarcode, onCamera = { camera = it })
            // Darken the edges so the white text stays readable over any scene.
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        }

        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(
                    icon = if (torchOn) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    label = stringResource(R.string.flash),
                    enabled = camera?.cameraInfo?.hasFlashUnit() == true,
                ) {
                    torchOn = !torchOn
                    camera?.cameraControl?.enableTorch(torchOn)
                }
                ModeToggle(kind) { kind = it }
                RoundIconButton(Icons.Outlined.Keyboard, stringResource(R.string.manual_entry)) { showManual = true }
            }

            if (hasPermission) {
                Text(
                    stringResource(R.string.scan_prompt),
                    modifier = Modifier.fillMaxWidth().padding(top = 56.dp),
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Viewfinder(Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp))
                Text(
                    stringResource(if (kind == ProductKind.FOOD) R.string.scan_hint_food else R.string.scan_hint_cosmetic),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
                Row(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { onAiPhoto(kind) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = DaleelColors.Mint, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.ai_scan_cta), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            } else {
                PermissionPrompt { permissionLauncher.launch(Manifest.permission.CAMERA) }
            }

            Spacer(Modifier.weight(1f))
            if (lastScanned != null) {
                LastScannedCard(lastScanned) { onOpenEntry(lastScanned) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showManual) {
        ManualEntryDialog(
            onDismiss = { showManual = false },
            onSubmit = { code ->
                showManual = false
                onBarcode(code, kind)
            },
        )
    }
}

@Composable
private fun CameraPreview(
    kind: ProductKind,
    onBarcode: (String, ProductKind) -> Unit,
    onCamera: (Camera) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val currentKind by rememberUpdatedState(kind)
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    // Fires once per visit to this screen; coming back from a result creates a fresh screen.
    val handled = remember { AtomicBoolean(false) }

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val scanner = createProductBarcodeScanner()
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var bound: Array<UseCase> = emptyArray()

        providerFuture.addListener({
            val p = providerFuture.get()
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor, BarcodeAnalyzer(scanner) { code ->
                if (handled.compareAndSet(false, true)) currentOnBarcode(code, currentKind)
            })
            try {
                bound = arrayOf(preview, analysis)
                onCamera(p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, *bound))
            } catch (e: Exception) {
                // No usable back camera; the manual entry button still works.
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            // Release only this screen's camera parts: another screen may already be using the camera.
            provider?.unbind(*bound)
            scanner.close()
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

@Composable
private fun Viewfinder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val progress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scanlineY",
    )
    Canvas(modifier.width(280.dp).height(200.dp)) {
        val stroke = 4.dp.toPx()
        val len = 40.dp.toPx()
        val w = size.width
        val h = size.height
        val mint = DaleelColors.Mint
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(mint, Offset(x, y), Offset(x + dx * len, y), stroke, StrokeCap.Round)
            drawLine(mint, Offset(x, y), Offset(x, y + dy * len), stroke, StrokeCap.Round)
        }
        val i = stroke / 2
        corner(i, i, 1f, 1f)
        corner(w - i, i, -1f, 1f)
        corner(i, h - i, 1f, -1f)
        corner(w - i, h - i, -1f, -1f)
        val y = h * progress
        drawLine(mint, Offset(16.dp.toPx(), y), Offset(w - 16.dp.toPx(), y), 2.dp.toPx())
    }
}

@Composable
private fun ModeToggle(kind: ProductKind, onChange: (ProductKind) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f)).padding(4.dp),
    ) {
        listOf(ProductKind.FOOD to R.string.mode_food, ProductKind.COSMETIC to R.string.mode_cosmetics).forEach { (k, label) ->
            val selected = k == kind
            Box(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Color.White else Color.Transparent)
                    .clickable { onChange(k) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    color = if (selected) DaleelColors.Ink else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.White.copy(alpha = 0.14f),
            contentColor = Color.White,
            disabledContainerColor = Color.White.copy(alpha = 0.06f),
            disabledContentColor = Color.White.copy(alpha = 0.4f),
        ),
    ) { Icon(icon, contentDescription = label) }
}

@Composable
private fun PermissionPrompt(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = DaleelColors.Mint, modifier = Modifier.size(48.dp))
        Text(stringResource(R.string.camera_permission_title), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(
            stringResource(R.string.camera_permission_body),
            color = Color.White.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Button(onClick = onGrant) { Text(stringResource(R.string.camera_permission_grant)) }
    }
}

@Composable
private fun LastScannedCard(entry: HistoryEntry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProductThumb(entry.imageUrl, entry.kind)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.last_scanned), fontSize = 12.sp, color = DaleelColors.Muted, fontWeight = FontWeight.SemiBold)
            Text(
                entry.name ?: stringResource(R.string.unknown_product),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DaleelColors.Ink,
                maxLines = 1,
            )
            ScoreBadge(entry.score, Modifier.padding(top = 4.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = DaleelColors.Muted)
    }
}

@Composable
fun ProductThumb(imageUrl: String?, kind: ProductKind, size: androidx.compose.ui.unit.Dp = 56.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(if (kind == ProductKind.FOOD) DaleelColors.FoodHeader else DaleelColors.CosmeticHeader),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl != null) {
            AsyncImage(model = imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = DaleelColors.Muted)
        }
    }
}

@Composable
private fun ManualEntryDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    val valid = code.length in 8..14
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manual_title)) },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { v -> code = v.filter(Char::isDigit).take(14) },
                label = { Text(stringResource(R.string.manual_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton(onClick = { onSubmit(code) }, enabled = valid) { Text(stringResource(R.string.search)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

