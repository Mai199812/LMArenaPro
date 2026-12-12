package com.nh.lmarenapro.data

import com.nh.lmarenapro.model.AppSettings
import org.json.JSONObject

object LMArenaScripts {

    /**
     * Exact, complete, unmodified userscript provided by the user.
     */
    val COMPACT_USERSCRIPT: String = """
// ==UserScript==
// @name         LMArena Tools Compact
// @namespace    lmarena.interceptor
// @version      1.1.3-mobile
// @description  Intercepta imágenes + soft refresh + panel pequeño y adaptable al zoom
// @match        https://arena.ai/*
// @match        https://*.arena.ai/*
// @match        https://lmarena.ai/*
// @match        https://*.lmarena.ai/*
// @grant        GM_download
// @run-at       document-start
// ==/UserScript==

(function () {
  'use strict';

  if (window.lm_interceptor_active) return;
  window.lm_interceptor_active = true;

  let dbPromise = null;
  let debugLog = [];
  let isDragging = false;
  let startX = 0, startY = 0, panelX = 10, panelY = 70;

  function log(msg) {
    const line = `[${'$'}{new Date().toLocaleTimeString()}] ${'$'}{msg}`;
    debugLog.push(line);
    if (debugLog.length > 25) debugLog.shift();
    console.log('[LMArena]', msg);
    const el = document.getElementById('lm-debug');
    if (el) el.textContent = debugLog.slice(-4).join('\n');
  }

  function openDB() {
    if (dbPromise) return dbPromise;
    dbPromise = new Promise((resolve, reject) => {
      const req = indexedDB.open('lmarena_interceptor', 1);
      req.onupgradeneeded = (e) => {
        const db = e.target.result;
        if (!db.objectStoreNames.contains('images')) {
          db.createObjectStore('images', { keyPath: 'id', autoIncrement: true });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
    return dbPromise;
  }

  async function saveImage(blob, meta) {
    try {
      const db = await openDB();
      const tx = db.transaction('images', 'readwrite');
      tx.objectStore('images').add({ blob, meta, ts: Date.now() });
      log(`✅ Imagen guardada`);
    } catch (e) {
      log(`❌ Error: ${'$'}{e.message}`);
    }
  }

  // Fetch hook
  const origFetch = window.fetch;
  window.fetch = async function (...args) {
    const res = await origFetch.apply(this, args);
    try {
      const url = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url);
      const clone = res.clone();
      const ct = (clone.headers && clone.headers.get && clone.headers.get('content-type')) || '';
      if (/^image\//i.test(ct) || /\.(png|jpe?g|webp|gif)(\?|${'$'})/i.test(url || '')) {
        clone.blob().then(b => saveImage(b, { url, source: 'fetch' })).catch(() => {});
      }
    } catch (e) {}
    return res;
  };

  function softRefresh() {
    log('🔄 Soft refresh');
    document.dispatchEvent(new Event('visibilitychange', { bubbles: true }));
    window.dispatchEvent(new Event('focus', { bubbles: true }));
  }

  function applyPanelPos(panel) {
    panel.style.bottom = panelY + 'px';
    panel.style.right = panelX + 'px';
  }

  function createPanel() {
    if (document.getElementById('lmarena-interceptor-panel')) return;

    const panel = document.createElement('div');
    panel.id = 'lmarena-interceptor-panel';

    panel.style.cssText = `
      position: fixed !important;
      bottom: ${'$'}{panelY}px !important;
      right: ${'$'}{panelX}px !important;
      z-index: 2147483647 !important;
      background: rgba(15,15,25,0.95) !important;
      color: #fff !important;
      padding: 8px 10px !important;
      border-radius: 10px !important;
      font-family: system-ui, sans-serif !important;
      font-size: 12px !important;
      box-shadow: 0 4px 16px rgba(0,0,0,0.5) !important;
      min-width: 140px !important;
      max-width: 42vw !important;
      cursor: move !important;
      user-select: none !important;
      touch-action: none !important;
      line-height: 1.3 !important;
    `;

    panel.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;gap:6px;">
        <strong style="font-size:12px;">LMArena</strong>
        <button id="lm-close" style="background:none;border:none;color:#aaa;font-size:15px;cursor:pointer;padding:0 2px;line-height:1;">×</button>
      </div>
      <button id="lm-refresh" style="background:#4a90d9;border:none;color:#fff;padding:6px 10px;border-radius:7px;cursor:pointer;width:100%;font-size:12px;">🔄 Desatascar</button>
      <div id="lm-debug" style="margin-top:6px;background:rgba(0,0,0,0.3);padding:4px 6px;border-radius:5px;font-size:10px;color:#bbb;max-height:60px;overflow:auto;line-height:1.25;">Listo</div>
    `;

    document.body.appendChild(panel);

    document.getElementById('lm-close').onclick = () => panel.remove();
    document.getElementById('lm-refresh').onclick = (e) => {
      e.stopPropagation();
      softRefresh();
    };

    // Drag
    function startDrag(e) {
      if (e.target.tagName === 'BUTTON') return;
      isDragging = true;
      const clientX = e.touches ? e.touches[0].clientX : e.clientX;
      const clientY = e.touches ? e.touches[0].clientY : e.clientY;
      startX = clientX;
      startY = clientY;
      e.preventDefault();
    }

    function moveDrag(e) {
      if (!isDragging) return;
      const clientX = e.touches ? e.touches[0].clientX : e.clientX;
      const clientY = e.touches ? e.touches[0].clientY : e.clientY;
      const dx = startX - clientX;
      const dy = startY - clientY;
      panelX = Math.max(0, panelX + dx);
      panelY = Math.max(0, panelY + dy);
      startX = clientX;
      startY = clientY;
      applyPanelPos(panel);
      e.preventDefault();
    }

    function endDrag() {
      isDragging = false;
    }

    panel.addEventListener('mousedown', startDrag);
    panel.addEventListener('touchstart', startDrag, { passive: false });
    window.addEventListener('mousemove', moveDrag, { passive: false });
    window.addEventListener('touchmove', moveDrag, { passive: false });
    window.addEventListener('mouseup', endDrag);
    window.addEventListener('touchend', endDrag);

    log('✅ Panel listo');
  }

  function tryCreatePanel() {
    if (document.body) createPanel();
    else setTimeout(tryCreatePanel, 300);
  }

  tryCreatePanel();
  setTimeout(tryCreatePanel, 1000);
  setTimeout(tryCreatePanel, 3000);

  log('🚀 Script cargado');
})();
    """.trimIndent()

