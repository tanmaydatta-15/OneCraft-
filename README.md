<div align="center">

<h1>O &nbsp;N &nbsp;E &nbsp;C &nbsp;R &nbsp;A &nbsp;F &nbsp;T</h1>

<p>
  <img src="assets/onecraft_logo.png" alt="OneCraft Logo" width="120" style="border-radius: 26px;" />
</p>

<p><strong>An Android native offline-first PDF, Office, Media &amp; Browser Suite written in Rust with a Kotlin / Jetpack Compose UI</strong></p>

<p>
  <a href="https://github.com/tanmaydatta-15/OneCraft-/releases"><img src="https://img.shields.io/badge/version-v4.0.0-A1101D?style=for-the-badge" alt="Version v4.0.0" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-111111?style=for-the-badge" alt="GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/core-Rust%20Workspace%20(8%20Crates)-CE422B?style=for-the-badge&logo=rust&logoColor=white" alt="Rust Core" />
  <img src="https://img.shields.io/badge/ui-Kotlin%20%2B%20Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin UI" />
</p>

<p>
  <img src="https://img.shields.io/badge/accounts-ZERO-1C1C1E?style=flat-square" alt="Zero Accounts" />
  <img src="https://img.shields.io/badge/telemetry-ZERO-1C1C1E?style=flat-square" alt="Zero Telemetry" />
  <img src="https://img.shields.io/badge/ads-ZERO-1C1C1E?style=flat-square" alt="Zero Ads" />
  <img src="https://img.shields.io/badge/offline--first-100%25-34C759?style=flat-square" alt="100% Offline-First" />
</p>

</div>

---

## Architecture: Rust Core Engine + Kotlin/Jetpack Compose UI

Modeled after **Rust-engine / Compose-UI** Android native architecture, **OneCraft** separates all core domain algorithms into an **8-crate Cargo workspace (`crates/`)** compiled to a single stripped `arm64-v8a` shared library (`libonecraft_core.so`), while `/app` provides a clean Material 3 **Kotlin + Jetpack Compose** user interface and Android platform bridge (`Media3`, `PDFBox`, `ML Kit`, `WebView`, `SAF`).

```text
OneCraft/
├── Cargo.toml                 # 8-crate Rust workspace + LTO/size-optimized release profile
├── rust-toolchain.toml        # Stable Rust + aarch64-linux-android + rustfmt + clippy
├── rustfmt.toml / clippy.toml # Workspace formatting & lint configuration
├── ATTRIBUTION.md             # Open-source crate & library credits
├── crates/
│   ├── onecraft-types/        # Shared domain models, IPC DTOs & unified error types
│   ├── onecraft-pdf/          # Pure-Rust PDF 1.4 parser/writer, Bates, page ranges, duplex, LCS diff, redaction & QR
│   ├── onecraft-office/       # WordCraft DOCX XML, GridCraft formulas/CSV & DeckCraft PPTX EMU layout
│   ├── onecraft-notes/        # Scientific math parser, offline TF summarizer, tags, checklists & PIN lock
│   ├── onecraft-media/        # Magic bytes, fuzzy ranker, title cleaner, LRC/Romanizer, 10-band DSP & codec scorer
│   ├── onecraft-browser/      # Chrome omnibox URL normalizer, stream sniffer, tracker filter & chunk planner
│   ├── onecraft-storage/      # Canonical document deduplicator, extension/MIME classifier & 30-day vault expiry
│   └── onecraft-core/         # Unified Android JNI bridge cdylib -> libonecraft_core.so (35 JNI exports)
└── app/                       # Thin Kotlin + Jetpack Compose Material 3 Android UI & platform shell
```

---

## Workspace Crates Overview

| Crate | Responsibility |
| :--- | :--- |
| **`onecraft-types`** | Shared Rust domain types, JSON IPC contracts, and error definitions |
| **`onecraft-pdf`** | Pure-Rust PDF header/page/encryption inspector, minimal PDF 1.4 generator, Bates stamps, page ranges, duplex interleaving, LCS diff, redaction matcher, certificate fingerprints & QR matrix |
| **`onecraft-office`** | GridCraft formula evaluator (`=SUM`, `=AVERAGE`, `=MIN`, `=MAX`, `=COUNT`, `=IF`, `=ROUND`, `=ABS`) + RFC-4180 CSV, WordCraft DOCX XML & stats, DeckCraft non-overlapping PPTX EMU XML |
| **`onecraft-notes`** | Recursive-descent scientific math solver, offline extractive TF summarizer (`✦ Summarise`), `#tag` extractor, checklist counter & salted SHA-256 PIN lock |
| **`onecraft-media`** | Magic-byte container validator, SHA-256 verifier, fuzzy search ranker, release-tag title cleaner, LRC parser, Hangul/Devanagari/Cyrillic Romanizer, 10-band Tone Pad DSP & codec scorer |
| **`onecraft-browser`** | Multi-engine omnibox URL normalizer, direct/platform media stream sniffer, offline ad/tracker host filter, parallel HTTP Range chunk planner & MP4/MKV container router |
| **`onecraft-storage`** | Canonical-path + `(name, size)` document deduplicator, Docs category/MIME classifier & 30-day recycle bin retention |
| **`onecraft-core`** | Unified Android JNI `cdylib` (`libonecraft_core.so`) exporting all 35 native bindings to `OneCraftCoreBridge.kt` |

---

## Key Features (100% Offline-First)

- **Document Craft (`Docs` Hub):** Material 3 file hub with Android All Files Access, **PdfCraft** (E-Ink mode, Two-Page Spread, reading position resume, 4-tab toolbox, offline PKCS12 `.p12`/`.pfx` signing, bounding-box text editing, redaction, Stirling PDF tools), **WordCraft** (WYSIWYG `.docx`), **GridCraft** (`.xlsx`/`.csv` formulas), **DeckCraft** (`.pptx`), **ScanCraft** (bundled offline ML Kit OCR + scanner), and **NoteCraft**.
- **Dark OLED Media Player & Hub:** YouTube-inspired OLED watch screen with Media3 hardware decode, `dav1d` AV1 software fallback, live captions, floating miniplayer, `✦ Summarise` offline digest, watch history, and 10-band Tone Pad EQ.
- **In-App Browser & Universal Downloader:** Chrome-style multi-tab browser with tracker blocking, inline media stream sniffer, 4-step download guide, and `yt-dlp` / `NewPipeExtractor` offline download manager.

---

## Build from Source

### 1. Test & Lint the Rust Core Workspace
```bash
cargo fmt --all -- --check
cargo clippy --workspace --all-targets -- -D warnings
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

### 3. Build the Kotlin / Jetpack Compose Android APK
```bash
./gradlew :app:assembleDebug
```

When `libonecraft_core.so` is packaged in `app/src/main/jniLibs/arm64-v8a/`, every domain call runs natively in Rust via JNI. In environments without `cargo-ndk` installed, `OneCraftCoreBridge` transparently uses bit-identical pure-Kotlin fallbacks so local Gradle builds and JVM unit tests always succeed cleanly.

---

## License

OneCraft is licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)**. See [`LICENSE`](LICENSE) and [`ATTRIBUTION.md`](ATTRIBUTION.md) for full details.
