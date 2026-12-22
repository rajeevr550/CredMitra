package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.CreditFactor
import com.example.data.ScoreSnapshot
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusExcellent
import com.example.ui.theme.StatusFair
import com.example.ui.theme.StatusGood
import com.example.ui.theme.StatusPoor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun scoreBandColor(score: Int): Color = when {
    score >= 780 -> StatusExcellent
    score >= 720 -> StatusGood
    score >= 650 -> StatusFair
    score >= 300 -> StatusPoor
    else -> Color(0xFF7D9189)
}

@Composable
fun CreditScoreGauge(
    score: Int,
    targetScore: Int,
    bandLabel: String,
    modifier: Modifier = Modifier
) {
    val normalizedTarget = if (score in 300..900) ((score - 300f) / 600f).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "scoreSweep"
    )
    val bandColor = scoreBandColor(score)
    val trackColor = Color.White.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(230.dp)) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f + 12.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset + 12.dp.toPx())
            val startAngle = 150f
            val totalSweep = 240f

            // Background arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Gradient progress arc
            if (animatedProgress > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to StatusPoor,
                        0.45f to StatusFair,
                        0.72f to Color(0xFF34D399),
                        1.0f to Color(0xFF6EE7B7)
                    ),
                    startAngle = startAngle,
                    sweepAngle = totalSweep * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Luminous indicator knob
                val knobAngleDeg = startAngle + totalSweep * animatedProgress
                val rad = knobAngleDeg * PI / 180.0
                val radius = arcSize.width / 2f
                val cx = topLeft.x + radius
                val cy = topLeft.y + radius
                val kx = (cx + radius * cos(rad)).toFloat()
                val ky = (cy + radius * sin(rad)).toFloat()

                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = strokeWidth * 0.85f,
                    center = Offset(kx, ky)
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.48f,
                    center = Offset(kx, ky)
                )
            }

            // Target marker tick
            val targetNorm = ((targetScore - 300f) / 600f).coerceIn(0f, 1f)
            val tickAngle = (startAngle + totalSweep * targetNorm) * PI / 180.0
            val radius = arcSize.width / 2f
            val cx = topLeft.x + radius
            val cy = topLeft.y + radius
            val innerR = radius - strokeWidth * 0.82f
            val outerR = radius + strokeWidth * 0.82f
            drawLine(
                color = Color(0xFFF5B742),
                start = Offset((cx + innerR * cos(tickAngle)).toFloat(), (cy + innerR * sin(tickAngle)).toFloat()),
                end = Offset((cx + outerR * cos(tickAngle)).toFloat(), (cy + outerR * sin(tickAngle)).toFloat()),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            Text(
                text = if (score >= 300) score.toString() else "---",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 48.sp,
                color = Color.White,
                letterSpacing = (-1.5).sp
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                color = bandColor.copy(alpha = 0.24f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = bandLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Target $targetScore · Range 300–900",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun ScoreTrendChart(
    snapshots: List<ScoreSnapshot>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    if (snapshots.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Save score snapshots to see your 6-month trend",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val displayed = snapshots.takeLast(6)
    val minScore = (displayed.minOf { it.score } - 25L).coerceAtLeast(300L).toFloat()
    val maxScore = (displayed.maxOf { it.score } + 25L).coerceAtMost(900L).toFloat()
    val range = (maxScore - minScore).coerceAtLeast(20f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (displayed.size - 1).coerceAtLeast(1)

            // Horizontal reference lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val pts = displayed.mapIndexed { idx, snap ->
                val x = idx * stepX
                val y = h - ((snap.score.toFloat() - minScore) / range) * h
                Offset(x, y)
            }

            val fillPath = Path().apply {
                moveTo(pts.first().x, h)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
            )

            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            pts.forEachIndexed { i, p ->
                drawCircle(
                    color = if (i == pts.lastIndex) lineColor else Color.White,
                    radius = if (i == pts.lastIndex) 6.dp.toPx() else 4.dp.toPx(),
                    center = p
                )
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx(),
                    center = p,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            displayed.forEach { snap ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = snap.score.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = snap.monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CreditFactorCard(
    factor: CreditFactor,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        factor.scoreRatio >= 0.8f -> StatusExcellent
        factor.scoreRatio >= 0.55f -> StatusFair
        else -> StatusPoor
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onAskAi),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = factor.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${factor.subtitle} · ${factor.weightLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = factor.valueText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = factor.rating,
                        style = MaterialTheme.typography.labelSmall,
                        color = barColor
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { factor.scoreRatio.coerceIn(0.05f, 1f) },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = factor.tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LanguageSelectorBar(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(lang) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.nativeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun StatusDotPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
