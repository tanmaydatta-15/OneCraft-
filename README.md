<div align="center">

<h1>O &nbsp;N &nbsp;E &nbsp;C &nbsp;R &nbsp;A &nbsp;F &nbsp;T</h1>

<p>
  <img src="assets/onecraft_logo.png" alt="OneCraft Logo" width="128" style="border-radius: 28px;" />
</p>

<p>
  <strong>Offline-first Android PDF, Office, Video Converter, Media Player &amp; Browser Suite</strong><br/>
  <em>9-Crate Rust Core Engine (<code>crates/</code>) &nbsp;&bull;&nbsp; Kotlin &amp; Jetpack Compose Material 3 UI (<code>app/</code>)</em>
</p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases"><img src="https://img.shields.io/badge/release-v4.1.0-A1101D?style=for-the-badge" alt="Version v4.1.0" /></a>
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

</div>

---

## Why OneCraft?

**OneCraft** replaces half a dozen ad-heavy utility apps with a single, self-contained, open-source Android app that works **100% offline on first launch** (even in Airplane Mode). Core parsers, converters, DSP math, PDF layout/scroll planning, and document logic live in a **9-crate Rust workspace**, while the UI is built in pure **Kotlin + Jetpack Compose (Material 3)**.

---

## Feature Highlights

### 1. Offline Video Converter & Media Converter Studio
- **Rust Conversion Planner (`onecraft-media::converter`):** Real-time even-dimension aspect-ratio scaling, container/codec compatibility normalization, output file size & storage savings estimation, and full FFmpeg CLI plan generation.
- **Hardware + FFmpeg Execution:** Uses Android **Media3 Transformer** for hardware-accelerated H.264/HEVC MP4 fast-paths and bundled **FFmpeg** for MKV, WebM, AV1, VP9, lossless stream-copy remuxing, clipping/trimming, FPS caps (`24`/`30`/`60`), rotation (`0°`/`90°`/`180°`/`270°`), and audio muting.
- **Zero-Permission Media Picking:** Uses Android's `PickVisualMedia` system picker alongside quick-pick chips for on-device videos, plus one-tap **Audio Extractor** (`Opus`, `FLAC`, `M4A`, `MP3`) and **Batch Photo Converter** (`WebP`, `JPEG`, `PNG`).

### 2. PdfCraft Studio & Document Craft (`Docs` Hub)
- **Continuous Vertical PDF Scrolling:** Smooth vertical scrolling by default for both single-page and two-page spreads (no clunky prev/next page buttons), powered by a Rust sliding prefetch/eviction window (`onecraft-pdf::plan_vertical_prefetch_window`), live scroll page tracking, a right-edge vertical progress thumb, and tap-to-jump page navigation.
- **Complete Offline PDF Toolbox:** Bundled offline **ML Kit OCR** (Latin + Devanagari), E-Ink reading mode, reading position resume, bounding-box text editing, PII redaction, offline PKCS12 (`.p12`/`.pfx`) signing, AES encryption, Bates stamping, N-up/booklet imposition, LCS text diff, QR watermarking, and TTS read-aloud.
- **Full Offline Office Suite:** **WordCraft** (`.docx`), **GridCraft** (`.xlsx`/`.csv` with 20+ Rust formulas), **DeckCraft** (`.pptx` 16:9 EMU XML), **ScanCraft** (ML Kit Document Scanner), and **NoteCraft** (scientific math solver & offline extractive summarizer).

### 3. Dark OLED Media Player & Audio Engine
- **YouTube-Inspired OLED Watch Screen:** Hardware Media3 playback with `dav1d` AV1 software fallback, live captions (`SRT`/`VTT`), chapters, floating Picture-in-Picture & corner miniplayer, and `✦ Summarise` offline digest.
- **Audio DSP & Synced Lyrics:** 10-band Tone Pad EQ (RBJ biquad math in Rust), 15 presets, 6-script offline lyrics transliteration/romanization, and local library management.

### 4. Privacy Browser & Universal Media Downloader
- **Chrome-Style Multi-Tab Browser:** Built-in tracker/ad host blocklist, tracking-parameter stripper (`utm_*`, `fbclid`, `si`), inline HLS/media stream sniffer, and interactive 4-step download guide.
- **Universal Offline Downloader:** Combined **NewPipeExtractor** and **yt-dlp-android** format selector with rename, cover art embedding, and local queue management.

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
│   ├── onecraft-media/         # Video Converter planner, MP4/FLAC/ID3 parsers, fuzzy ranker, 6-script lyrics, biquad DSP & codecs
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
| **`onecraft-pdf`** | Pure-Rust PDF 1.4–1.7 inspector & multi-page writer, vertical scroll prefetch/eviction planner, `PageDeck`, Bates stamps, N-up/booklet imposition, ISO 32000 permissions, PII redaction, LCS diff, QR matrix encoder & reader state |
| **`onecraft-office`** | GridCraft 20+ formula evaluator + multi-pass dependency solver + RFC-4180 CSV + XLSX XML, WordCraft AST & DOCX XML, DeckCraft 16:9 PPTX EMU XML & offline templates |
| **`onecraft-notes`** | Recursive-descent scientific math solver, offline extractive TF summarizer (`✦ Summarise`), `#tag` extractor, checklist counter & salted SHA-256 PIN lock |
| **`onecraft-media`** | **Video Converter** dimension/bitrate/savings estimator & FFmpeg plan builder, magic-byte validator, MP4/FLAC/ID3/PNG parsers, SHA-256 verifier, fuzzy ranker, title cleaner, LRC/SRT-to-VTT, 6-script Romanizer, RBJ biquad DSP & codec scoring |
| **`onecraft-browser`** | Multi-engine omnibox normalizer, privacy tracking-param stripper, offline ad/tracker blocklist, HLS master playlist sniffer, parallel HTTP Range chunker, `yt-dlp` planner & multi-tab reducer |
| **`onecraft-storage`** | Canonical-path + `(name, size)` vault deduplicator, Docs category/MIME classifier, 30-day recycle bin, pure-Rust RFC 3284 VCDIFF delta OTA patcher & iterated SHA-256 App Lock |
| **`onecraft-app-state`** | Central navigation state machine, deep-link URI/MIME router, bounded offline settings & JSON backup, and media player queue/shuffle/repeat/A-B loop reducer |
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

### 3. Build & Test the Android App
```bash
./gradlew :app:testDebugUnitTest --tests "com.tanmaydatta.onecraft.RustCoreBridgeTest"
./gradlew :app:assembleDebug
```

> **Seamless Fallback:** When `libonecraft_core.so` is bundled under `app/src/main/jniLibs/arm64-v8a/`, all 49 domain bindings execute natively in Rust via JNI. In environments without `cargo-ndk` installed, `OneCraftCoreBridge` automatically falls back to bit-identical pure-Kotlin mirrors so Gradle builds and JVM unit tests always work out of the box.

---

## Privacy & Open-Source License

- **100% Local & Offline:** No cloud accounts, no analytics SDKs, no ads, and zero background telemetry.
- **License:** Licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)**. See [`LICENSE`](LICENSE) and [`ATTRIBUTION.md`](ATTRIBUTION.md) for third-party acknowledgements.
