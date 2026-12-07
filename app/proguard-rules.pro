-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.richx.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.richx.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
