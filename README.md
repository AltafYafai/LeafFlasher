<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Leaf Flasher Banner" />
</p>

<h1 align="center">Leaf Flasher</h1>

<p align="center">
  <b>Flash Android ROMs, <code>payload.bin</code> OTAs, <code>.img</code> partitions, and ADB Sideload ZIPs from another Android phone over USB OTG.</b><br />
  by <b>sid_imp</b> (<a href="https://github.com/devvsid">@devvsid</a> · <a href="https://t.me/sid_imp">Telegram</a>)
</p>

<p align="center">
  <a href="https://github.com/devvsid/LeafFlasher/releases/latest">
    <img src="https://img.shields.io/github/v/release/devvsid/LeafFlasher?style=for-the-badge&label=Release&logo=github&logoColor=white&color=10B981" alt="Latest Release" />
  </a>
  <a href="https://github.com/devvsid/LeafFlasher-PC/releases/latest">
    <img src="https://img.shields.io/badge/PC%20Edition-Windows%20%26%20Linux-0EA5E9?style=for-the-badge&logo=windows&logoColor=white" alt="Leaf Flasher PC" />
  </a>
  <a href="https://gitlab.com/fdroid/rfp/-/work_items/4779">
    <img src="https://img.shields.io/badge/F--Droid-RFP%20%234779-1976D2?style=for-the-badge&logo=f-droid&logoColor=white" alt="F-Droid RFP" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache--2.0-16A34A?style=for-the-badge&logo=open-source-initiative&logoColor=white" alt="Apache-2.0 License" />
  </a>
</p>

<p align="center">
  <a href="#download">Download</a> •
  <a href="#features">Features</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#how-to-use">Quick Guide</a> •
  <a href="#build-from-source">Build</a> •
  <a href="#credits">Credits</a>
</p>

---

Leaf Flasher lets you use one Android phone to flash another over a USB OTG cable—no laptop, no Termux scripts, and no root needed on the host phone.

Fastboot, FastbootD, Android sparse chunking, OTA `payload.bin` extraction, and ADB Sideload are all written natively in Kotlin on top of Android's `UsbManager` API. The app works completely offline, has no `INTERNET` permission in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml), and includes no ads or analytics.

---

## Download

Leaf Flasher is available across **Android**, **Windows PC**, and **Linux PC**:

