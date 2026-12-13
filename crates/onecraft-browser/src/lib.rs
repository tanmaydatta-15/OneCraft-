//! OneCraft Rust Browser & Downloader Planner Engine (`onecraft-browser`)
//! - Chrome-style omnibox URL normalizer with configurable search engine
//! - Media stream & video host URL sniffer (`.mp4`, `.m3u8`, `.mpd`, YouTube, Vimeo, IG, TikTok, X, Reddit)
//! - Offline ad/tracker hostname blocklist matcher
//! - Parallel HTTP Range chunk planner & MP4/MKV container decision router

use onecraft_types::{ChunkRange, ContainerDecision};

const TRACKER_SUFFIXES: &[&str] = &[
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "google-analytics.com",
    "googletagmanager.com",
    "facebook.net",
    "connect.facebook.net",
    "ads-twitter.com",
    "scorecardresearch.com",
    "taboola.com",
    "outbrain.com",
    "adnxs.com",
    "criteo.com",
    "amazon-adsystem.com",
    "hotjar.com",
    "mixpanel.com",
    "segment.io",
];

/// Normalize Chrome omnibox input into a valid `https://` URL or search engine query URL.
pub fn normalize_browser_url(raw: &str, search_engine: &str) -> String {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return "https://duckduckgo.com".to_string();
    }
    let lower = trimmed.to_ascii_lowercase();
    if lower.starts_with("http://")
        || lower.starts_with("https://")
        || lower.starts_with("about:")
        || lower.starts_with("onecraft://")
    {
        return trimmed.to_string();
    }
    if !trimmed.contains(' ') && trimmed.contains('.') {
        return format!("https://{trimmed}");
    }
    let encoded = percent_encode_query(trimmed);
    match search_engine.trim().to_ascii_lowercase().as_str() {
        "google" => format!("https://www.google.com/search?q={encoded}"),
        "bing" => format!("https://www.bing.com/search?q={encoded}"),
        "brave" => format!("https://search.brave.com/search?q={encoded}"),
        "startpage" => format!("https://www.startpage.com/do/search?q={encoded}"),
        _ => format!("https://duckduckgo.com/?q={encoded}"),
    }
}

/// Detect whether a URL points directly to a downloadable media stream or supported video host.
pub fn is_detectable_media_url(url: &str) -> bool {
    let lower = url.trim().to_ascii_lowercase();
    if lower.is_empty() {
        return false;
    }
    let direct_ext = [
        ".mp4", ".m3u8", ".mpd", ".webm", ".mkv", ".mov", ".mp3", ".m4a", ".opus", ".flac", ".ogg",
    ];
    if direct_ext.iter().any(|ext| lower.contains(ext)) {
        return true;
    }
    let media_hosts = [
        "youtube.com/watch",
        "youtu.be/",
        "youtube.com/shorts/",
        "music.youtube.com/watch",
        "vimeo.com/",
        "instagram.com/reel/",
        "instagram.com/p/",
        "tiktok.com/",
        "x.com/",
        "twitter.com/",
        "reddit.com/r/",
        "soundcloud.com/",
        "dailymotion.com/video/",
        "twitch.tv/videos/",
    ];
    media_hosts.iter().any(|h| lower.contains(h))
}

/// Check if a hostname matches the built-in offline ad/tracker blocklist.
pub fn is_blocked_tracker_host(host: &str) -> bool {
    let cleaned = host
        .trim()
        .to_ascii_lowercase()
        .trim_start_matches("https://")
        .trim_start_matches("http://")
        .split('/')
        .next()
        .unwrap_or("")
        .split(':')
        .next()
        .unwrap_or("")
        .to_string();
    if cleaned.is_empty() {
        return false;
    }
    TRACKER_SUFFIXES
        .iter()
        .any(|suffix| cleaned == *suffix || cleaned.ends_with(&format!(".{suffix}")))
}

/// Plan parallel HTTP Range chunks given connection count.
pub fn plan_parallel_chunks(
    total_bytes: u64,
    connections: usize,
    min_chunk_bytes: u64,
) -> Vec<ChunkRange> {
    if total_bytes == 0 {
        return Vec::new();
    }
    let min_c = min_chunk_bytes.max(64 * 1024);
    let max_by_size = (total_bytes / min_c).max(1) as usize;
    let count = connections.clamp(1, 16).min(max_by_size);
    let chunk_size = total_bytes / count as u64;
    let mut ranges = Vec::with_capacity(count);
    for i in 0..count {
        let start = i as u64 * chunk_size;
        let end = if i + 1 == count {
            total_bytes - 1
        } else {
            ((i + 1) as u64 * chunk_size) - 1
        };
        ranges.push(ChunkRange {
            index: i,
            start,
            end,
        });
    }
    ranges
}

