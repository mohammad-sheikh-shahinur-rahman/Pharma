# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.itamadersomajinc.pharmapos.** {
    *** Companion;
}
-keepclasseswithmembers class com.itamadersomajinc.pharmapos.** {
    kotlinx.serialization.KSerializer serializer(...);
}
