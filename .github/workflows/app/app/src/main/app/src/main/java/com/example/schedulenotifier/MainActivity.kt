```kotlin
package com.example.schedulenotifier

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Lesson(
    val number: String,
    val start: LocalTime,
    val end: LocalTime,
    val name: String
)

object ScheduleRepository {
    private val monday = listOf(
        Lesson("1", LocalTime.of(8, 0), LocalTime.of(8, 45), "РОВ"),
        Lesson("2", LocalTime.of(8, 50), LocalTime.of(9, 35), "Химия"),
        Lesson("3", LocalTime.of(9, 45), LocalTime.of(10, 30), "Химия"),
        Lesson("4", LocalTime.of(10, 35), LocalTime.of(11, 20), "Алгебра"),
        Lesson("5", LocalTime.of(11, 30), LocalTime.of(12, 15), "ОБЕД"),
        Lesson("5", LocalTime.of(12, 20), LocalTime.of(13, 5), "ИП"),
        Lesson("6", LocalTime.of(13, 10), LocalTime.of(13, 55), "Обществознание"),
        Lesson("7", LocalTime.of(14, 0), LocalTime.of(14, 45), "Обществознание"),
        Lesson("8", LocalTime.of(14, 50), LocalTime.of(15, 35), "Алгебра")
    )

    private val tuesday = listOf(
        Lesson("1", LocalTime.of(8, 0), LocalTime.of(8, 45), "Биология"),
        Lesson("2", LocalTime.of(8, 50), LocalTime.of(9, 35), "Биология"),
        Lesson("3", LocalTime.of(9, 45), LocalTime.of(10, 30), "История"),
        Lesson("4", LocalTime.of(10, 35), LocalTime.of(11, 20), "История"),
        Lesson("5", LocalTime.of(11, 30), LocalTime.of(12, 15), "Информатика"),
        Lesson("5", LocalTime.of(12, 20), LocalTime.of(13, 5), "ОБЕД"),
        Lesson("6", LocalTime.of(13, 10), LocalTime.of(13, 55), "Физика"),
        Lesson("7", LocalTime.of(14, 0), LocalTime.of(14, 45), "Информатика")
    )

    private val wednesday = listOf(
        Lesson("1", LocalTime.of(8, 0), LocalTime.of(8, 45), "Геометрия"),
        Lesson("2", LocalTime.of(8, 50), LocalTime.of(9, 35), "Геометрия"),
        Lesson("3", LocalTime.of(9, 45), LocalTime.of(10, 30), "История"),
        Lesson("4", LocalTime.of(10, 35), LocalTime.of(11, 20), "История"),
        Lesson("5", LocalTime.of(11, 30), LocalTime.of(12, 15), "ОБЕД"),
        Lesson("5", LocalTime.of(12, 20), LocalTime.of(13, 5), "ИТ в ПД"),
        Lesson("6", LocalTime.of(13, 10), LocalTime.of(13, 55), "ИТ в ПД"),
        Lesson("7", LocalTime.of(14, 0), LocalTime.of(14, 45), "Алгебра"),
        Lesson("8", LocalTime.of(14, 50), LocalTime.of(15, 35), "Алгебра")
    )

    private val thursday = listOf(
        Lesson("3", LocalTime.of(9, 45), LocalTime.of(10, 30), "Русский язык"),
        Lesson("4", LocalTime.of(10, 35), LocalTime.of(11, 20), "ИТ в ПД"),
        Lesson("5", LocalTime.of(11, 30), LocalTime.of(12, 15), "ИТ в ПД"),
        Lesson("5", LocalTime.of(12, 20), LocalTime.of(13, 5), "ОБЕД"),
        Lesson("6", LocalTime.of(13, 10), LocalTime.of(13, 55), "Вероятность"),
        Lesson("7", LocalTime.of(14, 0), LocalTime.of(14, 45), "Физика"),
        Lesson("8", LocalTime.of(14, 50), LocalTime.of(15, 35), "Геометрия"),
        Lesson("9", LocalTime.of(15, 40), LocalTime.of(16, 25), "Россия мои горизонты")
    )

    private val friday = listOf(
        Lesson("1", LocalTime.of(8, 0), LocalTime.of(8, 45), "Иностранный язык"),
        Lesson("2", LocalTime.of(8, 50), LocalTime.of(9, 35), "Иностранный язык"),
        Lesson("3", LocalTime.of(9, 45), LocalTime.of(10, 30), "Литература"),
        Lesson("4", LocalTime.of(10, 35), LocalTime.of(11, 20), "Литература"),
        Lesson("5", LocalTime.of(11, 30), LocalTime.of(12, 15), "Литература"),
        Lesson("5", LocalTime.of(12, 20), LocalTime.of(13, 5), "ОБЕД"),
        Lesson("6", LocalTime.of(13, 10), LocalTime.of(13, 55), "Информатика"),
        Lesson("7", LocalTime.of(14, 0), LocalTime.of(14, 45), "Физкультура"),
        Lesson("8", LocalTime.of(14, 50), LocalTime.of(15, 35), "Физкультура")
    )

    fun getScheduleForDay(dayOfWeek: DayOfWeek): List<Lesson> {
        return when (dayOfWeek) {
            DayOfWeek.MONDAY -> monday
            DayOfWeek.TUESDAY -> tuesday
            DayOfWeek.WEDNESDAY -> wednesday
            DayOfWeek.THURSDAY -> thursday
            DayOfWeek.FRIDAY -> friday
            else -> emptyList()
        }
    }

    fun getCurrentStatus(day: DayOfWeek, now: LocalTime): Pair<String, String> {
        val lessons = getScheduleForDay(day)
        if (lessons.isEmpty()) {
            return "Выходной" to "Сегодня пар нет, можно отдыхать!"
        }

        for (i in lessons.indices) {
            val lesson = lessons[i]
            if (!now.isBefore(lesson.start) && now.isBefore(lesson.end)) {
                val left = formatDuration(Duration.between(now, lesson.end))
                val nextText = if (i + 1 < lessons.size) {
                    "Далее: ${lessons[i + 1].name} (${lessons[i + 1].start})"
                } else {
                    "Далее: уроки закончились!"
                }
                return "Сейчас: ${lesson.name} (осталось $left)" to nextText
            }
        }

        val first = lessons.first()
        if (now.isBefore(first.start)) {
            val left = formatDuration(Duration.between(now, first.start))
            return "До начала пар: $left" to "Первый урок: ${first.name} (${first.start})"
        }

        for (i in 0 until lessons.size - 1) {
            val currentEnd = lessons[i].end
            val nextStart = lessons[i + 1].start
            if (!now.isBefore(currentEnd) && now.isBefore(nextStart)) {
                val left = formatDuration(Duration.between(now, nextStart))
                return "Перемена (осталось $left)" to "Следующий: ${lessons[i + 1].name} (${lessons[i + 1].start})"
            }
        }

        return "Уроки закончились" to "Отдыхайте до завтра!"
    }

    private fun formatDuration(duration: Duration): String {
        val hours = duration.toHours()
        val minutes = duration.toMinutes() % 60
        val seconds = duration.seconds % 60
        return when {
            hours > 0 -> String.format("%d ч %02d мин", hours, minutes)
            minutes > 0 -> String.format("%d мин %02d сек", minutes, seconds)
            else -> String.format("%d сек", seconds)
        }
    }
}

class ScheduleService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var updateJob: Job? = null

    companion object {
        const val CHANNEL_ID = "schedule_timer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> startTimer()
        }
        return START_STICKY
    }

    private fun startTimer() {
        val (title, text) = ScheduleRepository.getCurrentStatus(LocalDate.now().dayOfWeek, LocalTime.now())
        val notification = buildNotification(title, text)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else 0
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        updateJob?.cancel()
        updateJob = serviceScope.launch {
            while (isActive) {
                val (newTitle, newText) = ScheduleRepository.getCurrentStatus(
                    LocalDate.now().dayOfWeek,
                    LocalTime.now()
                )
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, buildNotification(newTitle, newText))
                delay(1000L)
            }
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, ScheduleService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Выключить", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Таймер уроков",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Показывает оставшееся время до конца урока или перемены"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        updateJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ScheduleAppScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleAppScreen() {
    val context = LocalContext.current
    var currentStatus by remember { mutableStateOf("" to "") }
    val today = remember { LocalDate.now().dayOfWeek }
    val todayLessons = remember { ScheduleRepository.getScheduleForDay(today) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    LaunchedEffect(Unit) {
        while (true) {
            currentStatus = ScheduleRepository.getCurrentStatus(LocalDate.now().dayOfWeek, LocalTime.now())
            delay(1000L)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startScheduleService(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Расписание 926.1РУПО") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = currentStatus.first,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentStatus.second,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startScheduleService(context)
                            else permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            startScheduleService(context)
                        }
                    }
                ) {
                    Text("Включить в шторке")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val intent = Intent(context, ScheduleService::class.java).apply {
                            action = ScheduleService.ACTION_STOP
                        }
                        context.startService(intent)
                    }
                ) {
                    Text("Выключить")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Уроки на сегодня:",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (todayLessons.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Сегодня выходной 🎉", style = MaterialTheme.typography.titleLarge)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(todayLessons) { lesson ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${lesson.number}.",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = lesson.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${lesson.start.format(timeFormatter)} – ${lesson.end.format(timeFormatter)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun startScheduleService(context: Context) {
    val intent = Intent(context, ScheduleService::class.java).apply {
        action = ScheduleService.ACTION_START
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }
}
```
