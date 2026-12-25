# SpeakX ProGuard / R8 release rules

# Preserve stacktrace attributes for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve reflection metadata and annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep data models and enums serialized via reflection / JSON
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep @Keep-annotated types and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Kotlin serialization / Parcelable / Enum values if accessed reflectively
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
