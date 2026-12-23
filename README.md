<div align="center">

<h1>O &nbsp;N &nbsp;E &nbsp;C &nbsp;R &nbsp;A &nbsp;F &nbsp;T</h1>

<p>
  <img src="assets/banner.webp" alt="OneCraft Monochrome Hexagon Craft Banner" width="680" style="border-radius: 20px;" />
</p>

<p>
  <strong>100% Offline-First Android Media Player, Chrome-Style Browser, PDF Studio &amp; Productivity Suite</strong><br/>
  <em>9-Crate Rust Core Engine (<code>crates/</code>) &nbsp;&bull;&nbsp; Kotlin &amp; Jetpack Compose Material 3 Liquid Glass UI (<code>app/</code>)</em>
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases/latest"><img src="https://img.shields.io/badge/release-v3.0.0%20(build%2023)-111111?style=for-the-badge" alt="Version v3.0.0" /></a>
  <a href="https://tanmaydatta-15.github.io/OneCraft-/"><img src="https://img.shields.io/badge/website-GitHub%20Pages-2563EB?style=for-the-badge" alt="GitHub Pages" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-111111?style=for-the-badge" alt="GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/core-Rust%20(9%20Crates%20%7C%2049%20JNI)-CE422B?style=for-the-badge&logo=rust&logoColor=white" alt="Rust Core" />
  <img src="https://img.shields.io/badge/ui-Kotlin%20%2B%20Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose UI" />
</p>

<p>
  <img src="https://img.shields.io/badge/offline--first-100%25-34C759?style=flat-square" alt="100% Offline-First" />
  <img src="https://img.shields.io/badge/accounts-ZERO-1C1C1E?style=flat-square" alt="Zero Accounts" />
  <img src="https://img.shields.io/badge/ads%20%26%20trackers-ZERO-1C1C1E?style=flat-square" alt="Zero Ads" />
  <img src="https://img.shields.io/badge/android-API%2024%E2%80%9336%2B%20(arm64--v8a)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24-36+" />
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases/latest"><strong>Download Latest APK</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="https://tanmaydatta-15.github.io/OneCraft-/"><strong>Visit GitHub Pages</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="https://github.com/tanmaydatta-15/OneCraft-/issues"><strong>Report an Issue</strong></a>
</p>

</div>

---

## Screenshots

| Home | Now Playing | PDF Studio | Tools Hub |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Now Playing](docs/screenshots/player.png) | ![PDF Studio](docs/screenshots/pdf.png) | ![Tools Hub](docs/screenshots/tools.png) |

---

## Why OneCraft?

**OneCraft v3.0.0** replaces half a dozen ad-heavy utility apps with a single, self-contained, open-source Android app that works **100% offline on first launch** (even in Airplane Mode). Core parsers, planners, DSP math, PDF scroll planning, and document logic live in a **9-crate Rust workspace**, while the UI is built in **Kotlin + Jetpack Compose (Material 3)** with a floating Liquid Glass dock (`Home` · `PDF` · `Browser` · `Tools`) paired with a detached circular `Search` orb, reactive Material You & artwork theming, and 8 switchable hexagon-crest app icons.

---

## Feature Highlights

### 1. Liquid Glass Media Player & Synced Lyrics
- **Floating Glass Navigation Shell:** Live `RenderEffect` frosted glass bottom pill dock, detached circular Search orb, high-opacity MiniPlayer, Pure Black AMOLED mode, reactive Material You / artwork color extraction, and Outfit typography.
- **Audio DSP & Hi-Res Pipeline:** Media3 ExoPlayer with `dav1d` AV1 software fallback, 15-band Equalizer (RBJ biquad math), loudness normalization, crossfade, live `FormatDetails` & `SignalPath` codec/bitrate readout, and 16-bit PCM / 32-bit float precision toggle.
- **Synced Lyrics & Auto-Tagging:** Direct embedded `USLT` / `SYLT` / MP4 `©lyr` lyrics extraction with smooth karaoke/focus animations, multi-script transliteration, UTF-8 mojibake cleanup, and 1-click tag/cover-art cleanup.

