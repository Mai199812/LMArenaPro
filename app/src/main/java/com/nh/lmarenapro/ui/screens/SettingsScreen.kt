package com.nh.lmarenapro.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.lmarenapro.BuildConfig
import com.nh.lmarenapro.model.AppSettings
import com.nh.lmarenapro.model.ArenaDomain
import com.nh.lmarenapro.model.CustomScript
import com.nh.lmarenapro.ui.components.EditorialCard
import com.nh.lmarenapro.ui.components.HeroSummaryCard
import com.nh.lmarenapro.ui.components.PastelIconTile
import com.nh.lmarenapro.ui.components.StatusPill
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import com.nh.lmarenapro.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    settings: AppSettings,
    customScripts: List<CustomScript>,
    imageCount: Int,
    viewModel: MainViewModel,
    onNavigateToWebView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    var forcedModelDraft by remember(settings.forcedModel) { mutableStateOf(settings.forcedModel) }
    var editingScriptId by remember { mutableStateOf<String?>(null) }
    var scriptNameDraft by remember { mutableStateOf("") }
    var scriptCodeDraft by remember { mutableStateOf("") }
    var scriptAutoInjectDraft by remember { mutableStateOf(false) }

    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearVaultDialog by remember { mutableStateOf(false) }

    val presetModels = remember {
        listOf(
            "" to "Auto",
            "gpt-4o" to "GPT-4o",
            "claude-3-5-sonnet" to "Claude 3.5",
            "gemini-2.5-pro" to "Gemini 2.5",
            "flux-1.1-pro" to "FLUX 1.1",
            "imagen-3" to "Imagen 3",
            "dall-e-3" to "DALL-E 3"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header
        HeroSummaryCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LMArena Pro",
                        color = colors.heroText,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · Userscript v1.1.3-mobile activo",
                        color = colors.heroText.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                StatusPill(
                    text = settings.activeDomain.label,
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = colors.heroText
                )
            }
        }

        // Section 1: Appearance & WebView Display
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Apariencia & Pantalla",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = colors.accent,
                    iconBg = colors.accentSoft,
                    title = "Tema oscuro editorial",
                    subtitle = if (settings.isDarkTheme) "Activo · Linear/Raycast Dark" else "Activo · Warm Paper & Teal",
                    checked = settings.isDarkTheme,
                    onCheckedChange = { viewModel.setDarkTheme(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.DarkMode,
                    iconTint = colors.tealAccent,
                    iconBg = colors.tealSoft,
                    title = "Tema oscuro forzado (WebView)",
                    subtitle = "Fuerza dark mode y CSS oscuro en Arena",
                    checked = settings.forceDarkWeb,
                    onCheckedChange = { viewModel.setForceDarkWeb(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Fullscreen,
                    iconTint = colors.accent,
                    iconBg = colors.accentSoft,
                    title = "Modo pantalla completa",
                    subtitle = "Oculta barra de estado y cabecera del navegador",
                    checked = settings.fullscreenMode,
                    onCheckedChange = { viewModel.setFullscreenMode(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.DesktopWindows,
                    iconTint = colors.tealAccent,
                    iconBg = colors.tealSoft,
                    title = "User-Agent Desktop",
                    subtitle = "Solicita la vista de escritorio en WebView",
                    checked = settings.desktopUserAgent,
                    onCheckedChange = { viewModel.setDesktopUserAgent(it) }
                )
            }
        }

        // Section 2: Arena Controls, NSFW & Force Models
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Arena, NSFW & Modelos",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Default Domain Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelIconTile(
                        icon = Icons.Rounded.Language,
                        tint = colors.tealAccent,
                        containerColor = colors.tealSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dominio activo",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Cambia entre lmarena.ai y arena.ai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArenaDomain.entries.forEach { domain ->
                        val active = settings.activeDomain == domain
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.switchDomain(domain) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.heroEnd else colors.surfaceWell,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.tealAccent else colors.hairline
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = domain.url,
                                    color = if (active) Color.White else colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Visibility,
                    iconTint = colors.accent,
                    iconBg = colors.accentSoft,
                    title = "Modo NSFW",
                    subtitle = "Elimina filtros CSS de desenfoque y overlays de advertencia",
                    checked = settings.nsfwModeEnabled,
                    onCheckedChange = { viewModel.setNsfwMode(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.hairline)

                // Force Model selector & custom field
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelIconTile(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = colors.tealAccent,
                        containerColor = colors.tealSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Forzar modelos",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Selecciona un preset o escribe el ID del modelo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetModels.forEach { (id, label) ->
                        val selected = settings.forcedModel.equals(id, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                forcedModelDraft = id
                                viewModel.setForcedModel(id)
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accentOnSoft,
                                containerColor = colors.surfaceWell,
                                labelColor = colors.textSecondary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = forcedModelDraft,
                        onValueChange = { forcedModelDraft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ej: flux-1.1-pro, claude-3-5-sonnet", fontSize = 12.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceWell,
                            unfocusedContainerColor = colors.surfaceWell,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.hairline,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    Button(
                        onClick = { viewModel.setForcedModel(forcedModelDraft) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Fijar")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Bolt,
                    iconTint = colors.tealAccent,
                    iconBg = colors.tealSoft,
                    title = "Auto-inyectar Userscript",
                    subtitle = "LMArena Tools Compact v1.1.3-mobile en cada carga",
                    checked = settings.autoInjectUserscript,
                    onCheckedChange = { viewModel.setAutoInjectUserscript(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Layers,
                    iconTint = colors.accent,
                    iconBg = colors.accentSoft,
                    title = "Panel flotante mejorado",
                    subtitle = "Panel nativo arrastrable adaptable al zoom",
                    checked = settings.floatingPanelVisible,
                    onCheckedChange = { viewModel.setFloatingPanelVisible(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Code,
                    iconTint = colors.tealAccent,
                    iconBg = colors.tealSoft,
                    title = "Panel DOM original (#lmarena)",
                    subtitle = "Muestra también el panel HTML del userscript dentro de la página",
                    checked = settings.showDomScriptPanel,
                    onCheckedChange = { viewModel.setShowDomScriptPanel(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.hairline)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Terminal,
                    iconTint = colors.accent,
                    iconBg = colors.accentSoft,
                    title = "Consola minimizable flotante",
                    subtitle = "Icono terminal flotante no invasivo sobre la app",
                    checked = settings.miniConsoleVisible,
                    onCheckedChange = { viewModel.setMiniConsoleVisible(it) }
                )
            }
        }

        // Section 3: Custom Script Injector
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelIconTile(
                        icon = Icons.Rounded.Code,
                        tint = colors.accent,
                        containerColor = colors.accentSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inyector de Scripts",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Ejecuta JS en vivo o guarda snippets auto-inyectables",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = scriptNameDraft,
                    onValueChange = { scriptNameDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Nombre del script (ej: Limpiar UI)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceWell,
                        unfocusedContainerColor = colors.surfaceWell,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )

                OutlinedTextField(
                    value = scriptCodeDraft,
                    onValueChange = { scriptCodeDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "// JavaScript a inyectar en lmarena.ai / arena.ai\nconsole.log('[Custom] Hola LMArena Pro');",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.textPrimary
                    ),
                    minLines = 4,
                    maxLines = 9,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceWell,
                        unfocusedContainerColor = colors.surfaceWell,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Auto-inyectar al cargar página",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Switch(
                        checked = scriptAutoInjectDraft,
                        onCheckedChange = { scriptAutoInjectDraft = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.tealAccent
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.injectCustomScriptNow(scriptNameDraft, scriptCodeDraft)
                            if (scriptCodeDraft.isNotBlank()) {
                                onNavigateToWebView()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Inyectar ahora", maxLines = 1)
                    }

                    Button(
                        onClick = {
                            viewModel.saveCustomScript(
                                existingId = editingScriptId,
                                name = scriptNameDraft,
                                code = scriptCodeDraft,
                                autoInject = scriptAutoInjectDraft
                            )
                            editingScriptId = null
                            scriptNameDraft = ""
                            scriptCodeDraft = ""
                            scriptAutoInjectDraft = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.heroEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (editingScriptId != null) "Actualizar" else "Guardar", maxLines = 1)
                    }
                }

                if (customScripts.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.hairline)
                    Text(
                        text = "Scripts guardados (${customScripts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )

                    customScripts.forEach { script ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceWell,
                            border = BorderStroke(1.dp, colors.hairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = script.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = script.code.replace("\n", " "),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Auto",
                                            fontSize = 11.sp,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                        Switch(
                                            checked = script.autoInject,
                                            onCheckedChange = { viewModel.toggleCustomScriptAutoInject(script.id) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = colors.tealAccent
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.injectCustomScriptNow(script.name, script.code)
                                            onNavigateToWebView()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Inyectar", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingScriptId = script.id
                                            scriptNameDraft = script.name
                                            scriptCodeDraft = script.code
                                            scriptAutoInjectDraft = script.autoInject
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Editar",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.deleteCustomScript(script.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Eliminar",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Cache & IndexedDB Data Management
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Datos, Caché & IndexedDB",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )

                Button(
                    onClick = { showClearCacheDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceWell,
                        contentColor = colors.textPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Limpiar caché, cookies e IndexedDB")
                }

                if (imageCount > 0) {
                    OutlinedButton(
                        onClick = { showClearVaultDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Vaciar Biblioteca ($imageCount imágenes)")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Limpiar datos del navegador") },
            text = {
                Text("Se borrará la caché del WebView, las cookies de sesión y la base IndexedDB (lmarena_interceptor). Tus imágenes guardadas en la Biblioteca nativa se conservarán.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearWebCacheAndStorage()
                        showClearCacheDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Limpiar ahora")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }

    if (showClearVaultDialog) {
        AlertDialog(
            onDismissRequest = { showClearVaultDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Vaciar Biblioteca") },
            text = { Text("¿Eliminar todas las $imageCount imágenes guardadas en la Biblioteca local?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearLibraryVault()
                        showClearVaultDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text("Vaciar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearVaultDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LMArenaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PastelIconTile(
            icon = icon,
            tint = iconTint,
            containerColor = iconBg
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceWell
            )
        )
    }
}
