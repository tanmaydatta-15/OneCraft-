//! Smart release-tag title cleaner, Wikipedia skip heuristics, fuzzy search ranker,
//! and YouTube-style video description chapter extractor (`00:00 Intro`).

use onecraft_types::{CleanedTitle, MediaSearchItem, RankedMediaHit};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct VideoChapter {
    pub timestamp_ms: i64,
    pub label: String,
}

/// Fuzzy multi-field relevance ranker for local media library & watch history search.
pub fn rank_media_items(query: &str, items: &[MediaSearchItem]) -> Vec<RankedMediaHit> {
    let q = query.trim().to_ascii_lowercase();
    if q.is_empty() {
        return items
            .iter()
            .map(|i| RankedMediaHit {
                id: i.id.clone(),
                score: 1,
            })
            .collect();
    }
    let tokens: Vec<&str> = q.split_whitespace().collect();
    let mut hits = Vec::new();
    for item in items {
        let t = item.title.to_ascii_lowercase();
        let a = item.artist.to_ascii_lowercase();
        let al = item.album.to_ascii_lowercase();
        let mut score = 0i32;
        if t == q {
            score += 120;
        } else if t.starts_with(&q) {
            score += 90;
        } else if t.contains(&q) {
            score += 70;
        }
        if a.contains(&q) {
            score += 45;
        }
        if al.contains(&q) {
            score += 25;
        }
        let mut matched = 0usize;
        for tok in &tokens {
            if t.contains(tok) {
                score += 18;
                matched += 1;
            } else if a.contains(tok) || al.contains(tok) {
                score += 10;
                matched += 1;
            }
        }
        if matched == tokens.len() && tokens.len() > 1 {
            score += 20;
        }
        if score == 0 && is_subsequence(&q, &t) {
            score = 15;
        }
        if score > 0 {
            hits.push(RankedMediaHit {
                id: item.id.clone(),
                score,
            });
        }
    }
    hits.sort_by(|a, b| b.score.cmp(&a.score).then_with(|| a.id.cmp(&b.id)));
    hits
}

fn is_subsequence(needle: &str, haystack: &str) -> bool {
    let mut chars = needle.chars();
    let mut current = chars.next();
    for ch in haystack.chars() {
        if let Some(target) = current {
            if ch == target {
                current = chars.next();
            }
        } else {
            return true;
        }
    }
    current.is_none()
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
        Some(y) => format!("{final_title} {y}"),
        None => final_title.clone(),
    };
    CleanedTitle {
        clean_title: final_title,
        year,
        season_episode,
        wikipedia_query,
    }
}

/// Skip noisy camera/screen-recording/voice-memo filenames from Wikipedia metadata lookup.
pub fn should_skip_wikipedia(raw_title: &str) -> bool {
    let lower = raw_title.trim().to_ascii_lowercase();
    if lower.len() < 3 {
        return true;
    }
    let prefixes = [
        "vid_", "vid-", "img_", "pxl_", "dcim", "screenrecord", "screen_recording",
        "whatsapp", "voice_", "recording_", "aud-", "ptt-", "rec_",
    ];
    prefixes.iter().any(|p| lower.starts_with(p))
        || lower.chars().all(|c| c.is_ascii_digit() || matches!(c, '_' | '-' | ' '))
}

/// Extract timestamped chapters (`00:00 Intro`, `01:12:30 Deep Dive`) from descriptions/notes.
pub fn extract_chapter_markers(description: &str) -> Vec<VideoChapter> {
    let mut chapters = Vec::new();
    for line in description.lines() {
        let trimmed = line.trim();
        let Some((first, rest)) = trimmed.split_once(' ') else { continue };
        if let Some(ms) = parse_chapter_timestamp(first.trim_matches(|c| matches!(c, '[' | ']' | '(' | ')'))) {
            let label = rest.trim_start_matches(['-', ':', '•', ' ']).trim();
            if !label.is_empty() {
                chapters.push(VideoChapter {
                    timestamp_ms: ms,
                    label: label.to_string(),
                });
            }
        }
    }
    chapters.sort_by_key(|c| c.timestamp_ms);
    chapters
}

fn parse_chapter_timestamp(token: &str) -> Option<i64> {
    let parts: Vec<&str> = token.split(':').collect();
    match parts.len() {
        2 => {
            let m: i64 = parts[0].parse().ok()?;
            let s: i64 = parts[1].parse().ok()?;
            if (0..60).contains(&s) {
                Some((m * 60 + s) * 1_000)
            } else {
                None
            }
        }
        3 => {
            let h: i64 = parts[0].parse().ok()?;
            let m: i64 = parts[1].parse().ok()?;
            let s: i64 = parts[2].parse().ok()?;
            if (0..60).contains(&m) && (0..60).contains(&s) {
                Some((h * 3600 + m * 60 + s) * 1_000)
            } else {
                None
            }
        }
        _ => None,
    }
}
