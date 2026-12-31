# Preserve AndroidX WebKit and Material components
-keepattributes *Annotation*
-keep class androidx.webkit.** { *; }
-dontwarn androidx.webkit.**

# R8 hardening & obfuscation for release builds
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
