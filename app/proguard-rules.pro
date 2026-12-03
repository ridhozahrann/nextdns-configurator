# Keep kotlinx.serialization runtime & generated serializers
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class id.ridhozahrann.nextdns.data.model.** { *; }
-keepclassmembers class id.ridhozahrann.nextdns.data.model.** { *; }
-keep,includedescriptorclasses class id.ridhozahrann.nextdns.data.model.**$$serializer { *; }
-keep class id.ridhozahrann.nextdns.core.backup.** { *; }
-keepclassmembers class id.ridhozahrann.nextdns.core.backup.** { *; }
-keep,includedescriptorclasses class id.ridhozahrann.nextdns.core.backup.**$$serializer { *; }

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