### 2. Chrome-Style Browser & `yt-dlp` Downloader
- **Multi-Tab Privacy Browser:** Chrome Material You omnibox (top or bottom bar), built-in ad/tracker host blocklist, tracking-parameter stripper (`utm_*`, `fbclid`, `si`), incognito tabs, tab groups, reading mode, find-in-page, desktop site toggle, and a full `⋮` overflow menu.
- **Smart Media Detection & Universal Downloader:** Accurately detects real video watch pages (`/watch?v=`, `/shorts/`, `/reel/`, `youtu.be/`) and `.mp4`/`.m3u8`/`.webm` streams without homepage false positives, powered by **NewPipeExtractor**, **yt-dlp-android**, HTTP Range resume, and bundled **FFmpeg**.

### 3. PDF Studio & Stirling PDF Toolkit (`PDF` Hub)
- **Focused PDF Discovery & Reader:** Automatic MediaStore + `Downloads/` + persistent Storage Access Framework (`OpenDocumentTree`) folder scanning, continuous vertical scrolling powered by `onecraft-pdf`, E-Ink high-contrast mode, and reading position resume.
- **Complete Offline PDF & Document Toolbox:** Bundled offline **ML Kit OCR** (Latin + Devanagari), bounding-box text editing, PII redaction, offline PKCS12 (`.p12`/`.pfx`) signing, AES encryption, Bates stamping, N-up/booklet imposition, LCS visual diff (`PdfCompare`), QR watermarking, TTS read-aloud, plus **WordCraft (`.docx`)**, **GridCraft (`.xlsx`/`.csv`)**, **DeckCraft (`.pptx`)**, **ScanCraft**, and **NoteCraft**.

### 4. Dedicated Tools Hub
- **Media & Utility Suite:** Video Converter (`AUTO` hardware-aware codec resolution with Media3 Transformer + FFmpeg fallback), Audio Extractor, Image Compressor, Downloads Manager, 15-Band Equalizer, Hardware **Codec Radar**, and **Storage Analytics**.

### 5. Auto-Update & On-Device Diagnostics
- **GitHub Release Updater & Crash Log:** Automatic version checks against GitHub Releases with Markdown release notes, SHA-256 verification, pure-Rust RFC 3284 VCDIFF delta OTA patching, and an automatic startup crash dialog backed by `filesDir/last_crash.txt` (plus inspection in **Settings → About OneCraft**).

---

## Architecture: Rust Core + Kotlin/Compose UI

OneCraft follows a strict **Rust Engine / Compose UI** boundary: all pure domain logic, parsers, planners, and state reducers reside in **9 Rust crates** compiled into `libonecraft_core.so`, while `/app` hosts the Material 3 Liquid Glass Jetpack Compose UI and Android framework integrations (`Media3`, `PDFBox`, `ML Kit`, `WebView`, `SAF`).

```text
OneCraft/
├── Cargo.toml                  # 9-crate Rust workspace + size/LTO release profile
├── rust-toolchain.toml         # Stable Rust + aarch64-linux-android + rustfmt + clippy
├── docs/                       # Release banner & 4 dark-bezel UI showcase mockups
├── .github/workflows/          # Rust tests, cargo-ndk arm64-v8a cross-compile & Gradle CI
├── crates/
│   ├── onecraft-types/         # Shared domain models, IPC DTOs & error definitions
│   ├── onecraft-pdf/           # PDF 1.4–1.7 parser/writer, vertical scroll window, PageDeck, N-up, PII redaction, diff & QR
│   ├── onecraft-office/        # WordCraft DOCX XML, GridCraft 20+ formulas/CSV/XLSX XML, DeckCraft PPTX EMU & templates
│   ├── onecraft-notes/         # Scientific math parser, offline TF summarizer, tags, checklists & PIN lock
│   ├── onecraft-media/         # Video/media planner, MP4/FLAC/ID3 parsers, fuzzy ranker, 6-script lyrics, biquad DSP & codecs
│   ├── onecraft-browser/       # Omnibox normalizer, tracker stripper, adblock, HLS sniffer, downloader planner & tabs
│   ├── onecraft-storage/       # Vault deduplicator, MIME classifier, RFC 3284 VCDIFF OTA patcher & App Lock
│   ├── onecraft-app-state/     # Navigation router, deep-link resolver, offline settings & media player queue state
│   └── onecraft-core/          # Unified Android JNI bridge cdylib -> libonecraft_core.so (49 JNI exports)
└── app/                        # Kotlin + Jetpack Compose Material 3 Liquid Glass UI & Android platform bridge
```

