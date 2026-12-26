package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.SmartStudyApp
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TimeUtils
import com.example.ui.theme.SmartStudyTheme
import kotlinx.coroutines.delay

class AlarmAlertActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenFlags()

        val routineId = intent.getIntExtra(AlarmReceiver.EXTRA_ROUTINE_ID, 1)
        val app = application as SmartStudyApp

        setContent {
            SmartStudyTheme(darkTheme = true) {
                var item by remember { mutableStateOf<RoutineItemEntity?>(null) }
                var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(routineId) {
                    item = app.container.repository.getRoutineById(routineId)
                }
                LaunchedEffect(Unit) {
                    while (true) {
                        now = System.currentTimeMillis()
                        delay(1_000L)
                    }
                }

                AlarmAlertContent(
                    clockText = TimeUtils.currentClockLabel(now),
                    dateText = TimeUtils.currentDateLabel(now),
                    titleEn = item?.titleEn ?: "Wake Up Alarm",
                    titleNe = item?.titleNe ?: "शुभ प्रभात! अब उठ्ने समय भयो।",
                    motivation = item?.motivationEn ?: "Start your morning with focus and calm energy.",
                    onSnooze = {
                        AlarmPlaybackService.stopPlayback(this)
                        app.container.alarmScheduler.scheduleSnooze(routineId, delayMinutes = 5)
                        finish()
                    },
                    onStop = {
                        AlarmPlaybackService.stopPlayback(this)
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}

@Composable
private fun AlarmAlertContent(
    clockText: String,
    dateText: String,
    titleEn: String,
    titleNe: String,
    motivation: String,
    onSnooze: () -> Unit,
    onStop: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "alarm_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0E1726),
                        Color(0xFF1B2B44),
                        Color(0xFF423029)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFD5DCE6)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFBF8F3)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .scale(ringScale)
                        .background(Color(0x33F2A65A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .background(Color(0xFFF2A65A), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Active alarm",
                            tint = Color(0xFF14213D),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFBF8F3),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = titleNe,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFFF2A65A),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = motivation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFD5DCE6),
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("alarm_alert_snooze_button")
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = "Snooze", tint = Color(0xFFFBF8F3))
                    Spacer(Modifier.size(8.dp))
                    Text("Snooze 5m", color = Color(0xFFFBF8F3))
                }
                Button(
                    onClick = onStop,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2A65A)),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("alarm_alert_stop_button")
                ) {
                    Icon(Icons.Rounded.AlarmOff, contentDescription = "Stop alarm", tint = Color(0xFF14213D))
                    Spacer(Modifier.size(8.dp))
                    Text("Stop Alarm", color = Color(0xFF14213D), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
