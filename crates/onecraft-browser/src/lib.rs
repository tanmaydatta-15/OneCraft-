//! OneCraft Rust Browser & Universal Downloader Engine (`onecraft-browser`)
//!
//! - `omnibox`: Chrome omnibox URL normalizer, search engine templates & tracking query stripper
//! - `adblock`: Offline ad, tracker & telemetry host/path blocker
//! - `sniffer`: Media stream detector, HLS `.m3u8` variant parser & platform URL classifier
//! - `downloader`: Parallel HTTP Range chunker, container router, format ranker & yt-dlp flag builder
//! - `tabs`: Multi-tab, incognito session & bookmark state reducer

pub mod adblock;
pub mod downloader;
pub mod omnibox;
pub mod sniffer;
pub mod tabs;

pub use adblock::{is_blocked_tracker_host, is_blocked_tracker_url};
pub use downloader::{
    build_ytdlp_cli_args, estimate_eta_seconds, plan_parallel_chunks, plan_parallel_slices_by_max,
    rank_download_formats, resolve_container_decision, resolve_output_container_name,
    DownloadFormatCandidate,
};
pub use omnibox::{extract_host, normalize_browser_url, strip_tracking_params};
pub use sniffer::{
    classify_media_platform, is_detectable_media_url, parse_hls_master_playlist, HlsVariant,
    MediaPlatform,
};
pub use tabs::{BookmarkEntry, BrowserSessionState, BrowserTabState};
