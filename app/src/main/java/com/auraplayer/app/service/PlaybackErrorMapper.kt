package com.auraplayer.app.service

import androidx.media3.common.PlaybackException

object PlaybackErrorMapper {
    fun map(error: PlaybackException): PlaybackIssue =
        map(error.errorCode, error.errorCodeName)

    fun map(errorCode: Int, errorCodeName: String): PlaybackIssue =
        when (errorCode) {
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                PlaybackIssue(
                    "SOURCE_UNAVAILABLE",
                    "The media file is missing or AuraPlayer no longer has access.",
                    false
                )

            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ->
                PlaybackIssue(
                    "DECODER_UNSUPPORTED",
                    "This device cannot decode one or more tracks in this file.",
                    false
                )

            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                PlaybackIssue(
                    "CONTAINER_UNSUPPORTED",
                    "This media container is not supported by the current playback engine.",
                    false
                )

            PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR ->
                PlaybackIssue(
                    "DRM_UNSUPPORTED",
                    "This protected media cannot be played by AuraPlayer.",
                    false
                )

            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                PlaybackIssue(
                    "NETWORK_FAILURE",
                    "The media connection failed. Check access and try again.",
                    true
                )

            else ->
                PlaybackIssue(
                    code = errorCodeName,
                    userMessage = "Playback stopped because this media could not be read.",
                    retryable = false
                )
        }
}
