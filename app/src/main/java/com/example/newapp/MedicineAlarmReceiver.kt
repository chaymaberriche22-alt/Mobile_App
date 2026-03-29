package com.example.newapp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.firestore.FirebaseFirestore

class MedicineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        val medicineName = intent.getStringExtra("medicineName") ?: "Medicine"
        val medicineTime = intent.getStringExtra("medicineTime") ?: "Now"
        val userId = intent.getStringExtra("userId") ?: ""
        val notificationId = intent.getIntExtra("id", 0)

        // Check if reminders are enabled globally
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("reminders_enabled", true)) {
            pendingResult.finish()
            return
        }

        // Save to Firestore if userId is present
        if (userId.isNotEmpty()) {
            val db = FirebaseFirestore.getInstance()
            val notification = hashMapOf(
                "userId" to userId,
                "title" to "Time to take your medicine",
                "message" to "Take $medicineName at $medicineTime",
                "time" to medicineTime,
                "type" to "MEDICINE_REMINDER",
                "isRead" to false,
                "timestamp" to System.currentTimeMillis()
            )

            db.collection("notifications")
                .add(notification)
                .addOnCompleteListener {
                    // Finish async operation if we waited for it
                    pendingResult.finish()
                }
        }

        val channelId = "medicine_channel"
        val channelName = "Medicine Reminders"

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        //  Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        //  Schedule Missed Reminder for 1 minute later
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val missedIntent = Intent(context, MissedReminderReceiver::class.java).apply {
            putExtra("medicineName", medicineName)
            putExtra("id", notificationId)
        }
        // Unique ID for the pending intent (notificationId + offset) to avoid conflict with deleteIntent
        val requestCode = notificationId + 10000
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val missedPendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            missedIntent,
            flags
        )

        // Schedule for 60 seconds from now
        val triggerTime = System.currentTimeMillis() + 60_000
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        missedPendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        missedPendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    missedPendingIntent
                )
            }
        } catch (e: SecurityException) {
            e.printStackTrace() // Log error if permission revoked
        }

        //  Delete Intent (Swipe Away) - Cancels the missed reminder
        val deleteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "CANCEL_MISSED_ALARM"
            putExtra("alarmId", notificationId + 10000) // Match the ID used above
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        //  Action when notification is clicked - Opens App and also should cancel alarm
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("CANCEL_ALARM_ID", notificationId + 10000) // Match the ID used above
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Time to take your medicine")
            .setContentText("$medicineName • $medicineTime")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setDeleteIntent(deletePendingIntent) // Handle swipe dismissal
            .build()

        notificationManager.notify(notificationId, notification)


        if (userId.isEmpty()) {
            pendingResult.finish()
        }
    }
}