    /**
     * Native companion bridge injected before COMPACT_USERSCRIPT.
     * Captures logs and IndexedDB blobs cleanly without modifying the original userscript.
     */
    val PRE_HOOK_BRIDGE_JS: String = """
(function () {
  if (window.__lmProBridgeInstalled) return;
  window.__lmProBridgeInstalled = true;
  window.__lmSyncedIds = window.__lmSyncedIds || new Set();
  window.__lmDomPanelVisible = false;

  function forwardLog(level, args) {
    try {
      if (!window.AndroidLMArena || typeof window.AndroidLMArena.onJsLog !== 'function') return;
      const parts = Array.from(args || []).map(a => {
        if (typeof a === 'string') return a;
        try { return JSON.stringify(a); } catch (_) { return String(a); }
      });
      const text = parts.join(' ').trim();
      if (text) window.AndroidLMArena.onJsLog(level, text);
    } catch (_) {}
  }

  const _origLog = console.log.bind(console);
  const _origWarn = console.warn.bind(console);
  const _origError = console.error.bind(console);

  console.log = function (...args) {
    forwardLog('INFO', args);
    return _origLog(...args);
  };
  console.warn = function (...args) {
    forwardLog('WARNING', args);
    return _origWarn(...args);
  };
  console.error = function (...args) {
    forwardLog('ERROR', args);
    return _origError(...args);
  };

  function sendBlobToNative(blob, url, source, ts, idKey) {
    try {
      if (!blob || !(blob instanceof Blob)) return;
      if (blob.size < 64) return;
      if (!window.AndroidLMArena || typeof window.AndroidLMArena.onImageCaptured !== 'function') return;
      if (idKey !== undefined && idKey !== null) {
        if (window.__lmSyncedIds.has(String(idKey))) return;
        window.__lmSyncedIds.add(String(idKey));
      }
      const reader = new FileReader();
      reader.onloadend = function () {
        try {
          const dataUrl = reader.result;
          if (typeof dataUrl === 'string' && dataUrl.startsWith('data:')) {
            window.AndroidLMArena.onImageCaptured(
              dataUrl,
              String(url || window.location.href),
              String(source || 'fetch'),
              String(blob.type || 'image/png'),
              Number(ts || Date.now())
            );
          }
        } catch (_) {}
      };
      reader.readAsDataURL(blob);
    } catch (_) {}
  }

  if (typeof window.GM_download !== 'function') {
    window.GM_download = function (details) {
      try {
        const url = typeof details === 'string' ? details : (details && details.url);
        if (!url) return;
        fetch(url).then(r => r.blob()).then(b => {
          sendBlobToNative(b, url, 'gm-download', Date.now());
        }).catch(() => {});
      } catch (_) {}
    };
  }

  try {
    const origAdd = IDBObjectStore.prototype.add;
    const origPut = IDBObjectStore.prototype.put;

    function inspectStoreWrite(store, value) {
      try {
        if (store && store.name === 'images' && value && value.blob instanceof Blob) {
          const meta = value.meta || {};
          sendBlobToNative(value.blob, meta.url || window.location.href, meta.source || 'fetch', value.ts || Date.now(), value.id);
        }
      } catch (_) {}
    }

    IDBObjectStore.prototype.add = function (value, key) {
      inspectStoreWrite(this, value);
      return origAdd.apply(this, arguments);
    };
    IDBObjectStore.prototype.put = function (value, key) {
      inspectStoreWrite(this, value);
      return origPut.apply(this, arguments);
    };
  } catch (_) {}

  window.__lmSyncIndexedDb = function () {
    try {
      const req = indexedDB.open('lmarena_interceptor', 1);
      req.onupgradeneeded = function (e) {
        const db = e.target.result;
        if (!db.objectStoreNames.contains('images')) {
          db.createObjectStore('images', { keyPath: 'id', autoIncrement: true });
        }
      };
      req.onsuccess = function () {
        try {
          const db = req.result;
          if (!db.objectStoreNames.contains('images')) return;
          const tx = db.transaction('images', 'readonly');
          const store = tx.objectStore('images');
          const allReq = store.getAll();
          allReq.onsuccess = function () {
            const list = allReq.result || [];
            list.forEach(function (item) {
              if (item && item.blob instanceof Blob) {
                const meta = item.meta || {};
                sendBlobToNative(item.blob, meta.url || window.location.href, meta.source || 'indexeddb', item.ts || Date.now(), 'idb_' + item.id);
              }
            });
            console.log('[LMArena] Sync IndexedDB completado (' + list.length + ' registros)');
          };
        } catch (err) {
          console.error('[LMArena] Sync IndexedDB error:', err && err.message);
        }
      };
    } catch (e) {
      console.error('[LMArena] Open IndexedDB error:', e && e.message);
    }
  };

  window.__lmScanDomImages = function () {
    try {
      let count = 0;
      const imgs = document.querySelectorAll('img');
      imgs.forEach(function (img) {
        try {
          if (!img.complete) return;
          const w = img.naturalWidth || img.width || 0;
          const h = img.naturalHeight || img.height || 0;
          if (w < 120 || h < 120) return;
          const src = img.currentSrc || img.src || '';
          if (!src) return;
          if (src.startsWith('data:image/')) {
            if (window.AndroidLMArena && typeof window.AndroidLMArena.onImageCaptured === 'function') {
              window.AndroidLMArena.onImageCaptured(src, window.location.href, 'dom-scan', 'image/png', Date.now());
              count++;
            }
          } else if (src.startsWith('blob:') || /^https?:\/\//i.test(src)) {
            fetch(src).then(r => r.blob()).then(b => {
              sendBlobToNative(b, src, 'dom-scan', Date.now(), 'dom_' + src);
            }).catch(() => {});
            count++;
          }
        } catch (_) {}
      });
      console.log('[LMArena] Escaneo DOM completado (' + count + ' candidatas)');
    } catch (e) {
      console.error('[LMArena] DOM scan error:', e && e.message);
    }
  };

  window.__lmSoftRefresh = function () {
    try {
      console.log('[LMArena] 🔄 Soft refresh');
      document.dispatchEvent(new Event('visibilitychange', { bubbles: true }));
      window.dispatchEvent(new Event('focus', { bubbles: true }));
      const btn = document.getElementById('lm-refresh');
      if (btn && typeof btn.click === 'function') {
        // Trigger visual refresh inside DOM debug box if present
        const dbg = document.getElementById('lm-debug');
        if (dbg) dbg.textContent = '[' + new Date().toLocaleTimeString() + '] 🔄 Soft refresh';
      }
    } catch (_) {}
  };

  window.__lmSetDomPanelVisible = function (visible) {
    window.__lmDomPanelVisible = !!visible;
    const panel = document.getElementById('lmarena-interceptor-panel');
    if (panel) {
      panel.style.setProperty('display', visible ? 'block' : 'none', 'important');
    }
  };

  try {
    const observer = new MutationObserver(function () {
      const panel = document.getElementById('lmarena-interceptor-panel');
      if (panel) {
        panel.style.setProperty('display', window.__lmDomPanelVisible ? 'block' : 'none', 'important');
      }
    });
    const attach = function () {
      if (document.documentElement) {
        observer.observe(document.documentElement, { childList: true, subtree: true });
      } else {
        setTimeout(attach, 200);
      }
    };
    attach();
  } catch (_) {}
})();
    """.trimIndent()

