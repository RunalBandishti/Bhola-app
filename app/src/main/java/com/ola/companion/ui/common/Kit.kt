package com.ola.companion.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ola.companion.ui.theme.OlaMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ---- Expressive Organic Shapes (Material 3 Expressive) ----

/** 12-lobe scalloped cookie/burst shape for milestone trophies & brand emblem. */
val ScallopedBurstShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = minOf(cx, cy) * 0.87f
    val amp = minOf(cx, cy) * 0.11f
    val lobes = 12
    val steps = 120
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
        val r = baseR + amp * cos(lobes * theta)
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Tactile spring press bounce matching Material 3 Expressive spatial physics. */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = OlaMotion.fastSpatialSpring(),
        label = "pressScale",
    )
    this
        .scale(scale)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/** Staggered entrance animation for cards when a screen mounts. */
@Composable
fun ExpressiveReveal(
    delayIndex: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, delayMillis = delayIndex * 45),
        label = "revealAlpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 24f,
        animationSpec = OlaMotion.spatialSpring(),
        label = "revealY",
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        },
    ) {
        content()
    }
}

// ---- Tonal Surface Cards (No harsh 1dp borders) ----

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    cornerRadius: Dp = 28.dp,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .padding(padding),
        content = content,
    )
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    ExpressiveCard(modifier = modifier, content = content)

@Composable
fun CardSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    ExpressiveCard(modifier = modifier, content = content)

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) = Heading(text, modifier)

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.sp,
        modifier = modifier,
    )
}

