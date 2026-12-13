package com.namazvakti.app.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.namazvakti.app.MainActivity
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.EmeraldLight
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import com.namazvakti.app.ui.theme.NamazTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full-screen wake-up alert shown over the lock screen (or on tap) for
 * 15-min / 5-min pre-prayer warnings, Friday reminder, and Kerahat start.
 * Auto-dismisses after 25 seconds to preserve battery if untouched.
 */
private data class WarningAlertPayload(
    val badge: String,
    val title: String,
    val subtitle: String,
    val detail: String,
    val targetWallMillis: Long,
    val isKerahat: Boolean,
    val eventNonce: Long
)

class WarningAlertActivity : ComponentActivity() {

    private var nonceCounter = 0L
    private var alertPayload by mutableStateOf<WarningAlertPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWake()
        updatePayload(intent)
        setContent {
            NamazTheme {
                val payload = alertPayload ?: return@NamazTheme
                FullScreenWarningContent(
                    badge = payload.badge,
                    title = payload.title,
                    subtitle = payload.subtitle,
                    detail = payload.detail,
                    targetWallMillis = payload.targetWallMillis,
                    isKerahat = payload.isKerahat,
                    eventNonce = payload.eventNonce,
                    onDismiss = { finish() },
                    onOpenApp = { openMainAppUnlockingIfNeeded() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updatePayload(intent)
    }

    private fun configureLockScreenWake() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun openMainAppUnlockingIfNeeded() {
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        runCatching { startActivity(open) }
                        finish()
                    }
                }
            )
        } else {
            runCatching { startActivity(open) }
            finish()
        }
    }

    private fun updatePayload(source: Intent?) {
        nonceCounter += 1L
        alertPayload = WarningAlertPayload(
            badge = source?.getStringExtra(EXTRA_BADGE) ?: "NAMAZ VAKTİ UYARISI",
            title = source?.getStringExtra(EXTRA_TITLE) ?: "Ezan Vaktine Kalan",
            subtitle = source?.getStringExtra(EXTRA_SUBTITLE) ?: "",
            detail = source?.getStringExtra(EXTRA_DETAIL) ?: "",
            targetWallMillis = source?.getLongExtra(EXTRA_TARGET_MILLIS, 0L) ?: 0L,
            isKerahat = source?.getBooleanExtra(EXTRA_IS_KERAHAT, false) ?: false,
            eventNonce = nonceCounter
        )
    }

    companion object {
        const val EXTRA_BADGE = "badge"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SUBTITLE = "subtitle"
        const val EXTRA_DETAIL = "detail"
        const val EXTRA_TARGET_MILLIS = "target_millis"
        const val EXTRA_IS_KERAHAT = "is_kerahat"

        fun createIntent(
            context: Context,
            badge: String,
            title: String,
            subtitle: String,
            detail: String,
            targetWallMillis: Long,
            isKerahat: Boolean
        ): Intent = Intent(context, WarningAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_BADGE, badge)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SUBTITLE, subtitle)
            putExtra(EXTRA_DETAIL, detail)
            putExtra(EXTRA_TARGET_MILLIS, targetWallMillis)
            putExtra(EXTRA_IS_KERAHAT, isKerahat)
        }
    }
}

@Composable
private fun FullScreenWarningContent(
    badge: String,
    title: String,
    subtitle: String,
    detail: String,
    targetWallMillis: Long,
    isKerahat: Boolean,
    eventNonce: Long,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Live 1-second countdown + monotonic 25-second auto-dismiss for battery safety
    LaunchedEffect(targetWallMillis, eventNonce) {
        val openedAtElapsed = SystemClock.elapsedRealtime()
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (SystemClock.elapsedRealtime() - openedAtElapsed >= 25_000L) {
                onDismiss()
                break
            }
            if (targetWallMillis > 0L && nowMillis >= targetWallMillis) {
                onDismiss()
                break
            }
            delay(1000L)
        }
    }

    val remainingSec = if (targetWallMillis > 0L) {
        ((targetWallMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    } else 0L
    val hours = remainingSec / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val formattedCountdown = if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val gradient = if (isKerahat) {
        listOf(Color(0xFF5A2000), Color(0xFF943C06), Color(0xFFC65D07))
    } else {
        listOf(EmeraldDeep, EmeraldPrimary, EmeraldLight)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradient))
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoldSoft.copy(alpha = 0.7f))
            ) {
                Text(
                    text = badge,
                    color = GoldSoft,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            // Center alert icon + live countdown (scrollable on compact screens / large font scales)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isKerahat) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (targetWallMillis > 0L) {
                    Text(
                        text = formattedCountdown,
                        color = GoldSoft,
                        fontSize = if (hours > 0L) 50.sp else 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                if (subtitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = subtitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // Bottom action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = Color(0xFF1F1600)
                    )
                ) {
                    Text(
                        text = "Tamam (Kapat)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOpenApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(
                        text = "Uygulamayı Aç",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Kapatıldığında geri sayım bildirim ekranında devam eder.",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
