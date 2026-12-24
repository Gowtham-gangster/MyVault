# MyVault

A free, open-source Android vault for private photos, documents, and notes. MyVault works completely offline — it does **not** request the `INTERNET` permission, requires no account, and contains no ads or trackers.

**[Download MyVault.apk](https://github.com/Gowtham-gangster/MyVault/releases/latest/download/MyVault.apk)** (Android 8.0 / API 26 or newer)

> **Early release:** This build has had limited testing on real devices, and backup restoration has not been fully verified yet. Always keep a separate copy of files you cannot afford to lose.

---

## Why I Built MyVault

I got the idea from watching my father. He tried many vault apps, but he didn't trust them and found them difficult to use. I built MyVault to be straightforward, easy to navigate, and strictly offline.

It has not yet been widely tested by real users. Feedback, bug reports, and security suggestions are welcome.

---

## Features

- **Encrypted file storage** — Import photos, videos, PDFs, Office documents, audio, archives, text files, and other files, or capture pictures directly with the camera.
- **Supported formats** — `PDF`, `JPG`, `JPEG`, `PNG`, `WEBP` (plus `HEIC`/`HEIF`/`GIF`/`BMP`), `DOC`, `DOCX`, `PPT`, `PPTX`, `XLS`, `XLSX`, `TXT`, `MP3`, `MP4`, `ZIP`, and generic files.
- **Private notes** — Create and edit notes with titles and contents encrypted individually before storage.
- **Organization** — Built-in categories (`Identity`, `Education`, `Banking & Finance`, `Vehicle`, `Personal`, `Other`), favorites, and sorting.
- **App lock** — 4-digit PIN and optional biometric unlock (fingerprint / device biometric).
- **Auto-lock** — Lock immediately when leaving the app, or after 1 min, 5 min, 15 min, or never.
- **Screen capture protection** — `FLAG_SECURE` blocks screenshots and hides app content from the Recents switcher.
- **Encrypted backups** — Export and import portable, passphrase-protected vault backup files.
- **Themes** — System, Light, and Dark modes.

---

## Privacy & Security

### Minimal Permissions
MyVault declares only two permissions in `AndroidManifest.xml`:
- `android.permission.CAMERA` *(optional hardware feature)* — To take photos directly into the vault.
- `android.permission.USE_BIOMETRIC` — For optional fingerprint/biometric unlock.

There is **no `INTERNET` permission**. Android cloud backup and device-to-device transfer are explicitly disabled (`allowBackup="false"`, `fullBackupContent="false"`, and `data_extraction_rules.xml` excludes all domains).

### Cryptographic Design
- **Master key** — A 256-bit AES-GCM key (`MyVault_Master_AES256`) generated and held in the Android Keystore with randomized encryption enforced.
- **Files & thumbnails** — Encrypted on disk with **AES-256-GCM** using 64 KB buffered streams (`[12-byte IV][Ciphertext + 128-bit GCM Tag]`).
- **Private notes** — Both note titles and note bodies are encrypted at the field level before being written to Room/SQLite (`ENC:` + Base64-encoded `[12-byte IV][Ciphertext + 16-byte GCM Tag]`).
- **PIN storage & lockout** — The 4-digit PIN is hashed with **PBKDF2-HMAC-SHA256** (12,000 iterations, 16-byte random salt, 256-bit key) and verified in constant time (`MessageDigest.isEqual`). Failed attempts trigger progressive lockouts:
  - 5 attempts: 30 seconds
  - 6–9 attempts: 60 seconds
  - 10+ attempts: 5 minutes
- **Portable backups** — Encrypted with passphrase-based **AES-256-GCM** using a versioned header (`MVBK`, version `2`), 16-byte random salt, 12-byte random IV, and **PBKDF2-HMAC-SHA256** (600,000 iterations). Version `1` backups (20,000 iterations) remain readable for backward compatibility.

### Known Limitations
- A 4-digit PIN protects against casual snooping, not against an attacker with advanced forensic tools and physical access to the device.
- Document metadata (names, file sizes, dates, document notes) is stored in the app's private Room/SQLite database without separate field-level encryption (unlike the `notes` table, where titles and content are encrypted).
- Files opened for viewing may be temporarily written to the app's private cache.
- This project has **not** undergone an independent security audit.

---

## Install

1. Download `MyVault.apk` from the [latest release](https://github.com/Gowtham-gangster/MyVault/releases/latest/download/MyVault.apk) on your Android phone.
2. Open the APK. If prompted, allow your browser or file manager to install unknown apps.
3. Launch MyVault and set your 4-digit PIN.

### Verify Your Download
SHA-256 checksum for `MyVault.apk` (`v1.0.0`):

```text
eee01aa0b31c706db6df5229437a8a970110b9931dab81c707ee2f9e5468aca6
```

### Before You Uninstall or Clear Data
> **Uninstalling MyVault or clearing its app data permanently deletes everything stored inside it.** Export your files or create an encrypted backup first. There is no developer-assisted recovery for a forgotten PIN or backup passphrase.

---

## Building from Source

### Prerequisites
- **Android Studio** (or command-line SDK tools) with Android SDK 34
- **JDK 21**
- **Gradle Wrapper** (included; Gradle 8.9)

### Build & Test Commands
Clone the repository and run:

```bash
git clone https://github.com/Gowtham-gangster/MyVault.git
cd MyVault

# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK
./gradlew assembleRelease
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

> **Signing note:** The `release` build type in `app/build.gradle.kts` currently uses the default `debug` signing config. Configure your own release keystore before distributing custom builds.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.0.20 (JVM 21) |
| UI | Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose 2.8.0 |
| Architecture | MVVM with `ViewModel`, `StateFlow`, Repository pattern |
| Storage | Room 2.6.1 (SQLite) + encrypted internal file storage |
| Security | Android Keystore (`AES/GCM/NoPadding`), PBKDF2-HMAC-SHA256, AndroidX Biometric `1.2.0-alpha05` |
| Build | Android Gradle Plugin 8.5.2, Gradle 8.9, KSP `2.0.20-1.0.25`, R8 full mode |
| Tests | JUnit 4, Kotlinx Coroutines Test, Room Testing |

---

## Project Structure

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── java/com/myvault/personal/
│   │   ├── MyVaultApp.kt
│   │   ├── data/
│   │   │   ├── local/            # Room database, DAOs, entities
│   │   │   ├── repository/       # Repository implementations
│   │   │   └── storage/          # Encrypted vault file storage
│   │   ├── domain/
│   │   │   ├── model/            # Category, Document, DocumentType, Note, SortOrder
│   │   │   └── repository/       # Repository interfaces
│   │   ├── security/
│   │   │   ├── biometric/        # BiometricAuthManager
│   │   │   ├── encryption/       # KeystoreHelper, VaultCrypto, NoteCryptoHelper, BackupCrypto
│   │   │   └── vault/            # SecurityPreferences, SessionManager
│   │   ├── ui/
│   │   │   ├── MainActivity.kt
│   │   │   ├── components/       # Reusable Compose components
│   │   │   ├── navigation/       # Screen routes and VaultNavHost
│   │   │   ├── screens/          # Splash, Auth, Home, Categories, Photos, Documents, Notes, Settings
│   │   │   └── theme/            # Material 3 colors, typography, light/dark theme
│   │   └── utils/                # FileUtils, ImageUtils, PdfRendererHelper
│   └── res/                      # Icons, themes, FileProvider & backup exclusion rules
└── test/java/com/myvault/personal/
    ├── data/DocumentDomainTest.kt
    ├── security/BackupCryptoTest.kt
    ├── security/NoteCryptoHelperTest.kt
    ├── security/VaultCryptoTest.kt
    └── ui/HomeFolderSectionTest.kt
```

---

## Feedback & Issues

Report bugs or security concerns in [GitHub Issues](https://github.com/Gowtham-gangster/MyVault/issues). Please do **not** attach private files or screenshots containing personal information.
