package com.daleel.scanner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daleel.scanner.R
import com.daleel.scanner.domain.Level
import com.daleel.scanner.ui.theme.DaleelColors
import com.daleel.scanner.ui.theme.colors

@Composable
fun Level.label(): String = stringResource(
    when (this) {
        Level.EXCELLENT -> R.string.level_excellent
        Level.GOOD -> R.string.level_good
        Level.POOR -> R.string.level_poor
        Level.BAD -> R.string.level_bad
    }
)

@Composable
fun Level.verdict(): String = stringResource(
    when (this) {
        Level.EXCELLENT -> R.string.verdict_excellent
        Level.GOOD -> R.string.verdict_good
        Level.POOR -> R.string.verdict_poor
        Level.BAD -> R.string.verdict_bad
    }
)

@Composable
fun ScoreRing(score: Int, size: Dp = 92.dp) {
    val c = Level.fromScore(score).colors()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(c.track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(c.dot, -90f, 360f * score / 100f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = DaleelColors.Ink)
            Text(stringResource(R.string.out_of_100), fontSize = 11.sp, color = DaleelColors.Muted)
        }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** Score dot + "34 · Poor", used on cards and lists. */
@Composable
fun ScoreBadge(score: Int?, modifier: Modifier = Modifier) {
    if (score == null) {
        Text("—", modifier = modifier, color = DaleelColors.Muted, fontWeight = FontWeight.Bold)
        return
    }
    val level = Level.fromScore(score)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Dot(level.colors().dot)
        Text("$score · ${level.label()}", color = level.colors().text, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}

@Composable
fun Tag(text: String, bg: Color = DaleelColors.Chip, fg: Color = Color(0xFF33443B)) {
    Text(
        text,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        color = fg,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
    )
}
