# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Preserve @Keep models and JSON DTO fields against R8 obfuscation/shrinking in Release builds
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * {
    <fields>;
    <methods>;
}

# Preserve kotlinx.serialization DTOs and generated serializers for online lyrics providers
-keepclassmembers class com.example.data.repository.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.data.repository.**$$serializer { *; }
-keep class com.example.data.repository.*Dto { *; }
-keep class com.example.data.repository.OnlineLyricsCandidate { *; }

