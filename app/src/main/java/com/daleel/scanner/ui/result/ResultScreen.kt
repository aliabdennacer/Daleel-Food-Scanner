package com.daleel.scanner.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.daleel.scanner.R
import com.daleel.scanner.domain.AdditiveFinding
import com.daleel.scanner.domain.CosmeticAnalysis
import com.daleel.scanner.domain.FoodAnalysis
import com.daleel.scanner.domain.IngredientFinding
import com.daleel.scanner.domain.Level
import com.daleel.scanner.domain.NutrientFinding
import com.daleel.scanner.domain.NutrientType
import com.daleel.scanner.domain.Origin
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.domain.Rating
import com.daleel.scanner.domain.Risk
import com.daleel.scanner.ui.components.Dot
import com.daleel.scanner.ui.components.ScoreRing
import com.daleel.scanner.ui.components.Tag
import com.daleel.scanner.ui.components.label
import com.daleel.scanner.ui.components.verdict
import com.daleel.scanner.ui.theme.DaleelColors
import com.daleel.scanner.ui.theme.colors
import java.util.Locale

@Composable
fun ResultScreen(
    viewModel: ResultViewModel,
    barcode: String,
    onBack: () -> Unit,
    onPhotographLabel: () -> Unit,
    onAiPhoto: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(DaleelColors.Ground)) {
        when (val s = state) {
            ResultState.Loading -> CenterMessage(onBack) {
                CircularProgressIndicator(color = DaleelColors.Green)
                Text(stringResource(R.string.loading), color = DaleelColors.Muted)
            }
            ResultState.NotFound -> CenterMessage(onBack) {
                Icon(Icons.Outlined.SearchOff, null, tint = DaleelColors.Muted, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.not_found_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.not_found_body, barcode), color = DaleelColors.Muted, textAlign = TextAlign.Center)
                Button(
                    onClick = onPhotographLabel,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Outlined.PhotoCamera, null)
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.label_cta), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(stringResource(R.string.label_cta_body), color = DaleelColors.Muted, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onAiPhoto, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.AutoAwesome, null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.ai_photo_cta))
                }
                TextButton(onClick = onBack) { Text(stringResource(R.string.scan_another)) }
            }
            ResultState.Failed -> CenterMessage(onBack) {
                Icon(Icons.Outlined.CloudOff, null, tint = DaleelColors.Muted, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.error_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.error_body), color = DaleelColors.Muted, textAlign = TextAlign.Center)
                Button(onClick = viewModel::load) { Text(stringResource(R.string.retry)) }
            }
            is ResultState.Food -> ProductPage(s.product, s.analysis.score, s.fromLabel, onBack) { FoodSections(s.analysis) }
            is ResultState.Cosmetic -> ProductPage(s.product, s.analysis.score, s.fromLabel, onBack) { CosmeticSections(s.analysis) }
        }
    }
}

@Composable
private fun CenterMessage(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        BackButton(onBack)
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) { content() }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White, contentColor = DaleelColors.Ink),
    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
}

/** Shared layout for food and cosmetics: header, name, score card, then type-specific sections. */
@Composable
private fun ProductPage(
    product: Product,
    score: Int?,
    fromLabel: Boolean,
    onBack: () -> Unit,
    sections: @Composable () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(if (product.kind == ProductKind.FOOD) DaleelColors.FoodHeader else DaleelColors.CosmeticHeader)
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            ) {
                BackButton(onBack)
                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    if (product.imageUrl != null) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = product.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(150.dp).clip(RoundedCornerShape(12.dp)),
                        )
                    } else {
                        Icon(Icons.Outlined.Inventory2, null, tint = DaleelColors.Muted, modifier = Modifier.size(72.dp))
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
                val meta = listOfNotNull(product.brand, product.quantity).joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, color = DaleelColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    product.name ?: stringResource(R.string.unknown_product),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        item { ScoreCard(score) }
        if (fromLabel) item {
            val note = when (product.origin) {
                Origin.AI_LABEL -> R.string.ai_note_label
                Origin.AI_KNOWN -> R.string.ai_note_known
                Origin.AI_TYPICAL -> R.string.ai_note_typical
                else -> R.string.label_result_note
            }
            InfoNote(stringResource(note))
        }
        item { Column { sections() } }
        item {
            Text(
                stringResource(R.string.data_source) + " " + stringResource(R.string.ratings_reviewed),
                color = DaleelColors.Muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp),
            )
        }
        item {
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp).height(56.dp).navigationBarsPadding(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
            ) {
                Icon(Icons.Outlined.QrCodeScanner, null)
                Spacer(Modifier.size(10.dp))
                Text(stringResource(R.string.scan_another), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun ScoreCard(score: Int?) {
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (score == null) {
            Icon(Icons.Outlined.Info, null, tint = DaleelColors.Muted, modifier = Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.no_score), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.no_score_body), style = MaterialTheme.typography.bodyMedium, color = DaleelColors.Muted)
            }
        } else {
            val level = Level.fromScore(score)
            ScoreRing(score)
            Column(Modifier.weight(1f)) {
                Text(level.label(), style = MaterialTheme.typography.titleLarge, color = level.colors().text)
                Text(level.verdict(), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A5A52), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DaleelColors.InfoBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Info, null, tint = DaleelColors.Green, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color(0xFF24453A))
    }
}

