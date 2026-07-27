@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.auraplayer.app.ui.screens.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Tracks
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.service.DecoderAcceleration
import com.auraplayer.app.service.DecoderDiagnostic
import com.auraplayer.app.service.PlaybackDiagnostics

@Composable
fun PlaybackDiagnosticsSheet(
    item: MediaItemEntity?,
    tracks: Tracks,
    diagnostics: PlaybackDiagnostics,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text("Playback details", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(
            "Media3 1.10.1 uses Android's available decoders. A decoder shown here " +
                "is the one actually initialized for this playback.",
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        item?.let { media ->
            DiagnosticRow(
                "Source",
                buildList {
                    media.format.takeUnless { it == "Unknown" }?.let(::add)
                    media.mimeType.takeUnless {
                        it == "application/octet-stream"
                    }?.let(::add)
                    if (media.width > 0 && media.height > 0) {
                        add("${media.width} x ${media.height}")
                    }
                    if (media.sizeBytes > 0L) add(formatBytes(media.sizeBytes))
                }.ifEmpty { listOf("Metadata unavailable") }.joinToString(" / ")
            )
        }

        DiagnosticRow(
            "Video decoder",
            diagnostics.videoDecoder.asDisplayText("Not initialized")
        )
        DiagnosticRow(
            "Audio decoder",
            diagnostics.audioDecoder.asDisplayText("Not initialized")
        )

        tracks.groups
            .filter { it.type in setOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO) }
            .forEachIndexed { index, group ->
                val selectedTrack = (0 until group.length)
                    .firstOrNull(group::isTrackSelected)
                    ?: 0
                val format = group.getTrackFormat(selectedTrack)
                DiagnosticRow(
                    title = when (group.type) {
                        C.TRACK_TYPE_VIDEO -> "Video track ${index + 1}"
                        else -> "Audio track ${index + 1}"
                    },
                    value = format.describe()
                )
            }

        if (tracks.groups.none {
                it.type == C.TRACK_TYPE_VIDEO || it.type == C.TRACK_TYPE_AUDIO
            }
        ) {
            DiagnosticRow("Tracks", "Waiting for media analysis")
        }

        Text(
            "“Hardware” or “Software” is reported only on Android 10 and newer " +
                "when the platform identifies the active codec. Older devices are " +
                "left unclassified instead of guessed.",
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 12.dp)
        )
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Close")
        }
    }
}

@Composable
private fun DiagnosticRow(title: String, value: String) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(value, fontSize = 12.sp) }
    )
    HorizontalDivider()
}

private fun DecoderDiagnostic?.asDisplayText(missing: String): String {
    if (this == null) return missing
    val mode = when (acceleration) {
        DecoderAcceleration.HARDWARE -> "Hardware"
        DecoderAcceleration.SOFTWARE -> "Software"
        DecoderAcceleration.UNKNOWN -> "Unclassified"
    }
    return "$name / $mode"
}

private fun Format.describe(): String = buildList {
    sampleMimeType?.let(::add)
    codecs?.let { add("codec $it") }
    language?.let { add("language $it") }
    if (width > 0 && height > 0) add("$width x $height")
    if (frameRate > 0f) add("${"%.2f".format(frameRate)} fps")
    if (channelCount > 0) add("$channelCount channels")
    if (sampleRate > 0) add("$sampleRate Hz")
    if (averageBitrate > 0) add("${averageBitrate / 1_000} kbps")
}.ifEmpty { listOf("Format details unavailable") }.joinToString(" / ")

private fun formatBytes(bytes: Long): String {
    val units = listOf("B", "KiB", "MiB", "GiB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) {
        "$bytes ${units[unit]}"
    } else {
        "${"%.1f".format(value)} ${units[unit]}"
    }
}
