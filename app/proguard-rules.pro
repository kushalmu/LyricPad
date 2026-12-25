# Keep kotlinx.serialization serializers for Navigation 3 routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.example.lyricpad.**$$serializer { *; }
-keepclassmembers class com.example.lyricpad.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.lyricpad.** {
    kotlinx.serialization.KSerializer serializer(...);
}
