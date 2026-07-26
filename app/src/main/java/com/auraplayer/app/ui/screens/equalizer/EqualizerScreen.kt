package com.auraplayer.app.ui.screens.equalizer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    equalizerEnabled: Boolean = true,
    bandLevels: IntArray = intArrayOf(0, 0, 0, 0, 0),
    onToggleEqualizer: (Boolean) -> Unit = {},
    onSetBandLevel: (Short, Short) -> Unit = { _, _ -> },
    onSetBassBoost: (Short) -> Unit = {},
    onBackClick: () -> Unit
) {
    var isEqOn by remember { mutableStateOf(equalizerEnabled) }
    var bassBoostVal by remember { mutableFloatStateOf(600f) }
    var virtualizerVal by remember { mutableFloatStateOf(400f) }
    val bands = remember { mutableStateListOf(0f, 300f, -200f, 400f, 100f) }
    val bandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equalizer & Sound Effects") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Switch(
                        checked = isEqOn,
                        onCheckedChange = {
                            isEqOn = it
                            onToggleEqualizer(it)
                        }
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Presets Dropdown / Chips
            Text("Presets", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = true, onClick = {}, label = { Text("Custom") })
                FilterChip(
                    selected = false,
                    onClick = {
                        for (i in 0..4) {
                            bands[i] = 0f
                            onSetBandLevel(i.toShort(), 0)
                        }
                    },
                    label = { Text("Flat") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        bands[0] = 600f
                        bands[1] = 400f
                        onSetBandLevel(0, 600)
                        onSetBandLevel(1, 400)
                        onSetBassBoost(800)
                    },
                    label = { Text("Bass Boost") }
                )
                FilterChip(selected = false, onClick = {}, label = { Text("Rock") })
                FilterChip(selected = false, onClick = {}, label = { Text("Jazz") })
            }

            // 5-Band Equalizer Sliders
            Text("Equalizer Bands", style = MaterialTheme.typography.titleMedium)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bands.forEachIndexed { index, value ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${(value / 100).toInt()} dB", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = value,
                                onValueChange = { newVal ->
                                    bands[index] = newVal
                                    onSetBandLevel(index.toShort(), newVal.toInt().toShort())
                                },
                                valueRange = -1500f..1500f,
                                enabled = isEqOn,
                                modifier = Modifier.height(180.dp)
                            )
                            Text(bandLabels[index], style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Bass Boost & Virtualizer
            Text("Enhancements", style = MaterialTheme.typography.titleMedium)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Bass Boost", style = MaterialTheme.typography.bodyMedium)
                            Text("${(bassBoostVal / 10).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        }
                        Slider(
                            value = bassBoostVal,
                            onValueChange = { newVal ->
                                bassBoostVal = newVal
                                onSetBassBoost(newVal.toInt().toShort())
                            },
                            valueRange = 0f..1000f,
                            enabled = isEqOn
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("3D Virtualizer", style = MaterialTheme.typography.bodyMedium)
                            Text("${(virtualizerVal / 10).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        }
                        Slider(
                            value = virtualizerVal,
                            onValueChange = { virtualizerVal = it },
                            valueRange = 0f..1000f,
                            enabled = isEqOn
                        )
                    }
                }
            }
        }
    }
}
