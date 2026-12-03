<div align="center">

<img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Leaf Flasher Banner" />

# Leaf Flasher

**Flash Android ROMs, `payload.bin` OTAs, `.img` partitions, and ADB Sideload ZIPs from another Android phone over USB OTG.**

by **sid_imp** ([GitHub `@devvsid`](https://github.com/devvsid) · [Telegram `@sid_imp`](https://t.me/sid_imp))

<p>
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
  <a href="https://t.me/sid_imp">
    <img src="https://img.shields.io/badge/Telegram-%40sid__imp-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram" />
  </a>
</p>

<p>
  <a href="#download">Download</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#tabs-overview">Overview</a> •
  <a href="#features">Features</a> •
  <a href="#how-to-use">Quick Guide</a> •
  <a href="#build-from-source">Build</a> •
  <a href="#credits">Credits</a>
</p>

</div>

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

<div align="center">

<table>
  <tr>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="240" alt="Flasher Home" /><br />
      <b>1. Flasher Home</b><br />
      <sub>Pick a ROM ZIP or folder & view device mode</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="240" alt="ROM Browser" /><br />
      <b>2. ROM & Storage Browser</b><br />
      <sub>Downloads, Phone Storage & SD Card</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="240" alt="Payload Unpacker" /><br />
      <b>3. Parallel payload.bin Unpacker</b><br />
      <sub>Multi-worker extraction with live MB/s</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="240" alt="Partitions Inspector" /><br />
      <b>4. Partitions Inspector</b><br />
      <sub>Bootloader, FastbootD & flash order</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="240" alt="4-Step Setup" /><br />
      <b>5. Guided 4-Step Setup</b><br />
      <sub>Slot, Wipe, Extra Files & dm-verity</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="240" alt="Final Check" /><br />
      <b>6. Final Check Summary</b><br />
      <sub>Review or edit options before flashing</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="240" alt="Partition Tab" /><br />
      <b>7. Partition (.img) Flasher</b><br />
      <sub>Flash boot, init_boot, recovery or vbmeta</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="240" alt="ADB Sideload Tab" /><br />
      <b>8. Native ADB Sideload</b><br />
      <sub>Send GApps, Magisk & OTAs in recovery</sub>
    </td>
    <td align="center" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/9.png" width="240" alt="Tools Tab" /><br />
      <b>9. Tools & Command Runner</b><br />
      <sub>Custom commands, reboots, slots & wipe</sub>
    </td>
  </tr>
</table>

</div>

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

### USB OTG Detection & Safety
- Automatically detects **Bootloader (Fastboot)**, **FastbootD**, **Android ADB**, **Recovery ADB**, and **Recovery ADB Sideload**.
- Filters strictly for Fastboot (`255/66/3`) and ADB (`255/66/1`) interfaces while ignoring MediaTek BROM/Preloader ports (`0x0003`, `0x2000`, `0x2001`) and MTP.
- Waits automatically when rebooting between Bootloader and FastbootD mid-flash, and detects legacy non-dynamic devices so `system`/`vendor` flash directly in Bootloader.
- Steps down USB bulk transfer chunk sizes (`16 KB -> 4 KB -> 1 KB / 512 B`) automatically if the host OTG controller drops packets.

### ROM Browser & `payload.bin` Extractor
- Built-in browser with quick shortcuts for **Downloads**, **Phone Storage**, **SD Card / USB Drive**, plus Android's system file/folder picker.
- Reads `payload.bin` directly from uncompressed `.zip` entries using `FileChannel` offsets instead of copying multi-GB files twice.
- Multi-worker extraction with live MB/s speed, per-worker progress, RAM-aware concurrency scaling, `BasicArrayCache` LZMA2 buffer pooling, and support for `REPLACE`, `REPLACE_XZ`, `REPLACE_BZ`, `ZSTD`, and `ZERO`/`DISCARD` extents.
- Indexes standard Fastboot ROM `.zip`s and `.bat` / `.sh` flash scripts as well.

### Guided 4-Step Flasher
Before anything is written to the target phone, you confirm four choices:
1. **Boot Slot & Reboot:** Slot A, Slot B, or A + B (firmware on both slots, `super` logical partitions on the active slot only), plus post-flash action (Reboot System, Bootloader, or Stay).
2. **Wipe Data:** Clean flash (`userdata` wipe) or dirty flash.
3. **Extra `.img` Files:** Swap or add images right before flashing (for example a Magisk/KernelSU patched `boot.img` or `init_boot.img`).
4. **dm-verity / AVB:** Optionally pass `--disable-verity` / `--disable-verification` and patch AVB 2.0 `vbmeta` flags for GSIs or port ROMs.

### Partition Tab & Selective `.img` Extractor
- Flash individual `.img` files with automatic partition guessing from the filename, a manual target picker, sparse splitting for large images, and a one-tap AVB disable toggle for `vbmeta`.
- **Extract 1 or more img from zip / payload.bin:** Reads the ZIP Central Directory or `payload.bin` header in milliseconds, lets you filter/search or quick-select `boot / init_boot`, and saves the `.img` files to `Downloads/LeafFlasher/<rom-name>/` (or any custom folder) for KernelSU, APatch, or Magisk patching.

### ADB Sideload & Tools
- Pure-Kotlin ADB client with auto-generated 2048-bit RSA keys and zero-auth `sideload::` support in custom/stock recoveries.
- **Dual-Syntax Command Runner:** Works whether you type `fastboot erase frp` / `fastboot -w` / `fastboot getvar all` or drop the prefix and just type `erase frp` / `-w` / `getvar all`.
- Built-in 4-step app tour (`?` button), per-card `(i)` help popups, and **35 languages** supported offline via Android localization.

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
