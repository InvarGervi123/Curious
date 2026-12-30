package io.github.invargervi123.curious

import android.app.*
import android.content.*
import org.json.JSONArray
import java.time.LocalDate
import java.util.Calendar

data class Story(val title: String, val topic: String, val body: String, val source: String, val url: String)

fun Context.library(): List<Story> = buildList {
    for (file in listOf("science", "history", "everyday")) {
        val rows = JSONArray(assets.open("$file.json").bufferedReader().use { it.readText() })
        repeat(rows.length()) { i ->
            val row = rows.getJSONObject(i)
            add(Story(row.getString("title"), row.getString("topic"), row.getString("body"),
                row.getString("source"), row.getString("url")))
        }
    }
}.shuffled(kotlin.random.Random(42))

fun List<Story>.today() = get((LocalDate.now().toEpochDay() % size).toInt())
fun Context.preferences() = getSharedPreferences("magazine", Context.MODE_PRIVATE)

class Daily : BroadcastReceiver() {
    companion object {
        fun schedule(context: Context, enabled: Boolean) {
            context.preferences().edit().putBoolean("daily", enabled).apply()
            val alarms = context.getSystemService(AlarmManager::class.java)
            val event = PendingIntent.getBroadcast(context, 0, Intent(context, Daily::class.java),
                PendingIntent.FLAG_IMMUTABLE)
            if (!enabled) {
                alarms.cancel(event)
                return
            }
            val next = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DATE, 1)
            }
            alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.timeInMillis,
                AlarmManager.INTERVAL_DAY, event)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (!context.preferences().getBoolean("daily", false)) return
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return schedule(context, true)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(NotificationChannel("daily", "Daily story",
            NotificationManager.IMPORTANCE_DEFAULT))
        val story = context.library().today()
        val open = Intent(context, MainActivity::class.java).putExtra("story", story.title)
        val tap = PendingIntent.getActivity(context, 1, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(1, Notification.Builder(context, "daily")
            .setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle(story.title)
            .setContentText("Today’s read in Curious").setAutoCancel(true).setContentIntent(tap).build())
    }
}
