<div align="center">

<p align="center">
  <img src="docs/logo.png" width="112" alt="OneCraft logo" />
</p>

<h1>OneCraft</h1>

<p>
  <strong>100% Offline-First Android Media Player, PDF Studio &amp; Privacy Browser</strong><br/>
  <em>Rust Core Engine (<code>crates/</code>) &bull; Kotlin &amp; Jetpack Compose Material 3 UI (<code>app/</code>)</em>
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases/latest"><img src="https://img.shields.io/badge/release-v3.0.0-1A73E8?style=for-the-badge" alt="Version v3.0.0" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-111111?style=for-the-badge" alt="GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/core-Rust%20%2B%20JNI-CE422B?style=for-the-badge&logo=rust&logoColor=white" alt="Rust Core" />
  <img src="https://img.shields.io/badge/ui-Kotlin%20%2B%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
</p>

<p>
  <img src="https://img.shields.io/badge/offline--first-100%25-34C759?style=flat-square" alt="100% Offline-First" />
  <img src="https://img.shields.io/badge/accounts-ZERO-1C1C1E?style=flat-square" alt="Zero Accounts" />
  <img src="https://img.shields.io/badge/telemetry-ZERO-1C1C1E?style=flat-square" alt="Zero Telemetry" />
  <img src="https://img.shields.io/badge/android-arm64--v8a-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android arm64-v8a" />
</p>

</div>

---

<!-- Screenshots: add real device captures under docs/screenshots/ and uncomment below.
| Home | Player | PDF Studio | Tools |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Player](docs/screenshots/player.png) | ![PDF Studio](docs/screenshots/pdf.png) | ![Tools](docs/screenshots/tools.png) |
-->

## Features

- **Media Player &amp; Live Synced Lyrics:** Media3 ExoPlayer + FFmpeg (`nextlib`), floating frosted / Liquid Glass pill dock (`Home` · `PDF` · `Browser` · `Tools` + detached `Search` orb), vibrant cover-art blurred backgrounds, wavy &amp; waveform seek bars, 15-band Equalizer, Codec Radar, and live synced lyrics (`USLT`/`©lyr` → `.lrc` sidecar → Room cache → LRCLIB).
- **Real Auto-Tag &amp; File Renaming:** Writes ID3v2.3 (`.mp3`) and MP4 atoms (`.m4a`/`.mp4`) directly via **Jaudiotagger**, compresses embedded cover art (`<= 1000×1000` JPEG), writes sidecar `.lrc` lyrics, and renames files to `<Artist> - <Title>.<ext>` with collision suffixes.
- **PDF Studio:** Offline MediaStore, Downloads, and SAF folder discovery, continuous vertical scrolling powered by `onecraft-pdf`, E-Ink mode, offline ML Kit OCR, signing, merge/split, and ScanCraft.
- **Chrome-Style Privacy Browser &amp; Downloader:** Multi-tab omnibox, tracker/ad filtering, incognito mode, and local media extraction powered by **NewPipeExtractor**, **yt-dlp-android**, and **FFmpeg**.
- **Play Store–Style Delta Updater:** GitHub Releases updater reading `update_manifest.json` with `patches[]`, SHA-256 verification of base APK / patch / reconstructed APK, RFC 3284 VCDIFF delta patching, animated progress ring, and `PackageInstaller.Session` installation.
- **Diagnostics:** Automatic crash capture to `filesDir/last_crash.txt` with copyable startup dialog and in-app viewer inside **About** and **Updates**.

## Architecture

- **`crates/`** — 9-crate Rust workspace compiled into `libonecraft_core.so` for PDF planning, DSP, VCDIFF patching, parsers, and browser/storage engines, with bit-identical Kotlin fallback when JNI is unavailable.
- **`app/`** — Kotlin + Jetpack Compose Material 3 UI, Room, DataStore, Media3, Jaudiotagger, PDFBox-Android, and ML Kit OCR.

## Building

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Acknowledgements &amp; License

Built by **Tanmay Datta** ([`tanmaydatta-15`](https://github.com/tanmaydatta-15/OneCraft-)).

Special thanks to **OpenTune / NepTune** (GPL-3.0) for the Jetpack Compose Material 3 player UI, floating glass dock, spring sheet architecture, and cover-art color extraction concepts.

Licensed under the **GNU General Public License v3.0 (`GPL-3.0`)**. See [`LICENSE`](LICENSE) for details.
