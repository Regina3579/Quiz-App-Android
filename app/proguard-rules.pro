# kotlinx.serialization: keep generated serializers for the data model.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.regina.quizisland.** {
    *** Companion;
}
-keepclasseswithmembers class com.regina.quizisland.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.regina.quizisland.**$$serializer { *; }
