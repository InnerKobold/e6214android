-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# kotlinx.serialization models & generated serializers
-keep class com.evanlands.e621browser.data.model.** { *; }
-keepclassmembers class com.evanlands.e621browser.data.model.** {
    *** Companion;
}
-keep class com.evanlands.e621browser.data.update.** { *; }
-keepclassmembers class com.evanlands.e621browser.data.update.** {
    *** Companion;
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager worker
-keep class com.evanlands.e621browser.background.E621MonitorWorker { *; }
