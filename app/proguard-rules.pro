# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.attendance.tracker.data.**$$serializer { *; }
-keepclassmembers class com.attendance.tracker.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.attendance.tracker.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