@Composable
private fun SectionTitle(text: String, trailing: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        if (trailing != null) Text(trailing, color = DaleelColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White),
    ) { content() }
}

@Composable
private fun FactRow(
    icon: ImageVector,
    positive: Boolean,
    title: String,
    note: String,
    value: String?,
    dot: Color?,
    onClick: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(if (positive) Color(0xFFE3F3EA) else Color(0xFFFBEDE7)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (positive) DaleelColors.Green else Color(0xFFB2392D), modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(note, style = MaterialTheme.typography.bodySmall, color = DaleelColors.Muted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (value != null) Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (dot != null) Dot(dot)
            if (trailingIcon != null) Icon(trailingIcon, null, tint = DaleelColors.Muted)
        }
    }
}

// ---------- Food ----------

@Composable
private fun FoodSections(a: FoodAnalysis) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    InfoNote(stringResource(R.string.food_method))

    var showAdditives by remember { mutableStateOf(false) }
    val riskyAdditives = a.additives.filter { it.risk != Risk.SAFE }

    if (a.negatives.isNotEmpty() || riskyAdditives.isNotEmpty()) {
        SectionTitle(stringResource(R.string.negatives))
        Card {
            if (riskyAdditives.isNotEmpty()) {
                FactRow(
                    icon = Icons.Outlined.Science,
                    positive = false,
                    title = stringResource(R.string.additives),
                    note = stringResource(R.string.additives_found, a.additives.size),
                    value = null,
                    dot = riskyAdditives.first().risk.colors().dot,
                    onClick = { showAdditives = !showAdditives },
                    trailingIcon = if (showAdditives) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                )
                if (showAdditives) a.additives.forEach { AdditiveRow(it, arabic) }
            }
            a.negatives.forEach { NutrientRow(it) }
        }
    }

    SectionTitle(stringResource(R.string.positives))
    Card {
        if (riskyAdditives.isEmpty()) {
            FactRow(
                Icons.Outlined.Science, true, stringResource(R.string.additives),
                if (a.additives.isEmpty()) stringResource(R.string.additives_none) else stringResource(R.string.additives_found, a.additives.size),
                null, Risk.SAFE.colors().dot,
            )
        }
        a.positives.forEach { NutrientRow(it) }
        if (a.organic) {
            FactRow(Icons.Outlined.Eco, true, stringResource(R.string.organic), stringResource(R.string.organic_yes), null, Risk.SAFE.colors().dot)
        }
    }

    SectionTitle(stringResource(R.string.halal_title))
    Card {
        if (a.halalFlags.isEmpty()) {
            FactRow(Icons.Outlined.Verified, true, stringResource(R.string.halal_title), stringResource(R.string.halal_ok), null, null)
        } else {
            FactRow(
                Icons.Outlined.Verified, false, stringResource(R.string.halal_flags),
                a.halalFlags.joinToString(", "), null, Risk.MODERATE.colors().dot,
            )
        }
        Text(
            stringResource(R.string.halal_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = DaleelColors.Muted,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        )
    }
}

@Composable
private fun AdditiveRow(f: AdditiveFinding, arabic: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFFAFAF8)).padding(start = 70.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("${f.code} · ${f.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                f.note?.pick(arabic) ?: stringResource(R.string.additive_no_known_risk),
                style = MaterialTheme.typography.bodySmall,
                color = DaleelColors.Muted,
            )
            if (!f.source.isNullOrBlank()) SourceText(f.source)
        }
        RiskTag(f.risk)
    }
}

