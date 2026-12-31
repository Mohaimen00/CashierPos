<div align="center">

<img src="docs/assets/hero-banner.svg" alt="Cashier POS — Offline-First Barcode Catalog &amp; P2P Mesh" width="100%" />

<p>
  <a href="https://github.com/Mohaimen00/CashierPos/releases/latest">
    <img src="https://img.shields.io/github/v/release/Mohaimen00/CashierPos?style=for-the-badge&amp;label=Release&amp;labelColor=1A1A20&amp;color=2454A6" alt="Latest Release" />
  </a>
  <a href="https://github.com/Mohaimen00/CashierPos/releases">
    <img src="https://img.shields.io/github/downloads/Mohaimen00/CashierPos/total?style=for-the-badge&amp;label=Downloads&amp;labelColor=1A1A20&amp;color=16687A" alt="Total Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-23694B?style=for-the-badge&amp;labelColor=1A1A20&amp;logo=android&amp;logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Data-100%25%20Offline-5B4199?style=for-the-badge&amp;labelColor=1A1A20" alt="100% Offline Data" />
  <img src="https://img.shields.io/badge/Languages-EN%20%7C%20AR-993E28?style=for-the-badge&amp;labelColor=1A1A20" alt="Languages EN and AR" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/Mohaimen00/CashierPos?style=for-the-badge&amp;labelColor=1A1A20&amp;color=925E12" alt="GPL-3.0 License" />
  </a>
</p>

<p>
  <a href="https://github.com/Mohaimen00/CashierPos/releases/latest">
    <img src="https://img.shields.io/badge/Download_Latest_APK-GitHub_Releases-963458?style=for-the-badge&amp;labelColor=23232B&amp;logo=github&amp;logoColor=white" alt="Download Latest APK" />
  </a>
</p>

<sub>Requires <b>Android 7.0+</b> with Google Play Services · Allow <i>"Install unknown apps"</i> on your first install.</sub>

</div>

---

## What Is Cashier POS?

**Cashier POS** turns everyday Android phones into fast, offline-first barcode lookup and multi-register assistants for shops and cashiers—with a full **English &amp; Arabic (`EN | عربي`)** interface. Keep your entire product catalog—barcodes, prices, notes, categories, and photos—right on the device, find any item in Arabic, English, or by photo, and beam products between nearby registers with **no internet, no Wi-Fi router, and no cloud accounts**.

<p align="center">
  <img src="docs/assets/workflow-overview.svg" alt="How Cashier POS Works — Find, Display &amp; Lock, Beam &amp; Sync Offline, Track Shift Stats" width="100%" />
</p>

---

## What Makes It Fast & Useful

- **Fast scanning and display:** Stabilized live camera scanning, barcode decoding from saved photos, a square QR scanner for pairing, and high-contrast rendering. Hold a barcode card to boost screen brightness, pull down to Scan Lock it, swipe between nearby items, or tap to copy.
- **Smart bilingual and photo search:** Typo-tolerant Arabic and English search with numeral normalization, custom synonym groups, and history chips. Image search runs completely offline using an on-device neural model that also surfaces different colors and flavors, and matches photographed barcodes even with 1–3 misread digits.
- **Offline beaming and Beam Tray:** Send unsaved codes or notes with Quick Beam, target specific registers, or queue items into a Beam Tray. Supports Show Mode for screen-to-scanner handoff, Save New Only on receive, and received beam history.
- **Wireless sync and shift analytics:** Merge selected catalog fields wirelessly in one archive, and track daily/weekly scan counts and top items within your configured shift hours. Stats sync automatically when devices reconnect.
- **Built for daily shifts:** Full English and Arabic UI (auto-matches device language on first launch) with Readex Pro Arabic typography, RTL content layout, Western `0–9` numerals, 9 themes (including true-black OLED Black), a bilingual in-app guide, Smart Photo Loading, Recently Deleted recovery, a duplicate barcode cleaner, and Export/Import backups.
- **No lock-in and optional updates:** Opens straight into Solo Mode with no sign-in or accounts. In-app updates from GitHub Releases include bilingual release notes and can be toggled to manual-only in Advanced Settings.

<p align="center">
  <img src="docs/assets/smart-search-beam.svg" alt="Smart Bilingual Search &amp; Cashier Speed Gestures" width="100%" />
