# Keep line numbers and SourceFile for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# kotlinx.serialization (JSON backup export / import models)
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.healthapp.liftiq.data.backup.**$$serializer { *; }
-keepclassmembers class com.healthapp.liftiq.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.healthapp.liftiq.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.healthapp.liftiq.data.backup.** { *; }

# Room persistence (entities, DAOs, and generated database implementation)
-keep class * extends androidx.room.RoomDatabase
-keep class com.healthapp.liftiq.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Health Connect
-keep class androidx.health.connect.client.records.** { *; }
-keep class androidx.health.connect.client.permission.** { *; }
-keepclassmembers class * extends androidx.health.connect.client.records.Record { *; }
-keep interface androidx.health.connect.client.records.Record

# ML Kit GenAI Prompt (Gemini Nano) & Google Play Services
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    public java.util.List getComponents();
}
-keep class com.google.mlkit.common.** { *; }
-keep class * implements com.google.android.datatransport.runtime.backends.BackendFactory {
    <init>();
}
-keep class com.google.mlkit.genai.** { *; }
-keep interface com.google.mlkit.genai.** { *; }
-keepclassmembers class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.genai.**
-dontwarn com.google.android.gms.**
