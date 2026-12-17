# Attribution & Open Source Licenses

**OneCraft** is free, 100% offline-first open-source software licensed under the **GNU General Public License v3.0 (GPL-3.0-only)**.

See `THIRD_PARTY_NOTICES.md` for complete third-party license details.

## UI Architecture & Typography
- **OpenTune** (`https://github.com/justshivv/Opentune`, GPL-3.0) — Complete Jetpack Compose Material 3 UI architecture, Light / Dark / Pure Black AMOLED + cover-art dynamic palette extraction, Liquid Glass / Frosted Haze surfaces, spring-physics `BottomSheet`, `PageMotion`, wavy `PlayerButtons`, wavy `MiniPlayer`, 7 switchable player layouts, synced lyrics + image card sharing, and unified screen hierarchy.
- **Echo Motion Effects** — Turntable vinyl, cassette reels, radial cover glow, and spring-driven motion physics respecting reduced-motion accessibility.
- **Outfit Font** (`outfit.ttf`) — SIL Open Font License 1.1 (OFL-1.1).

## Rust Core Workspace (`crates/*`)
- **serde / serde_json** — Dual-licensed Apache-2.0 / MIT
- **sha2** (RustCrypto) — Dual-licensed Apache-2.0 / MIT
- **jni** (`jni-rs`) — Dual-licensed Apache-2.0 / MIT

## Android Platform, Audio DSP, Downloader & Document Engines (`app/`)
- **Jetpack Compose & Material 3**, **AndroidX Media3**, **Room**, **DataStore**, **WorkManager**, **Biometric**, **Palette** — Apache-2.0
- **AutoEq Curves** (`jaakkopasanen/AutoEq`, MIT) — Offline 15-band headphone EQ catalog
- **PDFBox-Android** — Apache-2.0
- **ML Kit Bundled Text Recognition & Document Scanner** — Google ML Kit Terms
- **Coil** & **OkHttp** — Apache-2.0
- **NewPipeExtractor** — GPL-3.0
- **yt-dlp** & **youtubedl-android** — Unlicense / GPL-3.0
- **PdfCraft for Android** (`bearcraft-studios/pdfcraft-android`) — Multi-crate Rust core engine architecture
- **Stirling-PDF** (`Stirling-Tools/Stirling-PDF`) — Offline PDF toolbox workflow inspiration