    val SOFT_REFRESH_JS: String = """
(function() {
  if (typeof window.__lmSoftRefresh === 'function') {
    window.__lmSoftRefresh();
  } else {
    document.dispatchEvent(new Event('visibilitychange', { bubbles: true }));
    window.dispatchEvent(new Event('focus', { bubbles: true }));
  }
})();
    """.trimIndent()

    val SYNC_INDEXED_DB_JS: String = """
(function() {
  if (typeof window.__lmSyncIndexedDb === 'function') {
    window.__lmSyncIndexedDb();
  }
})();
    """.trimIndent()

    val SCAN_DOM_IMAGES_JS: String = """
(function() {
  if (typeof window.__lmScanDomImages === 'function') {
    window.__lmScanDomImages();
  }
})();
    """.trimIndent()

    fun buildDynamicEnhancementsJs(settings: AppSettings): String {
        val modelJson = JSONObject.quote(settings.forcedModel.trim())
        val forceDark = settings.forceDarkWeb
        val nsfw = settings.nsfwModeEnabled
        val showDomPanel = settings.showDomScriptPanel

        return """
(function () {
  try {
    // 1. Sync DOM Panel visibility
    if (typeof window.__lmSetDomPanelVisible === 'function') {
      window.__lmSetDomPanelVisible($showDomPanel);
    }

    // 2. Forced Dark CSS
    const darkStyleId = 'lm-pro-dark-css';
    const existingDark = document.getElementById(darkStyleId);
    if ($forceDark) {
      if (!existingDark) {
        const st = document.createElement('style');
        st.id = darkStyleId;
        st.textContent = 'html, body { color-scheme: dark !important; background-color: #0b0e13 !important; color: #f3f4f6 !important; } ' +
          'img, video, canvas, svg { filter: none !important; }';
        (document.head || document.documentElement).appendChild(st);
      }
      if (document.documentElement) {
        document.documentElement.classList.add('dark');
        document.documentElement.setAttribute('data-theme', 'dark');
      }
    } else if (existingDark) {
      existingDark.remove();
    }

    // 3. NSFW Unblur & Filter Helper
    const nsfwStyleId = 'lm-pro-nsfw-css';
    const existingNsfw = document.getElementById(nsfwStyleId);
    if ($nsfw) {
      if (!existingNsfw) {
        const st = document.createElement('style');
        st.id = nsfwStyleId;
        st.textContent = '[class*="blur"], [class*="nsfw"], [data-nsfw="true"], img, canvas { filter: none !important; -webkit-filter: none !important; opacity: 1 !important; } ' +
          '[class*="nsfw-overlay"], [class*="content-warning"] { display: none !important; }';
        (document.head || document.documentElement).appendChild(st);
      }
      try { localStorage.setItem('lm_pro_nsfw', '1'); } catch (_) {}
    } else {
      if (existingNsfw) existingNsfw.remove();
      try { localStorage.removeItem('lm_pro_nsfw'); } catch (_) {}
    }

    // 4. Forced Model Preference Helper
    const forced = $modelJson;
    window.__lmForcedModel = forced;
    if (forced && forced.length > 0) {
      try { localStorage.setItem('lm_pro_forced_model', forced); } catch (_) {}
      const lower = forced.toLowerCase();
      const candidates = document.querySelectorAll('select option, [role="option"], [role="menuitem"], button');
      let matched = false;
      candidates.forEach(function (el) {
        if (matched) return;
        const txt = (el.textContent || el.value || '').trim().toLowerCase();
        if (txt && (txt === lower || txt.includes(lower))) {
          if (el.tagName === 'OPTION' && el.parentElement && el.parentElement.tagName === 'SELECT') {
            el.selected = true;
            el.parentElement.dispatchEvent(new Event('change', { bubbles: true }));
            matched = true;
          } else if (el.getAttribute('role') === 'option' || el.getAttribute('role') === 'menuitem') {
            el.click();
            matched = true;
          }
        }
      });
      if (!window.__lmLastForcedLogged || window.__lmLastForcedLogged !== forced) {
        window.__lmLastForcedLogged = forced;
        console.log('[LMArena] 🎯 Modelo forzado activo: ' + forced + (matched ? ' (aplicado en UI)' : ' (en espera de selector)'));
      }
    } else {
      window.__lmLastForcedLogged = '';
      try { localStorage.removeItem('lm_pro_forced_model'); } catch (_) {}
    }
  } catch (e) {
    console.error('[LMArena] Dynamic settings error:', e && e.message);
  }
})();
        """.trimIndent()
    }
}
