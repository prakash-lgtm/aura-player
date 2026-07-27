package com.auraplayer.app.service

import android.os.Bundle

enum class DecoderAcceleration {
    HARDWARE,
    SOFTWARE,
    UNKNOWN
}

data class DecoderDiagnostic(
    val name: String,
    val acceleration: DecoderAcceleration
)

data class PlaybackDiagnostics(
    val audioDecoder: DecoderDiagnostic? = null,
    val videoDecoder: DecoderDiagnostic? = null
) {
    companion object {
        fun fromExtras(extras: Bundle): PlaybackDiagnostics = PlaybackDiagnostics(
            audioDecoder = extras.decoder(
                PlaybackDiagnosticsContract.EXTRA_AUDIO_DECODER,
                PlaybackDiagnosticsContract.EXTRA_AUDIO_ACCELERATION
            ),
            videoDecoder = extras.decoder(
                PlaybackDiagnosticsContract.EXTRA_VIDEO_DECODER,
                PlaybackDiagnosticsContract.EXTRA_VIDEO_ACCELERATION
            )
        )

        private fun Bundle.decoder(
            nameKey: String,
            accelerationKey: String
        ): DecoderDiagnostic? {
            val name = getString(nameKey)?.takeIf(String::isNotBlank) ?: return null
            val acceleration = getString(accelerationKey)
                ?.let { value ->
                    DecoderAcceleration.entries.firstOrNull { it.name == value }
                }
                ?: DecoderAcceleration.UNKNOWN
            return DecoderDiagnostic(name, acceleration)
        }
    }
}

object PlaybackDiagnosticsContract {
    const val EXTRA_AUDIO_DECODER = "com.auraplayer.extra.AUDIO_DECODER"
    const val EXTRA_AUDIO_ACCELERATION = "com.auraplayer.extra.AUDIO_ACCELERATION"
    const val EXTRA_VIDEO_DECODER = "com.auraplayer.extra.VIDEO_DECODER"
    const val EXTRA_VIDEO_ACCELERATION = "com.auraplayer.extra.VIDEO_ACCELERATION"
}
