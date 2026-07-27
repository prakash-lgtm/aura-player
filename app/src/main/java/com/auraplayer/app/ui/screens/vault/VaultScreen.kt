package com.auraplayer.app.ui.screens.vault

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.vault.VaultItem
import com.auraplayer.app.ui.screens.home.formatDuration
import com.auraplayer.app.ui.viewmodel.VaultViewModel
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    onPlayAudio: (MediaItemEntity) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val pendingAuthenticationAction = remember {
        AtomicReference<(() -> Unit)?>(null)
    }
    var deleteCandidate by remember { mutableStateOf<VaultItem?>(null) }
    var exportCandidate by remember { mutableStateOf<VaultItem?>(null) }

    val biometricPrompt = remember(activity) {
        activity?.let { owner ->
            BiometricPrompt(
                owner,
                ContextCompat.getMainExecutor(owner),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        pendingAuthenticationAction.getAndSet(null)?.invoke()
                    }

                    override fun onAuthenticationError(
                        errorCode: Int,
                        errString: CharSequence
                    ) {
                        pendingAuthenticationAction.set(null)
                        if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                        ) {
                            viewModel.reportMessage(
                                "Device authentication failed or was canceled."
                            )
                        }
                    }
                }
            )
        }
    }

    fun authenticate(action: () -> Unit) {
        if (activity == null || biometricPrompt == null) {
            viewModel.reportMessage("Device authentication is unavailable.")
            return
        }
        viewModel.prepareKey {
            pendingAuthenticationAction.set(action)
            biometricPrompt.authenticate(vaultPromptInfo())
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.import(uris)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val item = exportCandidate
        exportCandidate = null
        if (result.resultCode == Activity.RESULT_OK && item != null) {
            result.data?.data?.let { viewModel.export(item, it) }
        }
    }

    DisposableEffect(activity, lifecycleOwner) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.lock()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            viewModel.lock()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Private vault", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (state.isUnlocked) {
                        IconButton(
                            onClick = {
                                authenticate {
                                    importLauncher.launch(arrayOf("*/*"))
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, "Import encrypted copy")
                        }
                        TextButton(onClick = viewModel::lock) { Text("Lock") }
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (!state.isUnlocked) {
                LockedVault(
                    deviceProtectionAvailable = viewModel.isDeviceProtectionAvailable,
                    onUnlock = { authenticate(viewModel::unlockAfterAuthentication) },
                    onOpenSecuritySettings = {
                        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                    }
                )
            } else {
                UnlockedVault(
                    items = state.items,
                    isBusy = state.isBusy,
                    onPlay = { item ->
                        authenticate {
                            val media = item.asMediaItem()
                            if (media.isVideo) onPlayVideo(media) else onPlayAudio(media)
                        }
                    },
                    onExport = { item ->
                        authenticate {
                            exportCandidate = item
                            exportLauncher.launch(
                                Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = item.mimeType
                                    putExtra(Intent.EXTRA_TITLE, item.title)
                                }
                            )
                        }
                    },
                    onDelete = { deleteCandidate = it },
                    onImport = {
                        authenticate {
                            importLauncher.launch(arrayOf("*/*"))
                        }
                    }
                )
            }

            state.message?.let { message ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(message, Modifier.weight(1f), fontSize = 12.sp)
                        TextButton(onClick = viewModel::dismissMessage) { Text("Dismiss") }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete encrypted copy?") },
            text = {
                Text(
                    "This permanently deletes AuraPlayer's encrypted vault copy of " +
                        "${item.title}. It does not delete an original file outside the vault."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        authenticate { viewModel.delete(item) }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LockedVault(
    deviceProtectionAvailable: Boolean,
    onUnlock: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp)
                )
            }
            Spacer(Modifier.size(16.dp))
            Text("Encrypted private vault", fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(
                "Protected by an Android Keystore key and your device credential or strong biometric. " +
                    "There is no default PIN and AuraPlayer cannot recover the key if device security is reset.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            Spacer(Modifier.size(20.dp))
            if (deviceProtectionAvailable) {
                Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Authenticate and unlock")
                }
            } else {
                OutlinedButton(
                    onClick = onOpenSecuritySettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Configure device screen lock")
                }
            }
        }
    }
}

@Composable
private fun UnlockedVault(
    items: List<VaultItem>,
    isBusy: Boolean,
    onPlay: (VaultItem) -> Unit,
    onExport: (VaultItem) -> Unit,
    onDelete: (VaultItem) -> Unit,
    onImport: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FolderSpecial, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${items.size} encrypted item(s)", fontWeight = FontWeight.Bold)
                    Text(
                        "Imports create a verified encrypted copy; originals stay unchanged.",
                        fontSize = 11.sp
                    )
                }
                if (isBusy) CircularProgressIndicator(Modifier.size(24.dp))
            }
        }
        if (items.isEmpty() && !isBusy) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("The vault is empty", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.size(8.dp))
                    Button(onClick = onImport) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Import media")
                    }
                }
            }
        } else {
            LazyColumn {
                items(items, key = VaultItem::id) { item ->
                    ListItem(
                        modifier = Modifier.clickable { onPlay(item) },
                        headlineContent = {
                            Text(
                                item.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = {
                            Text(
                                "${formatDuration(item.durationMs)} • ${formatFileSize(item.sizeBytes)}",
                                fontSize = 11.sp
                            )
                        },
                        leadingContent = {
                            Icon(
                                if (item.isVideo) Icons.Default.VideoFile else Icons.Default.MusicNote,
                                contentDescription = null
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { onPlay(item) }) {
                                    Icon(Icons.Default.PlayArrow, "Play")
                                }
                                IconButton(onClick = { onExport(item) }) {
                                    Icon(Icons.Default.FileDownload, "Export plaintext copy")
                                }
                                IconButton(onClick = { onDelete(item) }) {
                                    Icon(Icons.Default.Delete, "Delete encrypted copy")
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun vaultPromptInfo(): BiometricPrompt.PromptInfo {
    val builder = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock AuraPlayer vault")
        .setSubtitle("Confirm your device credential or strong biometric")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        @Suppress("DEPRECATION")
        builder.setDeviceCredentialAllowed(true)
    }
    return builder.build()
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> "%.1f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
