package com.campaignhq.app.sync

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File as DriveFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Handles "Sync to Drive". Only the readable export files (CSV / TXT / PDF) produced by
 * ExportManager are ever uploaded — the local Room database file is never touched by this class.
 *
 * SETUP REQUIRED before this works (see README.md):
 *  1. Create an OAuth 2.0 Android client ID in Google Cloud Console for package
 *     com.campaignhq.app, signed with your release/debug SHA-1.
 *  2. Enable the "Google Drive API" on that project.
 *  3. No client secret or google-services.json is needed for this Android-only flow —
 *     consent is handled on-device via Google Sign-In.
 */
class DriveSyncHelper(private val context: Context) {

    companion object {
        private const val APP_FOLDER_NAME = "CampaignHQ Exports"
    }

    fun signInClient(): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_FILE))
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun getSignInIntent(): Intent = signInClient().signInIntent

    fun lastSignedInAccount(): GoogleSignInAccount? = GoogleSignIn.getLastSignedInAccount(context)

    private fun driveService(account: Account): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_FILE)
        ).also { it.selectedAccount = account }

        return Drive.Builder(
            AndroidHttp.newCompatibleTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("CampaignHQ").build()
    }

    /** Finds (or creates) the "CampaignHQ Exports" folder in the user's own Drive. */
    private fun ensureFolder(drive: Drive): String {
        val existing = drive.files().list()
            .setQ("name = '$APP_FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false")
            .setSpaces("drive")
            .execute()

        existing.files.firstOrNull()?.let { return it.id }

        val folderMetadata = DriveFile().apply {
            name = APP_FOLDER_NAME
            mimeType = "application/vnd.google-apps.folder"
        }
        return drive.files().create(folderMetadata).setFields("id").execute().id
    }

    /**
     * Uploads the given local files (already in readable CSV/TXT/PDF form) to Drive.
     * Returns the list of uploaded file names on success.
     */
    suspend fun syncFiles(account: Account, files: List<File>): List<String> = withContext(Dispatchers.IO) {
        val drive = driveService(account)
        val folderId = ensureFolder(drive)
        val uploaded = mutableListOf<String>()

        files.forEach { localFile ->
            val mimeType = when (localFile.extension.lowercase()) {
                "csv" -> "text/csv"
                "txt" -> "text/plain"
                "pdf" -> "application/pdf"
                else -> "application/octet-stream"
            }
            val metadata = DriveFile().apply {
                name = localFile.name
                parents = listOf(folderId)
            }
            val content = com.google.api.client.http.FileContent(mimeType, localFile)
            drive.files().create(metadata, content).setFields("id, name").execute()
            uploaded.add(localFile.name)
        }
        uploaded
    }
}
