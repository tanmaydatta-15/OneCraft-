# OneCraft ProGuard / R8 Keep Rules

# Keep native JNI entry points across all bundled engines & Rust Core Bridge
-keep class com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge { *; }
-keepclassmembers class * {
    native <methods>;
}

# NewPipeExtractor & Mozilla Rhino JavaScript Engine
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.**
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-keep class org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**

# yt-dlp-android / youtubedl-android & bundled FFmpeg native bindings
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.yausername.** { *; }
-dontwarn com.yausername.**

# PDFBox-Android
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**

# Bundled ML Kit Text Recognition (Latin + Devanagari) & Document Scanner
# (AARs provide consumer ProGuard rules; suppress optional dynamic-module warnings)
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.mlkit.**

# AndroidX Media3 & NextLib FFmpeg renderers (Media3 ships consumer ProGuard rules)
-dontwarn androidx.media3.decoder.**
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Room Database, DAOs & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.tanmaydatta.onecraft.data.local.** { *; }

# Kotlin Serialization (if transitively present)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager workers
-keep class com.tanmaydatta.onecraft.downloader.MediaDownloadWorker { *; }
-keep class com.tanmaydatta.onecraft.downloader.YtDlpAutoUpdateWorker { *; }

# Coil / OkHttp / Okio / BouncyCastle optional runtime warnings
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# PdfCraft / UniFFI Rust bridge & BouncyCastle CMS/X.509 Signature Engine
-keep class uniffi.** { *; }
-keep class com.sun.jna.** { *; }
-dontwarn com.sun.jna.**
-keep class com.tanmaydatta.onecraft.docs.PdfSignatureEngine { *; }
-keep class com.tanmaydatta.onecraft.docs.ReadAloudService { *; }
-keep class org.bouncycastle.cms.** { *; }
-keep class org.bouncycastle.cert.** { *; }
-keep class org.bouncycastle.asn1.** { *; }
-keep class org.bouncycastle.operator.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }
-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.mlkit.vision.documentscanner.** { *; }
