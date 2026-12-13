//! OneCraft Rust Media, Audio DSP, Lyrics & Diagnostics Engine (`onecraft-media`)
//! - Magic-byte container inspector & media candidate validator
//! - Safe filename sanitizer, SHA-256 digest/verifier & fuzzy library ranker
//! - Smart media release filename cleaner & Wikipedia lookup filter
//! - Synced LRC timestamp parser & offline multi-script Romanizer (Hangul, Kana, Devanagari, Cyrillic)
//! - 10-band Tone Pad XY DSP matrix & log-frequency hardware EQ millibel interpolator
//! - Hardware/software codec capability scorer (AV1/dav1d, HEVC, VP9, H.264, Opus, FLAC)

use onecraft_types::{
    CleanedTitle, CodecCapabilityScore, LrcLine, MagicInspection, MediaSearchItem,
    ParsedLyricLine, RankedMediaHit,
};
use sha2::{Digest, Sha256};

const REJECTED_EXTS: &[&str] = &[
    "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml", "map", "log", "tmp",
    "part", "bak", "ini", "cfg", "sh", "bat", "py", "kt", "java", "rs",
];

/// Inspect file header bytes to reject HTML/JSON error pages and identify media/document containers.
pub fn inspect_magic_bytes(header: &[u8]) -> MagicInspection {
    if header.len() < 4 {
        return MagicInspection {
            is_valid_media: false,
            format: "UNKNOWN".to_string(),
            reason: "File too small (<4 bytes)".to_string(),
        };
    }

    let head_str = String::from_utf8_lossy(&header[..header.len().min(64)])
        .trim_start()
        .to_ascii_lowercase();
    if head_str.starts_with("<!doctype")
        || head_str.starts_with("<html")
        || head_str.starts_with("{\"")
    {
        return MagicInspection {
            is_valid_media: false,
            format: "HTML_ERROR".to_string(),
            reason: "Rejected HTML/JSON error payload instead of media stream".to_string(),
        };
    }

    if header.len() >= 12 && &header[4..8] == b"ftyp" {
        return MagicInspection {
            is_valid_media: true,
            format: "MP4/ISOBMFF".to_string(),
            reason: "Valid ISO BMFF (MP4/M4A) container".to_string(),
        };
    }
    if header[0] == 0x1A && header[1] == 0x45 && header[2] == 0xDF && header[3] == 0xA3 {
        return MagicInspection {
            is_valid_media: true,
            format: "MKV/WebM".to_string(),
            reason: "Valid EBML (MKV/WebM) container".to_string(),
        };
    }
    if &header[0..4] == b"OggS" {
        return MagicInspection {
            is_valid_media: true,
            format: "OGG/Opus".to_string(),
            reason: "Valid Ogg/Opus container".to_string(),
        };
    }
    if &header[0..4] == b"fLaC" {
        return MagicInspection {
            is_valid_media: true,
            format: "FLAC".to_string(),
            reason: "Valid FLAC lossless stream".to_string(),
        };
    }
    if &header[0..3] == b"ID3" || (header[0] == 0xFF && (header[1] & 0xE0) == 0xE0) {
        return MagicInspection {
            is_valid_media: true,
            format: "MP3".to_string(),
            reason: "Valid MP3/ADTS audio stream".to_string(),
        };
    }
    if header.len() >= 12 && &header[0..4] == b"RIFF" && &header[8..12] == b"WAVE" {
        return MagicInspection {
            is_valid_media: true,
            format: "WAV".to_string(),
            reason: "Valid RIFF WAVE stream".to_string(),
        };
    }
    if &header[0..4] == b"%PDF" {
        return MagicInspection {
            is_valid_media: true,
            format: "PDF".to_string(),
            reason: "Valid PDF document".to_string(),
        };
    }
    MagicInspection {
        is_valid_media: true,
        format: "UNKNOWN".to_string(),
        reason: "Unrecognized binary stream (not HTML error)".to_string(),
    }
}

/// Detect canonical container label matching `OneCraftCoreBridge.detectMagicContainer`.
pub fn detect_magic_container(header: &[u8]) -> String {
    inspect_magic_bytes(header).format
}

