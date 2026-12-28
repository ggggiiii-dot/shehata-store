# قواعد ProGuard التي تُطبّق على أي تطبيق يستهلك هذه الوحدة.
# kotlinx.serialization: نحفظ الأسماء الحقيقية للحقول لأن أسماء الـJSON تختلف عنها.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.mohamedshehata.store.core.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.mohamedshehata.store.core.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
