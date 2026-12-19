# Room entities and DAOs
-keep class com.notispool.app.data.db.** { *; }
-dontwarn androidx.room.**

# WorkManager workers
-keep class com.notispool.app.worker.** { *; }

# Keep NotificationListenerService
-keep public class * extends android.service.notification.NotificationListenerService
