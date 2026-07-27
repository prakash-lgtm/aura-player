package com.auraplayer.app.service

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorMapperTest {
    @Test
    fun unsupportedDecoder_isPermanentAndActionable() {
        val issue = PlaybackErrorMapper.map(
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED"
        )

        assertEquals("DECODER_UNSUPPORTED", issue.code)
        assertFalse(issue.retryable)
    }

    @Test
    fun networkTimeout_isRetryable() {
        val issue = PlaybackErrorMapper.map(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT"
        )

        assertEquals("NETWORK_FAILURE", issue.code)
        assertTrue(issue.retryable)
    }

    @Test
    fun drmFailure_isNotReportedAsCorruptMedia() {
        val issue = PlaybackErrorMapper.map(
            PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR,
            "ERROR_CODE_DRM_CONTENT_ERROR"
        )

        assertEquals("DRM_UNSUPPORTED", issue.code)
        assertFalse(issue.retryable)
    }
}
