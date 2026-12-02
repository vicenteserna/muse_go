# ProGuard / R8 rules for MuseScore Android

# Keep all MuseScore Android classes
-keep class org.musescore.android.** { *; }

# Keep EngravingBridge JNI members (called from native side via name-based lookup)
-keepclassmembers class org.musescore.android.EngravingBridge { *; }

# Generic JNI rules - keep native method declarations and their enclosing classes
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep any class with native methods (so JNI signatures remain stable)
-keepclasseswithmembers class * {
    native <methods>;
}
