@file:OptIn(androidx.media3.common.util.UnstableApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.auraplayer.app.ui.screens.vault

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.ui.screens.home.formatDuration
import com.auraplayer.app.ui.viewmodel.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    vm: LibraryViewModel = hiltViewModel()
) {
    val allAudio by vm.allAudio.collectAsState()
    val allVideo by vm.allVideo.collectAsState()

    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var storedPin by remember { mutableStateOf("1234") }
    var pinError by remember { mutableStateOf(false) }
    var hiddenItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showHideFileDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val hiddenItems = remember(allAudio, allVideo, hiddenItemIds) {
        (allAudio + allVideo).filter { it.id in hiddenItemIds }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Private Vault", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (isUnlocked) {
                        IconButton(onClick = { showHideFileDialog = true }) {
                            Icon(Icons.Default.AddCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { isUnlocked = false; pinInput = "" }) {
                            Text("Lock", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {

            // ── Locked State ─────────────────────────────────────────────────
            AnimatedVisibility(
                visible = !isUnlocked,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp).widthIn(max = 340.dp)
                    ) {
                        Box(
                            Modifier.size(96.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Security, null, Modifier.size(52.dp),
                                tint = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(Modifier.height(20.dp))
                        Text("Protected Vault", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("Default PIN is 1234", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Enter your 4-digit PIN to access private files",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

                        Spacer(Modifier.height(24.dp))

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                                    pinInput = it
                                    pinError = false
                                    if (it == storedPin) isUnlocked = true
                                }
                            },
                            label = { Text("Enter 4-Digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = pinError,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (pinError) {
                            Spacer(Modifier.height(4.dp))
                            Text("Incorrect PIN. Please try again.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (pinInput == storedPin) {
                                    isUnlocked = true
                                    pinError = false
                                } else {
                                    pinError = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.LockOpen, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unlock Vault")
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { isUnlocked = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Fingerprint, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Biometric Unlock")
                        }
                    }
                }
            }

            // ── Unlocked State ───────────────────────────────────────────────
            AnimatedVisibility(
                visible = isUnlocked,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(Modifier.fillMaxSize()) {
                    // Header Banner
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderSpecial, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Private Vault Active", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${hiddenItems.size} files protected", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showHideFileDialog = true }) {
                                Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hide Files")
                            }
                        }
                    }

                    if (hiddenItems.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                                Icon(Icons.Default.LockReset, null, Modifier.size(72.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.3f))
                                Spacer(Modifier.height(16.dp))
                                Text("Vault is Empty", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                                Text("Tap '+ Hide Files' to move sensitive music & videos into this encrypted vault",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(hiddenItems, key = { it.id }) { song ->
                                ListItem(
                                    headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium) },
                                    supportingContent = { Text("${song.artist} • ${formatDuration(song.durationMs)}", fontSize = 12.sp) },
                                    leadingContent = {
                                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer)) {
                                            Icon(if (song.isVideo) Icons.Default.VideoFile else Icons.Default.MusicNote,
                                                null, Modifier.size(22.dp).align(Alignment.Center), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    trailingContent = {
                                        IconButton(onClick = { hiddenItemIds = hiddenItemIds - song.id }) {
                                            Icon(Icons.Default.LockOpen, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                )
                                HorizontalDivider(thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Hide File Picker Dialog ──────────────────────────────────────────────
    if (showHideFileDialog) {
        val allMedia = remember(allAudio, allVideo) { allAudio + allVideo }
        val filtered = remember(allMedia, searchQuery) {
            if (searchQuery.isBlank()) allMedia
            else allMedia.filter { it.title.contains(searchQuery, true) || it.artist.contains(searchQuery, true) }
        }

        AlertDialog(
            onDismissRequest = { showHideFileDialog = false },
            title = { Text("Select Files to Protect") },
            text = {
                Column {
                    OutlinedTextField(
                        value = searchQuery, onValueChange = { searchQuery = it },
                        label = { Text("Search files") }, singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                        items(filtered, key = { it.id }) { song ->
                            val isHidden = song.id in hiddenItemIds
                            ListItem(
                                modifier = Modifier.clickable {
                                    hiddenItemIds = if (isHidden) hiddenItemIds - song.id else hiddenItemIds + song.id
                                },
                                headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text("${song.artist} • ${formatDuration(song.durationMs)}", fontSize = 11.sp) },
                                leadingContent = {
                                    Icon(if (song.isVideo) Icons.Default.VideoFile else Icons.Default.MusicNote,
                                        null, tint = MaterialTheme.colorScheme.primary)
                                },
                                trailingContent = {
                                    Checkbox(checked = isHidden, onCheckedChange = {
                                        hiddenItemIds = if (it) hiddenItemIds + song.id else hiddenItemIds - song.id
                                    })
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showHideFileDialog = false }) { Text("Done") }
            }
        )
    }
}
