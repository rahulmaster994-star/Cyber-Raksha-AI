# Keep Gson / Retrofit / Kotlin Serialization DTOs and model classes
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

-keep class com.cyberraksha.ai.data.** { *; }
-keep class com.cyberraksha.ai.domain.** { *; }
-keep class com.cyberraksha.ai.core.** { *; }

# Keep Gson serialized fields
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Kotlinx Serialization
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class com.cyberraksha.ai.**$$serializer { *; }
-keepclassmembers class com.cyberraksha.ai.** {
    *** Companion;
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Coroutines
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.SignalHandler
-dontwarn java.lang.instrument.Instrumentation
-dontwarn java.lang.management.**

# Suppress benign SLF4J/annotations warnings
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**

# ML Kit unbundled Play Services OCR & QR
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
