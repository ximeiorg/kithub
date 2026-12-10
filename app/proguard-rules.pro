# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kingzcheung.kithub.**$$serializer { *; }
-keepclassmembers class com.kingzcheung.kithub.** {
    *** Companion;
}
-keepclasseswithmembers class com.kingzcheung.kithub.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Coil
-dontwarn coil.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
# markwon-html 引用了未引入的 commonmark strikethrough 扩展（运行时不触发）
-dontwarn org.commonmark.ext.gfm.strikethrough.Strikethrough

# Gson 反射序列化：保留 DTO 类与字段名（未加 @SerializedName 的字段依赖原名）
-keep class com.kingzcheung.kithub.data.remote.dto.** { *; }
-keepclassmembers class com.kingzcheung.kithub.data.remote.dto.** { *; }
