# CampaignHQ

Offline-first Android app for field campaigners. Kotlin + Jetpack Compose + Room.

## What it does

1. **Campaigner registration** — name, phone, district, LLG, ward.
2. **Supporter registration** — name, personal need, ward need, linked to the campaigner who
   collected it.
3. **Speech** — plays a campaign speech audio file bundled in the app (fully offline).
4. **Sync** — exports all data to **CSV, TXT, and PDF** (never the raw database) and uploads
   those files to the campaigner's own Google Drive when a connection is available.

All data entry works with **zero internet connection**. The only moment the app touches the
network is when you tap **"Export & Sync to Drive."**

## Project structure

```
app/src/main/java/com/campaignhq/app/
 ├─ data/            Room entities, DAOs, database, repository
 ├─ export/          ExportManager — generates CSV / TXT / PDF
 ├─ sync/            DriveSyncHelper — Google Sign-In + Drive upload
 └─ ui/
     ├─ theme/       Colors, type, Material3 theme (PNG-flag palette)
     ├─ components/  Shared header/stat UI pieces
     └─ screens/      Home, Campaigner, Supporter, Speech, Sync
```

## Building the APK

### Option A — GitHub Actions (recommended, matches your other projects)
Push this repo to GitHub and run the **"Build APK"** workflow (Actions tab, or it runs
automatically on push to `main`). The signed debug APK is attached to the workflow run as
`CampaignHQ-debug-apk`.

### Option B — Android Studio
Open the project folder in Android Studio. It will generate the Gradle wrapper automatically
on first sync (this project ships without a committed `gradlew`/wrapper jar so it stays
lightweight to transfer — Android Studio or the CI workflow both regenerate it for you).

## Replacing the sample speech audio

`app/src/main/res/raw/sample_speech.wav` is a 5-second placeholder tone, used so the Speech
screen has something to play out of the box. To use a real recording:

1. Record the campaigner's speech outside the app (phone voice recorder, etc.).
2. Convert/rename it to `sample_speech.mp3` or keep it as `.wav`.
3. Replace the file at `app/src/main/res/raw/sample_speech.wav` (or add `sample_speech.mp3`
   and update the `R.raw.sample_speech` reference in `SpeechScreen.kt` if you change the
   extension — Android resolves `R.raw.sample_speech` to whichever file with that base name
   exists).
4. Rebuild the APK.

## Setting up Google Drive sync

The app uses **Google Sign-In** (on-device OAuth) + the **Drive REST API**, scoped to
`drive.file` — meaning it can only see/create the files it uploads itself, never browse the
rest of the Drive. To activate it:

1. In [Google Cloud Console](https://console.cloud.google.com/), create (or reuse) a project.
2. Enable the **Google Drive API** for that project.
3. Under **APIs & Services → Credentials**, create an **OAuth 2.0 Client ID** of type
   **Android**, with:
   - Package name: `com.campaignhq.app`
   - SHA-1 certificate fingerprint of whichever keystore you sign the APK with (debug or
     release — get it with `keytool -list -v -keystore <path-to-keystore>`).
4. Configure the **OAuth consent screen** (External is fine for testing; add your own Google
   account as a test user if the app isn't published/verified).
5. No `google-services.json` or client secret is required for this flow — the Android OAuth
   client ID tied to your SHA-1 is enough; Google Sign-In reads it automatically by package
   name + fingerprint match.

On first "Sync to Drive," the campaigner signs in with their own Google account and a folder
named **"CampaignHQ Exports"** is created in *their own Drive*, holding the generated CSV,
TXT and PDF files.

## Data model

| Table | Fields |
|---|---|
| `campaigners` | campaignerId (PK), firstName, lastName, phone, district, llg, ward |
| `supporters` | infoId (PK), campaignerId (FK), firstName, lastName, personalNeed, wardNeed |

## Not yet implemented / ideas for next steps

- Edit/delete for campaigner and supporter records (currently add-only, by design for a first
  build — tell me if you want editing).
- PIN lock / app password, matching the pattern used in your other apps.
- A "last synced" timestamp so campaigners can see sync history.
- Multiple-campaigner device support beyond the dropdown (e.g. a "my profile" quick-switch).
