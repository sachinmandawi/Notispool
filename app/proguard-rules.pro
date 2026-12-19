# Room entities, DAOs, query projections
-keep class com.notispool.app.data.db.** { *; }
-dontwarn androidx.room.**

# WorkManager workers
-keep class com.notispool.app.worker.** { *; }

# Keep NotificationListenerService and Application
-keep public class * extends android.service.notification.NotificationListenerService
-keep public class com.notispool.app.service.NotiListenerService { *; }
-keep public class com.notispool.app.service.KeepAliveService { *; }
-keep public class com.notispool.app.NotispoolApp { *; }

# Keep BuildConfig fields used in diagnostic logs
-keep class com.notispool.app.BuildConfig { *; }
