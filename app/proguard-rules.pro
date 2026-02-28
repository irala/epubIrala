# Keep EPUB parser XML interfaces
-keep class org.xmlpull.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.irala.epubirala.**$$serializer { *; }
-keepclassmembers class com.irala.epubirala.** {
    *** Companion;
}
-keepclasseswithmembers class com.irala.epubirala.** {
    kotlinx.serialization.KSerializer serializer(...);
}
