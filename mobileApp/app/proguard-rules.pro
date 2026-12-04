# ==============================================================================
# EthioBridge Mobile ProGuard / R8 Rules
# ==============================================================================

# General attributes
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Gson Serialization
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Domain & Data Models
-keep class et.ethiobridge.app.data.model.** { *; }
-keepclassmembers class et.ethiobridge.app.data.model.** { *; }

# Retrofit 2
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit

# OkHttp 3
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# AndroidX Security (EncryptedSharedPreferences)
-dontwarn androidx.security.crypto.**
-keep class androidx.security.crypto.** { *; }
