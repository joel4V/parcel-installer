<div align="center">

<img src="docs/images/logo.jpg" alt="Parcel Logo" width="128" />

# Parcel

**A fluid, Modern, Native `.apk`, `.apks`, `.xapk`, and `.apkm` installer crafted with Material 3 Expressive.**

[![Release](https://img.shields.io/github/v/release/joel4V/parcel-installer?style=flat-square&color=5D3FD3&label=release)](https://github.com/joel4V/parcel-installer/releases/latest)
[![Version](https://img.shields.io/badge/Version-1.1.2-5D3FD3?style=flat-square)](https://github.com/joel4V/parcel-installer/releases/latest)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--36)-1F6E61?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Shizuku](https://img.shields.io/badge/Shizuku-Silent%20Install-280B78?style=flat-square)](#whats-new-in-v111)
[![Refresh Rate](https://img.shields.io/badge/Display-120%20Hz%20Ready-9C4146?style=flat-square)](#whats-new-in-v111)
[![Foldables](https://img.shields.io/badge/Layout-Foldable%20%26%20Tablet-4627B0?style=flat-square)](#whats-new-in-v111)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

[**Download Latest APK**](https://github.com/joel4V/parcel-installer/releases/latest) · [**What's New in v1.1.2**](#-whats-new-in-v111) · [**Features**](#-features) · [**Screenshots**](#-screenshots) · [**Build from Source**](#-building-from-source)

</div>

---

## 🎉 What's New in v1.1.2

- **Real App Icons in History & Recent Installs** — Saves compact app icons locally so every installed item displays its real icon (with status corner dot).
- **Delete Individual History Items** — Remove any single entry from History with one tap.
- **Top Edge Scroll Fade** — Smooth progressive top fade while scrolling under the header.
- **Draggable Sliding Dock Toggle** — Slide your finger across the frosted glass dock between **Install**, **History**, and **Settings** with real-time tracking, spring snap, and haptic ticks.
- **Unified Silent Install Screen** — Shizuku silent installs now stream via pipe with the exact same live byte-level wavy progress animation and app icon as standard installs.
- **New Package ID** — Migrated to `com.parcel.installer`, permanently signed with an RSA-2048 release keystore.
- **Cleaner Settings** — Removed the 120 Hz toggle (highest refresh rate stays automatically enabled) and updated the bottom info card to **Version** + developer credit (**Joel Subash**).

### Previous Highlights (v1.1.1)

- **Shizuku Silent Install** — Silent single `.apk` and multi-split `.apks`/`.xapk`/`.apkm` installs via official Shizuku `UserService` with zero confirmation popups.
- **Tiny Backdrop Blur in Dock** — Real GPU backdrop blur behind the frosted glass dock (via Haze on Android 12+, translucent fallback below).
- **Dock Blur Control** — Adjustable **Dock blur** slider (`Off` – `24 dp`) in **Appearance & display**.
- **New Gear Settings Icon** — Replaced the sun-like icon with a proper notched gear wheel.
- **Search Dock Button** — Replaced the `+` button with a dedicated frosted **Search** button opening the scanner.
- **Streamlined Settings** — Removed the wavy progress indicator toggle (wavy indicators remain enabled).

### Previous Highlights (v1.1.0)

- **120 Hz Refresh Rate support** — Automatically selects the highest supported display refresh rate at native resolution.
- **Foldable & Tablet Adaptive UI** — Dual-pane Package Inspector (`>= 720dp`), side-by-side Home layout, 2-column Scanner & History grids, and `configChanges`.
- **Frosted Glass Floating Dock** — Translucent multi-layer acrylic pill dock.
- **VirusTotal Integration (BYO API Key)** — Now you can add your own VirusTotal API key.to check a package's **SHA-256 hash** before installing (manual or auto-check). Your APKs are *never* uploaded.
- **Storage & Folder Scanner** — New **Scan** tab discovers `.apk`, `.apks`, `.xapk`, and `.apkm` files across device storage or any chosen folder with format filters and sorting.
- **Dramatically Smaller & Faster** — Removed `material-icons-extended` Optimised codes further and resource shrinking.
- **Streamlined Home Screen** — Single **Pick File** button handling all supported formats.
- **Fluid Animations for better Quality of life** — Spring press feedback, staggered card entrances, wavy progress rings, and more.

---

## 💡 About — Why Parcel?

Android's built-in package installer only opens single `.apk` files — it **cannot install split app bundles** like `.apks`, `.xapk`, or `.apkm`.

**Parcel** solves that cleanly:

- **One app for every package format** — standalone `.apk` and modern split bundles (`.apks`, `.xapk`, `.apkm`, `.zip`) install atomically via Android's official `PackageInstaller` Session API.
- **Smart split matching** — automatically detects your phone's CPU ABI, screen density, and language to recommend only the splits your device needs, with full manual override.
- **Inspect & verify before installing** — version diffing (`Fresh Install` / `Update` / `Reinstall` / `Downgrade`), SDK targets, sensitive permission highlights, SHA-256 signing certificate fingerprint, mismatch warnings, and optional VirusTotal hash checks.
- **Zero ads, zero trackers, no root required** — completely local unless you explicitly enable VirusTotal hash lookups with your own API key.

---

## 📸 Screenshots

| Home | Inspect & Splits | Progress | Settings |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/screenshot-home.jpg" alt="Parcel Home Screen" width="210" /> | <img src="docs/images/screenshot-inspect.jpg" alt="Parcel Package Inspector" width="210" /> | <img src="docs/images/screenshot-progress.jpg" alt="Parcel Install Progress" width="210" /> | <img src="docs/images/screenshot-settings.jpg" alt="Parcel Settings" width="210" /> |

> *Note: Screenshots above are Material 3 Expressive UI previews depicting the implemented Compose design language.*

---

## ✨ Features

### Installation & Discovery
- **Atomic Split Bundle Installs** — Streams single APKs or multi-split bundles through `PackageInstaller.Session` with real byte-level progress and `fsync`.
- **Smart Split Matching** — Categorizes `Base`, `CPU / ABI`, `Density`, `Language`, and `Feature` splits and auto-selects compatible modules for your device.
- **Storage & Folder Scanner** — Discover `.apk`, `.apks`, `.xapk`, and `.apkm` files via device scan (`MediaStore` + optional full access) or zero-permission folder picking (`OpenDocumentTree`).
- **Open From Anywhere** — Registers `ACTION_VIEW` and `ACTION_SEND` intent filters for opening packages straight from file managers or browsers.
- **Readable Error Diagnostics** — Translates `PackageInstaller` failure codes into clear explanations and troubleshooting steps with one-tap retry.

### Safety & Transparency
- **VirusTotal v3 Hash Lookup** — Optional bring-your-own API key; only sends the SHA-256 hash (`GET /api/v3/files/{sha256}`), never uploads the APK.
- **Zip Slip Protection** — Canonical path validation on every extracted bundle entry.
- **Signature Verification & Mismatch Alert** — SHA-256 certificate fingerprint (tap to copy) and warning before conflicting updates.
- **Permission Breakdown** — Expandable requested permissions viewer highlighting sensitive permissions.
- **Automatic Cache Cleanup** — Optionally deletes staged APKs after installation completes.

### UI & Performance
- **High refresh rate** — Requests highest refresh rate matching active native resolution.
- **Galaxy Foldable & Tablet support** — Responsive single-column, dual-pane inspector, and 2-column grids across phone, unfolded foldable, and tablet screens.
- **Material 3 Expressive** — `MaterialExpressiveTheme` with `MotionScheme.expressive()`, dynamic color (Android 12+), frosted glass, `SplitButtonLayout`, `ToggleButton` connected button groups, `ContainedLoadingIndicator`, and toggleable wavy progress indicators.

---

## 📦 Supported Formats

| Format | Description | Supported |
| :--- | :--- | :---: |
| `.apk` | Standard standalone Android package | ✅ |
| `.apks` | Split APK archive (e.g., SAI / bundletool output) | ✅ |
| `.xapk` | Split APK bundle with optional `manifest.json` metadata | ✅ |
| `.apkm` | Split APK bundle archive | ✅ |
| `.zip` | Any ZIP archive containing nested `.apk` files | ✅ |

---

## 📲 Installation

1. Download the latest APK from [**Releases**](https://github.com/joel4V/parcel-installer/releases/latest) under **Assets**.
2. Tap the downloaded APK in your file manager and allow **Install unknown apps** when prompted.
3. Open **Parcel**, grant **Install unknown apps**, and tap **Pick File** (or use the **Scan** tab to locate packages already on your device).

Or install via ADB:

```bash
adb install -r Parcel-v1.1.0.apk
```

---

## 🔒 Permissions

| Permission | Why it is needed |
| :--- | :--- |
| `REQUEST_INSTALL_PACKAGES` | Launches Android's `PackageInstaller` session to install APKs and split bundles. |
| `QUERY_ALL_PACKAGES` | Compares the archive's version and signing certificate with the currently installed app to detect updates, downgrades, and signature mismatches. |
| `INTERNET` | **Only** used when you enter your own VirusTotal API key and scan a file's SHA-256 hash. Zero background network traffic. |
| `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` | Optional — used only by the **Scan Storage** action to discover `.apks`/`.xapk`/`.apkm` files. **Pick Folder** works without any storage permission. |

---

## 🛠️ Building from Source

```bash
git clone https://github.com/joel4V/parcel-installer.git
cd parcel-installer

# Run unit tests
./gradlew testDebugUnitTest

# Build R8-optimized release APK (installable)
./gradlew assembleRelease

# Build debug APK
./gradlew assembleDebug
```

---

## 📄 License

Released under the [MIT License](LICENSE).