/// Validate that a candidate local/downloaded media file is genuine and playable.
pub fn validate_media_candidate(
    file_name: &str,
    header: &[u8],
    size_bytes: i64,
    duration_ms: i64,
) -> bool {
    let ext = file_name
        .rsplit('.')
        .next()
        .unwrap_or("")
        .to_ascii_lowercase();
    if file_name.contains('.') && REJECTED_EXTS.contains(&ext.as_str()) {
        return false;
    }
    if size_bytes < 100 * 1024 {
        return false;
    }
    if (1..2_000).contains(&duration_ms) {
        return false;
    }
    inspect_magic_bytes(header).is_valid_media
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
        "OneCraft_Export".to_string()
    } else {
        trimmed.to_string()
    }
}

/// Compute lowercase SHA-256 hex digest.
pub fn sha256_hex(data: &[u8]) -> String {
    let mut hasher = Sha256::new();
    hasher.update(data);
    hasher
        .finalize()
        .iter()
        .map(|b| format!("{b:02x}"))
        .collect()
}

/// Verify SHA-256 digest (case-insensitive).
pub fn verify_sha256(data: &[u8], expected_hex: &str) -> bool {
    sha256_hex(data).eq_ignore_ascii_case(expected_hex.trim())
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
        "vid_",
        "vid-",
        "img_",
        "pxl_",
        "dcim",
        "screenrecord",
        "screen_recording",
        "whatsapp",
        "voice_",
        "recording_",
        "aud-",
        "ptt-",
        "rec_",
    ];
    prefixes.iter().any(|p| lower.starts_with(p))
        || lower.chars().all(|c| c.is_ascii_digit() || matches!(c, '_' | '-' | ' '))
}

/// Parse standard multi-tag LRC lyrics into sorted `LrcLine` entries.
pub fn parse_lrc_lines(raw_lrc: &str) -> Vec<LrcLine> {
    let mut out = Vec::new();
    for line in raw_lrc.lines() {
        let mut rest = line.trim();
        let mut timestamps = Vec::new();
        while rest.starts_with('[') {
            if let Some(close) = rest.find(']') {
                let tag = &rest[1..close];
                if let Some(ts) = parse_lrc_timestamp(tag) {
                    timestamps.push(ts);
                }
                rest = rest[close + 1..].trim_start();
            } else {
                break;
            }
        }
        if !timestamps.is_empty() && !rest.is_empty() {
            for ts in timestamps {
                out.push(LrcLine {
                    time_ms: ts,
                    text: rest.to_string(),
                });
            }
        }
    }
    out.sort_by_key(|l| l.time_ms);
    out
}

