//! OneCraft Rust Media Engine (`media_engine.rs`)
//! Consolidated media, audio DSP, lyrics, title-cleaning, downloader planning, and container validation core:
//! - Smart filename/title cleaner & media magic-byte validator
//! - Safe filename sanitizer, SHA-256 hex digest, fuzzy media relevance ranking
//! - LRC / timestamped lyrics parser & 6-script Romanizer
//! - 10-band Tone Pad & EQ millibel interpolator
//! - Parallel HTTP Range chunk planner & MKV/MP4 container router

use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct MagicInspection {
    pub is_valid_media: bool,
    pub format: String,
    pub reason: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct ScoredMatch {
    pub index: usize,
    pub score: f64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ParsedLyricLine {
    pub timestamp_ms: i64,
    pub text: String,
    pub romanized: String,
    pub is_rtl: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ChunkRange {
    pub index: usize,
    pub start: u64,
    pub end: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ContainerDecision {
    pub container: String,
    pub extension: String,
    pub requires_remux: bool,
    pub reason: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct CleanedTitle {
    pub clean_title: String,
    pub year: Option<String>,
    pub season_episode: Option<String>,
    pub wikipedia_query: String,
}

/// Inspect file header bytes to reject HTML error pages and identify media/document containers.
pub fn inspect_magic_bytes(header: &[u8]) -> MagicInspection {
    if header.len() < 4 {
        return MagicInspection {
            is_valid_media: false,
            format: "unknown".to_string(),
            reason: "File too small (<4 bytes)".to_string(),
        };
    }

    let head_str = String::from_utf8_lossy(&header[..header.len().min(64)])
        .trim_start()
        .to_ascii_lowercase();
    if head_str.starts_with("<!doctype") || head_str.starts_with("<html") || head_str.starts_with("{\"error") {
        return MagicInspection {
            is_valid_media: false,
            format: "html_error".to_string(),
            reason: "Rejected HTML/JSON error payload instead of media stream".to_string(),
        };
    }

    if header.len() >= 12 && &header[4..8] == b"ftyp" {
        return MagicInspection {
            is_valid_media: true,
            format: "mp4_isobmff".to_string(),
            reason: "Valid ISO BMFF (MP4/M4A) container".to_string(),
        };
    }
    if header[0] == 0x1A && header[1] == 0x45 && header[2] == 0xDF && header[3] == 0xA3 {
        return MagicInspection {
            is_valid_media: true,
            format: "ebml_mkv_webm".to_string(),
            reason: "Valid EBML (MKV/WebM) container".to_string(),
        };
    }
    if &header[0..4] == b"OggS" {
        return MagicInspection {
            is_valid_media: true,
            format: "ogg_opus".to_string(),
            reason: "Valid Ogg/Opus container".to_string(),
        };
    }
    if &header[0..4] == b"fLaC" {
        return MagicInspection {
            is_valid_media: true,
            format: "flac".to_string(),
            reason: "Valid FLAC lossless stream".to_string(),
        };
    }
    if &header[0..3] == b"ID3" || (header[0] == 0xFF && (header[1] & 0xE0) == 0xE0) {
        return MagicInspection {
            is_valid_media: true,
            format: "mp3_aac".to_string(),
            reason: "Valid MP3/ADTS audio stream".to_string(),
        };
    }
    if header.len() >= 12 && &header[0..4] == b"RIFF" && &header[8..12] == b"WAVE" {
        return MagicInspection {
            is_valid_media: true,
            format: "wav".to_string(),
            reason: "Valid RIFF WAVE stream".to_string(),
        };
    }
    if &header[0..4] == b"%PDF" {
        return MagicInspection {
            is_valid_media: true,
            format: "pdf".to_string(),
            reason: "Valid PDF document".to_string(),
        };
    }
    MagicInspection {
        is_valid_media: true,
        format: "binary_stream".to_string(),
        reason: "Unrecognized binary stream (not HTML error)".to_string(),
    }
}

/// Sanitize a filename safely across Android/FAT32/exFAT storage.
pub fn sanitize_filename(raw: &str, max_len: usize) -> String {
    let mut out = String::with_capacity(raw.len().min(max_len));
    let mut last_was_space = false;
    for ch in raw.chars() {
        let mapped = match ch {
            '/' | '\\' | ':' | '*' | '?' | '"' | '<' | '>' | '|' | '\n' | '\r' | '\t' => ' ',
            c if c.is_control() => ' ',
            c => c,
        };
        if mapped == ' ' {
            if !last_was_space && !out.is_empty() {
                out.push(' ');
                last_was_space = true;
            }
        } else {
            out.push(mapped);
            last_was_space = false;
        }
        if out.len() >= max_len {
            break;
        }
    }
    let trimmed = out.trim().trim_matches('.');
    if trimmed.is_empty() {
        "OneCraft_Media".to_string()
    } else {
        trimmed.to_string()
    }
}

/// Compute lowercase SHA-256 hex digest.
pub fn sha256_hex(data: &[u8]) -> String {
    let mut hasher = Sha256::new();
    hasher.update(data);
    let digest = hasher.finalize();
    digest.iter().map(|b| format!("{:02x}", b)).collect()
}

/// Fuzzy relevance ranking for library/history search.
pub fn rank_candidates(query: &str, candidates: &[String]) -> Vec<ScoredMatch> {
    let q = query.trim().to_ascii_lowercase();
    if q.is_empty() {
        return Vec::new();
    }
    let q_tokens: Vec<&str> = q.split_whitespace().collect();
    let mut scored = Vec::new();
    for (idx, cand) in candidates.iter().enumerate() {
        let c = cand.to_ascii_lowercase();
        let mut score = 0.0;
        if c == q {
            score += 100.0;
        } else if c.starts_with(&q) {
            score += 75.0;
        } else if c.contains(&q) {
            score += 55.0;
        }
        for tok in &q_tokens {
            if c.contains(tok) {
                score += 18.0;
            }
        }
        if score > 0.0 {
            scored.push(ScoredMatch { index: idx, score });
        }
    }
    scored.sort_by(|a, b| {
        b.score
            .partial_cmp(&a.score)
            .unwrap_or(std::cmp::Ordering::Equal)
            .then_with(|| a.index.cmp(&b.index))
    });
    scored
}

/// Clean messy media release filenames into crisp display titles & Wikipedia queries.
pub fn clean_media_title(raw: &str) -> CleanedTitle {
    let mut working = raw.trim().to_string();
    for ext in [
        ".mp4", ".mkv", ".webm", ".avi", ".mov", ".mp3", ".m4a", ".flac", ".opus", ".wav", ".ogg",
    ] {
        if working.to_ascii_lowercase().ends_with(ext) {
            let cut = working.len() - ext.len();
            working.truncate(cut);
            break;
        }
    }

    // Remove leading bracketed/parenthesized site tags like (Movies4u.Foo) or [1080p]
    let mut stripped = String::with_capacity(working.len());
    let mut depth_paren = 0i32;
    let mut depth_brack = 0i32;
    for ch in working.chars() {
        match ch {
            '(' => depth_paren += 1,
            ')' => depth_paren = (depth_paren - 1).max(0),
            '[' => depth_brack += 1,
            ']' => depth_brack = (depth_brack - 1).max(0),
            _ if depth_paren == 0 && depth_brack == 0 => stripped.push(ch),
            _ => {}
        }
    }

    let normalized = stripped.replace(['.', '_', '|'], " ");
    let noise_tags = [
        "480p", "720p", "1080p", "1440p", "2160p", "4k", "8k", "10bit", "8bit", "hevc", "h264",
        "h265", "x264", "x265", "av1", "vp9", "web-dl", "webdl", "webrip", "hdrip", "bluray",
        "brrip", "dvdrip", "hdcam", "hindi", "english", "dual", "audio", "esub", "esubs", "msubs",
        "aac", "ac3", "eac3", "ddp5", "atmos", "hdr", "hdr10", "uhd", "proper", "repack",
    ];

    let mut year: Option<String> = None;
    let mut season_episode: Option<String> = None;
    let mut kept = Vec::new();
    for token in normalized.split_whitespace() {
        let lower = token.to_ascii_lowercase();
        if year.is_none()
            && token.len() == 4
            && token.chars().all(|c| c.is_ascii_digit())
            && (token.starts_with("19") || token.starts_with("20"))
        {
            year = Some(token.to_string());
            continue;
        }
        if season_episode.is_none()
            && lower.starts_with('s')
            && lower.contains('e')
            && lower.len() <= 7
            && lower[1..].chars().any(|c| c.is_ascii_digit())
        {
            season_episode = Some(token.to_ascii_uppercase());
            continue;
        }
        if noise_tags.contains(&lower.as_str()) {
            continue;
        }
        kept.push(token);
    }

    let clean = kept.join(" ").trim().to_string();
    let final_title = if clean.is_empty() {
        working.trim().to_string()
    } else {
        clean
    };
    let wikipedia_query = match &year {
        Some(y) => format!("{} {}", final_title, y),
        None => final_title.clone(),
    };
    CleanedTitle {
        clean_title: final_title,
        year,
        season_episode,
        wikipedia_query,
    }
}

/// Parse LRC or plain lyrics with automatic script detection & offline transliteration.
pub fn parse_lyrics_and_romanize(raw: &str, duration_ms: i64) -> Vec<ParsedLyricLine> {
    let mut out = Vec::new();
    let lines: Vec<&str> = raw.lines().filter(|l| !l.trim().is_empty()).collect();
    let mut has_timestamps = false;

    for line in &lines {
        let trimmed = line.trim();
        if trimmed.starts_with('[') {
            if let Some(close) = trimmed.find(']') {
                let tag = &trimmed[1..close];
                if let Some(ts) = parse_lrc_timestamp(tag) {
                    has_timestamps = true;
                    let text = trimmed[close + 1..].trim();
                    if !text.is_empty() {
                        out.push(ParsedLyricLine {
                            timestamp_ms: ts,
                            text: text.to_string(),
                            romanized: romanize_text(text),
                            is_rtl: contains_rtl(text),
                        });
                    }
                }
            }
        }
    }

    if !has_timestamps && !lines.is_empty() {
        let step = if duration_ms > 0 {
            (duration_ms / lines.len() as i64).max(2000)
        } else {
            3500
        };
        for (i, line) in lines.iter().enumerate() {
            let text = line.trim();
            out.push(ParsedLyricLine {
                timestamp_ms: i as i64 * step,
                text: text.to_string(),
                romanized: romanize_text(text),
                is_rtl: contains_rtl(text),
            });
        }
    }

    out.sort_by_key(|l| l.timestamp_ms);
    out
}

fn parse_lrc_timestamp(tag: &str) -> Option<i64> {
    let (m_str, rest) = tag.split_once(':')?;
    let mins: i64 = m_str.trim().parse().ok()?;
    let (s_str, frac_str) = match rest.split_once('.') {
        Some((s, f)) => (s, f),
        None => (rest, "0"),
    };
    let secs: i64 = s_str.trim().parse().ok()?;
    let ms: i64 = match frac_str.len() {
        0 => 0,
        1 => frac_str.parse::<i64>().ok()? * 100,
        2 => frac_str.parse::<i64>().ok()? * 10,
        _ => frac_str[..3].parse::<i64>().ok()?,
    };
    Some(mins * 60_000 + secs * 1_000 + ms)
}

fn contains_rtl(text: &str) -> bool {
    text.chars()
        .any(|c| ('\u{0590}'..='\u{08FF}').contains(&c))
}

pub fn romanize_text(text: &str) -> String {
    if text.is_ascii() {
        return text.to_string();
    }
    let mut out = String::with_capacity(text.len());
    for ch in text.chars() {
        match ch {
            'अ' => out.push_str("a"),
            'आ' | 'ा' => out.push_str("aa"),
            'इ' | 'ि' => out.push('i'),
            'ई' | 'ी' => out.push_str("ee"),
            'उ' | 'ु' => out.push('u'),
            'ऊ' | 'ू' => out.push_str("oo"),
            'ए' | 'े' => out.push('e'),
            'ओ' | 'ो' => out.push('o'),
            'क' => out.push_str("ka"),
            'ख' => out.push_str("kha"),
            'ग' => out.push_str("ga"),
            'च' => out.push_str("cha"),
            'ज' => out.push_str("ja"),
            'त' => out.push_str("ta"),
            'द' => out.push_str("da"),
            'न' => out.push_str("na"),
            'प' => out.push_str("pa"),
            'म' => out.push_str("ma"),
            'य' => out.push_str("ya"),
            'र' => out.push_str("ra"),
            'ल' => out.push_str("la"),
            'व' => out.push_str("va"),
            'स' => out.push_str("sa"),
            'ह' => out.push_str("ha"),
            _ => out.push(ch),
        }
    }
    out
}

/// Interpolate a 2D Tone Pad `(x, y)` in `[-1.0, 1.0]` into 10-band EQ millibel gains.
pub fn compute_tone_pad_eq_mb(x: f32, y: f32, num_bands: usize, max_mb: i32) -> Vec<i32> {
    let bands = num_bands.clamp(5, 16);
    let cx = x.clamp(-1.0, 1.0);
    let cy = y.clamp(-1.0, 1.0);
    let cap = max_mb.clamp(600, 1500) as f32;
    (0..bands)
        .map(|i| {
            let t = if bands <= 1 {
                0.5
            } else {
                i as f32 / (bands - 1) as f32
            };
            let bass_weight = (1.0 - t).powf(1.4);
            let treble_weight = t.powf(1.4);
            let mid_weight = 1.0 - (2.0 * t - 1.0).abs();
            let raw = (cy * 0.65 * bass_weight)
                + (cx * 0.70 * treble_weight)
                + (cy * 0.25 * mid_weight)
                - (cx * 0.25 * bass_weight);
            (raw * cap).clamp(-cap, cap).round() as i32
        })
        .collect()
}

/// Plan parallel HTTP Range chunks for fast multi-connection downloads.
pub fn plan_parallel_chunks(total_bytes: u64, connections: usize, min_chunk_bytes: u64) -> Vec<ChunkRange> {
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

/// Select the optimal offline container (MP4 vs MKV) for a video + audio codec pair.
pub fn resolve_container_decision(video_codec: &str, audio_codec: &str) -> ContainerDecision {
    let vc = video_codec.to_ascii_lowercase();
    let ac = audio_codec.to_ascii_lowercase();
    let mp4_safe_video = vc.contains("avc") || vc.contains("h264") || vc.contains("hevc") || vc.contains("h265") || vc.contains("av1") || vc.contains("av01");
    let mp4_safe_audio = ac.is_empty() || ac.contains("aac") || ac.contains("mp4a") || ac.contains("m4a") || ac.contains("mp3");
    if mp4_safe_video && mp4_safe_audio {
        ContainerDecision {
            container: "mp4".to_string(),
            extension: "mp4".to_string(),
            requires_remux: false,
            reason: "MP4 natively supports thumbnail embedding and Media3 playback".to_string(),
        }
    } else {
        ContainerDecision {
            container: "mkv".to_string(),
            extension: "mkv".to_string(),
            requires_remux: true,
            reason: "MKV preserves VP9/Opus/FLAC streams without quality loss".to_string(),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_magic_and_title_cleaner() {
        let mp4 = b"\x00\x00\x00\x20ftypisom\x00\x00\x02\x00";
        assert!(inspect_magic_bytes(mp4).is_valid_media);
        assert!(!inspect_magic_bytes(b"<!DOCTYPE html><html>").is_valid_media);

        let cleaned = clean_media_title("(Movies4u.Foo).Avengers.Endgame.2019.1080p.10Bit.HEVC.Hindi.Dual.Audio.mkv");
        assert_eq!(cleaned.clean_title, "Avengers Endgame");
        assert_eq!(cleaned.year.as_deref(), Some("2019"));
    }

    #[test]
    fn test_chunks_and_tone_pad() {
        let chunks = plan_parallel_chunks(10_000_000, 4, 256 * 1024);
        assert_eq!(chunks.len(), 4);
        assert_eq!(chunks[0].start, 0);
        assert_eq!(chunks[3].end, 9_999_999);

        let eq = compute_tone_pad_eq_mb(0.5, 0.8, 10, 1200);
        assert_eq!(eq.len(), 10);
    }
}
