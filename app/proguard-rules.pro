# Magpie Pulse Release ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room Entities & DAOs
-keep class com.example.data.** { *; }

# Keep Firestore Document Models for reflective toObject() deserialization
-keepattributes Signature,RuntimeVisibleAnnotations
-keepclassmembers class com.example.data.Cloud* {
    public <init>(...);
    <fields>;
    <methods>;
}

# Keep WorkManager Workers instantiated by reflection
-keep class com.example.watchdog.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp / Okio optional Conscrypt / BouncyCastle warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