/// Plan parallel slices capped by `max_slice_bytes` (returns flat `[start0, end0, start1, end1, ...]`).
pub fn plan_parallel_slices_by_max(total_bytes: u64, max_slice_bytes: u64) -> Vec<u64> {
    if total_bytes == 0 {
        return Vec::new();
    }
    let slice = max_slice_bytes.max(256 * 1024);
    let mut out = Vec::new();
    let mut start = 0u64;
    while start < total_bytes {
        let end = (start.saturating_add(slice) - 1).min(total_bytes - 1);
        out.push(start);
        out.push(end);
        start = end.saturating_add(1);
    }
    out
}

/// Select the optimal offline container (`MP4` vs `MKV`) for a video + audio codec pair.
pub fn resolve_container_decision(video_codec: &str, audio_codec: &str) -> ContainerDecision {
    let vc = video_codec.to_ascii_lowercase();
    let ac = audio_codec.to_ascii_lowercase();
    let mp4_safe_video = vc.is_empty()
        || vc.contains("avc")
        || vc.contains("h264")
        || vc.contains("hevc")
        || vc.contains("h265")
        || vc.contains("av1")
        || vc.contains("av01");
    let mp4_safe_audio = ac.is_empty()
        || ac.contains("aac")
        || ac.contains("mp4a")
        || ac.contains("m4a")
        || ac.contains("mp3");
    if mp4_safe_video && mp4_safe_audio {
        ContainerDecision {
            container: "MP4".to_string(),
            extension: "mp4".to_string(),
            requires_remux: false,
            reason: "MP4 natively supports thumbnail embedding and Media3 playback".to_string(),
        }
    } else {
        ContainerDecision {
            container: "MKV".to_string(),
            extension: "mkv".to_string(),
            requires_remux: true,
            reason: "MKV preserves VP9/Opus/FLAC streams without quality loss".to_string(),
        }
    }
}

/// Resolve output container name matching `HybridExtractionRouter`.
pub fn resolve_output_container_name(
    requested: &str,
    preset_ext: &str,
    video_codec: &str,
    audio_codec: &str,
    audio_ext: &str,
) -> String {
    let req = requested.trim().to_ascii_uppercase();
    if req == "MKV" || req == "WEBM" || req == "MP4" || req == "M4A" || req == "MP3" || req == "OPUS" || req == "FLAC" {
        return req;
    }
    let p_ext = preset_ext.trim().to_ascii_lowercase();
    if matches!(p_ext.as_str(), "mp3" | "m4a" | "opus" | "flac" | "ogg") {
        return p_ext.to_ascii_uppercase();
    }
    let a_ext = audio_ext.trim().to_ascii_lowercase();
    if a_ext == "opus" || a_ext == "webm" {
        return "MKV".to_string();
    }
    resolve_container_decision(video_codec, audio_codec).container
}

fn percent_encode_query(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for b in s.bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(b as char);
            }
            b' ' => out.push('+'),
            other => out.push_str(&format!("%{other:02X}")),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn omnibox_sniffer_tracker_and_chunks() {
        assert_eq!(
            normalize_browser_url("example.com", "DuckDuckGo"),
            "https://example.com"
        );
        assert_eq!(
            normalize_browser_url("rust android", "Google"),
            "https://www.google.com/search?q=rust+android"
        );
        assert_eq!(
            normalize_browser_url("rust android", "DuckDuckGo"),
            "https://duckduckgo.com/?q=rust+android"
        );
        assert!(is_detectable_media_url("https://cdn.example.com/video/stream.m3u8?token=1"));
        assert!(is_detectable_media_url("https://youtu.be/dQw4w9WgXcQ"));
        assert!(!is_detectable_media_url("https://example.com/about"));

        assert!(is_blocked_tracker_host("pagead2.googlesyndication.com"));
        assert!(!is_blocked_tracker_host("github.com"));

        let slices = plan_parallel_slices_by_max(1_000_000, 300_000);
        assert_eq!(slices.len(), 8);
        assert_eq!(slices[0], 0);
        assert_eq!(*slices.last().unwrap(), 999_999);
    }

    #[test]
    fn container_routing() {
        assert_eq!(
            resolve_output_container_name("AUTO", "mp4", "avc1", "mp4a", "m4a"),
            "MP4"
        );
        assert_eq!(
            resolve_output_container_name("AUTO", "mp4", "vp9", "opus", "webm"),
            "MKV"
        );
    }
}
