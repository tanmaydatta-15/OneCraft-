<div align="center">

<h1>O &nbsp;N &nbsp;E &nbsp;C &nbsp;R &nbsp;A &nbsp;F &nbsp;T</h1>

<p>
  <img src="assets/banner.webp" alt="OneCraft Monochrome Waveform Banner" width="640" style="border-radius: 20px;" />
</p>

<p>
  <strong>Offline-first Android Media Player, Chrome-Style Browser, PDF, Office &amp; NoteCraft Suite</strong><br/>
  <em>9-Crate Rust Core Engine (<code>crates/</code>) &nbsp;&bull;&nbsp; Kotlin &amp; Jetpack Compose Material 3 UI (<code>app/</code>)</em>
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases/latest"><img src="https://img.shields.io/badge/release-v3.0.0.47-111111?style=for-the-badge" alt="Version v3.0.0.47" /></a>
  <a href="https://tanmaydatta-15.github.io/OneCraft-/"><img src="https://img.shields.io/badge/website-GitHub%20Pages-2563EB?style=for-the-badge" alt="GitHub Pages" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-111111?style=for-the-badge" alt="GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/core-Rust%20(9%20Crates%20%7C%2049%20JNI)-CE422B?style=for-the-badge&logo=rust&logoColor=white" alt="Rust Core" />
  <img src="https://img.shields.io/badge/ui-Kotlin%20%2B%20Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose UI" />
</p>

<p>
  <img src="https://img.shields.io/badge/offline--first-100%25-34C759?style=flat-square" alt="100% Offline-First" />
  <img src="https://img.shields.io/badge/accounts-ZERO-1C1C1E?style=flat-square" alt="Zero Accounts" />
  <img src="https://img.shields.io/badge/ads%20%26%20trackers-ZERO-1C1C1E?style=flat-square" alt="Zero Ads" />
  <img src="https://img.shields.io/badge/android-API%2024%2B%20(arm64--v8a)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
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

| Home | Now Playing | Browser &amp; Downloader | Docs &amp; PdfCraft |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Now Playing](docs/screenshots/player.png) | ![Browser](docs/screenshots/browser.png) | ![Docs](docs/screenshots/docs.png) |

---

## Why OneCraft?

**OneCraft** replaces half a dozen ad-heavy utility apps with a single, self-contained, open-source Android app that works **100% offline on first launch** (even in Airplane Mode). Core parsers, planners, DSP math, PDF scroll planning, and document logic live in a **9-crate Rust workspace**, while the UI is built in pure **Kotlin + Jetpack Compose (Material 3)** with a floating glass navigation dock, dynamic color palettes, and 8 switchable waveform app icons.

---

## Feature Highlights

### 1. Media Player &amp; Synced Lyrics
- **OpenTune / NepTune-Inspired UI:** Floating glass navigation dock with detached Search orb, dynamic artwork color extraction, Liquid Glass &amp; Frosted surfaces, Pure Black AMOLED theme, and full-screen / PiP video playback.
- **Audio DSP &amp; Hi-Res Engine:** Media3 ExoPlayer with `dav1d` AV1 software fallback, 15-band Equalizer (RBJ biquad math), loudness normalization, crossfade, bit-perfect USB DAC output, and 16-bit PCM / 32-bit float precision toggle.
- **Synced Lyrics &amp; Metadata:** Time-synced lyrics with configurable animations (`Fluid`, `Karaoke`, `Focus zoom`, `Minimal`), multi-script transliteration/romanization, UTF-8 mojibake cleanup, and embedded tag/cover-art extraction.

### 2. Chrome-Style Browser &amp; `yt-dlp` Downloader
- **Multi-Tab Privacy Browser:** Chrome Material You omnibox (top or bottom address bar), built-in ad/tracker host blocklist, tracking-parameter stripper (`utm_*`, `fbclid`, `si`), incognito tabs, tab groups, reading mode, find-in-page, desktop site toggle, and a 19-item rounded `⋮` overflow menu.
- **Smart Media Detection &amp; Universal Downloader:** Detects real video pages (`/watch?v=`, `/shorts/`, `/reel/`, `youtu.be/`) and `.mp4`/`.m3u8`/`.webm` streams without false positives on homepages, backed by **NewPipeExtractor**, **yt-dlp-android**, and bundled **FFmpeg**.

