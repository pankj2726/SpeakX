# SpeakX ProGuard / R8 release rules

# Preserve stacktrace attributes for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve reflection metadata and annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Firestore data models and enums serialized via toObject() / reflection
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }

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
