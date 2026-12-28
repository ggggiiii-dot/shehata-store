# قواعد خاصة بتطبيق المتجر. قواعد مكتبات المشروع موجودة في consumer-rules داخل الوحدات.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
# لا نطبع stack traces للمستخدم؛ هذا لا يمنع الاحتفاظ بأسماء الأصناف داخل التقرير المرسل للمطور.
-dontwarn org.jetbrains.annotations.**