### 3. PdfCraft &amp; Stirling PDF Suite (`Docs` Hub)
- **Continuous Vertical PDF Scrolling:** Smooth vertical scrolling with a Rust sliding prefetch/eviction window (`onecraft-pdf::plan_vertical_prefetch_window`), live page tracking, E-Ink high-contrast reading mode, and reading position resume.
- **Complete Offline PDF Toolbox:** Bundled offline **ML Kit OCR** (Latin + Devanagari), bounding-box text editing, PII redaction, offline PKCS12 (`.p12`/`.pfx`) signing, AES encryption, Bates stamping, N-up/booklet imposition, LCS text diff, QR watermarking, and TTS read-aloud.

### 4. Office &amp; NoteCraft
- **WordCraft (`.docx`), GridCraft (`.xlsx`/`.csv`) &amp; DeckCraft (`.pptx`):** Pure-Rust XML and formula engines supporting 20+ spreadsheet formulas, 16:9 presentation slides, and offline templates.
- **ScanCraft &amp; NoteCraft:** ML Kit Document Scanner alongside a local markdown notebook featuring a recursive-descent scientific math solver, offline extractive summarizer, tags, checklists, and PIN lock.

### 5. Auto-Update &amp; Diagnostics
- **In-App GitHub Release Updater:** Automatic version checks against GitHub Releases with clean Markdown-rendered release notes, SHA-256 verification, and pure-Rust RFC 3284 VCDIFF delta OTA support.
- **On-Device Diagnostics &amp; Crash Log:** Hardware **Codec Radar** (`MediaCodecInfo` HDR &amp; max resolution inspection), storage analytics dashboard, and an in-app `last_crash.txt` viewer under **Settings → About OneCraft**.

---

## Architecture: Rust Core + Kotlin/Compose UI

OneCraft follows a clean **Rust Engine / Compose UI** boundary: all pure domain logic, parsers, planners, and state reducers are implemented in **9 Rust crates** compiled into `libonecraft_core.so`, while `/app` hosts the Material 3 Jetpack Compose UI and Android framework integrations (`Media3`, `PDFBox`, `ML Kit`, `WebView`, `SAF`).

```text
OneCraft/
├── Cargo.toml                  # 9-crate Rust workspace + size/LTO release profile
├── rust-toolchain.toml         # Stable Rust + aarch64-linux-android + rustfmt + clippy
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
└── app/                        # Kotlin + Jetpack Compose Material 3 UI & Android platform bridge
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
| **`onecraft-storage`** | Canonical-path + `(name, size)` vault deduplicator, Docs category/MIME classifier, 30-day recycle bin, pure-Rust RFC 3284 VCDIFF delta OTA patcher &amp; iterated SHA-256 App Lock |
| **`onecraft-app-state`** | Central navigation state machine, deep-link URI/MIME router, bounded offline settings &amp; JSON backup, and media player queue/shuffle/repeat/A-B loop reducer |
| **`onecraft-core`** | Unified Android JNI `cdylib` (`libonecraft_core.so`) exposing **49 native JNI bindings** to `OneCraftCoreBridge.kt` |

---

## Building from Source

### Prerequisites
- **JDK 21** and **Android SDK** (API 35+, Android NDK for Rust cross-compilation)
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
./gradlew :app:testDebugUnitTest --tests "com.tanmaydatta.onecraft.RustCoreBridgeTest"
./gradlew :app:assembleDebug
```

> **Seamless Fallback:** When `libonecraft_core.so` is bundled under `app/src/main/jniLibs/arm64-v8a/`, all 49 domain bindings execute natively in Rust via JNI. In environments without `cargo-ndk` installed, `OneCraftCoreBridge` automatically falls back to bit-identical pure-Kotlin mirrors so Gradle builds and JVM unit tests always work out of the box.

---

## Privacy &amp; Open-Source License

- **100% Local &amp; Offline:** No cloud accounts, no analytics SDKs, no ads, and zero background telemetry.
- **License:** Licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)**. See [`LICENSE`](LICENSE) and [`ATTRIBUTION.md`](ATTRIBUTION.md) for third-party acknowledgements.