### Rust Workspace Crates

| Crate | Core Responsibilities |
| :--- | :--- |
| **`onecraft-types`** | Shared Rust domain models, serialization DTOs, and unified error types |
| **`onecraft-pdf`** | Pure-Rust PDF 1.4–1.7 inspector &amp; multi-page writer, vertical scroll prefetch/eviction planner, `PageDeck`, Bates stamps, N-up/booklet imposition, ISO 32000 permissions, PII redaction, LCS diff, QR matrix encoder &amp; reader state |
| **`onecraft-office`** | GridCraft 20+ formula evaluator + multi-pass dependency solver + RFC-4180 CSV + XLSX XML, WordCraft AST &amp; DOCX XML, DeckCraft 16:9 PPTX EMU XML &amp; offline templates |
| **`onecraft-notes`** | Recursive-descent scientific math solver, offline extractive TF summarizer (`✦ Summarise`), `#tag` extractor, checklist counter &amp; salted SHA-256 PIN lock |
| **`onecraft-media`** | Media dimension/bitrate/savings estimator &amp; FFmpeg plan builder, magic-byte validator, MP4/FLAC/ID3/PNG parsers, SHA-256 verifier, fuzzy ranker, title cleaner, LRC/SRT-to-VTT, 6-script Romanizer, RBJ biquad DSP &amp; codec scoring |
| **`onecraft-browser`** | Multi-engine omnibox normalizer, privacy tracking-param stripper, offline ad/tracker blocklist, HLS master playlist sniffer, parallel HTTP Range chunker, `yt-dlp` planner &amp; multi-tab reducer |
| **`onecraft-storage`** | Canonical-path + `(name, size)` vault deduplicator, PDF/Docs category &amp; MIME classifier, 30-day recycle bin, pure-Rust RFC 3284 VCDIFF delta OTA patcher &amp; iterated SHA-256 App Lock |
| **`onecraft-app-state`** | Central navigation state machine, deep-link URI/MIME router, bounded offline settings &amp; JSON backup, and media player queue/shuffle/repeat/A-B loop reducer |
| **`onecraft-core`** | Unified Android JNI `cdylib` (`libonecraft_core.so`) exposing **49 native JNI bindings** to `OneCraftCoreBridge.kt` |

---

## Building from Source

### Prerequisites
- **JDK 21** and **Android SDK** (`compileSdk 36`, `targetSdk 36`, `minSdk 24`, Android NDK for Rust cross-compilation)
- **Rust stable toolchain** (`rustup`) + `cargo-ndk` (optional for local Kotlin-only builds)

### 1. Run Rust Workspace Unit Tests
```bash
cargo test --workspace
```

### 2. Cross-Compile `libonecraft_core.so` (`arm64-v8a`)
```bash
rustup target add aarch64-linux-android
cargo install cargo-ndk --locked
cargo ndk -t arm64-v8a -o app/src/main/jniLibs build \
  --manifest-path crates/onecraft-core/Cargo.toml \
  --release
```

### 3. Build &amp; Test the Android App
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

> **Seamless Fallback:** When `libonecraft_core.so` is bundled under `app/src/main/jniLibs/arm64-v8a/`, all 49 domain bindings execute natively in Rust via JNI. In environments without `cargo-ndk` installed, `OneCraftCoreBridge` automatically falls back to bit-identical pure-Kotlin mirrors so Gradle builds and JVM unit tests always work out of the box.

---

## Privacy &amp; Open-Source License

- **100% Local &amp; Offline:** No cloud accounts, no analytics SDKs, no ads, and zero background telemetry.
- **License:** Licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)**. See [`LICENSE`](LICENSE) and [`ATTRIBUTION.md`](ATTRIBUTION.md) for third-party acknowledgements.
