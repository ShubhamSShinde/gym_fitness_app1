package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import com.example.ui.theme.ActiveTeal
import com.example.ui.theme.RingRed
import com.example.ui.theme.SportVolt

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.draw.drawBehind

@Composable
fun Modifier.frostedBackground(): Modifier {
    val isDark = isSystemInDarkTheme()
    return this.drawBehind {
        // Base Slate Background
        val bgColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
        drawRect(color = bgColor)

        if (isDark) {
            // Glowing Indigo Orb (top-left)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6366F1).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.15f),
                radius = size.width * 0.85f
            )
            // Glowing Cyan Orb (bottom-right)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF06B6D4).copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.65f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.65f),
                radius = size.width * 0.85f
            )
        } else {
            // Light theme glowing mesh (subtle)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF818CF8).copy(alpha = 0.1f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.15f),
                radius = size.width * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.65f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.65f),
                radius = size.width * 0.85f
            )
        }
    }
}

@Composable
fun GlassyCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = if (isSystemInDarkTheme()) 0.45f else 0.7f),
    borderColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isSystemInDarkTheme()) 0.15f else 0.1f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .clickable { onClick() }
            .padding(16.dp)
    } else {
        modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .padding(16.dp)
    }

    Column(
        modifier = cardModifier,
        content = content
    )
}

@Composable
fun FitnessRing(
    progress: Float, // 0.0f to 1.0f+
    ringColor: Color,
    backgroundColor: Color = ringColor.copy(alpha = 0.15f),
    strokeWidth: Dp = 12.dp,
    size: Dp = 100.dp,
    modifier: Modifier = Modifier,
    centerContent: @Composable (() -> Unit)? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceAtLeast(0f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "ring_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sweepAngle = (animatedProgress * 360f).coerceAtMost(360f)
            
            // Background ring
            drawCircle(
                color = backgroundColor,
                radius = size.toPx() / 2 - strokeWidth.toPx() / 2,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )

            // Progress ring
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
                size = Size(
                    width = size.toPx() - strokeWidth.toPx(),
                    height = size.toPx() - strokeWidth.toPx()
                ),
                topLeft = Offset(strokeWidth.toPx() / 2, strokeWidth.toPx() / 2)
            )
        }
        centerContent?.invoke()
    }
}

@Composable
fun DashboardTripleRings(
    caloriesProgress: Float,
    durationProgress: Float,
    streakProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer Ring - Calories (Red)
        FitnessRing(
            progress = caloriesProgress,
            ringColor = RingRed,
            size = 150.dp,
            strokeWidth = 12.dp
        )
        // Middle Ring - Duration (Volt)
        FitnessRing(
            progress = durationProgress,
            ringColor = SportVolt,
            size = 118.dp,
            strokeWidth = 12.dp
        )
        // Inner Ring - Streak (Teal)
        FitnessRing(
            progress = streakProgress,
            ringColor = ActiveTeal,
            size = 86.dp,
            strokeWidth = 12.dp
        )
    }
}

