# Keep Kotlinx Serialization DTOs & OfflineCache
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cloud.personalcontrol.app.data.model.**$$serializer { *; }
-keepclassmembers class cloud.personalcontrol.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class cloud.personalcontrol.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cloud.personalcontrol.app.data.local.**$$serializer { *; }
-keepclassmembers class cloud.personalcontrol.app.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class cloud.personalcontrol.app.data.local.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Tink compile-time-only ErrorProne annotations
-dontwarn com.google.errorprone.annotations.**
