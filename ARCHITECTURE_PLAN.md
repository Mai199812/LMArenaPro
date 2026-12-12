# LMArena Pro — Architecture & Build Plan

## 1. App Overview
- **App Name**: LMArena Pro
- **Package ID**: `com.nh.lmarenapro`
- **Min / Target / Compile SDK**: `26` / `35` / `35`
- **Stack**: Kotlin `2.0.21`, AGP `8.5.2`, Gradle `8.7`, JDK `17`, Jetpack Compose BOM `2024.10.01`, Material 3, AndroidX WebKit `1.12.1`, SwipeRefreshLayout `1.1.0`, offline JSON/`SharedPreferences` + local file vault (no Room/KSP/Hilt).

## 2. Theme Palette
### Default Mode: Dark Editorial (Linear + Raycast + Forest-Teal)
- Background: `#0B0E13`
- Surface / Elevated 22dp Card: `#131822` (Hairline border: `#222B3A`)
- Surface Variant / Console Well: `#0F141C`
- Hero Gradient Card: `#0E4D3B` -> `#156951`
- Primary Accent (Terracotta): `#D96B27` (Glow: `#E58245`)
- Active Nav Pill (Dark): `#2E2018` with `#FCE5D6` / `#E58245` foreground
- Text Primary / Secondary: `#F3F4F6` / `#9BA3B4`

### Optional Mode: Warm Paper & Teal (Editorial Light, toggled & persisted in Settings)
- Background: `#FAF8F4` (Warm Paper)
- Surface / Elevated 22dp Card: `#FFFFFF` (Pure White, hairline `#E7E1D6`)
- Surface Variant: `#F2EFE8`
- Hero Gradient Card: `#0E4D3B` -> `#156951`
- Primary Accent (Terracotta): `#D96B27`
- Active Nav Pill (Light): `#FCE5D6` (Soft Peach) with `#9E4411` foreground
- Text Primary / Secondary: `#17211E` / `#5D6864`

## 3. Navigation Routes & Structure
Bottom Navigation (`NavDestination`):
1. `webview` (`WebView`) — Advanced WebView (`lmarena.ai` / `arena.ai`), pull-to-refresh, automatic intact userscript + companion bridge injection, native draggable zoom-immune floating control panel (`Desatascar` + minimizable debug log + hide toggle), file upload & download support, network error fallback.
2. `library` (`Biblioteca`) — Native intercepted image vault, hero stats + IndexedDB sync trigger, date & origin filters, adaptive 22dp grid, fullscreen zoomable preview with Download (`MediaStore`), Share (`FileProvider`), and Delete.
3. `console` (`Consola`) — Full runtime log terminal (JS `[LMArena]` script logs + App/Network/Error logs), filter chips, copy & clear actions. Also complemented by a global minimizable floating mini-console overlay.
4. `settings` (`Config`) — Light/Dark theme toggle, forced WebView dark mode, fullscreen status-bar toggle, desktop UA, domain selector, NSFW mode, Force Model selector + custom field, Custom Script Injector (textarea + "Inyectar ahora" + saved script manager), and WebView Cache/Cookies/IndexedDB cleaner.

## 4. Exact File & Package Map (Phase 2)

