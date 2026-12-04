# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.careycarroll.gymclubidle.domain.**$$serializer { *; }
-keepclassmembers class com.careycarroll.gymclubidle.domain.** {
    *** Companion;
}
-keepclasseswithmembers class com.careycarroll.gymclubidle.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
