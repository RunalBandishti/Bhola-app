package com.ola.companion.ui.scooter

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ola.companion.ui.theme.OlaColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ring gauge matching the shipped speedometer arc treatment
 * (Compose Speedometer.java): one accent arc over a dim track, round caps.
 */
@Composable
fun BatteryRing(
    soc: Int,
    rangeKm: Int?,
    charging: Boolean,
    modifier: Modifier = Modifier,
) {
    val sweep by animateFloatAsState(
        targetValue = soc.coerceIn(0, 100) / 100f * 280f,
        animationSpec = tween(900),
        label = "soc",
    )
    val accent = when {
        charging -> OlaColors.Green
        soc <= 15 -> OlaColors.Red
        soc <= 30 -> OlaColors.Amber
        else -> OlaColors.Lime
    }

    Box(modifier = modifier.size(236.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2 + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val startAngle = 130f

            drawArc(
                color = OlaColors.Ink500,
                startAngle = startAngle,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            drawArc(
                brush = Brush.sweepGradient(
                    listOf(accent.copy(alpha = 0.55f), accent, OlaColors.LimeSoft),
                ),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // tick marks every 20%
            val radius = (size.minDimension - inset * 2) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            for (i in 0..5) {
                val angleRad = Math.toRadians((startAngle + i * 56f).toDouble())
                val outer = Offset(
                    (center.x + radius * cos(angleRad)).toFloat(),
                    (center.y + radius * sin(angleRad)).toFloat(),
                )
                val inner = Offset(
                    (center.x + (radius - stroke) * cos(angleRad)).toFloat(),
                    (center.y + (radius - stroke) * sin(angleRad)).toFloat(),
                )
                drawLine(
                    color = OlaColors.Ink.copy(alpha = 0.55f),
                    start = inner,
                    end = outer,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$soc",
                fontSize = 62.sp,
                fontWeight = FontWeight.SemiBold,
                color = OlaColors.TextPrimary,
                style = MaterialTheme.typography.displayLarge,
            )
            Text(
                "PERCENT",
                style = MaterialTheme.typography.labelSmall,
                color = OlaColors.TextMuted,
            )
            if (rangeKm != null) {
                Row(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(OlaColors.Ink600)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        "$rangeKm km range",
                        style = MaterialTheme.typography.labelSmall,
                        color = OlaColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun LockButton(locked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = if (locked) OlaColors.Lime else OlaColors.Red
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (locked) "TAP TO UNLOCK" else "TAP TO LOCK",
            style = MaterialTheme.typography.labelLarge,
            color = color,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
