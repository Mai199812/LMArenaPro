package com.nh.lmarenapro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.lmarenapro.model.AppSettings
import com.nh.lmarenapro.model.ConsoleFilter
import com.nh.lmarenapro.model.ConsoleLogEntry
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.LogSource
import com.nh.lmarenapro.ui.components.EditorialCard
import com.nh.lmarenapro.ui.components.HeroSummaryCard
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import com.nh.lmarenapro.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsoleScreen(
    allLogs: List<ConsoleLogEntry>,
    filteredLogs: List<ConsoleLogEntry>,
    filter: ConsoleFilter,
    settings: AppSettings,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    val clipboard = LocalClipboardManager.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    var autoScroll by remember { mutableStateOf(true) }

    val scriptCount = allLogs.count { it.source == LogSource.SCRIPT }
    val errorCount = allLogs.count { it.level == LogLevel.ERROR || it.source == LogSource.ERROR }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeroSummaryCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Consola de Runtime",
                        color = colors.heroText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${allLogs.size} eventos · $scriptCount script · $errorCount errores",
                        color = colors.heroText.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Mini",
                        color = colors.heroText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = settings.miniConsoleVisible,
                        onCheckedChange = { viewModel.setMiniConsoleVisible(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                }
            }
        }

        // Filter & Action Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConsoleFilter.entries.forEach { cf ->
                    val selected = cf == filter
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setConsoleFilter(cf) },
                        label = { Text(cf.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accentOnSoft,
                            containerColor = colors.surface,
                            labelColor = colors.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.hairline,
                            selectedBorderColor = colors.accent.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val text = filteredLogs.joinToString("\n") { entry ->
                                "[${timeFmt.format(Date(entry.timestampMs))}] [${entry.source.tag}] ${entry.message}"
                            }
                            clipboard.setText(AnnotatedString(text))
                            viewModel.emitSnackbar("Logs copiados al portapapeles")
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copiar logs",
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(18.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.clearConsoleLogs() },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Limpiar consola",
                        tint = colors.accent,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(18.dp)
                    )
                }
            }
        }

        // Terminal container
        EditorialCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            containerColor = Color(0xFF0B0F17)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = Color(0xFF34B38A),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "lmarena-pro.log",
                        color = Color(0xFFCBD5E1),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = if (autoScroll) "Auto-scroll ON" else "Auto-scroll OFF",
                    color = if (autoScroll) Color(0xFF34B38A) else Color(0xFF64748B),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { autoScroll = !autoScroll }
                )
            }

            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E2636))

            val listState = rememberLazyListState()
            LaunchedEffect(filteredLogs.size, autoScroll) {
                if (autoScroll && filteredLogs.isNotEmpty()) {
                    listState.animateScrollToItem(filteredLogs.lastIndex)
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay eventos en esta categoría",
                        color = Color(0xFF64748B),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.5.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { entry ->
                        val tagColor = when {
                            entry.level == LogLevel.ERROR || entry.source == LogSource.ERROR -> Color(0xFFF87171)
                            entry.level == LogLevel.SUCCESS -> Color(0xFF34D399)
                            entry.level == LogLevel.WARNING -> Color(0xFFFBBF24)
                            entry.source == LogSource.SCRIPT -> Color(0xFF60A5FA)
                            entry.source == LogSource.NETWORK -> Color(0xFFA78BFA)
                            else -> Color(0xFF94A3B8)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = timeFmt.format(Date(entry.timestampMs)),
                                color = Color(0xFF64748B),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "[${entry.source.tag}]",
                                color = tagColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = entry.message,
                                color = Color(0xFFE2E8F0),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
