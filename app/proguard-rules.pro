# Keep kotlinx.serialization serializers & Navigation 3 NavKey routes
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.example.lyricpad.**$$serializer { *; }
-keep class com.example.lyricpad.DraftsListRoute { *; }
-keep class com.example.lyricpad.EditorRoute { *; }
-keepclassmembers class com.example.lyricpad.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.lyricpad.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class * implements androidx.navigation3.runtime.NavKey { *; }
