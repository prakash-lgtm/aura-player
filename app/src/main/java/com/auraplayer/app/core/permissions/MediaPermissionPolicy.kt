package com.auraplayer.app.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

private const val READ_MEDIA_AUDIO = "android.permission.READ_MEDIA_AUDIO"
private const val READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO"
private const val READ_MEDIA_VISUAL_USER_SELECTED =
    "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

data class MediaAccessState(
    val canReadAudio: Boolean,
    val canReadVideo: Boolean,
    val hasSelectedVideoAccess: Boolean,
    val canPostNotifications: Boolean
) {
    val canScanAnything: Boolean
        get() = canReadAudio || canReadVideo || hasSelectedVideoAccess
}

object MediaPermissionPolicy {
    fun currentState(context: Context): MediaAccessState {
        val grantedPermissions = ALL_RELEVANT_PERMISSIONS.filterTo(mutableSetOf()) {
            permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
        return MediaPermissionEvaluator.evaluate(
            apiLevel = Build.VERSION.SDK_INT,
            grantedPermissions = grantedPermissions
        )
    }

    fun missingLibraryPermissions(
        state: MediaAccessState,
        includeAudio: Boolean = true,
        includeVideo: Boolean = true
    ): Array<String> {
        return MediaPermissionEvaluator.missingLibraryPermissions(
            apiLevel = Build.VERSION.SDK_INT,
            state = state,
            includeAudio = includeAudio,
            includeVideo = includeVideo
        ).toTypedArray()
    }

    fun notificationPermissionIfNeeded(state: MediaAccessState): String? =
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !state.canPostNotifications
        ) {
            POST_NOTIFICATIONS
        } else {
            null
        }

    private val ALL_RELEVANT_PERMISSIONS = setOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        READ_MEDIA_AUDIO,
        READ_MEDIA_VIDEO,
        READ_MEDIA_VISUAL_USER_SELECTED,
        POST_NOTIFICATIONS
    )
}

object MediaPermissionEvaluator {
    fun evaluate(
        apiLevel: Int,
        grantedPermissions: Set<String>
    ): MediaAccessState {
        return if (apiLevel >= Build.VERSION_CODES.TIRAMISU) {
            MediaAccessState(
                canReadAudio = READ_MEDIA_AUDIO in grantedPermissions,
                canReadVideo = READ_MEDIA_VIDEO in grantedPermissions,
                hasSelectedVideoAccess =
                    apiLevel >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                        READ_MEDIA_VISUAL_USER_SELECTED in grantedPermissions,
                canPostNotifications =
                    POST_NOTIFICATIONS in grantedPermissions
            )
        } else {
            val legacyMedia =
                Manifest.permission.READ_EXTERNAL_STORAGE in grantedPermissions
            MediaAccessState(
                canReadAudio = legacyMedia,
                canReadVideo = legacyMedia,
                hasSelectedVideoAccess = false,
                canPostNotifications = true
            )
        }
    }

    fun missingLibraryPermissions(
        apiLevel: Int,
        state: MediaAccessState,
        includeAudio: Boolean,
        includeVideo: Boolean
    ): List<String> {
        if (apiLevel < Build.VERSION_CODES.TIRAMISU) {
            return if ((includeAudio || includeVideo) && !state.canScanAnything) {
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                emptyList()
            }
        }
        return buildList {
            if (includeAudio && !state.canReadAudio) {
                add(READ_MEDIA_AUDIO)
            }
            if (includeVideo && !state.canReadVideo) {
                add(READ_MEDIA_VIDEO)
                if (apiLevel >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    add(READ_MEDIA_VISUAL_USER_SELECTED)
                }
            }
        }
    }
}
