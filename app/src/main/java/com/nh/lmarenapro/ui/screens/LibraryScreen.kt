package com.nh.lmarenapro.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.nh.lmarenapro.model.CapturedImage
import com.nh.lmarenapro.model.DateFilter
import com.nh.lmarenapro.model.OriginFilter
import com.nh.lmarenapro.ui.components.EditorialCard
import com.nh.lmarenapro.ui.components.HeroSummaryCard
import com.nh.lmarenapro.ui.components.PastelIconTile
import com.nh.lmarenapro.ui.components.StatusPill
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import com.nh.lmarenapro.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    allImages: List<CapturedImage>,
    filteredImages: List<CapturedImage>,
    dateFilter: DateFilter,
    originFilter: OriginFilter,
    searchQuery: String,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    var selectedImage by remember { mutableStateOf<CapturedImage?>(null) }
    var imageToDelete by remember { mutableStateOf<CapturedImage?>(null) }

    val totalSizeMb = remember(allImages) {
        val bytes = allImages.sumOf { it.sizeBytes }
        formatBytes(bytes)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                            text = "Biblioteca Interceptada",
                            color = colors.heroText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${allImages.size} imágenes · $totalSizeMb en bóveda local",
                            color = colors.heroText.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.triggerScanDomImages() },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sincronizar DB",
                                tint = colors.heroText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sync DB",
                                color = colors.heroText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setImageSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Buscar por dominio, archivo o fuente...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpiar búsqueda",
                            tint = colors.textSecondary,
                            modifier = Modifier.clickable { viewModel.setImageSearchQuery("") }
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )

            // Filter rows: Date & Origin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilter.entries.forEach { df ->
                    val selected = df == dateFilter
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setDateFilter(df) },
                        label = { Text(df.label, fontSize = 12.sp) },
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

                Spacer(modifier = Modifier.width(4.dp))

                OriginFilter.entries.forEach { of ->
                    val selected = of == originFilter
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setOriginFilter(of) },
                        label = { Text(of.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.tealSoft,
                            selectedLabelColor = colors.tealAccent,
                            containerColor = colors.surface,
                            labelColor = colors.textSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.hairline,
                            selectedBorderColor = colors.tealAccent.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }

        if (filteredImages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PastelIconTile(
                            icon = Icons.Rounded.PhotoLibrary,
                            tint = colors.accent,
                            containerColor = colors.accentSoft,
                            size = 54.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (allImages.isEmpty()) {
                                "Bóveda vacía por ahora"
                            } else {
                                "Sin coincidencias para estos filtros"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (allImages.isEmpty()) {
                                "Genera imágenes en lmarena.ai o arena.ai: el userscript interceptará cada respuesta fetch/IndexedDB automáticamente y aparecerán aquí."
                            } else {
                                "Prueba quitando algún filtro de fecha u origen."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        if (allImages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { viewModel.resetLibraryFilters() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Restablecer filtros")
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 154.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredImages, key = { it.id }) { image ->
                    LibraryImageGridCard(
                        image = image,
                        viewModel = viewModel,
                        onClick = { selectedImage = image }
                    )
                }
            }
        }
    }

    selectedImage?.let { activeImg ->
        FullscreenImageDialog(
            image = activeImg,
            viewModel = viewModel,
            onDismiss = { selectedImage = null },
            onRequestDelete = { imageToDelete = activeImg }
        )
    }

    imageToDelete?.let { pendingDelete ->
        AlertDialog(
            onDismissRequest = { imageToDelete = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Eliminar imagen") },
            text = { Text("¿Eliminar \"${pendingDelete.fileName}\" de la Biblioteca local?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteImage(pendingDelete)
                        if (selectedImage?.id == pendingDelete.id) {
                            selectedImage = null
                        }
                        imageToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { imageToDelete = null }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryImageGridCard(
    image: CapturedImage,
    viewModel: MainViewModel,
    onClick: () -> Unit
) {
    val colors = LMArenaTheme.colors
    val bitmap by produceState<Bitmap?>(initialValue = null, image.filePath) {
        value = viewModel.loadThumbnail(image.filePath)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    EditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(colors.surfaceWell)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = image.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            StatusPill(
                text = image.originHost,
                containerColor = Color(0xCC0D121B),
                contentColor = Color(0xFFFAF8F4),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = image.fileName,
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateFmt.format(Date(image.timestampMs)),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                val dimText = if (image.width > 0 && image.height > 0) {
                    "${image.width}×${image.height}"
                } else {
                    formatBytes(image.sizeBytes)
                }
                Text(
                    text = dimText,
                    color = colors.textMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FullscreenImageDialog(
    image: CapturedImage,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val context = LocalContext.current
    val colors = LMArenaTheme.colors
    var showMeta by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            kotlinx.coroutines.delay(2600L)
            feedbackBanner = null
        }
    }

    val fullBitmap by produceState<Bitmap?>(initialValue = null, image.filePath) {
        value = viewModel.loadFullBitmap(image.filePath)
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.exportImageToGallery(image) { ok, msg ->
                feedbackBanner = ok to msg
            }
        } else {
            val msg = "Permiso de almacenamiento denegado"
            viewModel.emitSnackbar(msg)
            feedbackBanner = false to msg
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06080C))
        ) {
            // Zoomable & pannable image canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(image.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.4f
                                }
                            }
                        )
                    }
                    .pointerInput(image.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                offset + pan
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap!!.asImageBitmap(),
                        contentDescription = image.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                } else {
                    CircularProgressIndicator(color = colors.accent)
                }
            }

            // Top overlay header
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0xB306080C))
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = image.fileName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${image.originHost} · ${formatBytes(image.sizeBytes)}",
                        color = Color(0xFFB3BCCB),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { showMeta = !showMeta },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Detalles",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bottom metadata + actions
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC06080C))
                    .navigationBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = feedbackBanner != null) {
                    val banner = feedbackBanner
                    if (banner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (banner.first) Color(0xFF0E4D3B) else Color(0xFF7F1D1D),
                            border = BorderStroke(
                                1.dp,
                                if (banner.first) Color(0xFF34D399) else Color(0xFFFCA5A5)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = banner.second,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = showMeta) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF131822),
                        border = BorderStroke(1.dp, Color(0xFF283244)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val fullDateFmt = remember {
                            SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                        }
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Origen: ${image.originHost} (${image.captureSource})",
                                color = Color(0xFFE5E7EB),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Resolución: ${image.width}×${image.height} · ${image.mimeType}",
                                color = Color(0xFF9BA3B4),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Fecha: ${fullDateFmt.format(Date(image.timestampMs))}",
                                color = Color(0xFF9BA3B4),
                                fontSize = 12.sp
                            )
                            if (image.sourceUrl.isNotBlank()) {
                                Text(
                                    text = "URL: ${image.sourceUrl}",
                                    color = Color(0xFF7D899D),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else {
                                viewModel.exportImageToGallery(image) { ok, msg ->
                                    feedbackBanner = ok to msg
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.heroEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val shareUri = viewModel.getShareUri(image)
                            if (shareUri != null) {
                                try {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = image.mimeType
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Compartir imagen"))
                                } catch (_: Exception) {
                                    val msg = "No hay app disponible para compartir"
                                    viewModel.emitSnackbar(msg)
                                    feedbackBanner = false to msg
                                }
                            } else {
                                val msg = "No se pudo preparar archivo para compartir"
                                viewModel.emitSnackbar(msg)
                                feedbackBanner = false to msg
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir", maxLines = 1)
                    }

                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onRequestDelete),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.danger.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Eliminar",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.US, "%.0f KB", kb)
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}
