# Room entities, DAOs, query projections
-keep class com.notispool.app.data.db.** { *; }
-dontwarn androidx.room.**

# WorkManager workers
-keep class com.notispool.app.worker.** { *; }

# Keep Services, Widget Receiver, and Application
-keep public class * extends android.service.notification.NotificationListenerService
-keep public class * extends android.service.quicksettings.TileService
-keep public class * extends android.appwidget.AppWidgetProvider
-keep public class com.notispool.app.service.NotiListenerService { *; }
-keep public class com.notispool.app.service.KeepAliveService { *; }
-keep public class com.notispool.app.service.NotispoolTileService { *; }
-keep public class com.notispool.app.widget.NotispoolWidgetProvider { *; }
-keep public class com.notispool.app.NotispoolApp { *; }

# Keep BuildConfig fields used in diagnostic logs
-keep class com.notispool.app.BuildConfig { *; }
