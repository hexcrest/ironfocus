# Keep rules for IronFocus (Room, Hilt, DeviceAdminReceiver, AccessibilityService, BootReceiver)

# DeviceAdminReceiver
-keep public class * extends android.app.admin.DeviceAdminReceiver {
    public <init>();
}

# AccessibilityService & Foreground Services & BroadcastReceivers
-keep public class * extends android.accessibilityservice.AccessibilityService {
    public <init>();
}
-keep public class * extends android.app.Service {
    public <init>();
}
-keep public class * extends android.content.BroadcastReceiver {
    public <init>();
}

# Room Database Entities, DAOs, and Database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep @androidx.room.Dao interface *

# Hilt / Dagger
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
}
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# Keep Parcelable & Serializable
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
