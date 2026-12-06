# 未启用代码混淆。启用时保留 Kotlin 元数据与 Compose 相关类。
-keepattributes *Annotation*, InnerClasses
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }
