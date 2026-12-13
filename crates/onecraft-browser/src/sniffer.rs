//! Media stream URL sniffer, platform classifier, and HLS `.m3u8` master playlist variant parser.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub enum MediaPlatform {
    YouTube,
    Spotify,
    Instagram,
    TikTok,
    Vimeo,
    XTwitter,
    Reddit,
    SoundCloud,
    Twitch,
    DirectStream,
    GenericWeb,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct HlsVariant {
    pub bandwidth: u64,
    pub width: u32,
    pub height: u32,
    pub codecs: String,
    pub url: String,
}

/// Classify a URL into its supported extraction platform.
pub fn classify_media_platform(url: &str) -> MediaPlatform {
    let lower = url.trim().to_ascii_lowercase();
    if lower.contains("youtube.com/") || lower.contains("youtu.be/") {
        MediaPlatform::YouTube
    } else if lower.contains("open.spotify.com/") {
        MediaPlatform::Spotify
    } else if lower.contains("instagram.com/") {
        MediaPlatform::Instagram
    } else if lower.contains("tiktok.com/") {
        MediaPlatform::TikTok
    } else if lower.contains("vimeo.com/") {
        MediaPlatform::Vimeo
    } else if lower.contains("x.com/") || lower.contains("twitter.com/") {
        MediaPlatform::XTwitter
    } else if lower.contains("reddit.com/") || lower.contains("v.redd.it/") {
        MediaPlatform::Reddit
    } else if lower.contains("soundcloud.com/") {
        MediaPlatform::SoundCloud
    } else if lower.contains("twitch.tv/") {
        MediaPlatform::Twitch
    } else if is_direct_media_extension(&lower) {
        MediaPlatform::DirectStream
    } else {
        MediaPlatform::GenericWeb
    }
}

fn is_direct_media_extension(lower: &str) -> bool {
    [
        ".mp4", ".m3u8", ".mpd", ".webm", ".mkv", ".mov", ".mp3", ".m4a", ".opus", ".flac", ".ogg",
    ]
    .iter()
    .any(|ext| lower.contains(ext))
}

/// Detect whether a URL points directly to a downloadable media stream or supported video host.
pub fn is_detectable_media_url(url: &str) -> bool {
    let lower = url.trim().to_ascii_lowercase();
    if lower.is_empty() {
        return false;
    }
    if is_direct_media_extension(&lower) {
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

/// Parse an HLS `#EXT-X-STREAM-INF` master playlist into sorted resolution/bandwidth variants.
pub fn parse_hls_master_playlist(playlist_text: &str, base_url: &str) -> Vec<HlsVariant> {
    let mut variants = Vec::new();
    let lines: Vec<&str> = playlist_text.lines().map(str::trim).collect();
    let base_prefix = base_url
        .rsplit_once('/')
        .map(|(dir, _)| format!("{dir}/"))
        .unwrap_or_default();

    let mut i = 0usize;
    while i < lines.len() {
        if let Some(attrs) = lines[i].strip_prefix("#EXT-X-STREAM-INF:") {
            let bandwidth = extract_attr_value(attrs, "BANDWIDTH")
                .and_then(|v| v.parse::<u64>().ok())
                .unwrap_or(0);
            let (width, height) = extract_attr_value(attrs, "RESOLUTION")
                .and_then(|res| {
                    let (w, h) = res.split_once('x')?;
                    Some((w.parse::<u32>().ok()?, h.parse::<u32>().ok()?))
                })
                .unwrap_or((0, 0));
            let codecs = extract_attr_value(attrs, "CODECS")
                .unwrap_or_default()
                .trim_matches('"')
                .to_string();

            if let Some(next_uri) = lines.get(i + 1).copied().filter(|l| !l.is_empty() && !l.starts_with('#')) {
                let resolved_url = if next_uri.starts_with("http://") || next_uri.starts_with("https://") {
                    next_uri.to_string()
                } else {
                    format!("{base_prefix}{next_uri}")
                };
                variants.push(HlsVariant {
                    bandwidth,
                    width,
                    height,
                    codecs,
                    url: resolved_url,
                });
                i += 2;
                continue;
            }
        }
        i += 1;
    }

    variants.sort_by(|a, b| b.height.cmp(&a.height).then_with(|| b.bandwidth.cmp(&a.bandwidth)));
    variants
}

fn extract_attr_value<'a>(attrs: &'a str, key: &str) -> Option<&'a str> {
    let needle = format!("{key}=");
    let start = attrs.find(&needle)? + needle.len();
    let rest = &attrs[start..];
    if let Some(stripped) = rest.strip_prefix('"') {
        let end = stripped.find('"').unwrap_or(stripped.len());
        Some(&stripped[..end])
    } else {
        let end = rest.find(',').unwrap_or(rest.len());
        Some(rest[..end].trim())
    }
}
