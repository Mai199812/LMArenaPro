package com.nh.lmarenapro.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.lmarenapro.model.ConsoleLogEntry
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EnhancedFloatingPanel(
    visible: Boolean,
    logExpanded: Boolean,
    recentLogs: List<ConsoleLogEntry>,
    capturedCount: Int,
    containerSize: IntSize,
    onSoftRefresh: () -> Unit,
    onScanImages: () -> Unit,
    onToggleLogExpanded: () -> Unit,
    onHideCompletely: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    val density = LocalDensity.current
    val marginPx = with(density) { 12.dp.toPx() }
    val bottomClearancePx = with(density) { 80.dp.toPx() }

    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    var initializedPos by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var spinCount by remember { mutableIntStateOf(0) }
    val syncRotation by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = tween(durationMillis = 480),
        label = "softRefreshSpin"
    )

    LaunchedEffect(containerSize, panelSize) {
        if (containerSize.width > 0 && containerSize.height > 0 && panelSize.width > 0 && panelSize.height > 0) {
            val maxX = (containerSize.width - panelSize.width - marginPx).coerceAtLeast(marginPx)
            val maxY = (containerSize.height - panelSize.height - marginPx).coerceAtLeast(marginPx)
            if (!initializedPos) {
                offsetX = maxX
                offsetY = (containerSize.height - panelSize.height - bottomClearancePx).coerceIn(marginPx, maxY)
                initializedPos = true
            } else {
                offsetX = offsetX.coerceIn(marginPx, maxX)
                offsetY = offsetY.coerceIn(marginPx, maxY)
            }
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .onSizeChanged { panelSize = it }
            .graphicsLayer { alpha = if (initializedPos) 1f else 0f }
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 168.dp, max = 224.dp)
                .pointerInput(containerSize, panelSize) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxX = (containerSize.width - panelSize.width - marginPx).coerceAtLeast(marginPx)
                        val maxY = (containerSize.height - panelSize.height - marginPx).coerceAtLeast(marginPx)
                        offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxY)
                    }
                },
            shape = RoundedCornerShape(18.dp),
            color = Color(0xEE111621),
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, Color(0xFF2B3548))
        ) {
            Column(
                modifier = Modifier.padding(10.dp)
            ) {
                // Header bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Arrastrar panel",
                            tint = Color(0xFF7D899D),
                            modifier = Modifier.size(14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.tealAccent)
                        )
                        Text(
                            text = "LMArena",
                            color = Color(0xFFF3F4F6),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (capturedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.heroEnd.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "$capturedCount",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onToggleLogExpanded() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (logExpanded) {
                                    Icons.Rounded.KeyboardArrowDown
                                } else {
                                    Icons.Rounded.KeyboardArrowUp
                                },
                                contentDescription = "Minimizar log",
                                tint = Color(0xFFB4BDCE),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onHideCompletely() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Ocultar panel",
                                tint = Color(0xFFB4BDCE),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Action row: Desatascar + Capture DOM scan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            spinCount++
                            onSoftRefresh()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = syncRotation }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Desatascar",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onScanImages() },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.heroStart,
                        border = BorderStroke(1.dp, colors.tealAccent.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = "Capturar imágenes",
                                tint = Color(0xFFFAF8F4),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Minimizable Debug Log
                androidx.compose.animation.AnimatedVisibility(visible = logExpanded) {
                    Column {
                        Spacer(modifier = Modifier.height(7.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp, max = 76.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x99070A0F),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                        ) {
                            val scrollState = rememberScrollState()
                            LaunchedEffect(recentLogs.size) {
                                scrollState.animateScrollTo(scrollState.maxValue)
                            }
                            Column(
                                modifier = Modifier
                                    .verticalScroll(scrollState)
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val tail = recentLogs.takeLast(4)
                                if (tail.isEmpty()) {
                                    Text(
                                        text = "Listo · interceptación activa",
                                        color = Color(0xFF9BA3B4),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        lineHeight = 12.sp
                                    )
                                } else {
                                    tail.forEach { entry ->
                                        val stamp = timeFmt.format(Date(entry.timestampMs))
                                        Text(
                                            text = "[$stamp] ${entry.message}",
                                            color = Color(0xFFCFD6E3),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.5.sp,
                                            lineHeight = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
