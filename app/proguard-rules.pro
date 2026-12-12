# Keep WebView JavascriptInterface methods intact under R8
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keepattributes JavascriptInterface
-keep class com.nh.lmarenapro.ui.screens.LMArenaWebBridge { *; }
-keepclassmembers class com.nh.lmarenapro.ui.screens.LMArenaWebBridge { *; }

-dontwarn androidx.webkit.**
