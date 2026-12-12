<div align="center">

<h1>O &nbsp;N &nbsp;E &nbsp;C &nbsp;R &nbsp;A &nbsp;F &nbsp;T</h1>

<p>
  <img src="assets/onecraft_logo.png" alt="OneCraft Crimson Falcon Crest" width="120" style="border-radius: 26px;" />
</p>

<p><strong>Unified Offline-First Android Media, Downloader, Creative &amp; Document Suite</strong></p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases"><img src="https://img.shields.io/badge/version-v3.0.0-A1101D?style=for-the-badge" alt="Version v3.0.0" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-111111?style=for-the-badge" alt="GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/platform-Android%207.0%2B-34C759?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/core-Rust%20%2B%20Kotlin-CE422B?style=for-the-badge&logo=rust&logoColor=white" alt="Rust + Kotlin" />
</p>

<p>
  <img src="https://img.shields.io/badge/accounts-ZERO-1C1C1E?style=flat-square" alt="Zero Accounts" />
  <img src="https://img.shields.io/badge/telemetry-ZERO-1C1C1E?style=flat-square" alt="Zero Telemetry" />
  <img src="https://img.shields.io/badge/ads-ZERO-1C1C1E?style=flat-square" alt="Zero Ads" />
  <img src="https://img.shields.io/badge/offline--first-100%25-34C759?style=flat-square" alt="100% Offline-First" />
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases/latest">
    <img src="https://img.shields.io/badge/GET%20IT%20ON-GitHub%20Releases-181717?style=for-the-badge&logo=github&logoColor=white" alt="Get it on GitHub" />
  </a>
  <a href="https://github.com/ImranR98/Obtainium">
    <img src="https://img.shields.io/badge/TRACK%20WITH-Obtainium-6C47FF?style=for-the-badge" alt="Obtainium" />
  </a>
  <a href="fastlane/metadata/android/en-US/full_description.txt">
    <img src="https://img.shields.io/badge/METADATA-F--Droid%20Ready-1976D2?style=for-the-badge&logo=f-droid&logoColor=white" alt="F-Droid Ready" />
  </a>
</p>

<p>
  <a href="#workbench-status">Workbench Status</a> &bull;
  <a href="#craft-studio-suite">Craft Studio</a> &bull;
  <a href="#seal-grade-downloader">Downloader</a> &bull;
  <a href="#rust-native-core">Rust Core</a> &bull;
  <a href="#build-from-source">Build</a> &bull;
  <a href="#acknowledgements">Acknowledgements</a>
</p>

</div>

---

## Philosophy

**OneCraft** unites high-fidelity offline audio/video playback, a Seal-grade media downloader, a Rust native processing core, and an 8-workflow creative & office workbench inside a single, distraction-free Android app built with **Jetpack Compose**, **Material 3 Expressive**, and **Artefact Liquid Glass**.

- **100% Account-Free & Offline-First** — No Google/YouTube sign-in, no Spotify OAuth, no Discord RPC, no scrobbling, no cloud lock-in, and zero analytics.
- **No Clutter** — Zero side navigation drawer and zero listening-wrapped gimmick screens. Everything lives cleanly inside four floating glass tabs (`Home`, `Explore`, `Library`, `Search`) and a customizable `+` spring-physics Studio Dock.

---

<a id="workbench-status"></a>
## Area & Workflow Status

| Area | Status | Engine & Highlights |
| :--- | :---: | :--- |
| **Audio & Video Playback** | `Stable` | Media3 1.9 ExoPlayer, `dav1d` AV1 software decode, 32-bit float PCM, 13×9 Dynamic Tone Pad EQ, synced & Romanized lyrics |
| **FilmCraft & CapCraft NLE** | `Active` | Multi-clip trim, aspect ratios (`16:9`/`9:16`/`1:1`/`4:5`), color grading, speed, captions, FFmpegKit AV1/HEVC/H.264 export |
| **LightCraft Photo Studio** | `Active` | 8 non-destructive adjustments (Exposure, Contrast, Highlights, Shadows, Saturation, Temp, Sharpness, Vignette), EXIF scrubber, AVIF/JXL/WebP |
| **ProCraft & ToonCraft** | `Active` | Multi-layer digital paint canvas, brush/opacity/size, undo/redo, onion-skin frame timeline & animation playback |
| **PdfCraft Reader & Signer** | `Active` | Native Android `PdfRenderer`, freehand pen & signature overlay, PDF merge & split, zero-permission SAF export |
| **WordCraft Writer** | `Active` | Distraction-free Markdown & `.lrc` synced lyric editor with live preview and `.md` / `.pdf` export |
| **GridCraft Sheet** | `Active` | Spreadsheet editor with `=SUM`, `=AVG`, `=MIN`, `=MAX`, `=COUNT` formula evaluation & CSV import/export |
| **Audio Forge & Voice Memo** | `Active` | Real-time microphone waveform recorder, FFmpegKit clip trimmer, Opus/FLAC/M4A/MP3 batch extractor |
| **Seal-Grade Downloader** | `Active` | Granular format/codec picker, subtitle & clip selector, account-free Spotify resolver (30s preview + 1:1 HD cover), IG Carousel picker, `yt-dlp` Stable/Nightly auto-updater |
| **Rust Native Core** | `Active` | `crates/onecraft-core` (`media_index`, `lyrics_engine`, `dsp_matrix`, `studio_engine`, `format_planner`) with pure-Kotlin zero-crash fallback |
| **Security & System UX** | `Active` | Biometric + salted SHA-256 PIN App Lock, high-contrast Liquid Glass menus, Home Screen Widgets, `ACTION_VIEW` Quick Preview, `xdelta3` OTA delta updates |