@Composable
fun CustomLineChart(
    points: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    lineColor: Color = SportVolt,
    gridColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    textColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
) {
    if (points.isEmpty()) return

    val maxVal = (points.maxOrNull() ?: 100f).coerceAtLeast(1f)
    val minVal = (points.minOrNull() ?: 0f).coerceAtMost(maxVal - 1f)
    val range = (maxVal - minVal).coerceAtLeast(1f)
    val bgColor = MaterialTheme.colorScheme.background

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val width = size.width
        val height = size.height
        val paddingLeft = 40f
        val paddingRight = 40f
        val paddingTop = 30f
        val paddingBottom = 40f

        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom

        // Draw horizontal grid lines and labels
        val gridLines = 4
        for (i in 0 until gridLines) {
            val ratio = i.toFloat() / (gridLines - 1)
            val y = paddingTop + chartHeight * (1f - ratio)
            val valAtLine = minVal + range * ratio

            drawLine(
                color = gridColor,
                start = Offset(paddingLeft, y),
                end = Offset(width - paddingRight, y),
                strokeWidth = 1f
            )
        }

        // Generate coordinates
        val coords = points.mapIndexed { idx, value ->
            val fractionX = if (points.size > 1) idx.toFloat() / (points.size - 1) else 0.5f
            val x = paddingLeft + fractionX * chartWidth
            val fractionY = (value - minVal) / range
            val y = paddingTop + chartHeight * (1f - fractionY)
            Offset(x, y)
        }

        // Draw background gradient area below line
        val fillPath = Path().apply {
            if (coords.isNotEmpty()) {
                moveTo(coords.first().x, height - paddingBottom)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, height - paddingBottom)
                close()
            }
        }
        
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                startY = paddingTop,
                endY = height - paddingBottom
            )
        )

        // Draw Line
        val strokePath = Path().apply {
            if (coords.isNotEmpty()) {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    // Bezier control points for smooth curves
                    val controlX1 = prev.x + (curr.x - prev.x) / 2
                    val controlY1 = prev.y
                    val controlX2 = prev.x + (curr.x - prev.x) / 2
                    val controlY2 = curr.y
                    cubicTo(controlX1, controlY1, controlX2, controlY2, curr.x, curr.y)
                }
            }
        }

        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Draw Point Circles
        coords.forEach { point ->
            drawCircle(
                color = bgColor,
                radius = 6.dp.toPx(),
                center = point
            )
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = point
            )
        }
    }
}

@Composable
fun CustomBarChart(
    values: List<Float>, // 7 values for weekly
    labels: List<String>,
    modifier: Modifier = Modifier,
    barColor: Color = ActiveTeal,
    gridColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
) {
    if (values.isEmpty()) return
    val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(10f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val width = size.width
        val height = size.height
        val paddingLeft = 20f
        val paddingRight = 20f
        val paddingTop = 20f
        val paddingBottom = 40f

        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom

        // Draw grid lines
        val lines = 3
        for (i in 0 until lines) {
            val ratio = i.toFloat() / (lines - 1)
            val y = paddingTop + chartHeight * (1f - ratio)
            drawLine(
                color = gridColor,
                start = Offset(paddingLeft, y),
                end = Offset(width - paddingRight, y),
                strokeWidth = 1f
            )
        }

        val barCount = values.size
        val barSpacing = chartWidth / (barCount * 1.5f)
        val barWidth = (chartWidth - (barSpacing * (barCount - 1))) / barCount

        for (i in 0 until barCount) {
            val valRatio = values[i] / maxVal
            val bHeight = chartHeight * valRatio
            val x = paddingLeft + i * (barWidth + barSpacing)
            val y = paddingTop + chartHeight - bHeight

            // Gradient for bar
            val brush = Brush.verticalGradient(
                colors = listOf(barColor, barColor.copy(alpha = 0.4f)),
                startY = y,
                endY = paddingTop + chartHeight
            )

            // Draw rounded bar
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, bHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}

@Composable
fun ActiveSessionRing(
    elapsedSec: Int,
    totalSec: Int, // if 0, acts as counting up stopwatch
    isPaused: Boolean,
    modifier: Modifier = Modifier,
    ringColor: Color = SportVolt
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ring_glow")
    val pulsingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val progress = if (totalSec > 0) {
        (elapsedSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    } else {
        (elapsedSec % 60) / 60f
    }

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 16.dp.toPx()
            val radius = size.width / 2 - strokePx / 2

            // Outer Glow ring (pulsing when active)
            if (!isPaused) {
                drawCircle(
                    color = ringColor.copy(alpha = pulsingAlpha * 0.15f),
                    radius = radius + 4.dp.toPx(),
                    style = Stroke(width = strokePx + 4.dp.toPx())
                )
            }

            // Background ring
            drawCircle(
                color = ringColor.copy(alpha = 0.1f),
                radius = radius,
                style = Stroke(width = strokePx)
            )

            // Progress Arc
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = progress * 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(strokePx / 2, strokePx / 2)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val minutes = elapsedSec / 60
            val seconds = elapsedSec % 60
            val timeText = String.format("%02d:%02d", minutes, seconds)

            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 48.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = if (isPaused) "PAUSED" else if (totalSec > 0) "TIME REMAINING" else "WORKOUT TIME",
                style = MaterialTheme.typography.labelSmall,
                color = if (isPaused) RingRed else ringColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
    }
}
