package com.auraplayer.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    var darkMode by remember { mutableStateOf(true) }
    var gaplessPlayback by remember { mutableStateOf(true) }
    var crossfade by remember { mutableStateOf(false) }
    var crossfadeDuration by remember { mutableStateOf(3f) }
    var volumeNorm by remember { mutableStateOf(false) }
    var wifiOnlyDownload by remember { mutableStateOf(true) }
    var pinProtection by remember { mutableStateOf(false) }
    var dataSaver by remember { mutableStateOf(false) }
    var batterySaver by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        LazyColumn(contentPadding = padding) {

            // --- Appearance ---
            item { SettingsSectionHeader("Appearance") }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.DarkMode, title = "Dark Mode",
                    subtitle = "Use dark theme throughout the app",
                    checked = darkMode, onCheckedChange = { darkMode = it }
                )
            }
            item { HorizontalDivider() }

            // --- Playback ---
            item { SettingsSectionHeader("Playback") }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.Stream, title = "Gapless Playback",
                    subtitle = "Remove silence between tracks",
                    checked = gaplessPlayback, onCheckedChange = { gaplessPlayback = it }
                )
            }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.Tune, title = "Crossfade",
                    subtitle = "Blend tracks smoothly",
                    checked = crossfade, onCheckedChange = { crossfade = it }
                )
            }
            if (crossfade) {
                item {
                    Column(Modifier.padding(horizontal = 56.dp, vertical = 4.dp)) {
                        Text("Crossfade: ${crossfadeDuration.toInt()}s", fontSize = 12.sp)
                        Slider(value = crossfadeDuration, onValueChange = { crossfadeDuration = it }, valueRange = 1f..10f, steps = 8)
                    }
                }
            }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.GraphicEq, title = "Volume Normalization",
                    subtitle = "Normalize loudness across tracks",
                    checked = volumeNorm, onCheckedChange = { volumeNorm = it }
                )
            }
            item { HorizontalDivider() }

            // --- Downloads ---
            item { SettingsSectionHeader("Downloads") }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.Wifi, title = "Wi-Fi Only Downloads",
                    subtitle = "Download only on Wi-Fi networks",
                    checked = wifiOnlyDownload, onCheckedChange = { wifiOnlyDownload = it }
                )
            }
            item { HorizontalDivider() }

            // --- Privacy & Security ---
            item { SettingsSectionHeader("Privacy & Security") }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.Lock, title = "PIN Protection",
                    subtitle = "Require PIN to access the app",
                    checked = pinProtection, onCheckedChange = { pinProtection = it }
                )
            }
            item { HorizontalDivider() }

            // --- Performance ---
            item { SettingsSectionHeader("Performance") }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.DataSaverOff, title = "Data Saver",
                    subtitle = "Reduce data usage for streaming",
                    checked = dataSaver, onCheckedChange = { dataSaver = it }
                )
            }
            item {
                SwitchSettingItem(
                    icon = Icons.Default.BatteryChargingFull, title = "Battery Optimization",
                    subtitle = "Limit background processing",
                    checked = batterySaver, onCheckedChange = { batterySaver = it }
                )
            }
            item { HorizontalDivider() }

            // --- About ---
            item { SettingsSectionHeader("About") }
            item {
                ListItem(
                    headlineContent = { Text("AuraPlayer", fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("Version 1.0.0 — Premium All-in-One Media Player") },
                    leadingContent = { Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Developer", fontWeight = FontWeight.Medium) },
                    supportingContent = { Text("Prakash") },
                    leadingContent = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Contact Email", fontWeight = FontWeight.Medium) },
                    supportingContent = { Text("prakash@kvgce.ac.in") },
                    leadingContent = { Icon(Icons.Default.Email, null, tint = MaterialTheme.colorScheme.primary) }
                )
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
fun SwitchSettingItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, subtitle: String,
    checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle, fontSize = 12.sp) },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    )
}
