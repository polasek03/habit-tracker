package com.example.habit_tracker.data.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.habit_tracker.MainActivity
import com.example.habit_tracker.R
import com.example.habit_tracker.domain.model.Habit

object NotificationHelper {
    const val CHANNEL_ID = "habit_reminders"
    const val EXTRA_HABIT_ID = "extra_habit_id"

    private const val MARK_DONE_REQUEST_CODE_OFFSET = 100_000

    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Habit Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showHabitReminderNotification(context: Context, habit: Habit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            habit.id.toInt(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, MarkHabitDoneReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habit.id)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            habit.id.toInt() + MARK_DONE_REQUEST_CODE_OFFSET,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_habit)
            .setColor(0xFF577399.toInt())
            .setContentTitle(habit.name)
            .setContentText(habit.description.ifBlank { "Time to complete your habit!" })
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_send,
                "Mark Done",
                markDonePendingIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(habit.id.toInt(), notification)
    }

    fun cancelHabitNotification(context: Context, habitId: Long) {
        NotificationManagerCompat.from(context).cancel(habitId.toInt())
    }
}