@Composable
private fun NutrientRow(f: NutrientFinding) {
    val (icon, title) = when (f.type) {
        NutrientType.SUGAR -> Icons.Outlined.Cake to R.string.sugar
        NutrientType.SALT -> Icons.Outlined.Grain to R.string.salt
        NutrientType.SAT_FAT -> Icons.Outlined.WaterDrop to R.string.sat_fat
        NutrientType.CALORIES -> Icons.Outlined.LocalFireDepartment to R.string.calories
        NutrientType.FIBRE -> Icons.Outlined.Grass to R.string.fibre
        NutrientType.PROTEIN -> Icons.Outlined.FitnessCenter to R.string.protein
    }
    val note = when (f.rating) {
        Rating.EXCELLENT -> R.string.rating_excellent
        Rating.GOOD -> R.string.rating_good
        Rating.LOW_IMPACT -> R.string.rating_low_impact
        Rating.LITTLE_HIGH -> R.string.rating_little_high
        Rating.TOO_MUCH -> R.string.rating_too_much
    }
    val dot = when (f.rating) {
        Rating.EXCELLENT, Rating.LOW_IMPACT -> Risk.SAFE.colors().dot
        Rating.GOOD -> Level.GOOD.colors().dot
        Rating.LITTLE_HIGH -> Risk.MODERATE.colors().dot
        Rating.TOO_MUCH -> Risk.HIGH.colors().dot
    }
    val value = if (f.type == NutrientType.CALORIES) {
        stringResource(R.string.unit_kcal, f.value.toInt().toString())
    } else {
        stringResource(R.string.unit_g, formatGrams(f.value))
    }
    FactRow(icon, f.rating.isPositive, stringResource(title), stringResource(note), value, dot)
}

private fun formatGrams(v: Double): String =
    if (v >= 10) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.1f", v).removeSuffix(".0")

/** Where the rating comes from, e.g. "EFSA 2021" or "IARC 2B". Kept left-to-right in Arabic too. */
@Composable
private fun SourceText(source: String) {
    Text(
        stringResource(R.string.source_label, "\u2066$source\u2069"),
        fontSize = 11.sp,
        color = Color(0xFF6B7A72),
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun RiskTag(risk: Risk) {
    val c = risk.colors()
    val label = stringResource(
        when (risk) {
            Risk.HIGH -> R.string.risk_high
            Risk.MODERATE -> R.string.risk_moderate
            Risk.LOW -> R.string.risk_low
            Risk.SAFE -> R.string.risk_safe
        }
    )
    Tag(label, c.tagBg, c.tagFg)
}

// ---------- Cosmetics ----------

@Composable
private fun CosmeticSections(a: CosmeticAnalysis) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    InfoNote(stringResource(R.string.cosmetic_method))

    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            Risk.HIGH to R.string.risk_high,
            Risk.MODERATE to R.string.risk_moderate,
            Risk.LOW to R.string.risk_low,
            Risk.SAFE to R.string.risk_safe,
        ).forEach { (risk, label) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${a.count(risk)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = risk.colors().tagFg)
                Text(stringResource(label), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A5A52))
            }
        }
    }

    SectionTitle(stringResource(R.string.ingredients), stringResource(R.string.riskiest_first))
    Card {
        if (a.ingredients.isEmpty()) {
            Text(stringResource(R.string.no_ingredients), color = DaleelColors.Muted, modifier = Modifier.padding(16.dp))
        } else {
            var showAll by remember { mutableStateOf(false) }
            val visible = if (showAll) a.ingredients else a.ingredients.take(8)
            visible.forEach { IngredientRow(it, arabic) }
            if (a.ingredients.size > 8) {
                OutlinedButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                ) {
                    Icon(if (showAll) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                    Text("${a.ingredients.size}", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun IngredientRow(f: IngredientFinding, arabic: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Dot(f.risk.colors().dot, 12.dp)
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.bodyLarge)
            Text(f.note.pick(arabic), style = MaterialTheme.typography.bodySmall, color = DaleelColors.Muted)
            if (f.source.isNotBlank()) SourceText(f.source)
        }
        RiskTag(f.risk)
    }
}
