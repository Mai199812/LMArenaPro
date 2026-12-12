package com.nh.lmarenapro.ui.components

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.LogSource
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FloatingMiniConsole(
    visible: Boolean,
    expanded: Boolean,
    logs: List<ConsoleLogEntry>,
    onSetExpanded: (Boolean) -> Unit,
    onHide: () -> Unit,
    onClear: () -> Unit,
    onOpenFullConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    val density = LocalDensity.current
    val marginPx = with(density) { 12.dp.toPx() }
    val bottomClearancePx = with(density) { 12.dp.toPx() }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    var initializedPos by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(containerSize, pillSize) {
        if (containerSize.width > 0 && containerSize.height > 0 && pillSize.width > 0 && pillSize.height > 0) {
            val maxX = (containerSize.width - pillSize.width - marginPx).coerceAtLeast(marginPx)
            val maxY = (containerSize.height - pillSize.height - marginPx).coerceAtLeast(marginPx)
            if (!initializedPos) {
                offsetX = marginPx
                offsetY = (containerSize.height - pillSize.height - bottomClearancePx).coerceIn(marginPx, maxY)
                initializedPos = true
            } else {
                offsetX = offsetX.coerceIn(marginPx, maxX)
                offsetY = offsetY.coerceIn(marginPx, maxY)
            }
        }
    }

    if (!visible) return

    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val errorCount = logs.count { it.level == LogLevel.ERROR || it.source == LogSource.ERROR }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        // Compact draggable floating terminal pill when minimized
        androidx.compose.animation.AnimatedVisibility(
            visible = !expanded,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .onSizeChanged { pillSize = it }
                .graphicsLayer { alpha = if (initializedPos) 1f else 0f }
        ) {
            Surface(
                modifier = Modifier
                    .pointerInput(containerSize, pillSize) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val maxX = (containerSize.width - pillSize.width - marginPx).coerceAtLeast(marginPx)
                            val maxY = (containerSize.height - pillSize.height - marginPx).coerceAtLeast(marginPx)
                            offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX)
                            offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxY)
                        }
                    }
                    .clip(RoundedCornerShape(50))
                    .clickable { onSetExpanded(true) },
                shape = RoundedCornerShape(50),
                color = Color(0xEB101621),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFF2B3548))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = "Abrir mini consola",
                        tint = colors.tealAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${logs.size}",
                        color = Color(0xFFF3F4F6),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (errorCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.danger)
                        )
                    }
                }
            }
        }

        // Expanded non-invasive terminal drawer
        androidx.compose.animation.AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xF50D121B),
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, Color(0xFF2A3447))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = colors.tealAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Consola Live (${logs.size})",
                                color = Color(0xFFF3F4F6),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniConsoleActionChip(
                                icon = Icons.Rounded.DeleteSweep,
                                contentDesc = "Limpiar",
                                onClick = onClear
                            )
                            MiniConsoleActionChip(
                                icon = Icons.Rounded.OpenInFull,
                                contentDesc = "Consola completa",
                                onClick = onOpenFullConsole
                            )
                            MiniConsoleActionChip(
                                icon = Icons.Rounded.ExpandMore,
                                contentDesc = "Minimizar",
                                onClick = { onSetExpanded(false) }
                            )
                            MiniConsoleActionChip(
                                icon = Icons.Rounded.Close,
                                contentDesc = "Ocultar",
                                onClick = onHide
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = Color(0xFF212938))

                    val listState = rememberLazyListState()
                    LaunchedEffect(logs.size) {
                        if (logs.isNotEmpty()) {
                            listState.animateScrollToItem(logs.lastIndex)
                        }
                    }

                    if (logs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sin logs recientes",
                                color = Color(0xFF7D899D),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(logs.takeLast(80), key = { it.id }) { entry ->
                                val tagColor = when {
                                    entry.level == LogLevel.ERROR || entry.source == LogSource.ERROR -> Color(0xFFF87171)
                                    entry.level == LogLevel.SUCCESS -> Color(0xFF34D399)
                                    entry.level == LogLevel.WARNING -> Color(0xFFFBBF24)
                                    entry.source == LogSource.SCRIPT -> Color(0xFF60A5FA)
                                    else -> Color(0xFFA7B1C2)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = timeFmt.format(Date(entry.timestampMs)),
                                        color = Color(0xFF647084),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp
                                    )
                                    Text(
                                        text = "[${entry.source.tag}]",
                                        color = tagColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = entry.message,
                                        color = Color(0xFFE5E7EB),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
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

@Composable
private fun MiniConsoleActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = Color(0xFFCBD5E1),
            modifier = Modifier.size(15.dp)
        )
    }
}
