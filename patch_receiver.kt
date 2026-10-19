--- app/src/main/java/com/example/ui/calculators/multitimer/TimerAlarmReceiver.kt
+++ app/src/main/java/com/example/ui/calculators/multitimer/TimerAlarmReceiver.kt
@@ -35,16 +35,21 @@
 
     private fun showNotification(context: Context, notificationId: Int, title: String) {
         val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
-        val channelId = "lab_timers_channel"
+        val channelId = "lab_timers_channel_alarm_sound"
+        
+        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
+            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
 
         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
             val channel = NotificationChannel(
                 channelId,
-                "Lab Timers",
+                "Lab Timers (Alarm)",
                 NotificationManager.IMPORTANCE_HIGH
             ).apply {
                 description = "Notifications for finished lab timers"
                 enableVibration(true)
+                val audioAttributes = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
+                setSound(alarmSound, audioAttributes)
             }
             notificationManager.createNotificationChannel(channel)
         }
@@ -59,9 +64,6 @@
             PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
         )
 
-        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
-            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
-
         val notification = NotificationCompat.Builder(context, channelId)
             .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
             .setContentTitle("Timer Finished!")