/// Parse LRC or plain lyrics with automatic script detection & offline transliteration.
pub fn parse_lyrics_and_romanize(raw: &str, duration_ms: i64) -> Vec<ParsedLyricLine> {
    let synced = parse_lrc_lines(raw);
    if !synced.is_empty() {
        return synced
            .into_iter()
            .map(|l| ParsedLyricLine {
                timestamp_ms: l.time_ms,
                romanized: romanize_text(&l.text),
                is_rtl: contains_rtl(&l.text),
                text: l.text,
            })
            .collect();
    }

    let lines: Vec<&str> = raw.lines().filter(|l| !l.trim().is_empty()).collect();
    if lines.is_empty() {
        return Vec::new();
    }
    let step = if duration_ms > 0 {
        (duration_ms / lines.len() as i64).max(2000)
    } else {
        3500
    };
    lines
        .iter()
        .enumerate()
        .map(|(i, line)| {
            let text = line.trim();
            ParsedLyricLine {
                timestamp_ms: i as i64 * step,
                text: text.to_string(),
                romanized: romanize_text(text),
                is_rtl: contains_rtl(text),
            }
        })
        .collect()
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

/// Detect whether text contains non-Latin script characters (Hangul, Kana, CJK, Devanagari, Cyrillic, Arabic/Hebrew).
pub fn has_non_latin_script(text: &str) -> bool {
    text.chars().any(|c| {
        ('\u{0400}'..='\u{04FF}').contains(&c)
            || ('\u{0590}'..='\u{06FF}').contains(&c)
            || ('\u{0900}'..='\u{097F}').contains(&c)
            || ('\u{3040}'..='\u{30FF}').contains(&c)
            || ('\u{AC00}'..='\u{D7AF}').contains(&c)
            || ('\u{4E00}'..='\u{9FFF}').contains(&c)
    })
}

fn contains_rtl(text: &str) -> bool {
    text.chars().any(|c| ('\u{0590}'..='\u{08FF}').contains(&c))
}

/// Offline multi-script Romanizer (Hangul Revised Romanization, Devanagari, Cyrillic, Hiragana/Katakana basics).
pub fn romanize_text(text: &str) -> String {
    if text.is_ascii() {
        return text.to_string();
    }
    const CHO: [&str; 19] = [
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t",
        "p", "h",
    ];
    const JUNG: [&str; 21] = [
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo",
        "we", "wi", "yu", "eu", "ui", "i",
    ];
    const JONG: [&str; 28] = [
        "", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p",
        "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t",
    ];

    let mut out = String::with_capacity(text.len());
    for ch in text.chars() {
        let code = ch as u32;
        if (0xAC00..=0xD7A3).contains(&code) {
            let s_index = (code - 0xAC00) as usize;
            let ci = s_index / 588;
            let ji = (s_index % 588) / 28;
            let ti = s_index % 28;
            out.push_str(CHO[ci]);
            out.push_str(JUNG[ji]);
            out.push_str(JONG[ti]);
            continue;
        }
        match ch {
            'अ' => out.push('a'),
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
            'а' | 'А' => out.push('a'),
            'б' | 'Б' => out.push('b'),
            'в' | 'В' => out.push('v'),
            'г' | 'Г' => out.push('g'),
            'д' | 'Д' => out.push('d'),
            'е' | 'Е' => out.push('e'),
            'и' | 'И' => out.push('i'),
            'к' | 'К' => out.push('k'),
            'л' | 'Л' => out.push('l'),
            'м' | 'М' => out.push('m'),
            'н' | 'Н' => out.push('n'),
            'о' | 'О' => out.push('o'),
            'п' | 'П' => out.push('p'),
            'р' | 'Р' => out.push('r'),
            'с' | 'С' => out.push('s'),
            'т' | 'Т' => out.push('t'),
            'у' | 'У' => out.push('u'),
            _ => out.push(ch),
        }
    }
    out
}

/// 10-band Tone Pad XY DSP solver returning dB gains in `[-12.0, 12.0]`.
pub fn solve_tone_matrix_10band(norm_x: f32, norm_y: f32) -> [f32; 10] {
    let x = norm_x.clamp(-1.0, 1.0);
    let y = norm_y.clamp(-1.0, 1.0);
    let positions = [-1.0f32, -0.78, -0.56, -0.33, -0.11, 0.11, 0.33, 0.56, 0.78, 1.0];
    let mut out = [0.0f32; 10];
    for (idx, p) in positions.iter().enumerate() {
        out[idx] = ((x * p * 6.0) + (y * (p * p * 7.5 - 3.0))).clamp(-12.0, 12.0);
    }
    out
}

/// Log-frequency hardware EQ millibel interpolator from 10-band UI dB sliders.
pub fn interpolate_band_millibels(
    target_freq_hz: i32,
    ui_bands_db: &[f32],
    min_level_mb: i16,
    max_level_mb: i16,
) -> i16 {
    if ui_bands_db.is_empty() {
        return 0;
    }
    let anchors: [f32; 10] = [
        31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0,
    ];
    let n = ui_bands_db.len().min(anchors.len());
    let f = (target_freq_hz.max(20) as f32).ln();
    let db = if f <= anchors[0].ln() {
        ui_bands_db[0]
    } else if f >= anchors[n - 1].ln() {
        ui_bands_db[n - 1]
    } else {
        let mut interp = ui_bands_db[0];
        for i in 0..(n - 1) {
            let f0 = anchors[i].ln();
            let f1 = anchors[i + 1].ln();
            if f >= f0 && f <= f1 {
                let t = (f - f0) / (f1 - f0);
                interp = ui_bands_db[i] + t * (ui_bands_db[i + 1] - ui_bands_db[i]);
                break;
            }
        }
        interp
    };
    let mb = (db * 100.0).round() as i32;
    mb.clamp(min_level_mb as i32, max_level_mb as i32) as i16
}

/// Score device hardware/software codec capability for Settings > Hardware Codec Diagnostics.
pub fn score_codec_capability(codec_name: &str, is_hardware: bool, max_height: i32) -> CodecCapabilityScore {
    let lower = codec_name.to_ascii_lowercase();
    let base: u8 = if lower.contains("av1") || lower.contains("av01") {
        if is_hardware { 98 } else { 84 }
    } else if lower.contains("hevc") || lower.contains("h265") || lower.contains("h.265") {
        if is_hardware { 95 } else { 72 }
    } else if lower.contains("vp9") {
        if is_hardware { 92 } else { 70 }
    } else if lower.contains("avc") || lower.contains("h264") || lower.contains("h.264") {
        if is_hardware { 90 } else { 68 }
    } else if lower.contains("flac") || lower.contains("opus") {
        96
    } else {
        75
    };
    let res_bonus: u8 = if max_height >= 2160 { 2 } else { 0 };
    let score = base.saturating_add(res_bonus).min(100);
    let tier = match score {
        90..=100 => "Flagship".to_string(),
        75..=89 => "Optimal".to_string(),
        _ => "Baseline".to_string(),
    };
    let notes = if is_hardware {
        format!("Hardware-accelerated {} decoder ({}p ready)", codec_name, max_height.max(1080))
    } else if lower.contains("av1") || lower.contains("dav1d") {
        "dav1d SIMD software AV1 fallback active".to_string()
    } else {
        "Software fallback decoder".to_string()
    };
    CodecCapabilityScore {
        codec: codec_name.to_string(),
        score,
        tier,
        notes,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn magic_title_cleaner_and_wikipedia_filter() {
        let mp4 = b"\x00\x00\x00\x20ftypisom\x00\x00\x02\x00";
        assert_eq!(detect_magic_container(mp4), "MP4/ISOBMFF");
        assert!(validate_media_candidate("video.mp4", mp4, 500_000, 10_000));
        assert!(!validate_media_candidate(
            "fake.mp4",
            b"<!DOCTYPE html><html>",
            500_000,
            10_000
        ));

        let cleaned = clean_media_title(
            "(Movies4u.Foo).Avengers.Endgame.2019.1080p.10Bit.HEVC.Hindi.Dual.Audio.mkv",
        );
        assert_eq!(cleaned.clean_title, "Avengers Endgame");
        assert_eq!(cleaned.year.as_deref(), Some("2019"));
        assert!(should_skip_wikipedia("VID_20261213_114000.mp4"));
        assert!(!should_skip_wikipedia("Interstellar 2014"));
    }

    #[test]
    fn lyrics_romanizer_search_and_dsp() {
        let lines = parse_lrc_lines("[00:15.50]Line Two\n[00:02.00]Line One");
        assert_eq!(lines.len(), 2);
        assert_eq!(lines[0].time_ms, 2_000);
        assert_eq!(lines[0].text, "Line One");

        assert!(has_non_latin_script("사랑"));
        assert_eq!(romanize_text("사랑"), "sarang");

        let hits = rank_media_items(
            "starboy",
            &[
                MediaSearchItem {
                    id: "1".to_string(),
                    title: "Starboy".to_string(),
                    artist: "The Weeknd".to_string(),
                    album: String::new(),
                },
                MediaSearchItem {
                    id: "2".to_string(),
                    title: "Blinding Lights".to_string(),
                    artist: "The Weeknd".to_string(),
                    album: String::new(),
                },
            ],
        );
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].id, "1");

        let bands = solve_tone_matrix_10band(0.5, 0.5);
        assert_eq!(bands.len(), 10);
        let mb = interpolate_band_millibels(1000, &bands, -1500, 1500);
        assert!((-1500..=1500).contains(&mb));

        let codec = score_codec_capability("AV1", true, 2160);
        assert_eq!(codec.score, 100);
        assert_eq!(codec.tier, "Flagship");
    }
}
