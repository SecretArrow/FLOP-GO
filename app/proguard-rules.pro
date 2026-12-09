# Keep Tink (ed25519 facade)
-keep class com.google.crypto.tink.** { *; }
# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class network.flop.go.app.**$$serializer { *; }
-keepclassmembers class network.flop.go.app.** { *** Companion; }
-keepclasseswithmembers class network.flop.go.app.** { kotlinx.serialization.KSerializer serializer(...); }
# Retrofit
-keepattributes Signature, Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface network.flop.go.app.** { *; }
