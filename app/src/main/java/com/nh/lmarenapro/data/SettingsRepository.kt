package com.nh.lmarenapro.data

import android.content.Context
import android.content.SharedPreferences
import com.nh.lmarenapro.model.AppSettings
import com.nh.lmarenapro.model.ArenaDomain
import com.nh.lmarenapro.model.CustomScript
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            val obj = JSONObject(raw)
            val domainHost = obj.optString(KEY_DOMAIN, ArenaDomain.LMARENA.host)
            AppSettings(
                activeDomain = ArenaDomain.fromHost(domainHost),
                isDarkTheme = obj.optBoolean(KEY_DARK_THEME, true),
                forceDarkWeb = obj.optBoolean(KEY_FORCE_DARK_WEB, true),
                fullscreenMode = obj.optBoolean(KEY_FULLSCREEN, false),
                desktopUserAgent = obj.optBoolean(KEY_DESKTOP_UA, false),
                nsfwModeEnabled = obj.optBoolean(KEY_NSFW, false),
                forcedModel = obj.optString(KEY_FORCED_MODEL, ""),
                autoInjectUserscript = obj.optBoolean(KEY_AUTO_INJECT, true),
                floatingPanelVisible = obj.optBoolean(KEY_PANEL_VISIBLE, true),
                floatingPanelLogExpanded = obj.optBoolean(KEY_PANEL_LOG_EXPANDED, true),
                showDomScriptPanel = obj.optBoolean(KEY_SHOW_DOM_PANEL, false),
                miniConsoleVisible = obj.optBoolean(KEY_MINI_CONSOLE_VISIBLE, true),
                miniConsoleExpanded = obj.optBoolean(KEY_MINI_CONSOLE_EXPANDED, false)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        val obj = JSONObject().apply {
            put(KEY_DOMAIN, settings.activeDomain.host)
            put(KEY_DARK_THEME, settings.isDarkTheme)
            put(KEY_FORCE_DARK_WEB, settings.forceDarkWeb)
            put(KEY_FULLSCREEN, settings.fullscreenMode)
            put(KEY_DESKTOP_UA, settings.desktopUserAgent)
            put(KEY_NSFW, settings.nsfwModeEnabled)
            put(KEY_FORCED_MODEL, settings.forcedModel)
            put(KEY_AUTO_INJECT, settings.autoInjectUserscript)
            put(KEY_PANEL_VISIBLE, settings.floatingPanelVisible)
            put(KEY_PANEL_LOG_EXPANDED, settings.floatingPanelLogExpanded)
            put(KEY_SHOW_DOM_PANEL, settings.showDomScriptPanel)
            put(KEY_MINI_CONSOLE_VISIBLE, settings.miniConsoleVisible)
            put(KEY_MINI_CONSOLE_EXPANDED, settings.miniConsoleExpanded)
        }
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    fun loadCustomScripts(): List<CustomScript> {
        if (!prefs.getBoolean(KEY_SCRIPTS_INITIALIZED, false)) {
            val defaults = defaultStarterScripts()
            saveCustomScripts(defaults)
            prefs.edit().putBoolean(KEY_SCRIPTS_INITIALIZED, true).apply()
            return defaults
        }
        val raw = prefs.getString(KEY_CUSTOM_SCRIPTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<CustomScript>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result.add(
                    CustomScript(
                        id = obj.optString(KEY_SCRIPT_ID, UUID.randomUUID().toString()),
                        name = obj.optString(KEY_SCRIPT_NAME, "Script sin nombre"),
                        code = obj.optString(KEY_SCRIPT_CODE, ""),
                        autoInject = obj.optBoolean(KEY_SCRIPT_AUTO, false),
                        updatedAtMs = obj.optLong(KEY_SCRIPT_UPDATED, System.currentTimeMillis())
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomScripts(scripts: List<CustomScript>) {
        val arr = JSONArray()
        scripts.forEach { script ->
            val obj = JSONObject().apply {
                put(KEY_SCRIPT_ID, script.id)
                put(KEY_SCRIPT_NAME, script.name)
                put(KEY_SCRIPT_CODE, script.code)
                put(KEY_SCRIPT_AUTO, script.autoInject)
                put(KEY_SCRIPT_UPDATED, script.updatedAtMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_SCRIPTS, arr.toString()).apply()
    }

    private fun defaultStarterScripts(): List<CustomScript> {
        val now = System.currentTimeMillis()
        return listOf(
            CustomScript(
                id = "starter-scan-images",
                name = "Capturar imágenes visibles del DOM",
                code = """
                    if (typeof window.__lmScanDomImages === 'function') {
                      window.__lmScanDomImages();
                    } else {
                      console.log('[Custom] Escaneo DOM ejecutado');
                    }
                """.trimIndent(),
                autoInject = false,
                updatedAtMs = now
            ),
            CustomScript(
                id = "starter-scroll-bottom",
                name = "Auto-Scroll al final del chat",
                code = """
                    (function() {
                      const scrollers = Array.from(document.querySelectorAll('main, [class*="scroll"], [class*="chat"]'));
                      const target = scrollers.find(el => el.scrollHeight > el.clientHeight) || document.documentElement;
                      target.scrollTo({ top: target.scrollHeight, behavior: 'smooth' });
                      console.log('[Custom] Scroll al final completado');
                    })();
                """.trimIndent(),
                autoInject = false,
                updatedAtMs = now
            ),
            CustomScript(
                id = "starter-sync-idb",
                name = "Sincronizar IndexedDB -> Biblioteca",
                code = """
                    if (typeof window.__lmSyncIndexedDb === 'function') {
                      window.__lmSyncIndexedDb();
                    }
                """.trimIndent(),
                autoInject = false,
                updatedAtMs = now
            )
        )
    }

    private companion object {
        const val PREFS_NAME = "lmarena_pro_prefs"
        const val KEY_SETTINGS = "app_settings_json"
        const val KEY_CUSTOM_SCRIPTS = "custom_scripts_json"
        const val KEY_SCRIPTS_INITIALIZED = "custom_scripts_initialized"

        const val KEY_DOMAIN = "activeDomain"
        const val KEY_DARK_THEME = "isDarkTheme"
        const val KEY_FORCE_DARK_WEB = "forceDarkWeb"
        const val KEY_FULLSCREEN = "fullscreenMode"
        const val KEY_DESKTOP_UA = "desktopUserAgent"
        const val KEY_NSFW = "nsfwModeEnabled"
        const val KEY_FORCED_MODEL = "forcedModel"
        const val KEY_AUTO_INJECT = "autoInjectUserscript"
        const val KEY_PANEL_VISIBLE = "floatingPanelVisible"
        const val KEY_PANEL_LOG_EXPANDED = "floatingPanelLogExpanded"
        const val KEY_SHOW_DOM_PANEL = "showDomScriptPanel"
        const val KEY_MINI_CONSOLE_VISIBLE = "miniConsoleVisible"
        const val KEY_MINI_CONSOLE_EXPANDED = "miniConsoleExpanded"

        const val KEY_SCRIPT_ID = "id"
        const val KEY_SCRIPT_NAME = "name"
        const val KEY_SCRIPT_CODE = "code"
        const val KEY_SCRIPT_AUTO = "autoInject"
        const val KEY_SCRIPT_UPDATED = "updatedAtMs"
    }
}
