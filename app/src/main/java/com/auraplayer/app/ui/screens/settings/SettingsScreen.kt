package com.auraplayer.app.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auraplayer.app.BuildConfig
import com.auraplayer.app.data.settings.ThemeMode
import com.auraplayer.app.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings", fontWeight = FontWeight.Bold) })
        }
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            item { SettingsSectionHeader("Appearance") }
            item {
                ListItem(
                    headlineContent = {
                        Text("Theme", fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Column {
                            ThemeMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> "Use device setting"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                }
                                ListItem(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setThemeMode(mode) },
                                    headlineContent = { Text(label) },
                                    leadingContent = {
                                        RadioButton(
                                            selected = settings.themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) }
                                        )
                                    }
                                )
                            }
                        }
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    ListItem(
                        headlineContent = {
                            Text("Dynamic color", fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text("Use colors from your device wallpaper", fontSize = 12.sp)
                        },
                        leadingContent = {
                            Icon(
                                Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.dynamicColor,
                                onCheckedChange = viewModel::setDynamicColor
                            )
                        }
                    )
                }
            }

            item { HorizontalDivider() }
            item { SettingsSectionHeader("Privacy") }
            item {
                ListItem(
                    headlineContent = {
                        Text("Local-first media library", fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text(
                            "This build has no Internet permission. Media metadata, playlists, " +
                                "history, and settings remain on this device.",
                            fontSize = 12.sp
                        )
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item { HorizontalDivider() }
            item { SettingsSectionHeader("About") }
            item {
                ListItem(
                    headlineContent = {
                        Text("AuraPlayer", fontWeight = FontWeight.SemiBold)
                    },
                    supportingContent = {
                        Text(
                            "Version ${BuildConfig.VERSION_NAME} • Local audio and video player"
                        )
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}
