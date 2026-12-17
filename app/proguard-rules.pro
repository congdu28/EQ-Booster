# Keep only enum classes serialized/deserialized by name via enumValueOf()
-keep enum com.congdu28.eqbooster.model.** { *; }

# Strip debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Harden reverse engineering of shared release APKs
-repackageclasses 'o'
-allowaccessmodification
-renamesourcefileattribute SourceFile
-dontwarn android.media.audiofx.**
