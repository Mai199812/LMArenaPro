package com.nh.lmarenapro.model

enum class ArenaDomain(
    val label: String,
    val host: String,
    val url: String
) {
    LMARENA("lmarena.ai", "lmarena.ai", "https://lmarena.ai"),
    ARENA("arena.ai", "arena.ai", "https://arena.ai");

    companion object {
        fun fromHost(host: String): ArenaDomain {
            return if (host.equals("arena.ai", ignoreCase = true) || host.endsWith(".arena.ai", ignoreCase = true)) {
                ARENA
            } else {
                LMARENA
            }
        }
    }
}

enum class NavDestination(
    val route: String,
    val label: String,
    val subtitle: String
) {
    WEBVIEW("webview", "WebView", "Arena Browser"),
    LIBRARY("library", "Biblioteca", "Captured Vault"),
    CONSOLE("console", "Consola", "Runtime Logs"),
    SETTINGS("settings", "Config", "Pro Controls")
}

data class CapturedImage(
    val id: String,
    val fileName: String,
    val filePath: String,
    val sourceUrl: String,
    val originHost: String,
    val captureSource: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val timestampMs: Long,
    val contentHash: String
)

enum class DateFilter(val label: String) {
    ALL("Todas"),
    TODAY("Hoy"),
    LAST_7_DAYS("7 días"),
    LAST_30_DAYS("30 días")
}

enum class OriginFilter(val label: String) {
    ALL("Todos"),
    LMARENA("lmarena.ai"),
    ARENA("arena.ai"),
    OTHER("Otros")
}

enum class LogSource(val tag: String) {
    SCRIPT("SCRIPT"),
    APP("APP"),
    NETWORK("NET"),
    ERROR("ERR")
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class ConsoleLogEntry(
    val id: Long,
    val timestampMs: Long,
    val source: LogSource,
    val level: LogLevel,
    val message: String
)

enum class ConsoleFilter(val label: String) {
    ALL("Todos"),
    SCRIPT("Script"),
    APP("App"),
    ERRORS("Errores")
}

data class CustomScript(
    val id: String,
    val name: String,
    val code: String,
    val autoInject: Boolean,
    val updatedAtMs: Long
)

data class AppSettings(
    val activeDomain: ArenaDomain = ArenaDomain.LMARENA,
    val isDarkTheme: Boolean = true,
    val forceDarkWeb: Boolean = true,
    val fullscreenMode: Boolean = false,
    val desktopUserAgent: Boolean = false,
    val nsfwModeEnabled: Boolean = false,
    val forcedModel: String = "",
    val autoInjectUserscript: Boolean = true,
    val floatingPanelVisible: Boolean = true,
    val floatingPanelLogExpanded: Boolean = true,
    val showDomScriptPanel: Boolean = false,
    val miniConsoleVisible: Boolean = true,
    val miniConsoleExpanded: Boolean = false
)

data class WebViewUiState(
    val currentUrl: String = ArenaDomain.LMARENA.url,
    val pageTitle: String = "LMArena",
    val isLoading: Boolean = true,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val errorMessage: String? = null,
    val errorCode: Int? = null,
    val lastSoftRefreshMs: Long = 0L,
    val sessionCapturedCount: Int = 0
)

sealed interface WebCommand {
    data class LoadUrl(val url: String) : WebCommand
    data object Reload : WebCommand
    data object GoBack : WebCommand
    data object GoForward : WebCommand
    data object SoftRefresh : WebCommand
    data object SyncIndexedDb : WebCommand
    data object ScanDomImages : WebCommand
    data class InjectScript(val name: String, val code: String) : WebCommand
    data object ApplyDynamicSettings : WebCommand
    data object ClearWebStorage : WebCommand
}
