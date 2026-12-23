# MyVault

A free Android vault for private photos, documents and notes. It works offline: the app does not request the internet permission.

**[Download MyVault.apk](https://github.com/Gowtham-gangster/MyVault/releases/latest/download/MyVault.apk)** (Android 8.0 or newer)

> **Early release.** This build has had little testing on real phones, and restoring from a backup has not been verified. Keep a separate copy of anything you cannot afford to lose.

## Why I built MyVault

I got the idea from watching my father. He tried many vault apps, but he didn't trust them, and he found them difficult to use. I built MyVault to be simple to understand and to work entirely offline.

MyVault stores photos, videos, PDFs, Word documents, text notes and other files. Stored files and note text are encrypted with AES-256-GCM.

It has not yet been fully tested by real users. I would value your feedback, suggested changes and ideas for improving its security.

## Features

- Store documents and photos, including pictures taken with the camera
- Private notes
- Categories and favorites
- Unlock with a 4-digit PIN or your fingerprint
- Auto-lock timeout
- Screenshots of the app are blocked
- Export a passphrase-protected backup file, and restore from it
- Light and dark themes

## Privacy and security

- **No internet permission, no account, no ads.** You can confirm the permissions in Android's app settings.
- Permissions requested: camera (to take pictures into the vault) and biometrics (fingerprint unlock).
- Stored files, thumbnails and note text are encrypted with AES-256-GCM, using a key held in the Android Keystore.
- Repeated wrong PIN entries cause a temporary lockout.

### Limitations

- A 4-digit PIN protects against casual snooping, not against someone with advanced tools and your phone in hand.
- File details such as titles and dates are kept in the app's private database without extra encryption.
- Files you open may be held temporarily in the app's private cache.
- The app has not had an independent security audit.

## Install

1. Download `MyVault.apk` from the link above on your phone.
2. Open it. If Android asks, allow your browser or file manager to install unknown apps.
3. Set your PIN.

## Before you uninstall or update

**Uninstalling MyVault, or clearing its data, permanently deletes everything stored in it.** Export your files or a backup first. There is no way to recover a forgotten PIN or backup passphrase through the developer.

## Verify your download

SHA-256 of `MyVault.apk` (v1.0.0):

```
eee01aa0b31c706db6df5229437a8a970110b9931dab81c707ee2f9e5468aca6
```

## Feedback

Please report bugs or anything that feels unsafe in [Issues](https://github.com/Gowtham-gangster/MyVault/issues). Do not attach private files or screenshots containing personal information.

The source code is not published in this repository.
