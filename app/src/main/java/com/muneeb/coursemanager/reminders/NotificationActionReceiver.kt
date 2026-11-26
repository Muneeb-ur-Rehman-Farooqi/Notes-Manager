package com.muneeb.coursemanager.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.muneeb.coursemanager.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)

        // Immediately dismiss the notification from the shade
        if (notificationId != 0) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }

        if (action == ACTION_DISMISS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_FREEZE_NEXT_CLASS -> {
                        val nextStartMillis = computeNextUpcomingClassStartMillis(context)
                        TimetableFreezeManager.freeze(context, nextStartMillis)
                    }
                    ACTION_COMPLETE_TASK -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            val dao = AppDatabase.getInstance(context).studyTaskDao()
                            val task = dao.getById(taskId)
                            if (task != null && !task.isCompleted) {
                                dao.update(task.copy(isCompleted = true))
                            }
                            ReminderScheduler.cancelReminder(
                                context = context,
                                requestCode = taskId.toInt(),
                                receiverClass = StudyTaskReminderReceiver::class.java
                            )
                        }
                    }
                    ACTION_IGNORE_TASK -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            ReminderScheduler.cancelReminder(
                                context = context,
                                requestCode = taskId.toInt(),
                                receiverClass = StudyTaskReminderReceiver::class.java
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // best-effort
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun computeNextUpcomingClassStartMillis(context: Context): Long? {
        val entries = AppDatabase.getInstance(context).timetableDao().getAllOnce()
        if (entries.isEmpty()) return null

        val nowMillis = System.currentTimeMillis()
        // Find the soonest upcoming class start time that is more than 10 minutes from now
        // (so we skip the class that just rang and unfreeze right before the following class)
        val bufferCutoff = nowMillis + 10L * 60L * 1000L
        return entries.map { entry ->
            var trigger = ReminderScheduler.computeNextTriggerMillis(
                dayOfWeek = entry.dayOfWeek,
                hour = entry.startHour,
                minute = entry.startMinute,
                minutesBefore = 0
            )
            if (trigger <= bufferCutoff) {
                trigger += 7L * 24L * 60L * 60L * 1000L
            }
            trigger
        }.minOrNull()
    }

    companion object {
        const val ACTION_DISMISS = "com.muneeb.coursemanager.ACTION_DISMISS_NOTIFICATION"
        const val ACTION_FREEZE_NEXT_CLASS = "com.muneeb.coursemanager.ACTION_FREEZE_NEXT_CLASS"
        const val ACTION_COMPLETE_TASK = "com.muneeb.coursemanager.ACTION_COMPLETE_TASK"
        const val ACTION_IGNORE_TASK = "com.muneeb.coursemanager.ACTION_IGNORE_TASK"

        const val EXTRA_NOTIFICATION_ID = "extra_action_notification_id"
        const val EXTRA_TASK_ID = "extra_action_task_id"
    }
}