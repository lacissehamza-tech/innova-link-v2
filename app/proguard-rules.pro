# INNOVA LINK — Comprehensive ProGuard / R8 Rules
# Ready for future isMinifyEnabled = true without stripping Firebase, Room, WorkManager, or data models.

# Preserve @Keep annotated classes and members
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Preserve Firestore & domain models (reflection serialization/deserialization)
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.core.config.** { *; }

# Keep Room Database generated implementations and entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep WorkManager Workers
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.data.sync.** { *; }

# Firebase & Google Play Services
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# AndroidX Credentials, Biometric, Coil, Coroutines
-keep class androidx.credentials.** { *; }
-keep class androidx.biometric.** { *; }
-keep class coil.** { *; }
-dontwarn kotlinx.coroutines.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
