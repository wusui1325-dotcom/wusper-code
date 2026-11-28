-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.wusper.code.data.**$$serializer { *; }
-keepclassmembers class com.wusper.code.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.wusper.code.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