@Composable
fun EyebrowRow(
    left: String,
    right: String? = null,
    rightColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Heading(left)
        if (right != null) {
            Text(
                right,
                style = MaterialTheme.typography.labelSmall,
                color = rightColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun Pill(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingDot) LivePulseDot(fg, size = 7.dp)
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LivePulseDot(color: Color, size: Dp = 7.dp) {
    val inf = rememberInfiniteTransition(label = "pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale",
    )
    Box(
        Modifier
            .size(size)
            .scale(pulse)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun StatusDot(color: Color, size: Dp = 7.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

// ---- Material 3 Expressive Wavy Circular Gauge ----

@Composable
fun WavyCircularGauge(
    fraction: Float,
    accent: Color,
    label: String,
    charging: Boolean,
    modifier: Modifier = Modifier,
    diameter: Dp = 122.dp,
    textColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trackColor: Color = textColor.copy(alpha = 0.18f),
) {
    val sweep by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f) * 270f,
        animationSpec = OlaMotion.spatialSpring(),
        label = "gaugeSweep",
    )
    val ampFactor by animateFloatAsState(
        targetValue = if (charging) 1f else 0f,
        animationSpec = OlaMotion.effectsTween(420),
        label = "waveAmp",
    )
    val inf = rememberInfiniteTransition(label = "wavyArc")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "wavePhase",
    )

    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter)) {
            val strokePx = 9.dp.toPx()
            val radius = (minOf(size.width, size.height) - strokePx) / 2f - 4.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            val arcSize = Size(radius * 2f, radius * 2f)
            val topLeft = Offset(cx - radius, cy - radius)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokePx, cap = StrokeCap.Round),
            )

            val activeSweep = sweep.coerceAtLeast(6f)
            val steps = 110
            val waveAmp = 2.6.dp.toPx() * ampFactor
            val path = Path()
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val deg = 135f + activeSweep * t
                val rad = deg * (PI.toFloat() / 180f)
                val envelope = sin(minOf(1f, t * 7f) * (PI.toFloat() / 2f)) *
                    sin(minOf(1f, (1f - t) * 7f) * (PI.toFloat() / 2f))
                val r = radius + waveAmp * envelope * sin(t * 2f * PI.toFloat() * 13f - phase)
                val x = cx + r * cos(rad)
                val y = cy + r * sin(rad)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, accent, style = Stroke(strokePx, cap = StrokeCap.Round))

            val endRad = (135f + activeSweep) * (PI.toFloat() / 180f)
            val dot = Offset(cx + radius * cos(endRad), cy + radius * sin(endRad))
            drawCircle(accent, 6.dp.toPx(), dot)
            drawCircle(Color.White, 4.dp.toPx(), dot)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    "${(fraction * 100).roundToInt()}",
                    fontSize = (diameter.value * 0.27f).sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    style = MaterialTheme.typography.displayMedium,
                )
                Text(
                    "%",
                    fontSize = (diameter.value * 0.12f).sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Text(
                label,
                fontSize = (diameter.value * 0.082f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = textColor.copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
fun RadialGauge(
    fraction: Float,
    accent: Color,
    label: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 120.dp,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) = WavyCircularGauge(
    fraction = fraction,
    accent = accent,
    label = label,
    charging = false,
    modifier = modifier,
    diameter = diameter,
    textColor = textColor,
)

// ---- Material 3 Expressive Wavy Linear Progress Bar ----

@Composable
fun WavyLinearProgress(
    fraction: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val animFrac by animateFloatAsState(
        targetValue = fraction.coerceIn(0.02f, 1f),
        animationSpec = OlaMotion.spatialSpring(),
        label = "linFrac",
    )
    val ampFactor by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = OlaMotion.effectsTween(360),
        label = "linAmp",
    )
    val inf = rememberInfiniteTransition(label = "linWave")
    val shift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "linShift",
    )

    Canvas(modifier.fillMaxWidth().height(18.dp)) {
        val cy = size.height / 2f
        val strokePx = 4.5.dp.toPx()
        val activeW = size.width * animFrac
        val gap = 8.dp.toPx()

        if (activeW + gap < size.width) {
            drawLine(
                color = trackColor,
                start = Offset(activeW + gap, cy),
                end = Offset(size.width - 3.dp.toPx(), cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color, 2.5.dp.toPx(), Offset(size.width - 3.dp.toPx(), cy))

        val wavelength = 24.dp.toPx()
        val amp = 3.2.dp.toPx() * ampFactor
        val phasePx = shift * wavelength
        clipRect(left = 0f, top = 0f, right = activeW, bottom = size.height) {
            val path = Path()
            var x = -wavelength
            var first = true
            while (x <= activeW + wavelength) {
                val y = cy + amp * sin(((x + phasePx) / wavelength) * 2f * PI.toFloat())
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += 3f
            }
            drawPath(path, color, style = Stroke(strokePx, cap = StrokeCap.Round))
        }
    }
}

// ---- Material 3 Expressive Connected Button Group ----

@Composable
fun <T> ConnectedButtonGroup(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeContainerOf: @Composable (T) -> Color = { MaterialTheme.colorScheme.primary },
    activeContentOf: @Composable (T) -> Color = { MaterialTheme.colorScheme.onPrimary },
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { idx, item ->
            val isSelected = item == selected
            val weight by animateFloatAsState(
                targetValue = if (isSelected) 1.42f else 1f,
                animationSpec = OlaMotion.spatialSpring(),
                label = "connWeight",
            )
            val cornerStart by animateDpAsState(
                targetValue = when {
                    isSelected -> 24.dp
                    idx == 0 -> 22.dp
                    else -> 10.dp
                },
                animationSpec = OlaMotion.spatialSpring(),
                label = "cStart",
            )
            val cornerEnd by animateDpAsState(
                targetValue = when {
                    isSelected -> 24.dp
                    idx == items.lastIndex -> 22.dp
                    else -> 10.dp
                },
                animationSpec = OlaMotion.spatialSpring(),
                label = "cEnd",
            )
            val bg by animateColorAsState(
                targetValue = if (isSelected) activeContainerOf(item) else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = OlaMotion.effectsTween(260),
                label = "connBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) activeContentOf(item) else MaterialTheme.colorScheme.onSurface,
                animationSpec = OlaMotion.effectsTween(260),
                label = "connFg",
            )
            val shape = RoundedCornerShape(
                topStart = cornerStart,
                bottomStart = cornerStart,
                topEnd = cornerEnd,
                bottomEnd = cornerEnd,
            )
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(44.dp)
                    .clip(shape)
                    .background(bg)
                    .bouncyClickable(enabled = enabled, pressedScale = 0.94f) { onSelect(item) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    labelOf(item),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---- Material 3 Expressive Split Button ----

@Composable
fun ExpressiveSplitButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onPrimaryClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(topStart = 25.dp, bottomStart = 25.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                .background(containerColor)
                .bouncyClickable(onClick = onPrimaryClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = contentColor, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 25.dp, bottomEnd = 25.dp))
                .background(containerColor)
                .bouncyClickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Options", tint = contentColor, modifier = Modifier.size(22.dp))
        }
    }
}

// ---- Material 3 Expressive Thick Vertical-Handle Slider ----

@Composable
fun ExpressiveThickSlider(
    valuePercent: Int,
    minPercent: Int = 50,
    maxPercent: Int = 100,
    step: Int = 5,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = ((valuePercent - minPercent).toFloat() / (maxPercent - minPercent)).coerceIn(0f, 1f)
    val animFrac by animateFloatAsState(
        targetValue = fraction,
        animationSpec = OlaMotion.fastSpatialSpring(),
        label = "sliderFrac",
    )
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val inactive = MaterialTheme.colorScheme.surfaceContainerHighest

    fun snap(f: Float): Int {
        val steps = (maxPercent - minPercent) / step
        val snapped = minPercent + (f.coerceIn(0f, 1f) * steps).roundToInt() * step
        return snapped.coerceIn(minPercent, maxPercent)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val totalPx = with(LocalDensity.current) { maxWidth.toPx() }
        Column {
            // Floating M3 Expressive Value Bubble
            Box(Modifier.fillMaxWidth().height(30.dp)) {
                val bubbleW = 46.dp
                val bubblePx = with(LocalDensity.current) { bubbleW.toPx() }
                val xPx = (animFrac * totalPx - bubblePx / 2f).coerceIn(0f, (totalPx - bubblePx).coerceAtLeast(0f))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx.roundToInt(), 0) }
                        .width(bubbleW)
                        .height(24.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$valuePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            onValueChange(snap(offset.x / size.width))
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            onValueChange(snap(change.position.x / size.width))
                        }
                    },
            ) {
                val cy = size.height / 2f
                val trackH = 16.dp.toPx()
                val handleW = 5.dp.toPx()
                val handleH = 32.dp.toPx()
                val gap = 6.dp.toPx()
                val kx = (animFrac * (size.width - handleW) + handleW / 2f)

                val activeRight = (kx - handleW / 2f - gap).coerceAtLeast(0f)
                if (activeRight > 4f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(activeRight, trackH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                }

                val inactiveLeft = (kx + handleW / 2f + gap).coerceAtMost(size.width)
                if (size.width - inactiveLeft > 4f) {
                    drawRoundRect(
                        color = inactive,
                        topLeft = Offset(inactiveLeft, cy - trackH / 2f),
                        size = Size(size.width - inactiveLeft, trackH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                    drawCircle(primary, 2.2.dp.toPx(), Offset(size.width - 7.dp.toPx(), cy))
                }

                // Vertical bar handle (Android 16 M3 Expressive signature)
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(kx - handleW / 2f, cy - handleH / 2f),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleW / 2f, handleW / 2f),
                )
            }
        }
    }
}

// ---- Material 3 Expressive Switch (Check/Close Icon Inside Thumb) ----

@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    )
}

@Composable
fun MonoBox(
    lines: List<String>,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        lines.forEach {
            Text(
                it,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = textColor,
            )
        }
    }
}
