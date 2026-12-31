# Preserve AndroidX WebKit, Room, and Material components
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class androidx.webkit.** { *; }
-dontwarn androidx.webkit.**
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# R8 hardening & obfuscation for release builds
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
