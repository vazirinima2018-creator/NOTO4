# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.nimavaziri.noto.data.backup.**$$serializer { *; }
-keepclassmembers class com.nimavaziri.noto.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.nimavaziri.noto.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities, DAOs, and Database implementation
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase$Callback
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Keep BroadcastReceivers & Application entrypoints intact for AlarmManager & Reboot reminders
-keep class com.nimavaziri.noto.NotoApplication { *; }
-keep class com.nimavaziri.noto.MainActivity { *; }
-keep class com.nimavaziri.noto.reminder.** { *; }

# Strip all android.util.Log calls in release builds for maximum privacy and performance
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static java.lang.String getStackTraceString(java.lang.Throwable);
}

# Myket Billing Client
-keep class ir.myket.billingclient.** { *; }
-keep interface ir.myket.billingclient.** { *; }
-keep class com.android.vending.billing.** { *; }
-keepclassmembers class ir.myket.billingclient.util.** {
    public <fields>;
    public <methods>;
}