</p>

---

## Bilingual UI &amp; Curated Themes

Switch smoothly between **English** and **Arabic** in **Settings → Language**—with automatic device-language detection on first launch, crisp **Readex Pro** Arabic typography, natural RTL content alignment, and Western `0–9` numerals—paired with **9 curated themes** across medium-tinted Dark, true-black **OLED Black**, and tonal Daylight modes.

<p align="center">
  <img src="docs/assets/themes-bilingual.svg" alt="Full English and Arabic UI alongside the 9 curated Cashier POS themes including OLED Black" width="100%" />
</p>

---

## Offline Multi-Register Sync (No Router Needed)

Devices discover and sync directly over **Bluetooth &amp; Wi-Fi Direct** (powered by Google Nearby Connections) inside isolated room codes, so neighboring shops never cross-talk and everything keeps working even when the internet is down.

<p align="center">
  <img src="docs/assets/mesh-modes.svg" alt="Offline Multi-Register Sync Modes — Solo Mode, Peer Room, and Managed Store" width="100%" />
</p>

| Feature | Solo Mode | Peer Room | Managed Store |
| :--- | :--- | :--- | :--- |
| **Best for** | One phone, zero setup | Small teams with equal access | Multi-register shops with owners/admins |
| **Joining** | Opens instantly on first launch | Scan QR or enter room code | PIN-gated Cashier Join QR or room code |
| **Sync &amp; beaming** | Local Export / Import backups | Equal beaming &amp; wireless catalog sync | Admin hub relay with direct peer fallback |
| **Admin controls** | None | None | Multi-admin clone QRs, signed remote edit/delete &amp; ban sync |
| **Data safety** | Fully local on device | Safe room switching (keeps all local data) | Store code rotation + safe room switching |

---

<details>
<summary><strong>🔒 Privacy, Security &amp; Android Permissions</strong></summary>

<br>

All product data, images, keywords, scan analytics, and multi-device syncing stay **strictly local and offline** over peer-to-peer Bluetooth / Wi-Fi Direct. The `INTERNET` and `REQUEST_INSTALL_PACKAGES` permissions are used **solely** for optional GitHub Release update checks and in-app APK updates from `Mohaimen00/CashierPos` (you can switch to manual-only via **Auto-Check Updates** in **Advanced Settings**).

| Permission | Purpose |
| :--- | :--- |
| `CAMERA` | Scan product barcodes, QR room/store codes, and perform visual image search. |
| `INTERNET` | Optional GitHub Release update checks and APK downloads from `Mohaimen00/CashierPos` only. |
| `REQUEST_INSTALL_PACKAGES` | Opens the Android system installer when installing an update. |
| `BLUETOOTH_*` / `NEARBY_WIFI_DEVICES` | Offline P2P discovery and syncing via Google Nearby Connections (`neverForLocation`). |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | Local Wi-Fi Direct / hotspot upgrades for faster catalog sync transfers. |
| `ACCESS_FINE_LOCATION` (API ≤ 30 only) | Required by Android 11 and lower for Bluetooth LE scanning. |
| `POST_NOTIFICATIONS` | Alerts for incoming beams and first-time register joins. |
| `VIBRATE` | Haptic scan and UI feedback. |

**Managed Store Security:** Store admin authority uses **ECDSA P-256** keypairs protected by a local **Admin PIN** (PBKDF2-HMAC-SHA256) so remote edits, deletes, and ban sync commands are cryptographically verified. Sensitive room/store keys and local PIN hashes are explicitly excluded from Android Auto Backup and device transfer.

</details>

<details>
<summary><strong>🛠️ Building from Source (For Developers)</strong></summary>

<br>

Regular users don't need this section—grab the APK from **[GitHub Releases](https://github.com/Mohaimen00/CashierPos/releases/latest)** above.

**Requirements**
- Android Studio (JDK 11+ / Gradle 9.3+)
- Android SDK 36 (`minSdk = 24`, `targetSdk = 36`)
- Physical Android device(s) recommended for Nearby Connections P2P testing

**Commands**
```bash
# Run unit & Robolectric tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```

> **Note:** Because this project uses `play-services-nearby` and `mlkit-barcode-scanning`, install APKs on Android devices with Google Play Services.

</details>

---

**License:** Distributed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) for details.
