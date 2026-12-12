/*
 * OneCraft Rust Core — Smart Media Title Cleaner for Offline & Wikipedia Metadata Resolution
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

const MEDIA_EXTENSIONS: &[&str] = &[
    "mkv", "mp4", "webm", "mov", "avi", "m4v", "ts", "flv", "wmv", "mp3",
    "m4a", "flac", "opus", "ogg", "wav", "aac", "3gp",
];

const DOMAIN_TLDS: &[&str] = &[
    "com", "net", "org", "foo", "in", "nl", "cc", "to", "me", "ws", "io",
    "xyz", "info", "tv", "co", "uk", "live", "site", "pro", "fun", "club",
];

const LOCAL_EXPORT_SKIP_PREFIXES: &[&str] = &[
    "record_", "scan_", "doc_", "note_", "sheet_", "deck_", "vid_",
    "img_", "pxl_", "aud_", "voice_", "screen_", "screenshot_",
];

const RELEASE_CUTOFF_WORDS: &[&str] = &[
    "2160p", "1440p", "1080p", "720p", "480p", "360p", "4k", "8k", "uhd", "fhd",
    "hdrip", "webdl", "web-dl", "webrip", "bluray", "blu-ray", "bdrip", "brrip",
    "dvdrip", "camrip", "hdcam", "hdtc", "predvd", "10bit", "8bit", "10-bit",
    "hevc", "h265", "h264", "x265", "x264", "av1", "vp9", "xvid", "divx",
    "dual-audio", "multi-audio", "hindi", "english", "tamil", "telugu",
    "malayalam", "kannada", "punjabi", "bengali", "japanese", "korean",
    "spanish", "french", "german", "esub", "esubs", "msub", "msubs",
    "hc-sub", "subbed", "dubbed", "ddp51", "dd51", "atmos", "truehd",
    "dts", "aac", "ac3", "eac3", "flac", "opus", "6ch", "2ch", "60fps",
    "hdr10", "hdr10+", "hdr", "amzn", "nf", "dsnp", "hmax", "uncut",
    "extended", "remastered", "onecraft",
];

const RELEASE_TWO_WORD_PHRASES: &[(&str, &str)] = &[
    ("web", "dl"),
    ("blu", "ray"),
    ("10", "bit"),
    ("dual", "audio"),
    ("multi", "audio"),
    ("dolby", "vision"),
    ("official", "video"),
    ("official", "music"),
    ("official", "trailer"),
    ("lyric", "video"),
    ("full", "hd"),
    ("director's", "cut"),
    ("directors", "cut"),
];

pub fn should_skip_wikipedia_lookup(raw_title: &str) -> bool {
    let trimmed = raw_title.trim().to_ascii_lowercase();
    if trimmed.chars().count() < 3 {
        return true;
    }
    LOCAL_EXPORT_SKIP_PREFIXES
        .iter()
        .any(|prefix| trimmed.starts_with(prefix))
}

/// Cleans piracy/release tags, site watermarks, resolutions, codecs, and extensions from filenames.
pub fn clean_media_title(raw_title: &str, fallback_artist: Option<&str>) -> String {
    let raw_trimmed = raw_title.trim();
    if raw_trimmed.is_empty() {
        return fallback_artist.unwrap_or("").trim().to_string();
    }

    // 1. Strip known media extension
    let mut working = strip_media_extension(raw_trimmed);

    // 2. Remove bracketed / parenthesized tags: (...), [...], {...}
    working = strip_bracketed_tags(&working);

    // 3. Remove bare domain prefixes like "Movies4u.Foo."
    working = strip_domain_prefix(working.trim_start_matches(['.', '_', '-', ' ']));

    // 4. Remove catalog prefixes like "M42 - ", "EP04 - ", "01. "
    working = strip_leading_catalog_prefix(working.trim());

    // 5. Replace dots and underscores with spaces, collapse whitespace
    let spaced: String = working
        .chars()
        .map(|c| if c == '.' || c == '_' { ' ' } else { c })
        .collect();
    let words: Vec<String> = spaced.split_whitespace().map(|s| s.to_string()).collect();

    // 6. Cut off at release/technical/language tags
    let mut cut_index = words.len();
    for i in 0..words.len() {
        let w_clean = words[i]
            .trim_matches(|c: char| !c.is_alphanumeric() && c != '-' && c != '+')
            .to_ascii_lowercase();
        let w_compact = w_clean.replace('.', "");
        if RELEASE_CUTOFF_WORDS.contains(&w_clean.as_str())
            || RELEASE_CUTOFF_WORDS.contains(&w_compact.as_str())
        {
            cut_index = i;
            break;
        }
        if i + 1 < words.len() {
            let next_clean = words[i + 1]
                .trim_matches(|c: char| !c.is_alphanumeric() && c != '\'')
                .to_ascii_lowercase();
            if RELEASE_TWO_WORD_PHRASES
                .iter()
                .any(|(a, b)| *a == w_clean && *b == next_clean)
            {
                cut_index = i;
                break;
            }
        }
    }

    let kept_words = if cut_index > 0 { &words[..cut_index] } else { &words[..] };

    // 7. Strip trailing release year (1900..2039) if preceded by at least 1 word
    let mut year_cut = kept_words.len();
    for (i, w) in kept_words.iter().enumerate() {
        if i >= 1 && is_release_year(w) {
            year_cut = i;
            break;
        }
    }

    let mut result = kept_words[..year_cut].join(" ");
    result = result
        .trim_matches(|c: char| c.is_whitespace() || matches!(c, '-' | '–' | ':' | '|' | '•' | '/'))
        .to_string();

    if result.chars().count() < 2 {
        if let Some(artist) = fallback_artist {
            let clean_artist = artist.split('•').next().unwrap_or("").trim();
            if !clean_artist.is_empty() && !clean_artist.eq_ignore_ascii_case("Local Media") {
                return clean_artist.to_string();
            }
        }
    }

    if result.is_empty() {
        raw_trimmed.to_string()
    } else {
        result
    }
}

fn strip_media_extension(input: &str) -> String {
    if let Some((stem, ext)) = input.rsplit_once('.') {
        if MEDIA_EXTENSIONS.contains(&ext.to_ascii_lowercase().as_str()) {
            return stem.to_string();
        }
    }
    input.to_string()
}

fn strip_bracketed_tags(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut depth_paren = 0usize;
    let mut depth_sq = 0usize;
    let mut depth_curly = 0usize;
    for ch in input.chars() {
        match ch {
            '(' => { depth_paren += 1; out.push(' '); }
            ')' => { depth_paren = depth_paren.saturating_sub(1); out.push(' '); }
            '[' => { depth_sq += 1; out.push(' '); }
            ']' => { depth_sq = depth_sq.saturating_sub(1); out.push(' '); }
            '{' => { depth_curly += 1; out.push(' '); }
            '}' => { depth_curly = depth_curly.saturating_sub(1); out.push(' '); }
            _ if depth_paren == 0 && depth_sq == 0 && depth_curly == 0 => out.push(ch),
            _ => {}
        }
    }
    out
}

fn strip_domain_prefix(input: &str) -> String {
    let first_sep = input
        .find(|c: char| c.is_whitespace() || c == '-' || c == '_')
        .unwrap_or(input.len());
    let candidate = &input[..first_sep];
    let parts: Vec<&str> = candidate.split('.').collect();
    if parts.len() >= 2 {
        // Check if second token or last token of leading dot-chain is a known TLD
        for (idx, part) in parts.iter().enumerate() {
            if idx >= 1 && DOMAIN_TLDS.contains(&part.to_ascii_lowercase().as_str()) {
                let prefix_len: usize = parts[..=idx].iter().map(|p| p.len()).sum::<usize>() + idx;
                let rest = &input[prefix_len.min(input.len())..];
                return rest.trim_start_matches(['.', ' ', '-', '_']).to_string();
            }
        }
    }
    input.to_string()
}

fn strip_leading_catalog_prefix(input: &str) -> String {
    let bytes = input.as_bytes();
    let mut i = 0usize;
    let mut letters = 0usize;
    while i < bytes.len() && bytes[i].is_ascii_alphabetic() && letters < 3 {
        i += 1;
        letters += 1;
    }
    let mut digits = 0usize;
    while i < bytes.len() && bytes[i].is_ascii_digit() && digits < 4 {
        i += 1;
        digits += 1;
    }
    if digits == 0 {
        return input.to_string();
    }
    let rest = input[i..].trim_start();
    let mut chars = rest.chars();
    if let Some(sep) = chars.next() {
        if matches!(sep, '-' | '–' | ':' | '|' | '.') {
            let after = chars.as_str();
            if after.starts_with(char::is_whitespace) {
                return after.trim_start().to_string();
            }
        }
    }
    input.to_string()
}

fn is_release_year(word: &str) -> bool {
    if word.len() != 4 || !word.bytes().all(|b| b.is_ascii_digit()) {
        return false;
    }
    if let Ok(year) = word.parse::<u32>() {
        (1900..=2039).contains(&year)
    } else {
        false
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cleans_piracy_and_catalog_filenames() {
        assert_eq!(
            clean_media_title("(Movies4u.Foo).Avengers.Endgame.2019.1080p.10Bit.HEVC.Dual.Audio.Hindi.ESub.mkv", None),
            "Avengers Endgame"
        );
        assert_eq!(
            clean_media_title("M42 - Doraemon New Nobita 720p Hindi Dubbed.mp4", None),
            "Doraemon New Nobita"
        );
    }

    #[test]
    fn skips_local_exports() {
        assert!(should_skip_wikipedia_lookup("scan_2026_01.pdf"));
        assert!(!should_skip_wikipedia_lookup("Interstellar"));
    }
}
