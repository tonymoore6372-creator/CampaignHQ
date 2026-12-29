package com.campaignhq.app.ui.screens

import android.accounts.Account
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.campaignhq.app.data.CampaignRepository
import com.campaignhq.app.export.ExportManager
import com.campaignhq.app.sync.DriveSyncHelper
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch
import java.io.File

private fun mimeTypeFor(file: File): String = when (file.extension.lowercase()) {
    "csv" -> "text/csv"
    "txt" -> "text/plain"
    "pdf" -> "application/pdf"
    else -> "*/*"
}

private fun openExportedFile(context: android.content.Context, file: File, onError: (String) -> Unit) {
    try {
        val uri = FileProvider.getUriForFile(context, "com.campaignhq.app.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeTypeFor(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
    } catch (e: ActivityNotFoundException) {
        onError("No app on this phone can open ${file.extension.uppercase()} files yet. Install a CSV/PDF viewer, or find the file at Android/data/com.campaignhq.app/files/exports.")
    } catch (e: Exception) {
        onError("Couldn't open ${file.name}: ${e.message ?: "unknown error"}")
    }
}

private enum class SyncState { IDLE, EXPORTING, UPLOADING, DONE, ERROR }

@Composable
fun SyncScreen(repository: CampaignRepository, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val driveHelper = remember { DriveSyncHelper(context) }
    val exportManager = remember { ExportManager(context) }

    var account by remember { mutableStateOf(driveHelper.lastSignedInAccount()) }
    var state by remember { mutableStateOf(SyncState.IDLE) }
    var lastFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val campaigners by repository.campaigners.collectAsState(initial = emptyList())
    val pendingRows by repository.pendingExportRows.collectAsState(initial = emptyList())
    val allRows by repository.allExportRows.collectAsState(initial = emptyList())
    val syncedCount by repository.syncedSupporters.collectAsState(initial = emptyList())

    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            account = task.getResult(ApiException::class.java)
            errorMessage = null
        } catch (e: ApiException) {
            errorMessage = if (e.statusCode == 10) {
                "Google sign-in isn't set up yet for this app — see the README's " +
                    "\"Setting up Google Drive sync\" section (OAuth client ID + SHA-1)."
            } else {
                "Sign-in failed (code ${e.statusCode}). Check your connection and try again."
            }
        }
    }

    fun runExportOnly() {
        state = SyncState.EXPORTING
        errorMessage = null
        infoMessage = null
        scope.launch {
            lastFiles = exportManager.exportAll(campaigners, allRows)
            state = SyncState.DONE
        }
    }

    fun runExportAndUpload() {
        val acc = account?.account
        if (acc == null) {
            errorMessage = "Sign in to Google first"
            return
        }
        if (pendingRows.isEmpty()) {
            infoMessage = "Nothing new to sync — every supporter record is already on Drive."
            return
        }
        state = SyncState.EXPORTING
        errorMessage = null
        infoMessage = null
        scope.launch {
            try {
                val files = exportManager.exportAll(campaigners, pendingRows)
                lastFiles = files
                state = SyncState.UPLOADING
                driveHelper.syncFiles(acc, files)
                repository.markSupportersSynced(pendingRows.map { it.infoId })
                state = SyncState.DONE
            } catch (e: Exception) {
                errorMessage = e.message ?: "Sync failed — check your connection and try again"
                state = SyncState.ERROR
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        com.campaignhq.app.ui.components.CampaignHeader(
            title = "Sync to Drive",
            subtitle = "Export readable files, upload when online"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Google Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (account != null) {
                            Text("Signed in as ${account?.email}", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text(
                                "Not signed in — you can still export files locally without signing in.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { signInLauncher.launch(driveHelper.getSignInIntent()) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (account != null) "Switch Google Account" else "Sign in with Google")
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Pending Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${campaigners.size} campaigners  •  ${pendingRows.size} new supporter records", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Exports to CSV, TXT and PDF — never the raw database. Already-synced records won't be uploaded again.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { runExportAndUpload() },
                    enabled = state != SyncState.EXPORTING && state != SyncState.UPLOADING,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (state == SyncState.EXPORTING || state == SyncState.UPLOADING) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(if (state == SyncState.EXPORTING) "Exporting…" else "Uploading…")
                    } else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export & Sync to Drive")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { runExportOnly() },
                    enabled = state != SyncState.EXPORTING && state != SyncState.UPLOADING,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Files Only (no internet needed)")
                }
            }

            item {
                OutlinedButton(
                    onClick = { onNavigate("synced-data") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Synced Data (${syncedCount.size})")
                }
            }

            infoMessage?.let { msg ->
                item {
                    Text(msg, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                }
            }

            errorMessage?.let { msg ->
                item {
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (lastFiles.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Generated Files", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(lastFiles) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openExportedFile(context, file) { msg -> errorMessage = msg }
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(file.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.OpenInNew, contentDescription = "Open", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
                item {
                    Text(
                        "Saved under Android/data/com.campaignhq.app/files/exports on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
