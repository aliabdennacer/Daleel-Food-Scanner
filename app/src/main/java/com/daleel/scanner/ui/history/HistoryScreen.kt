package com.daleel.scanner.ui.history

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daleel.scanner.R
import com.daleel.scanner.data.HistoryEntry
import com.daleel.scanner.domain.Level
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.ui.components.ScoreBadge
import com.daleel.scanner.ui.components.label
import com.daleel.scanner.ui.scan.ProductThumb
import com.daleel.scanner.ui.theme.DaleelColors

private enum class Filter { ALL, FOOD, COSMETIC }

@Composable
fun HistoryScreen(entries: List<HistoryEntry>, onOpen: (HistoryEntry) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    val shown = entries.filter {
        when (filter) {
            Filter.ALL -> true
            Filter.FOOD -> it.kind == ProductKind.FOOD
            Filter.COSMETIC -> it.kind == ProductKind.COSMETIC
        }
    }
    val scored = entries.mapNotNull { it.score }
    val average = if (scored.isEmpty()) null else scored.average().toInt()

    LazyColumn(
        Modifier.fillMaxSize().background(DaleelColors.Ground).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Text(
                stringResource(R.string.history_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item {
            Row(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(DaleelColors.Green)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.history_average), color = Color(0xFFCDEBDD), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(average?.toString() ?: "—", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        if (average != null) {
                            Text(
                                " ${stringResource(R.string.out_of_100)} · ${Level.fromScore(average).label()}",
                                color = Color(0xFFCDEBDD),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${entries.size}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(R.string.history_count), color = Color(0xFFCDEBDD), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Row(Modifier.padding(top = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Filter.ALL to R.string.filter_all,
                    Filter.FOOD to R.string.mode_food,
                    Filter.COSMETIC to R.string.mode_cosmetics,
                ).forEach { (f, label) ->
                    val selected = f == filter
                    Box(
                        Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) DaleelColors.Ink else Color.White)
                            .border(1.dp, if (selected) DaleelColors.Ink else Color(0xFFDADFD8), RoundedCornerShape(50))
                            .clickable { filter = f }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(label), color = if (selected) Color.White else DaleelColors.Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.History, null, tint = DaleelColors.Muted, modifier = Modifier.size(44.dp))
                    Text(stringResource(R.string.history_empty), color = DaleelColors.Muted, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(shown, key = { it.barcode }) { entry ->
                HistoryRow(entry) { onOpen(entry) }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry, onClick: () -> Unit) {
    val kindLabel = stringResource(if (entry.kind == ProductKind.FOOD) R.string.kind_food else R.string.kind_cosmetic)
    val time = DateUtils.getRelativeTimeSpanString(entry.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProductThumb(entry.imageUrl, entry.kind, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(
                entry.name ?: stringResource(R.string.unknown_product),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("$kindLabel · $time", style = MaterialTheme.typography.bodySmall, color = DaleelColors.Muted)
        }
        ScoreBadge(entry.score)
    }
}
