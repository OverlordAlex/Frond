# Room - keep entity classes and their fields
-keep class com.itsabugnotafeature.planttracker.data.entity.** { *; }
-keep class com.itsabugnotafeature.planttracker.data.Converters { *; }

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.itsabugnotafeature.planttracker.**$$serializer { *; }

# Navigation Compose type-safe routes
-keep @kotlinx.serialization.Serializable class com.itsabugnotafeature.planttracker.** { *; }

# Coil
-dontwarn coil3.**

# ML Kit GenAI
-keep class com.google.android.gms.internal.mlkit_genai_prompt.** { *; }
-dontwarn com.google.android.gms.**

# WorkManager
-keep class com.itsabugnotafeature.planttracker.notification.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Keep line numbers for crash debugging
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
