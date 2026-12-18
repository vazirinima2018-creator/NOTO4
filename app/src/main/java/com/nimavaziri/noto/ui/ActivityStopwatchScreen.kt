package com.nimavaziri.noto.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nimavaziri.noto.R
import java.util.Locale
import kotlinx.coroutines.delay

private enum class StopwatchStatus { READY, RUNNING, PAUSED, ENDED }

private const val HOUR_MS = 3_600_000L

private val presetActivityIds = listOf(
    R.string.stopwatch_act_reading,
    R.string.stopwatch_act_language,
    R.string.stopwatch_act_sport,
    R.string.stopwatch_act_coding,
    R.string.stopwatch_act_personal,
    R.string.stopwatch_act_university
)

@Composable
fun ActivityStopwatchScreen(isPersian: Boolean, onClose: () -> Unit) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var activityName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(StopwatchStatus.READY) }
    var accumulatedMs by remember { mutableStateOf(0L) }
    var segmentStartMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(0L) }

    // Refresh the display only while the timer is running.
    LaunchedEffect(status) {
        while (status == StopwatchStatus.RUNNING) {
            nowMs = SystemClock.elapsedRealtime()
            delay(250L)
        }
    }

    val elapsedMs = if (status == StopwatchStatus.RUNNING) {
        accumulatedMs + (nowMs - segmentStartMs)
    } else {
        accumulatedMs
    }

    fun runTimer() {
        keyboardController?.hide()
        focusManager.clearFocus()
        val now = SystemClock.elapsedRealtime()
        segmentStartMs = now
        nowMs = now
        status = StopwatchStatus.RUNNING
    }

    fun pauseTimer() {
        val now = SystemClock.elapsedRealtime()
        accumulatedMs += now - segmentStartMs
        nowMs = now
        status = StopwatchStatus.PAUSED
    }

    fun endTimer() {
        if (status == StopwatchStatus.RUNNING) {
            val now = SystemClock.elapsedRealtime()
            accumulatedMs += now - segmentStartMs
            nowMs = now
        }
        status = StopwatchStatus.ENDED
    }

    fun newSession() {
        accumulatedMs = 0L
        runTimer()
    }

    val mainEnabled = when (status) {
        StopwatchStatus.READY -> activityName.isNotBlank()
        StopwatchStatus.RUNNING -> true
        StopwatchStatus.PAUSED -> true
        StopwatchStatus.ENDED -> true
    }

    val mainLabelRes = when (status) {
        StopwatchStatus.READY -> R.string.stopwatch_start
        StopwatchStatus.RUNNING -> R.string.stopwatch_pause
        StopwatchStatus.PAUSED -> R.string.stopwatch_resume
        StopwatchStatus.ENDED -> R.string.stopwatch_start
    }

    val mainIcon = if (status == StopwatchStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow

    val statusRes = when (status) {
        StopwatchStatus.READY -> R.string.stopwatch_status_ready
        StopwatchStatus.RUNNING -> R.string.stopwatch_status_running
        StopwatchStatus.PAUSED -> R.string.stopwatch_status_paused
        StopwatchStatus.ENDED -> R.string.stopwatch_status_ended
    }

    val progress = (elapsedMs % HOUR_MS).toFloat() / HOUR_MS.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top row: title and close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.stopwatch_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = onClose,
                enabled = status == StopwatchStatus.READY || status == StopwatchStatus.ENDED
            ) {
                Text(stringResource(R.string.stopwatch_close))
            }
        }

        // Activity name
        OutlinedTextField(
            value = activityName,
            onValueChange = { newValue ->
                if (status == StopwatchStatus.READY) {
                    activityName = newValue
                }
            },
            label = { Text(stringResource(R.string.stopwatch_activity_label)) },
            singleLine = true,
            readOnly = status != StopwatchStatus.READY,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )

        // Preset activities (always visible, enabled only before start)
        presetActivityIds.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { resId ->
                    val label = stringResource(resId)
                    AssistChip(
                        onClick = { activityName = label },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        enabled = status == StopwatchStatus.READY,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Status line
        Text(
            text = stringResource(statusRes),
            style = MaterialTheme.typography.titleMedium,
            color = if (status == StopwatchStatus.RUNNING) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(top = 16.dp)
        )

        // Circular timer: fixed size, so the time is always fully visible
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            TimerRing(
                modifier = Modifier.size(260.dp),
                progress = progress,
                dimmed = status == StopwatchStatus.PAUSED
            ) {
                Text(
                    text = "\u200E" + formatElapsed(elapsedMs),
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Saved-later message (space is always reserved so the layout does not jump)
        Text(
            text = if (status == StopwatchStatus.ENDED) stringResource(R.string.stopwatch_saved_later) else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .heightIn(min = 24.dp)
        )

        // Bottom buttons (always visible, scroll with the page)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            TimerActionButton(
                icon = mainIcon,
                label = stringResource(mainLabelRes),
                enabled = mainEnabled,
                filled = true,
                onClick = {
                    when (status) {
                        StopwatchStatus.READY -> runTimer()
                        StopwatchStatus.RUNNING -> pauseTimer()
                        StopwatchStatus.PAUSED -> runTimer()
                        StopwatchStatus.ENDED -> newSession()
                    }
                }
            )
            TimerActionButton(
                icon = Icons.Rounded.Stop,
                label = stringResource(R.string.stopwatch_end),
                enabled = status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED,
                filled = false,
                onClick = { endTimer() }
            )
        }
    }
}

@Composable
private fun TimerRing(
    modifier: Modifier,
    progress: Float,
    dimmed: Boolean,
    content: @Composable () -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 14.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            if (progress > 0f) {
                drawArc(
                    color = if (dimmed) activeColor.copy(alpha = 0.4f) else activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
private fun TimerActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    filled: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            modifier = Modifier.size(88.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (filled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (filled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(36.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

// Always uses ASCII (English) digits, format 00:00:00
private fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
