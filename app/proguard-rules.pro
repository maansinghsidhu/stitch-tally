# R8 / ProGuard keep rules for StitchTally (io.appfactory.stitchtally)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.stitchtally.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.stitchtally.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.stitchtally.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keep class io.appfactory.stitchtally.domain.model.** { *; }
-keep class io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload { *; }
-keep class io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload$* { *; }

# Room entities, DAOs, and Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.stitchtally.data.local.** { *; }

# Jetpack Glance AppWidget & ActionCallback receivers (instantiated via reflection)
-keep class io.appfactory.stitchtally.platform.StitchTallyWidget { *; }
-keep class io.appfactory.stitchtally.platform.StitchTallyWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    *;
}
-keep class androidx.glance.** { *; }

# Play flavor optional Firebase / Credentials / Play Billing safety
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn kotlinx.coroutines.debug.**
