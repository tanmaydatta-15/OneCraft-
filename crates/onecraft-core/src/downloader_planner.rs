/*
 * OneCraft Rust Core — Parallel Range Chunk Planner, Container Router & Browser URL Engine
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

pub const PARALLEL_CONNECTIONS: i64 = 8;
pub const MIN_SLICE_BYTES: i64 = 512 * 1024;

/// Plans parallel HTTP Range byte slices (e.g. 4 MB max) to bypass single-stream CDN throttling.
pub fn plan_parallel_chunks(total_bytes: i64, max_slice_bytes: i64) -> Vec<(i64, i64)> {
    if total_bytes <= 0 || max_slice_bytes <= 0 {
        return Vec::new();
    }
    let ideal = (total_bytes + PARALLEL_CONNECTIONS - 1) / PARALLEL_CONNECTIONS;
    let slice_size = max_slice_bytes.min(MIN_SLICE_BYTES.max(ideal));
    let mut ranges = Vec::new();
    let mut start = 0i64;
    while start < total_bytes {
        let end = (total_bytes - 1).min(start + slice_size - 1);
        ranges.push((start, end));
        start = end + 1;
    }
    ranges
}

/// Resolves optimal output container (`"MKV"` vs requested container) so HEVC + Opus muxes losslessly.
pub fn resolve_output_container(
    requested_container: &str,
    preset_ext: &str,
    video_codec_badge: Option<&str>,
    audio_codec_badge: Option<&str>,
    audio_ext: Option<&str>,
) -> String {
    if preset_ext.eq_ignore_ascii_case("mkv") || requested_container.eq_ignore_ascii_case("mkv") {
        return "MKV".to_string();
    }
    let is_hevc = video_codec_badge
        .map(|v| v.eq_ignore_ascii_case("HEVC") || v.eq_ignore_ascii_case("H.265"))
        .unwrap_or(false);
    let is_opus = audio_codec_badge
        .map(|a| a.eq_ignore_ascii_case("OPUS"))
        .unwrap_or(false)
        || audio_ext
            .map(|e| e.eq_ignore_ascii_case("opus") || e.eq_ignore_ascii_case("webm"))
            .unwrap_or(false);
    if is_hevc && is_opus {
        "MKV".to_string()
    } else {
        requested_container.to_ascii_uppercase()
    }
}

/// Normalizes user input in the in-app browser address bar into a full HTTPS URL or YouTube search URL.
pub fn normalize_browser_address(raw: &str) -> String {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return "https://m.youtube.com".to_string();
    }
    let lower = trimmed.to_ascii_lowercase();
    if lower.starts_with("http://") || lower.starts_with("https://") {
        return trimmed.to_string();
    }
    if trimmed.contains('.') && !trimmed.contains(' ') {
        return format!("https://{}", trimmed);
    }
    format!(
        "https://m.youtube.com/results?search_query={}",
        percent_encode_query(trimmed)
    )
}

/// Detects downloadable video/audio streams or supported video watch pages.
pub fn is_detectable_media_url(url: &str) -> bool {
    let trimmed = url.trim();
    if trimmed.is_empty() {
        return false;
    }
    let lower = trimmed.to_ascii_lowercase();
    let path_only = lower.split('?').next().unwrap_or(&lower);
    let direct_exts = [".mp4", ".m3u8", ".mpd", ".webm", ".m4a", ".mp3"];
    if direct_exts.iter().any(|ext| path_only.ends_with(ext)) {
        return true;
    }
    lower.contains("youtube.com/watch?v=")
        || lower.contains("youtube.com/shorts/")
        || lower.contains("youtu.be/")
        || lower.contains("dailymotion.com/video/")
        || lower.contains("instagram.com/reel/")
        || lower.contains("instagram.com/p/")
        || (lower.contains("tiktok.com/") && lower.contains("/video/"))
        || is_vimeo_video_url(&lower)
}

fn is_vimeo_video_url(lower: &str) -> bool {
    if let Some(idx) = lower.find("vimeo.com/") {
        let rest = &lower[idx + "vimeo.com/".len()..];
        let first_seg = rest.split(['/', '?', '#']).next().unwrap_or("");
        return !first_seg.is_empty() && first_seg.bytes().all(|b| b.is_ascii_digit());
    }
    false
}

fn percent_encode_query(input: &str) -> String {
    let mut out = String::with_capacity(input.len() * 2);
    for b in input.bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(b as char);
            }
            b' ' => out.push('+'),
            _ => out.push_str(&format!("%{:02X}", b)),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn plans_chunks_covering_entire_file() {
        let chunks = plan_parallel_chunks(10 * 1024 * 1024, 4 * 1024 * 1024);
        assert!(!chunks.is_empty());
        assert_eq!(chunks.first().unwrap().0, 0);
        assert_eq!(chunks.last().unwrap().1, 10 * 1024 * 1024 - 1);
    }

    #[test]
    fn routes_hevc_plus_opus_to_mkv() {
        assert_eq!(
            resolve_output_container("MP4", "mp4", Some("HEVC"), Some("OPUS"), None),
            "MKV"
        );
        assert_eq!(
            resolve_output_container("MP4", "mp4", Some("H.264"), Some("AAC"), None),
            "MP4"
        );
    }

    #[test]
    fn normalizes_and_sniffs_browser_urls() {
        assert_eq!(normalize_browser_address("vimeo.com/12345"), "https://vimeo.com/12345");
        assert!(is_detectable_media_url("https://vimeo.com/12345"));
        assert!(is_detectable_media_url("https://cdn.site.com/stream/master.m3u8?k=1"));
        assert!(!is_detectable_media_url("https://example.com/about"));
    }
}