---

<a id="craft-studio-suite"></a>
## Craft Studio Suite

Open **Explore → Craft Studio Workbench** or tap the floating **`+` Studio Dock** to launch any tool directly:

1. **FilmCraft & CapCraft** — Trim, crop, grade, caption, and transcode local videos with FFmpegKit full-gpl.
2. **LightCraft Photo** — Non-destructive 8-slider photo studio with EXIF privacy stripping and next-gen AVIF / JPEG XL / WebP encoding.
3. **ProCraft & ToonCraft** — Layer-based painting and onion-skin frame-by-frame animation studio.
4. **PdfCraft** — Offline PDF reader, pen annotator, document signer, merger, and page splitter.
5. **WordCraft** — Markdown notes and synced `.lrc` lyrics composer with live preview and PDF export.
6. **GridCraft** — Formula-powered CSV/spreadsheet workbench.
7. **Audio Forge & Voice** — Live waveform recorder, audio trimmer, and batch audio converter.

---

<a id="seal-grade-downloader"></a>
## Seal-Grade Universal Downloader

- **Granular Format Selection Sheet**: Inspect every available Video + Audio, Audio-Only, and Video-Only stream with codec badges (`AV1`, `VP9`, `HEVC`, `H.264`, `OPUS`, `AAC`), estimated file sizes, subtitle language picker, and `HH:MM:SS` clip range.
- **100% Account-Free Spotify Resolver**: Paste any `open.spotify.com/track/...` link or type a song name to resolve title, artist, 1:1 HD album art, play a 30-second inline preview, and download matched audio without ever signing in.
- **Instagram Multi-Item Carousel Picker**: Select individual slides or batch-download all photos and reels from carousel posts.
- **`yt-dlp` Stable & Nightly Auto-Updater**: Choose `Stable` or `Nightly` channel and schedule automatic background updates (`Every day`, `Every week`, `Every month`, `Never`) via WorkManager.

---

<a id="rust-native-core"></a>
## Rust Core + Kotlin UI Architecture (`crates/onecraft-core`)

OneCraft separates its core processing logic into a modular **Rust native crate (`onecraft_core`)** bridged via JNI (`OneCraftCoreBridge.kt`) to the **Kotlin + Jetpack Compose UI**:

```
crates/onecraft-core/
├── Cargo.toml
└── src/
    ├── lib.rs                # Unified JNI export layer (`libonecraft_core.so`)
    ├── media_core.rs         # Magic-byte validation, SHA-256, filename sanitizer & fuzzy search
    ├── title_cleaner.rs      # Smart release-tag & watermark title cleaner
    ├── lyrics_engine.rs      # Synced LRC parser & offline 6-script lyrics Romanizer
    ├── dsp_matrix.rs         # 10-band Tone Pad & log-frequency hardware EQ interpolator
    ├── downloader_planner.rs # Parallel Range chunk planner, MKV/MP4 router & URL sniffer
    └── docs_engine.rs        # Scientific math solver, GridCraft formulas, Stirling PDF & QR encoder
```

When `libonecraft_core.so` is compiled via `cargo-ndk` (done automatically in GitHub Actions CI), all 6 modules execute natively in Rust; in environments without Rust/NDK installed, `OneCraftCoreBridge` transparently falls back to bit-identical pure-Kotlin implementations with zero crashes.

---

<a id="build-from-source"></a>
## Build from Source

### 1. Standard Android Build (Kotlin UI + Gradle)
```bash
git clone https://github.com/tanmaydatta-15/OneCraft-.git
cd OneCraft-
./gradlew :app:assembleDebug
```

### 2. Test & Compile Rust Native Core (`arm64-v8a`)
```bash
cargo test --manifest-path crates/onecraft-core/Cargo.toml
rustup target add aarch64-linux-android
cargo install cargo-ndk
cd crates/onecraft-core
cargo ndk -t arm64-v8a -o ../../app/src/main/jniLibs build --release
```

### 3. Run JVM / Robolectric Tests
```bash
gradle --no-daemon :app:testDebugUnitTest
```

---

<a id="acknowledgements"></a>
## Acknowledgements & Open Source Credits

Crafted and maintained by **Tanmay Datta** (`@tanmaydatta-15`). OneCraft is licensed under the **GNU General Public License v3.0 (GPL-3.0)** and draws inspiration and open-source foundations from:

- **[ArtCraft](https://github.com/artcraft-dev)** — Unified offline-first creative & office workbench inspiration
- **[Artefact](https://github.com/Chethan616/Artefact)** — Liquid Glass surfaces, tactile spring physics & studio dock design language
- **[BitChord](https://github.com/kushagrasinghx/BitChord)** — Floating glass pill navigation, 13×9 Dynamic Tone Pad EQ & synced lyrics UX (including upstream lyrics motion credit to **binimum**)
- **[Seal](https://github.com/JunkFood02/Seal)** & **[YTDLnis](https://github.com/deniscerri/ytdlnis)** — Granular format selector, `yt-dlp` updater & downloader workflows
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)**, **[yt-dlp](https://github.com/yt-dlp/yt-dlp)** & **[youtubedl-android](https://github.com/yausername/youtubedl-android)** — Multi-route media extraction
- **[NextPlayer](https://github.com/anilbeesetti/nextplayer)** & **NextLib (`dav1d`)** — Gesture video playback & software AV1 decoding
- **[FFmpegKit full-gpl](https://github.com/arthenica/ffmpeg-kit)** — Native muxing, transcoding, AV1/HEVC/Opus/FLAC/MP3 encoding
- **AndroidX Media3, Biometric, Room, DataStore, WorkManager, Jetpack Compose, Coil & OkHttp**
