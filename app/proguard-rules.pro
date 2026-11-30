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

# Room / WorkManager (R8 full mode strips WorkDatabase_Impl.<init>() without this)
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * implements androidx.startup.Initializer {
    public <init>();
}

# ViewModels instantiated via reflection
-keep class com.evanlands.e621browser.viewmodel.** extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
