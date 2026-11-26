package com.muneeb.coursemanager.reminders

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.muneeb.coursemanager.MainActivity
import com.muneeb.coursemanager.R

object ReminderNotifier {
    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        taskId: Long? = null
    ) {
        // 1. Tapping the notification opens Notes Manager cleanly
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)

        // 2. Attach channel-specific interactive action buttons
        when (channelId) {
            NotificationChannels.CHANNEL_CLASS_REMINDERS -> {
                val freezeIntent = buildActionPendingIntent(
                    context = context,
                    action = NotificationActionReceiver.ACTION_FREEZE_NEXT_CLASS,
                    requestCode = notificationId * 10 + 1,
                    notificationId = notificationId
                )
                val gotItIntent = buildActionPendingIntent(
                    context = context,
                    action = NotificationActionReceiver.ACTION_DISMISS,
                    requestCode = notificationId * 10 + 2,
                    notificationId = notificationId
                )
                builder.addAction(0, "Freeze Class", freezeIntent)
                builder.addAction(0, "Got it", gotItIntent)
            }

            NotificationChannels.CHANNEL_STUDY_REMINDERS -> {
                if (taskId != null && taskId > 0L) {
                    val doneIntent = buildActionPendingIntent(
                        context = context,
                        action = NotificationActionReceiver.ACTION_COMPLETE_TASK,
                        requestCode = notificationId * 10 + 3,
                        notificationId = notificationId,
                        taskId = taskId
                    )
                    val ignoreIntent = buildActionPendingIntent(
                        context = context,
                        action = NotificationActionReceiver.ACTION_IGNORE_TASK,
                        requestCode = notificationId * 10 + 4,
                        notificationId = notificationId,
                        taskId = taskId
                    )
                    builder.addAction(0, "I've done this", doneIntent)
                    builder.addAction(0, "Ignore", ignoreIntent)
                } else {
                    val gotItIntent = buildActionPendingIntent(
                        context = context,
                        action = NotificationActionReceiver.ACTION_DISMISS,
                        requestCode = notificationId * 10 + 5,
                        notificationId = notificationId
                    )
                    builder.addAction(0, "Got it", gotItIntent)
                }
            }
        }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    private fun buildActionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        notificationId: Int,
        taskId: Long? = null
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            if (taskId != null) {
                putExtra(NotificationActionReceiver.EXTRA_TASK_ID, taskId)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}