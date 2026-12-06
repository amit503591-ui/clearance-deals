# ProGuard / R8 rules for Deals LDTP (com.ldtp.deals)
# Pure Native Kotlin + Jetpack Compose + Google Play Protect compliance

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep MainActivity and AndroidX WebView/SwipeRefresh
-keep class com.ldtp.deals.MainActivity { *; }
-keep class androidx.webkit.** { *; }
-keep class androidx.swiperefreshlayout.** { *; }

# Keep Coil image loader components
-keep class coil.** { *; }
-dontwarn coil.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
