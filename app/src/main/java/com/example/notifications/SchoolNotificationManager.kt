package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SchoolRepository
import com.example.model.BirthdayHelper
import com.example.model.NotificationSettings
import java.util.Calendar

object SchoolNotificationHelper {
    const val CHANNEL_DAILY = "school_daily_alerts"
    private const val DAILY_REQ_CODE = 4001
    private const val NOTIF_ID_DAILY = 4101
    private const val NOTIF_ID_TEST = 4102

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_DAILY,
                "दैनिक शाळा सूचना (वाढदिवस / दिनविशेष / सुविचार)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "दररोजचे वाढदिवस, दिनविशेष, सुविचार आणि उपस्थिती/पोषण स्मरणपत्रे."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyAlarm(context: Context, settings: NotificationSettings) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailySchoolNotificationReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            DAILY_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!settings.enabled) {
            alarmManager.cancel(pending)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.hourOfDay.coerceIn(5, 22))
            set(Calendar.MINUTE, settings.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    fun buildTodaySummary(context: Context): Pair<String, String> {
        val repo = SchoolRepository(context)
        val settings = repo.notificationSettings.value
        val lines = mutableListOf<String>()

        if (settings.notifyBirthdays) {
            val todayBdays = BirthdayHelper.collectAllBirthdays(repo.students.value, repo.teachers.value)
                .filter { it.isToday }
            if (todayBdays.isNotEmpty()) {
                val names = todayBdays.joinToString(", ") { "${it.name} (${it.roleLabel})" }
                lines.add("🎂 आज वाढदिवस: $names")
            }
        }
        if (settings.notifyDinvishesh) {
            val todayDin = BirthdayHelper.getTodayDinvishesh(repo.dinvisheshList.value)
            if (todayDin.isNotEmpty()) {
                lines.add("📅 दिनविशेष: ${todayDin.joinToString(" | ") { it.title }}")
            }
        }
        if (settings.notifySuvichar) {
            val suv = BirthdayHelper.getTodaySuvichar(repo.suvicharList.value)
            lines.add("📖 सुविचार: \"${suv.text}\"")
        }
        if (settings.notifyAttendance) {
            lines.add("✅ दैनिक उपस्थिती व शालेय पोषण आहार नोंद आज अद्ययावत ठेवा.")
        }

        val title = if (lines.any { it.startsWith("🎂") }) {
            "कन्या शाळा सुलतानपूर — वाढदिवस व आजच्या सूचना"
        } else {
            "कन्या शाळा सुलतानपूर — आजच्या स्वयंचलित सूचना"
        }
        val body = lines.joinToString("\n").ifBlank { "आज शाळेतील सर्व नोंदी तपासण्यास विसरू नका." }
        return title to body
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        isTest: Boolean = false
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(
                if (isTest) NOTIF_ID_TEST else NOTIF_ID_DAILY,
                notification
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class DailySchoolNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val (title, body) = SchoolNotificationHelper.buildTodaySummary(context)
        SchoolNotificationHelper.showNotification(context, title, body, isTest = false)
    }
}
