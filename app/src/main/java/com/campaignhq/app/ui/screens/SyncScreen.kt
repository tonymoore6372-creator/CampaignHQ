package com.campaignhq.app.ui.screens

import android.accounts.Account
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campaignhq.app.data.CampaignRepository
import com.campaignhq.app.export.ExportManager
import com.campaignhq.app.sync.DriveSyncHelper
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch
import java.io.File

private enum class SyncState { IDLE, EXPORTING, UPLOADING, DONE, ERROR }

@Composable
fun SyncScreen(repository: CampaignRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val driveHelper = remember { DriveSyncHelper(context) }
    val exportManager = remember { ExportManager(context) }

    var account by remember { mutableStateOf(driveHelper.lastSignedInAccount()) }
    var state by remember { mutableStateOf(SyncState.IDLE) }
    var lastFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val campaigners by repository.campaigners.collectAsState(initial = emptyList())
    val exportRows by repository.exportRows.collectAsState(initial = emptyList())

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
        scope.launch {
            lastFiles = exportManager.exportAll(campaigners, exportRows)
            state = SyncState.DONE
        }
    }

    fun runExportAndUpload() {
        val acc = account?.account
        if (acc == null) {
            errorMessage = "Sign in to Google first"
            return
        }
        state = SyncState.EXPORTING
        errorMessage = null
        scope.launch {
            try {
                val files = exportManager.exportAll(campaigners, exportRows)
                lastFiles = files
                state = SyncState.UPLOADING
                driveHelper.syncFiles(acc, files)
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
                        Text("Data Ready to Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${campaigners.size} campaigners  •  ${exportRows.size} supporter records", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Exports to CSV, TXT and PDF — never the raw database.",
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
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(file.name, style = MaterialTheme.typography.bodyMedium)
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
