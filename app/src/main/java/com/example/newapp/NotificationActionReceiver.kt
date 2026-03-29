package com.example.newapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        
        if (action == "CANCEL_MISSED_ALARM") {
            val alarmId = intent.getIntExtra("alarmId", -1)
            if (alarmId != -1) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val missedIntent = Intent(context, MissedReminderReceiver::class.java)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    alarmId,
                    missedIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