| File Path | Package | Key Symbols & Dependencies |
|---|---|---|
| `settings.gradle.kts` | — | `pluginManagement`, `dependencyResolutionManagement`, `rootProject.name = "LMArenaPro"` |
| `build.gradle.kts` | — | AGP `8.5.2`, Kotlin `2.0.21`, `org.jetbrains.kotlin.plugin.compose` |
| `gradle.properties` | — | `android.enableR8.fullMode=false`, AndroidX, nonTransitiveRClass |
| `gradle/wrapper/gradle-wrapper.properties` | — | Gradle `8.7` distribution URL |
| `app/build.gradle.kts` | — | `com.nh.lmarenapro`, SDK 35/26, `compose = true`, `buildConfig = true`, `lint` flags, dependencies |
| `app/proguard-rules.pro` | — | Keep `@JavascriptInterface` (`LMArenaWebBridge`) & AndroidX classes |
| `app/src/main/AndroidManifest.xml` | `com.nh.lmarenapro` | `INTERNET`, `ACCESS_NETWORK_STATE`, `WRITE_EXTERNAL_STORAGE (maxSdk=28)`, `FileProvider`, `MainActivity` |
| `app/src/main/res/values/strings.xml` | — | App name & static strings |
| `app/src/main/res/values/themes.xml` | — | `Theme.LMArenaPro` |
| `app/src/main/res/xml/file_paths.xml` | — | `files-path` for `captured_images` |
| `app/src/main/res/drawable/ic_launcher_background.xml` | — | Adaptive icon forest-teal background |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | — | Adaptive icon editorial monogram |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | — | Adaptive icon |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | — | Round adaptive icon |
| `app/src/main/java/com/nh/lmarenapro/model/AppModels.kt` | `com.nh.lmarenapro.model` | `ArenaDomain`, `NavDestination`, `CapturedImage`, `DateFilter`, `OriginFilter`, `LogSource`, `LogLevel`, `ConsoleLogEntry`, `CustomScript`, `AppSettings`, `WebViewUiState`, `WebCommand` |
| `app/src/main/java/com/nh/lmarenapro/data/LMArenaScripts.kt` | `com.nh.lmarenapro.data` | `COMPACT_USERSCRIPT` (100% intact), `PRE_HOOK_BRIDGE_JS`, `buildDynamicEnhancementsJs`, `SOFT_REFRESH_JS`, `SYNC_INDEXED_DB_JS` |
| `app/src/main/java/com/nh/lmarenapro/data/SettingsRepository.kt` | `com.nh.lmarenapro.data` | `SharedPreferences` + `JSONObject`/`JSONArray` (`opt*` safe) |
| `app/src/main/java/com/nh/lmarenapro/data/ImageVaultRepository.kt` | `com.nh.lmarenapro.data` | Local file vault, SHA-256 dedup, `BitmapCache`, `MediaStore` export, `FileProvider` share URI |
| `app/src/main/java/com/nh/lmarenapro/data/ConsoleRepository.kt` | `com.nh.lmarenapro.data` | Thread-safe `StateFlow<List<ConsoleLogEntry>>` |
| `app/src/main/java/com/nh/lmarenapro/viewmodel/MainViewModel.kt` | `com.nh.lmarenapro.viewmodel` | `AndroidViewModel`, combines repositories, exposes `StateFlow`s & `SharedFlow<WebCommand>` |
| `app/src/main/java/com/nh/lmarenapro/ui/theme/Theme.kt` | `com.nh.lmarenapro.ui.theme` | `LMArenaColors`, `LocalLMArenaColors`, `LMArenaProTheme`, `DarkEditorialPalette`, `WarmPaperLightPalette` |
| `app/src/main/java/com/nh/lmarenapro/ui/components/EditorialComponents.kt` | `com.nh.lmarenapro.ui.components` | `EditorialCard`, `HeroSummaryCard`, `PastelIconTile`, `StatusBadge`, `LMArenaBottomBar` |
| `app/src/main/java/com/nh/lmarenapro/ui/components/EnhancedFloatingPanel.kt` | `com.nh.lmarenapro.ui.components` | Draggable, zoom-immune floating control panel (`Desatascar`, minimizable debug log, hide) |
| `app/src/main/java/com/nh/lmarenapro/ui/components/FloatingMiniConsole.kt` | `com.nh.lmarenapro.ui.components` | Minimizable floating terminal console pill/drawer |
| `app/src/main/java/com/nh/lmarenapro/ui/screens/WebViewScreen.kt` | `com.nh.lmarenapro.ui.screens` | `SwipeRefreshLayout` + `WebView` + `@JavascriptInterface` bridge + file chooser + download + error view |
| `app/src/main/java/com/nh/lmarenapro/ui/screens/LibraryScreen.kt` | `com.nh.lmarenapro.ui.screens` | Image vault grid, filters, zoomable fullscreen viewer, save/share/delete |
| `app/src/main/java/com/nh/lmarenapro/ui/screens/ConsoleScreen.kt` | `com.nh.lmarenapro.ui.screens` | Full terminal screen with filters, copy & clear |
| `app/src/main/java/com/nh/lmarenapro/ui/screens/SettingsScreen.kt` | `com.nh.lmarenapro.ui.screens` | Appearance, WebView dark/fullscreen, NSFW, Force Model, Custom Script Injector, Cache/IndexedDB purge |
| `app/src/main/java/com/nh/lmarenapro/navigation/LMArenaApp.kt` | `com.nh.lmarenapro.navigation` | Root scaffold, animated tab container, fullscreen bar hiding, mini-console & snackbar host |
| `app/src/main/java/com/nh/lmarenapro/MainActivity.kt` | `com.nh.lmarenapro` | `FragmentActivity`, edge-to-edge, permission handling, `LMArenaProTheme` + `LMArenaApp` |
