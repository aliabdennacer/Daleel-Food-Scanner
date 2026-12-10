package com.daleel.scanner.ui.ai

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daleel.scanner.R
import com.daleel.scanner.data.AiOutcome
import com.daleel.scanner.data.GeminiClient
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.ui.theme.DaleelColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Photograph a product and let Gemini identify it and list its ingredients.
 * The result is scored by Daleel's own rules, marked as an AI estimate.
 */
@Composable
fun AiPhotoScreen(
    kind: ProductKind,
    barcode: String,
    apiKey: String,
    gemini: GeminiClient,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: (Product) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (apiKey.isNotEmpty() && !hasPermission) launcher.launch(Manifest.permission.CAMERA) }

    var working by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }

    if (apiKey.isEmpty()) {
        NeedKey(onBack, onOpenSettings)
        return
    }

    Box(Modifier.fillMaxSize().background(DaleelColors.CameraDark)) {
        if (hasPermission) ProductCamera(imageCapture)

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
            RoundBack(onBack)
            Text(stringResource(R.string.ai_title), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 16.dp))
            Text(stringResource(R.string.ai_hint), color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            Box(
                Modifier.padding(top = 20.dp).fillMaxWidth().aspectRatio(0.8f).border(3.dp, DaleelColors.Mint, RoundedCornerShape(20.dp)),
            )
            errorRes?.let {
                Column(
                    Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFB2392D)).padding(12.dp),
                ) {
                    Text(stringResource(it), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    errorDetail?.let { d ->
                        Text(stringResource(R.string.ai_error_details, d), color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    working = true
                    errorRes = null
                    errorDetail = null
                    takeJpeg(context, imageCapture) { jpeg ->
                        if (jpeg == null) {
                            working = false
                            errorRes = R.string.ai_error_photo
                            return@takeJpeg
                        }
                        scope.launch {
                            when (val outcome = gemini.analyse(apiKey, jpeg, kind, barcode)) {
                                is AiOutcome.Success -> {
                                    val product = outcome.result.product
                                    if (!outcome.result.isProduct || product == null) {
                                        working = false
                                        errorRes = R.string.ai_not_product
                                    } else {
                                        onDone(product)
                                    }
                                }
                                is AiOutcome.InvalidKey -> { working = false; errorRes = R.string.ai_error_key; errorDetail = outcome.detail }
                                is AiOutcome.RateLimited -> { working = false; errorRes = R.string.ai_error_limit; errorDetail = outcome.detail }
                                AiOutcome.Offline -> { working = false; errorRes = R.string.ai_error_offline }
                                is AiOutcome.Failed -> { working = false; errorRes = R.string.ai_error_generic; errorDetail = outcome.detail }
                            }
                        }
                    }
                },
                enabled = hasPermission && !working,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
            ) {
                Icon(Icons.Outlined.AutoAwesome, null)
                Spacer(Modifier.size(10.dp))
                Text(stringResource(R.string.ai_capture), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (working) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = DaleelColors.Mint)
                    Text(stringResource(R.string.ai_thinking), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun RoundBack(onBack: () -> Unit) {
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.14f), contentColor = Color.White),
    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
}

@Composable
private fun NeedKey(onBack: () -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().background(DaleelColors.Ground).statusBarsPadding().padding(16.dp)) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(44.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White, contentColor = DaleelColors.Ink),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Outlined.Key, null, tint = DaleelColors.Green, modifier = Modifier.size(48.dp))
            Text(stringResource(R.string.ai_need_key_title), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(stringResource(R.string.ai_need_key_body), color = DaleelColors.Muted, textAlign = TextAlign.Center)
            Row {
                Button(onClick = onOpenSettings, colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green)) {
                    Text(stringResource(R.string.ai_open_settings))
                }
            }
        }
    }
}

@Composable
private fun ProductCamera(imageCapture: ImageCapture) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var bound: Array<UseCase> = emptyArray()
        future.addListener({
            val p = future.get()
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            try {
                bound = arrayOf(preview, imageCapture)
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, *bound)
            } catch (e: Exception) {
                // No usable camera; the user can go back.
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            // Release only this screen's camera parts: another screen may already be using the camera.
            provider?.unbind(*bound)
        }
    }
    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

/**
 * Takes a photo and returns it as a base64 JPEG, upright and at most 1280 px on its long side,
 * which keeps the request small and well inside Gemini's free limits.
 */
private fun takeJpeg(context: android.content.Context, imageCapture: ImageCapture, onResult: (String?) -> Unit) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
                val rotation = image.imageInfo.rotationDegrees
                image.close()
                kotlinx.coroutines.MainScope().launch {
                    val encoded = withContext(Dispatchers.Default) { shrink(bytes, rotation) }
                    onResult(encoded)
                }
            }

            override fun onError(exception: ImageCaptureException) {
                onResult(null)
            }
        },
    )
}

private fun shrink(jpeg: ByteArray, rotation: Int): String? {
    // Read the size first, then decode at a reduced size so a 12+ MP photo doesn't run out of memory.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1280) sample *= 2
    val original = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null
    val longSide = maxOf(original.width, original.height)
    val scale = if (longSide > 1280) 1280f / longSide else 1f
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(rotation.toFloat())
    }
    val bitmap = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
