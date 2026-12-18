package com.nimavaziri.noto.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nimavaziri.noto.R
import com.nimavaziri.noto.domain.text.PersianNormalizer
import kotlinx.coroutines.delay

private enum class StopwatchStatus { READY, RUNNING, PAUSED, ENDED }

private fun formatDuration(ms: Long, isPersian: Boolean): String {
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    val text = "%02d:%02d:%02d".format(h, m, s)
    return if (isPersian) PersianNormalizer.toPersianDigits(text) else text
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityStopwatchScreen(
    isPersian: Boolean,
    onClose: () -> Unit
) {
    var activityName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(StopwatchStatus.READY) }
    var accumulatedMs by remember { mutableStateOf(0L) }
    var segmentStartMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(0L) }

    // Refresh the display about 4 times per second, only while running.
    LaunchedEffect(status) {
        if (status == StopwatchStatus.RUNNING) {
            while (true) {
                nowMs = SystemClock.elapsedRealtime()
                delay(250L)
            }
        }
    }

    fun startTimer() {
        if (status != StopwatchStatus.READY) return
        accumulatedMs = 0L
        segmentStartMs = SystemClock.elapsedRealtime()
        nowMs = segmentStartMs
        status = StopwatchStatus.RUNNING
    }

    fun pauseTimer() {
        if (status != StopwatchStatus.RUNNING) return
        val t = SystemClock.elapsedRealtime()
        accumulatedMs += t - segmentStartMs
        nowMs = t
        status = StopwatchStatus.PAUSED
    }

    fun resumeTimer() {
        if (status != StopwatchStatus.PAUSED) return
        segmentStartMs = SystemClock.elapsedRealtime()
        nowMs = segmentStartMs
        status = StopwatchStatus.RUNNING
    }

    fun endTimer() {
        if (status == StopwatchStatus.RUNNING) {
            val t = SystemClock.elapsedRealtime()
            accumulatedMs += t - segmentStartMs
            nowMs = t
        }
        if (status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED) {
            status = StopwatchStatus.ENDED
        }
    }

    val displayedMs = if (status == StopwatchStatus.RUNNING) {
        accumulatedMs + (nowMs - segmentStartMs)
    } else {
        accumulatedMs
    }

    val statusText = when (status) {
        StopwatchStatus.READY -> stringResource(R.string.stopwatch_status_ready)
        StopwatchStatus.RUNNING -> stringResource(R.string.stopwatch_status_running)
        StopwatchStatus.PAUSED -> stringResource(R.string.stopwatch_status_paused)
        StopwatchStatus.ENDED -> stringResource(R.string.stopwatch_status_ended)
    }

    val presetNames = listOf(
        R.string.stopwatch_act_reading,
        R.string.stopwatch_act_language,
        R.string.stopwatch_act_sport,
        R.string.stopwatch_act_coding,
        R.string.stopwatch_act_personal,
        R.string.stopwatch_act_university
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top row: title and close (close is only allowed when nothing is running)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.stopwatch_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            TextButton(
                onClick = onClose,
                enabled = status == StopwatchStatus.READY || status == StopwatchStatus.ENDED,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.stopwatch_close))
            }
        }

        // Status
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Text(
                statusText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Activity name
        OutlinedTextField(
            value = activityName,
            onValueChange = { activityName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.stopwatch_activity_label)) },
            singleLine = true,
            enabled = status == StopwatchStatus.READY,
            shape = RoundedCornerShape(16.dp)
        )

        // Quick presets (only before starting)
        if (status == StopwatchStatus.READY) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presetNames.forEach { res ->
                    val label = stringResource(res)
                    FilterChip(
                        selected = activityName == label,
                        onClick = { activityName = label },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Big time display
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                formatDuration(displayedMs, isPersian),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            if (activityName.isNotBlank()) {
                Text(
                    activityName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (status) {
                StopwatchStatus.READY -> {
                    Button(
                        onClick = { startTimer() },
                        enabled = activityName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_start))
                    }
                }
                StopwatchStatus.RUNNING -> {
                    OutlinedButton(
                        onClick = { pauseTimer() },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_pause))
                    }
                    Button(
                        onClick = { endTimer() },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_end))
                    }
                }
                StopwatchStatus.PAUSED -> {
                    Button(
                        onClick = { resumeTimer() },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_resume))
                    }
                    OutlinedButton(
                        onClick = { endTimer() },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_end))
                    }
                }
                StopwatchStatus.ENDED -> {
                    Button(
                        onClick = onClose,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.stopwatch_close))
                    }
                }
            }
        }

        if (status == StopwatchStatus.ENDED) {
            Text(
                stringResource(R.string.stopwatch_saved_later),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
