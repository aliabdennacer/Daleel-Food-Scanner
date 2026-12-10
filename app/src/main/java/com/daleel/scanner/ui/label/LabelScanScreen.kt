package com.daleel.scanner.ui.label

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.daleel.scanner.R
import com.daleel.scanner.domain.LabelParser
import com.daleel.scanner.domain.Nutrients
import com.daleel.scanner.domain.Origin
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.ui.theme.DaleelColors
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale

private enum class Step { INGREDIENTS, NUTRITION, REVIEW }

/**
 * Lets the user photograph a product's label when its barcode isn't in the database.
 * Text is read on the phone (ML Kit, Latin script), then shown for review before scoring.
 */
@Composable
fun LabelScanScreen(
    barcode: String,
    kind: ProductKind,
    onBack: () -> Unit,
    onDone: (Product) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(Step.INGREDIENTS) }
    var ingredients by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var sugars by rememberSaveable { mutableStateOf("") }
    var salt by rememberSaveable { mutableStateOf("") }
    var satFat by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var fibre by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }

    fun fill(n: Nutrients, overwrite: Boolean) {
        fun f(v: Double?) = v?.let { String.format(Locale.US, "%.1f", it).removeSuffix(".0") } ?: ""
        if (overwrite || sugars.isEmpty()) sugars = f(n.sugars)
        if (overwrite || salt.isEmpty()) salt = f(n.salt)
        if (overwrite || satFat.isEmpty()) satFat = f(n.saturatedFat)
        if (overwrite || kcal.isEmpty()) kcal = n.energyKcal?.toInt()?.toString() ?: ""
        if (overwrite || fibre.isEmpty()) fibre = f(n.fibre)
        if (overwrite || protein.isEmpty()) protein = f(n.proteins)
    }

    val isFood = kind == ProductKind.FOOD
    val totalSteps = if (isFood) 3 else 2

    when (step) {
        Step.INGREDIENTS -> CaptureStep(
            stepNumber = 1,
            totalSteps = totalSteps,
            title = stringResource(R.string.label_step_ingredients),
            hint = stringResource(R.string.label_step_ingredients_hint),
            onBack = onBack,
            onSkip = null,
            onText = { text ->
                ingredients = LabelParser.ingredientsSection(text)
                // The same photo sometimes catches the nutrition table too.
                if (isFood) fill(LabelParser.nutrients(text), overwrite = false)
                step = if (isFood) Step.NUTRITION else Step.REVIEW
            },
        )
        Step.NUTRITION -> CaptureStep(
            stepNumber = 2,
            totalSteps = totalSteps,
            title = stringResource(R.string.label_step_nutrition),
            hint = stringResource(R.string.label_step_nutrition_hint),
            onBack = { step = Step.INGREDIENTS },
            onSkip = { step = Step.REVIEW },
            onText = { text ->
                fill(LabelParser.nutrients(text), overwrite = true)
                step = Step.REVIEW
            },
        )
        Step.REVIEW -> {
            val defaultName = stringResource(R.string.label_product_default)
            ReviewStep(
                isFood = isFood,
                name = name, onName = { name = it },
                ingredients = ingredients, onIngredients = { ingredients = it },
                fields = listOf(
                    NutrientField(R.string.sugar, "g", sugars) { sugars = it },
                    NutrientField(R.string.salt, "g", salt) { salt = it },
                    NutrientField(R.string.sat_fat, "g", satFat) { satFat = it },
                    NutrientField(R.string.calories, "kcal", kcal) { kcal = it },
                    NutrientField(R.string.fibre, "g", fibre) { fibre = it },
                    NutrientField(R.string.protein, "g", protein) { protein = it },
                ),
                onBack = { step = Step.INGREDIENTS },
                onRetake = { step = Step.INGREDIENTS },
                onSubmit = {
                    fun d(s: String) = s.replace(',', '.').toDoubleOrNull()
                    onDone(
                        Product(
                            barcode = barcode,
                            kind = kind,
                            name = name.trim().ifEmpty { defaultName },
                            brand = null,
                            quantity = null,
                            imageUrl = null,
                            nutrients = if (isFood) Nutrients(d(sugars), d(salt), d(satFat), d(kcal), d(fibre), d(protein)) else Nutrients(),
                            additiveTags = if (isFood) LabelParser.additiveTags(ingredients) else emptyList(),
                            ingredientsText = ingredients.trim(),
                            origin = Origin.LABEL_PHOTO,
                        )
                    )
                },
            )
        }
    }
}

