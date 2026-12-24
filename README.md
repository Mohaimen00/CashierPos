# Cashier Barcode POS

An offline-first Android barcode management and point-of-sale companion built with **Kotlin**, **Jetpack Compose**, **Room**, **ML Kit Barcode Scanning**, and **Google Nearby Connections**.

> **Offline-First POS Data:** All product data, analytics, and multi-device syncing stay strictly local and offline over peer-to-peer Bluetooth / Wi-Fi Direct. The `INTERNET` and `REQUEST_INSTALL_PACKAGES` permissions are used **solely** for optional GitHub Release update checks and in-app APK updates from `Mohaimen00/CashierPos` (with an in-app **Auto-Check Updates** toggle if you prefer manual-only updates).

---

## Download Latest Release

👉 **[Download Latest APK from GitHub Releases](https://github.com/Mohaimen00/CashierPos/releases/latest)**

1. Open the link above and download the attached `.apk` file.
2. Tap it on your Android device (**Android 7.0+** with Google Play Services).
3. Allow **"Install unknown apps"** when prompted if it is your first time installing outside the Play Store.

---

## Key Features

- **Offline Barcode Catalog:** Create, edit, categorize, back up, and organize products with barcodes, prices, notes, and photos.
- **Fuzzy Arabic & English Search:** Supports Eastern/Western numeral normalization and custom keyword synonym groups.
- **Camera Barcode Scanning & Rendering:** High-contrast barcode/QR rendering and multi-frame stabilized scanning.
- **Visual Image Similarity Search:** On-device product lookup by photo.
- **Scan Analytics:** Daily/weekly scan charts and top-scanned items, synced across connected registers.
- **Isolated Offline P2P Mesh (`Nearby Connections`):**
  - **Solo Mode:** Opens immediately on first launch with zero sign-in or activation lock.
  - **Peer Room (No Admin):** Generates a strong 12-character room code and QR (`XXXX-XXXX-XXXX`). Devices sharing the room code discover each other on a derived `SERVICE_ID` with equal permissions.
  - **Managed Store (With Multi-Admin):** Generates an **ECDSA P-256** Admin keypair protected by a **local Admin PIN** (PBKDF2-HMAC-SHA256).
    - **Cashier Join QR & Code:** PIN-gated QR (works even offline/printed) plus a 12-character fallback code.
    - **Clone Admin QR / Backup:** Equal multi-admin (Model A) for backup devices or co-owners, gated by each device's local Admin PIN.
    - **Signed Remote Item Maintenance:** Delete or overwrite catalog items across connected cashiers with cryptographic signature verification, Last-Write-Wins conflict safety, and hub relaying across multiple admins.
    - **Store Registers & Ban/Unban:** First-time join notifications, online/offline tracking, ban/unban enforcement, and Admin-to-Admin signed ban sync.
    - **2-Tap Rotate Store Code:** 3-second countdown safety timer before rotating the discovery code and pushing updates to active registers.
  - **Safe Room Switching:** Leaving or switching rooms never deletes your local catalog, categories, keywords, or analytics.

---

## Permissions Rationale

| Permission | Purpose |
| :--- | :--- |
| `CAMERA` | Scan product barcodes, QR room/store codes, and perform visual image search. |
| `INTERNET` | Optional GitHub Release update checks and APK downloads from `Mohaimen00/CashierPos` only. |
| `REQUEST_INSTALL_PACKAGES` | Lets Android open the system installer prompt when you tap **Download & Update**. |
| `BLUETOOTH_*` / `NEARBY_WIFI_DEVICES` | Offline peer-to-peer discovery and syncing via Google Nearby Connections (`neverForLocation`). |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | Local Wi-Fi Direct / hotspot upgrades for fast catalog sync transfers. |
| `ACCESS_FINE_LOCATION` (API ≤ 30 only) | Required by Android 11 and lower for Bluetooth LE scanning. |
| `POST_NOTIFICATIONS` | Background alerts for incoming beams and first-time register joins. |
| `VIBRATE` | Haptic scan and UI feedback. |

Sensitive room/store keys and local Admin PIN hashes are stored in `mesh_room_security_prefs`, which is explicitly excluded from Android Auto Backup and device transfer.

---

## Building from Source (For Developers)

> Regular users don't need this section—just use the **[Download Latest Release](https://github.com/Mohaimen00/CashierPos/releases/latest)** link above. This is only for developers who want to compile or modify the app themselves.

### Requirements
- Android Studio (with JDK 11+ / Gradle 9.3+)
- Android SDK 36 (`minSdk = 24`, `targetSdk = 36`)
- Physical Android device(s) recommended for Nearby Connections P2P testing

### Build & Test Commands
```bash
# Run unit & Robolectric tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```

> **Note:** Because this project uses `play-services-nearby` and `mlkit-barcode-scanning`, install APKs on Android devices with Google Play Services.

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