| Platform | Edition | Package / Link |
| --- | --- | --- |
| **Android** (Phone / USB OTG) | Leaf Flasher Android | [GitHub Releases](https://github.com/devvsid/LeafFlasher/releases/latest) · [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.sid_imp.leaf%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fdevvsid%2FLeafFlasher%22%2C%22author%22%3A%22sid_imp%22%2C%22name%22%3A%22Leaf%20Flasher%22%7D) |
| **Windows PC** (x64) | Leaf Flasher PC | [Windows `.exe` Installer & Portable](https://github.com/devvsid/LeafFlasher-PC/releases/latest) |
| **Linux PC** (x86_64) | Leaf Flasher PC | [AppImage · `.deb` · `.rpm` · `.tar.gz`](https://github.com/devvsid/LeafFlasher-PC/releases/latest) |

- **Releases:** All signed Android APKs are built and published through [GitHub Actions](.github/workflows/build-and-release.yml).
- **Obtainium:** Tap **Obtainium** above on your phone to track updates automatically.
- **F-Droid:** Packaging request is tracked at [fdroid/rfp#4779](https://gitlab.com/fdroid/rfp/-/work_items/4779).

---

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="Flasher Home" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="ROM Browser" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="Payload Unpacker" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="Partitions Inspector" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="210" alt="Guided 4-Step Setup" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="210" alt="Final Check Summary" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="210" alt="Partition Flasher" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="210" alt="ADB Sideload" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/9.png" width="210" alt="Tools & Command Runner" />
</p>

---

## Tabs Overview

| Tab | What it does |
| --- | --- |
| **Flasher** | Loads ROM `.zip` / `payload.bin` packages or extracted folders, walks through 4 setup questions (slot, wipe, extra `.img`, dm-verity), and handles Bootloader ↔ FastbootD reboots during flashing. |
| **Partition** | Flashes a single `.img` (`boot.img`, `init_boot.img`, `recovery.img`, `vbmeta.img`, `super_empty.img`, etc.) with automatic target matching and sparse splitting. Also lets you pull specific `.img` files straight out of a ROM `.zip` or `payload.bin` without unpacking the whole ROM. |
| **Sideload** | Native USB ADB + `sideload-host` implementation for flashing GApps, Magisk, KernelSU, and recovery OTA `.zip`s over OTG. |
| **Tools** | **Command Runner** terminal with dynamic output sizing, upper Success/Failed status banner, Enter-to-run, and an **Attach** button (inbuilt file manager) for `fastboot flash <part>` or `adb sideload`, plus reboot controls, A/B slot switching, and `userdata` wipe. |

---

## Features

- **Flash Full ROMs Phone-to-Phone:** Flash Fastboot `.zip` packages, OTA `payload.bin` ROMs, or extracted folders with a 4-step guide (Slot A / B, Clean or Dirty flash, extra `.img` files, and dm-verity disable).
- **Flash Single Partitions (`.img`):** Flash custom recovery (`TWRP`/`OrangeFox`), custom kernels, or Magisk/KernelSU patched `boot.img` / `init_boot.img` directly over USB OTG.
- **Extract Root Images from ROM ZIPs:** Pull `boot.img`, `init_boot.img`, `vendor_boot.img`, or `dtbo.img` into `Downloads/LeafFlasher` for patching without extracting the entire ROM.
- **ADB Sideload & Custom Commands:** Send GApps, Magisk, or OTA recovery `.zip`s in Recovery mode, run `fastboot`/`adb` commands (with `.img`/`.zip` file attach), reboot cleanly, or switch slots.
- **Automatic Bootloader ↔ FastbootD Switching & 35 Languages:** Detects Fastboot, FastbootD, and Recovery ADB automatically, handles multi-phase reboots seamlessly, and supports **35 languages** completely offline with zero ads or telemetry.

---

## How to Use

- **Android (USB OTG):**
  1. Connect your host phone (Leaf Flasher) to the target phone via a USB OTG / USB-C data cable.
  2. Put the target phone in **Bootloader / Fastboot** (unlocked bootloader) or **Recovery → Apply from ADB**.
  3. Wait for the status card to turn **green** (Fastboot/FastbootD) or **blue** (ADB Sideload), then pick **Flasher**, **Partition**, **Sideload**, or **Tools**.
- **Windows & Linux PC:** Download **Leaf Flasher PC** from [devvsid/LeafFlasher-PC](https://github.com/devvsid/LeafFlasher-PC/releases/latest), connect your phone via USB, and use the exact same 4-tab workflow.

> [!CAUTION]
> Flashing partitions or wiping data modifies system software and erases user data when Clean Flash or Format Data is selected. Double-check that the ROM or `.img` matches your exact device model before flashing.

---

## Requirements

- **Host phone:** Android 7.0+ (API 24) with USB Host / OTG support
- **Cable:** Data-capable USB OTG adapter + cable, or USB-C to USB-C data cable
- **Target phone:** Unlocked bootloader for Fastboot / FastbootD flashing

---

## Build from Source

Release APKs are built from source by [GitHub Actions](.github/workflows/build-and-release.yml).

```bash
git clone https://github.com/devvsid/LeafFlasher.git
cd LeafFlasher

chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleRelease
```

The APK is generated at `app/build/outputs/apk/release/app-release.apk`. If no `LEAF_KEYSTORE_*` environment variables are set, Gradle signs it with the local debug key so it remains installable on Android.

---

## Credits

- [**syedinsaf/otaripper**](https://github.com/syedinsaf/otaripper) — inspiration for zero-copy `payload.bin` parsing, parallel extraction, and buffer pooling (`Apache-2.0`)
- [**AOSP (`system/core`)**](https://android.googlesource.com/platform/system/core/) — Fastboot, FastbootD, sparse image, AVB 2.0 `vbmeta`, and ADB USB / `sideload-host` protocol references (`Apache-2.0`)
- [**Apache Commons Compress**](https://github.com/apache/commons-compress) — BZip2 decompression (`Apache-2.0`)
- [**Tukaani XZ for Java**](https://github.com/tukaani-project/xz-java) — XZ / LZMA2 decompression and `BasicArrayCache` (`Public Domain / 0BSD`)
- [**luben/zstd-jni**](https://github.com/luben/zstd-jni) — Zstandard decompression (`BSD-2-Clause / BSD-3-Clause`)
- [**Jetpack Compose & AndroidX**](https://github.com/androidx/androidx) (`Apache-2.0`)
- [**Kotlin & kotlinx.coroutines**](https://github.com/Kotlin/kotlinx.coroutines) (`Apache-2.0`)
- [**Nunito Font**](https://github.com/googlefonts/nunito) (`SIL OFL 1.1`)

---

## License & Contact

Copyright © 2026 **sid_imp** — Licensed under the [**Apache License, Version 2.0**](LICENSE) (see [`NOTICE`](NOTICE)).

- **GitHub:** [@devvsid](https://github.com/devvsid)
- **Telegram:** [@sid_imp](https://t.me/sid_imp)
- **F-Droid RFP:** [fdroid/rfp#4779](https://gitlab.com/fdroid/rfp/-/work_items/4779)