private data class NutrientField(val label: Int, val unit: String, val value: String, val onChange: (String) -> Unit)

@Composable
private fun CaptureStep(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    hint: String,
    onBack: () -> Unit,
    onSkip: (() -> Unit)?,
    onText: (String) -> Unit,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (!hasPermission) launcher.launch(Manifest.permission.CAMERA) }

    var reading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }

    Box(Modifier.fillMaxSize().background(DaleelColors.CameraDark)) {
        if (hasPermission) LabelCamera(imageCapture)

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.14f), contentColor = Color.White),
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.label_step_count, stepNumber, totalSteps), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 16.dp))
            Text(hint, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))

            // Framing guide for the label
            Box(
                Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .border(3.dp, DaleelColors.Mint, RoundedCornerShape(20.dp)),
            )

            if (error) {
                Text(
                    stringResource(R.string.label_nothing_read),
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFB2392D))
                        .padding(12.dp),
                )
            }

            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onSkip != null) {
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.label_skip), color = Color.White) }
                }
                Button(
                    onClick = {
                        reading = true
                        error = false
                        captureAndRead(context, imageCapture) { text ->
                            reading = false
                            if (text.isNullOrBlank()) error = true else onText(text)
                        }
                    },
                    enabled = hasPermission && !reading,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
                ) {
                    Icon(Icons.Outlined.PhotoCamera, null)
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.label_capture), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (reading) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = DaleelColors.Mint)
                    Text(stringResource(R.string.label_reading), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LabelCamera(imageCapture: ImageCapture) {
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

/** Takes one photo and reads its text on the device. Calls back on the main thread with null on failure. */
@OptIn(ExperimentalGetImage::class)
private fun captureAndRead(context: android.content.Context, imageCapture: ImageCapture, onResult: (String?) -> Unit) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val media = image.image
                if (media == null) {
                    image.close()
                    onResult(null)
                    return
                }
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees))
                    .addOnSuccessListener { onResult(it.text) }
                    .addOnFailureListener { onResult(null) }
                    .addOnCompleteListener {
                        image.close()
                        recognizer.close()
                    }
            }

            override fun onError(exception: ImageCaptureException) {
                onResult(null)
            }
        },
    )
}

@Composable
private fun ReviewStep(
    isFood: Boolean,
    name: String,
    onName: (String) -> Unit,
    ingredients: String,
    onIngredients: (String) -> Unit,
    fields: List<NutrientField>,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(DaleelColors.Ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(44.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White, contentColor = DaleelColors.Ink),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }

        Text(stringResource(R.string.label_review_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.label_review_body), color = DaleelColors.Muted)

        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text(stringResource(R.string.label_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = ingredients,
            onValueChange = onIngredients,
            label = { Text(stringResource(R.string.ingredients)) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        if (isFood) {
            Text(stringResource(R.string.label_nutrition_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            fields.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { f ->
                        OutlinedTextField(
                            value = f.value,
                            onValueChange = { v -> f.onChange(v.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) },
                            label = { Text(stringResource(f.label)) },
                            suffix = { Text(f.unit) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Button(
            onClick = onSubmit,
            enabled = ingredients.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
        ) { Text(stringResource(R.string.label_see_score), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
        OutlinedButton(onClick = onRetake, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.label_retake), textAlign = TextAlign.Center)
        }
    }
}
