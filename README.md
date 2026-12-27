<div align="center">

<img src="docs/assets/hero-banner.svg" alt="Cashier POS — Offline-First Barcode Catalog &amp; P2P Mesh" width="100%" />

<p>
  <a href="https://github.com/Mohaimen00/CashierPos/releases/latest">
    <img src="https://img.shields.io/github/v/release/Mohaimen00/CashierPos?style=for-the-badge&amp;label=Release&amp;labelColor=1A1A20&amp;color=2C5C8A" alt="Latest Release" />
  </a>
  <a href="https://github.com/Mohaimen00/CashierPos/releases">
    <img src="https://img.shields.io/github/downloads/Mohaimen00/CashierPos/total?style=for-the-badge&amp;label=Downloads&amp;labelColor=1A1A20&amp;color=1E6170" alt="Total Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-2D6650?style=for-the-badge&amp;labelColor=1A1A20&amp;logo=android&amp;logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Data-100%25%20Offline-4F3E80?style=for-the-badge&amp;labelColor=1A1A20" alt="100% Offline Data" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/Mohaimen00/CashierPos?style=for-the-badge&amp;labelColor=1A1A20&amp;color=7D5628" alt="GPL-3.0 License" />
  </a>
</p>

<p>
  <a href="https://github.com/Mohaimen00/CashierPos/releases/latest">
    <img src="https://img.shields.io/badge/Download_Latest_APK-GitHub_Releases-913655?style=for-the-badge&amp;labelColor=23232B&amp;logo=github&amp;logoColor=white" alt="Download Latest APK" />
  </a>
</p>

<sub>Requires <b>Android 7.0+</b> with Google Play Services · Allow <i>"Install unknown apps"</i> on your first install.</sub>

</div>

---

## What Is Cashier POS?

**Cashier POS** turns everyday Android phones into fast, offline-first barcode lookup and multi-register assistants for shops and cashiers. Keep your entire product catalog—barcodes, prices, notes, categories, and photos—right on the device, find any item in Arabic, English, or by photo, and beam products between nearby registers with **no internet, no Wi-Fi router, and no cloud accounts**.

<p align="center">
  <img src="docs/assets/workflow-overview.svg" alt="How Cashier POS Works — Find, Display &amp; Lock, Beam &amp; Sync Offline, Track Shift Stats" width="100%" />
</p>

---

## What Makes It Fast &amp; Useful

| | |
| :--- | :--- |
| **⚡ Instant Scan &amp; Crisp Display**<br>Multi-frame stabilized camera scanning, barcode decoding from saved photos, and high-contrast barcode/QR rendering. Pull down on any preview to **Scan Lock** it safely, swipe between neighbors, or tap to copy. | **🔍 Smart AR/EN &amp; Visual Search**<br>Typo tolerance (0–4 characters), Eastern/Western numeral normalization, custom Arabic &amp; English synonym groups, hold-to-remove search history chips, and on-device **photo similarity search**. |
| **📡 Offline Beam &amp; Beam Tray**<br>Send unsaved codes or notes with **Quick Beam**, target specific registers, or queue multiple items into a **Beam Tray**. Use **Show Mode** for screen-to-scanner handoff, **Save New Only** on receive, and revisit the last 15 received beams. | **📊 Wireless Sync &amp; Shift Analytics**<br>Merge selected catalog fields wirelessly in one fast archive. Track daily &amp; weekly scan charts and top items inside your custom **shift hours**, with ACK-verified stats sync on reconnect. |
| **🧰 Built for Everyday Shifts**<br>Custom accent themes, Dark/Light mode, crisp **Material You** adaptive/monochrome app icon, built-in **English &amp; Arabic guide**, **Smart Photo Loading** for large catalogs, **24-hour Recently Deleted** recovery, a **Duplicate Barcode** cleaner, and full Export/Import backups. | **🔓 Zero Lock-In &amp; Optional Updates**<br>Opens straight into **Solo Mode** with zero sign-in or activation lock. Includes an optional GitHub Releases update checker with a live top-left indicator ring, a spacious **bilingual (`EN | عربي`) "What's New" update sheet** with categorized cards, and a manual toggle in **Advanced Settings**. |

<p align="center">
  <img src="docs/assets/smart-search-beam.svg" alt="Smart Bilingual Search &amp; Cashier Speed Gestures" width="100%" />
</p>

---

## Offline Multi-Register Sync (No Router Needed)

Devices discover and sync directly over **Bluetooth &amp; Wi-Fi Direct** (powered by Google Nearby Connections) inside isolated **12-character room codes**—with strict Hub/Spoke `P2P_STAR` auto-discovery for reliable first-time pairing, so neighboring shops never cross-talk and everything keeps working even when the internet is down.

<p align="center">
  <img src="docs/assets/mesh-modes.svg" alt="Offline Multi-Register Sync Modes — Solo Mode, Peer Room, and Managed Store" width="100%" />
</p>

| Feature | Solo Mode | Peer Room | Managed Store |
| :--- | :--- | :--- | :--- |
| **Best for** | One phone, zero setup | Small teams with equal access | Multi-register shops with owners/admins |
| **Joining** | Opens instantly on first launch | Scan QR or enter 12-char room code | PIN-gated Cashier Join QR or 12-char code |
| **Sync &amp; beaming** | Local Export / Import backups | Equal beaming &amp; wireless catalog sync | Admin hub relay + ~2.5s direct peer fallback |
| **Admin controls** | None | None | Multi-admin clone QRs, signed remote edit/delete &amp; ban sync |
| **Data safety** | Fully local on device | Safe room switching (keeps all local data) | 2-tap code rotation + safe room switching |

---

<details>
<summary><strong>🔒 Privacy, Security &amp; Android Permissions</strong></summary>

<br>

All product data, images, keywords, scan analytics, and multi-device syncing stay **strictly local and offline** over peer-to-peer Bluetooth / Wi-Fi Direct. The `INTERNET` and `REQUEST_INSTALL_PACKAGES` permissions are used **solely** for optional GitHub Release update checks and in-app APK updates from `Mohaimen00/CashierPos` (you can switch to manual-only via **Auto-Check Updates** in **Advanced Settings**).

| Permission | Purpose |
| :--- | :--- |
| `CAMERA` | Scan product barcodes, QR room/store codes, and perform visual image search. |
| `INTERNET` | Optional GitHub Release update checks and APK downloads from `Mohaimen00/CashierPos` only. |
| `REQUEST_INSTALL_PACKAGES` | Opens the Android system installer when you tap **Download &amp; Update**. |
| `BLUETOOTH_*` / `NEARBY_WIFI_DEVICES` | Offline P2P discovery and syncing via Google Nearby Connections (`neverForLocation`). |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | Local Wi-Fi Direct / hotspot upgrades for faster catalog sync transfers. |
| `ACCESS_FINE_LOCATION` (API ≤ 30 only) | Required by Android 11 and lower for Bluetooth LE scanning. |
| `POST_NOTIFICATIONS` | Alerts for incoming beams and first-time register joins. |
| `VIBRATE` | Haptic scan and UI feedback. |

**Managed Store Security:** Store admin authority uses **ECDSA P-256** keypairs protected by a local **Admin PIN** (PBKDF2-HMAC-SHA256) so remote edits, deletes, and ban sync commands are cryptographically verified. Sensitive room/store keys and local PIN hashes are stored in `mesh_room_security_prefs`, explicitly excluded from Android Auto Backup and device transfer.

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
