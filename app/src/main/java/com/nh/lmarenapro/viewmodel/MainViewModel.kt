package com.nh.lmarenapro.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nh.lmarenapro.data.ConsoleRepository
import com.nh.lmarenapro.data.ImageVaultRepository
import com.nh.lmarenapro.data.SettingsRepository
import com.nh.lmarenapro.model.AppSettings
import com.nh.lmarenapro.model.ArenaDomain
import com.nh.lmarenapro.model.CapturedImage
import com.nh.lmarenapro.model.ConsoleFilter
import com.nh.lmarenapro.model.ConsoleLogEntry
import com.nh.lmarenapro.model.CustomScript
import com.nh.lmarenapro.model.DateFilter
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.LogSource
import com.nh.lmarenapro.model.OriginFilter
import com.nh.lmarenapro.model.WebCommand
import com.nh.lmarenapro.model.WebViewUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val imageVaultRepo = ImageVaultRepository(application)
    private val consoleRepo = ConsoleRepository()
    private val jsLogLock = Any()
    private var lastJsLogKey: String = ""
    private var lastJsLogAtMs: Long = 0L

    private val _settings = MutableStateFlow(settingsRepo.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _customScripts = MutableStateFlow(settingsRepo.loadCustomScripts())
    val customScripts: StateFlow<List<CustomScript>> = _customScripts.asStateFlow()

    private val _images = MutableStateFlow<List<CapturedImage>>(emptyList())
    val images: StateFlow<List<CapturedImage>> = _images.asStateFlow()

    private val _dateFilter = MutableStateFlow(DateFilter.ALL)
    val dateFilter: StateFlow<DateFilter> = _dateFilter.asStateFlow()

    private val _originFilter = MutableStateFlow(OriginFilter.ALL)
    val originFilter: StateFlow<OriginFilter> = _originFilter.asStateFlow()

    private val _imageSearchQuery = MutableStateFlow("")
    val imageSearchQuery: StateFlow<String> = _imageSearchQuery.asStateFlow()

    val filteredImages: StateFlow<List<CapturedImage>> = combine(
        _images,
        _dateFilter,
        _originFilter,
        _imageSearchQuery
    ) { items, dateF, originF, query ->
        val now = System.currentTimeMillis()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val q = query.trim().lowercase(Locale.US)

        items.filter { img ->
            val matchesDate = when (dateF) {
                DateFilter.ALL -> true
                DateFilter.TODAY -> img.timestampMs >= startOfToday
                DateFilter.LAST_7_DAYS -> img.timestampMs >= now - 7L * 24L * 60L * 60L * 1000L
                DateFilter.LAST_30_DAYS -> img.timestampMs >= now - 30L * 24L * 60L * 60L * 1000L
            }
            val hostLower = img.originHost.lowercase(Locale.US)
            val matchesOrigin = when (originF) {
                OriginFilter.ALL -> true
                OriginFilter.LMARENA -> hostLower.contains("lmarena.ai")
                OriginFilter.ARENA -> hostLower.contains("arena.ai") && !hostLower.contains("lmarena.ai")
                OriginFilter.OTHER -> !hostLower.contains("lmarena.ai") && !hostLower.contains("arena.ai")
            }
            val matchesQuery = q.isEmpty() ||
                img.fileName.lowercase(Locale.US).contains(q) ||
                img.originHost.lowercase(Locale.US).contains(q) ||
                img.sourceUrl.lowercase(Locale.US).contains(q) ||
                img.captureSource.lowercase(Locale.US).contains(q)
            matchesDate && matchesOrigin && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val consoleLogs: StateFlow<List<ConsoleLogEntry>> = consoleRepo.logs

    private val _consoleFilter = MutableStateFlow(ConsoleFilter.ALL)
    val consoleFilter: StateFlow<ConsoleFilter> = _consoleFilter.asStateFlow()

    val filteredConsoleLogs: StateFlow<List<ConsoleLogEntry>> = combine(
        consoleLogs,
        _consoleFilter
    ) { list, filter ->
        when (filter) {
            ConsoleFilter.ALL -> list
            ConsoleFilter.SCRIPT -> list.filter { it.source == LogSource.SCRIPT }
            ConsoleFilter.APP -> list.filter { it.source == LogSource.APP || it.source == LogSource.NETWORK }
            ConsoleFilter.ERRORS -> list.filter { it.level == LogLevel.ERROR || it.level == LogLevel.WARNING || it.source == LogSource.ERROR }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _webState = MutableStateFlow(
        WebViewUiState(currentUrl = _settings.value.activeDomain.url)
    )
    val webState: StateFlow<WebViewUiState> = _webState.asStateFlow()

    private val _webCommands = MutableSharedFlow<WebCommand>(extraBufferCapacity = 24)
    val webCommands: SharedFlow<WebCommand> = _webCommands.asSharedFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        consoleRepo.logApp("LMArena Pro iniciado (${_settings.value.activeDomain.url})", LogLevel.SUCCESS)
        refreshImageVault()
    }

    fun refreshImageVault() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = imageVaultRepo.loadImages()
            _images.value = loaded
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update { current ->
            val updated = transform(current)
            settingsRepo.saveSettings(updated)
            updated
        }
    }

    fun switchDomain(domain: ArenaDomain) {
        updateSettings { it.copy(activeDomain = domain) }
        _webState.update { it.copy(currentUrl = domain.url, errorMessage = null, errorCode = null) }
        consoleRepo.logApp("Dominio cambiado a ${domain.url}", LogLevel.INFO)
        _webCommands.tryEmit(WebCommand.LoadUrl(domain.url))
    }

    fun setDarkTheme(enabled: Boolean) {
        updateSettings { it.copy(isDarkTheme = enabled) }
        consoleRepo.logApp(
            if (enabled) "Tema oscuro editorial activado" else "Tema Warm Paper & Teal activado",
            LogLevel.INFO
        )
    }

    fun setForceDarkWeb(enabled: Boolean) {
        updateSettings { it.copy(forceDarkWeb = enabled) }
        consoleRepo.logApp("Modo oscuro forzado WebView: ${if (enabled) "ON" else "OFF"}")
        _webCommands.tryEmit(WebCommand.ApplyDynamicSettings)
    }

    fun setFullscreenMode(enabled: Boolean) {
        updateSettings { it.copy(fullscreenMode = enabled) }
        consoleRepo.logApp("Pantalla completa: ${if (enabled) "ON" else "OFF"}")
    }

    fun setDesktopUserAgent(enabled: Boolean) {
        updateSettings { it.copy(desktopUserAgent = enabled) }
        consoleRepo.logApp("User-Agent Desktop: ${if (enabled) "ON" else "OFF"}")
        _webCommands.tryEmit(WebCommand.Reload)
    }

    fun setNsfwMode(enabled: Boolean) {
        updateSettings { it.copy(nsfwModeEnabled = enabled) }
        consoleRepo.logApp("Modo NSFW (desenfoque/filtros): ${if (enabled) "ON" else "OFF"}")
        _webCommands.tryEmit(WebCommand.ApplyDynamicSettings)
    }

    fun setForcedModel(model: String) {
        val clean = model.trim()
        updateSettings { it.copy(forcedModel = clean) }
        consoleRepo.logApp(
            if (clean.isEmpty()) "Modelo forzado desactivado (Auto)" else "Modelo forzado: $clean"
        )
        _webCommands.tryEmit(WebCommand.ApplyDynamicSettings)
    }

    fun setAutoInjectUserscript(enabled: Boolean) {
        updateSettings { it.copy(autoInjectUserscript = enabled) }
        consoleRepo.logApp("Auto-inyección Userscript: ${if (enabled) "ON" else "OFF"}")
    }

    fun setFloatingPanelVisible(visible: Boolean) {
        updateSettings { it.copy(floatingPanelVisible = visible) }
    }

    fun toggleFloatingPanelLogExpanded() {
        updateSettings { it.copy(floatingPanelLogExpanded = !it.floatingPanelLogExpanded) }
    }

    fun setShowDomScriptPanel(visible: Boolean) {
        updateSettings { it.copy(showDomScriptPanel = visible) }
        _webCommands.tryEmit(WebCommand.ApplyDynamicSettings)
    }

    fun setMiniConsoleVisible(visible: Boolean) {
        updateSettings { it.copy(miniConsoleVisible = visible) }
    }

    fun setMiniConsoleExpanded(expanded: Boolean) {
        updateSettings { it.copy(miniConsoleExpanded = expanded) }
    }

    fun triggerSoftRefresh() {
        _webState.update { it.copy(lastSoftRefreshMs = System.currentTimeMillis()) }
        _webCommands.tryEmit(WebCommand.SoftRefresh)
    }

    fun triggerReload() {
        consoleRepo.logNetwork("Recargando página actual...")
        _webCommands.tryEmit(WebCommand.Reload)
    }

    fun triggerGoBack() {
        _webCommands.tryEmit(WebCommand.GoBack)
    }

    fun triggerGoForward() {
        _webCommands.tryEmit(WebCommand.GoForward)
    }

    fun triggerLoadUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        _webCommands.tryEmit(WebCommand.LoadUrl(normalized))
    }

    fun triggerSyncIndexedDb() {
        consoleRepo.logApp("Sincronizando imágenes desde IndexedDB...")
        _webCommands.tryEmit(WebCommand.SyncIndexedDb)
    }

    fun triggerScanDomImages() {
        consoleRepo.logApp("Escaneando imágenes visibles en el DOM...")
        _webCommands.tryEmit(WebCommand.ScanDomImages)
    }

    fun injectCustomScriptNow(name: String, code: String) {
        val cleanCode = code.trim()
        if (cleanCode.isEmpty()) {
            emitSnackbar("Escribe un script antes de inyectar")
            return
        }
        val cleanName = name.trim().ifEmpty { "Script manual" }
        consoleRepo.logScript("⚡ Inyectando \"$cleanName\"", LogLevel.INFO)
        _webCommands.tryEmit(WebCommand.InjectScript(cleanName, cleanCode))
        emitSnackbar("Script \"$cleanName\" inyectado en WebView")
    }

    fun saveCustomScript(existingId: String?, name: String, code: String, autoInject: Boolean) {
        val cleanName = name.trim().ifEmpty { "Script ${System.currentTimeMillis() % 1000}" }
        val cleanCode = code.trim()
        if (cleanCode.isEmpty()) {
            emitSnackbar("El código del script no puede estar vacío")
            return
        }
        val now = System.currentTimeMillis()
        _customScripts.update { current ->
            val updated = if (existingId != null && current.any { it.id == existingId }) {
                current.map {
                    if (it.id == existingId) {
                        it.copy(name = cleanName, code = cleanCode, autoInject = autoInject, updatedAtMs = now)
                    } else {
                        it
                    }
                }
            } else {
                listOf(
                    CustomScript(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        code = cleanCode,
                        autoInject = autoInject,
                        updatedAtMs = now
                    )
                ) + current
            }
            settingsRepo.saveCustomScripts(updated)
            updated
        }
        consoleRepo.logApp("Script \"$cleanName\" guardado", LogLevel.SUCCESS)
        emitSnackbar("Script guardado: $cleanName")
    }

    fun toggleCustomScriptAutoInject(scriptId: String) {
        _customScripts.update { current ->
            val updated = current.map {
                if (it.id == scriptId) it.copy(autoInject = !it.autoInject) else it
            }
            settingsRepo.saveCustomScripts(updated)
            updated
        }
    }

    fun deleteCustomScript(scriptId: String) {
        _customScripts.update { current ->
            val updated = current.filterNot { it.id == scriptId }
            settingsRepo.saveCustomScripts(updated)
            updated
        }
        emitSnackbar("Script eliminado")
    }

    fun clearWebCacheAndStorage() {
        consoleRepo.logApp("Limpiando caché, cookies e IndexedDB...", LogLevel.WARNING)
        _webCommands.tryEmit(WebCommand.ClearWebStorage)
        emitSnackbar("Caché y datos de IndexedDB limpiados")
    }

    fun onWebPageStarted(url: String) {
        _webState.update {
            it.copy(
                currentUrl = url,
                isLoading = true,
                progress = 10,
                errorMessage = null,
                errorCode = null
            )
        }
        consoleRepo.logNetwork("Cargando: $url")
    }

    fun onWebPageFinished(url: String, canGoBack: Boolean, canGoForward: Boolean) {
        _webState.update {
            it.copy(
                currentUrl = url,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    fun onWebProgressChanged(progress: Int, canGoBack: Boolean, canGoForward: Boolean) {
        _webState.update {
            it.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress in 1..99,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    fun onWebTitleReceived(title: String) {
        if (title.isNotBlank()) {
            _webState.update { it.copy(pageTitle = title) }
        }
    }

    fun onWebNavFlagsUpdated(canGoBack: Boolean, canGoForward: Boolean) {
        _webState.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onWebError(errorCode: Int, description: String, failingUrl: String) {
        _webState.update {
            it.copy(
                isLoading = false,
                errorCode = errorCode,
                errorMessage = description.ifBlank { "Error de red al conectar con el servidor" }
            )
        }
        consoleRepo.logError("Error ($errorCode) en $failingUrl: $description")
    }

    fun onJsLog(levelStr: String, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val key = "${levelStr.uppercase(Locale.US)}:$clean"
        synchronized(jsLogLock) {
            if (key == lastJsLogKey && (now - lastJsLogAtMs) < 300L) {
                return
            }
            lastJsLogKey = key
            lastJsLogAtMs = now
        }

        val isScriptTag = clean.contains("[LMArena]", ignoreCase = true) ||
            clean.contains("[Custom]", ignoreCase = true)
        val level = when (levelStr.uppercase(Locale.US)) {
            "ERROR" -> LogLevel.ERROR
            "WARNING", "WARN" -> LogLevel.WARNING
            else -> if (clean.contains("✅") || clean.contains("🚀")) LogLevel.SUCCESS else LogLevel.INFO
        }
        val source = when {
            isScriptTag -> LogSource.SCRIPT
            level == LogLevel.ERROR -> LogSource.ERROR
            else -> LogSource.SCRIPT
        }
        consoleRepo.log(source, level, clean)
    }

    fun onImageCapturedFromWeb(
        dataUrl: String,
        sourceUrl: String,
        currentWebUrl: String,
        captureSource: String,
        mimeTypeHint: String,
        timestampMs: Long
    ) {
        val host = resolveHost(currentWebUrl, sourceUrl)
        viewModelScope.launch {
            val saved = imageVaultRepo.saveFromDataUrl(
                dataUrl = dataUrl,
                sourceUrl = sourceUrl,
                originHost = host,
                captureSource = captureSource,
                mimeTypeHint = mimeTypeHint,
                timestampMs = timestampMs
            )
            handleImageSaved(saved)
        }
    }

    fun onImageUrlCapturedFromWeb(
        imageUrl: String,
        currentWebUrl: String,
        captureSource: String,
        userAgent: String,
        cookies: String?
    ) {
        val host = resolveHost(currentWebUrl, imageUrl)
        viewModelScope.launch {
            val saved = imageVaultRepo.saveFromRemoteUrl(
                imageUrl = imageUrl,
                originHost = host,
                captureSource = captureSource,
                userAgent = userAgent,
                cookies = cookies
            )
            handleImageSaved(saved)
        }
    }

    private fun resolveHost(currentWebUrl: String, fallbackUrl: String): String {
        return Uri.parse(currentWebUrl).host
            ?: Uri.parse(fallbackUrl).host
            ?: _settings.value.activeDomain.host
    }

    private fun handleImageSaved(saved: CapturedImage?) {
        if (saved != null) {
            refreshImageVault()
            _webState.update { it.copy(sessionCapturedCount = it.sessionCapturedCount + 1) }
            consoleRepo.logScript(
                "📸 Guardada en Biblioteca: ${saved.fileName} (${saved.originHost})",
                LogLevel.SUCCESS
            )
        }
    }

    fun setDateFilter(filter: DateFilter) {
        _dateFilter.value = filter
    }

    fun setOriginFilter(filter: OriginFilter) {
        _originFilter.value = filter
    }

    fun setImageSearchQuery(query: String) {
        _imageSearchQuery.value = query
    }

    fun resetLibraryFilters() {
        _dateFilter.value = DateFilter.ALL
        _originFilter.value = OriginFilter.ALL
        _imageSearchQuery.value = ""
    }

    fun setConsoleFilter(filter: ConsoleFilter) {
        _consoleFilter.value = filter
    }

    fun clearConsoleLogs() {
        consoleRepo.clear()
        consoleRepo.logApp("Consola limpiada", LogLevel.INFO)
    }

    fun deleteImage(image: CapturedImage) {
        viewModelScope.launch {
            val ok = imageVaultRepo.deleteImage(image.id)
            if (ok) {
                refreshImageVault()
                consoleRepo.logApp("Imagen eliminada: ${image.fileName}")
                emitSnackbar("Imagen eliminada de la Biblioteca")
            }
        }
    }

    fun clearLibraryVault() {
        viewModelScope.launch {
            val count = imageVaultRepo.clearAll()
            refreshImageVault()
            consoleRepo.logApp("Biblioteca vaciada ($count imágenes)", LogLevel.WARNING)
            emitSnackbar("Se eliminaron $count imágenes de la Biblioteca")
        }
    }

    fun exportImageToGallery(
        image: CapturedImage,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = imageVaultRepo.exportToGallery(image)
            result.onSuccess { msg ->
                consoleRepo.logApp(msg, LogLevel.SUCCESS)
                emitSnackbar(msg)
                onResult?.invoke(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Error al exportar imagen"
                consoleRepo.logError(msg)
                emitSnackbar(msg)
                onResult?.invoke(false, msg)
            }
        }
    }

    fun getShareUri(image: CapturedImage): Uri? = imageVaultRepo.getShareUri(image)

    suspend fun loadThumbnail(path: String): Bitmap? = imageVaultRepo.loadThumbnail(path)

    suspend fun loadFullBitmap(path: String): Bitmap? = imageVaultRepo.loadFullBitmap(path)

    fun logAppEvent(message: String, level: LogLevel = LogLevel.INFO) {
        consoleRepo.logApp(message, level)
    }

    fun emitSnackbar(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
