# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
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

-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Unleash SDK (uses Jackson + jackson-module-kotlin for JSON deserialization)
-keep class kotlin.Metadata { *; }
-keep class io.getunleash.data.** { *; }
-keep class com.fasterxml.jackson.core.type.TypeReference { *; }
-keep class * extends com.fasterxml.jackson.core.type.TypeReference
-keep class com.fasterxml.jackson.module.kotlin.** { *; }

-keep class de.hbch.traewelling.api.models.** { *; }
-keep class de.hbch.traewelling.providers.checkin.travelynx.** { *; }
-keep class de.hbch.traewelling.ui.composables.OpenRailwayMapLayer { *; }

-dontwarn com.google.firebase.analytics.connector.AnalyticsConnector
-dontobfuscate

-keep class kotlinx.coroutines.flow.FlowKt__LimitKt {
    *** *emitAbort*(...);
}
