package com.auraplayer.app.core.permissions

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPermissionEvaluatorTest {
    @Test
    fun api32UsesLegacyPermissionForBothMediaKinds() {
        val state = MediaPermissionEvaluator.evaluate(
            apiLevel = 32,
            grantedPermissions = setOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        )
        assertTrue(state.canReadAudio)
        assertTrue(state.canReadVideo)
        assertTrue(state.canPostNotifications)
    }

    @Test
    fun api33KeepsAudioAndVideoGrantsIndependent() {
        val state = MediaPermissionEvaluator.evaluate(
            apiLevel = 33,
            grantedPermissions = setOf(Manifest.permission.READ_MEDIA_AUDIO)
        )
        assertTrue(state.canReadAudio)
        assertFalse(state.canReadVideo)
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_VIDEO),
            MediaPermissionEvaluator.missingLibraryPermissions(
                apiLevel = 33,
                state = state,
                includeAudio = true,
                includeVideo = true
            )
        )
    }

    @Test
    fun api34RecognizesSelectedVideoAccessWithoutCallingItFullAccess() {
        val state = MediaPermissionEvaluator.evaluate(
            apiLevel = 34,
            grantedPermissions = setOf(
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        )
        assertTrue(state.hasSelectedVideoAccess)
        assertFalse(state.canReadVideo)
        assertEquals(
            listOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            MediaPermissionEvaluator.missingLibraryPermissions(
                apiLevel = 34,
                state = state,
                includeAudio = true,
                includeVideo = true
            )
        )
    }
}
