/*
 * OneCraft Rust Core — Media Validation, Filename Sanitization, SHA-256 & Fuzzy Search
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

const REJECTED_EXTS: &[&str] = &[
    "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml",
    "map", "log", "tmp", "part", "bak", "ini", "cfg", "sh", "bat", "py",
    "kt", "java", "rs",
];

/// Validates a candidate media file by extension, size, duration, and magic-byte header.
pub fn validate_media_candidate(
    file_name: &str,
    header_bytes: &[u8],
    size_bytes: i64,
    duration_ms: i64,
) -> bool {
    if let Some((_, ext)) = file_name.rsplit_once('.') {
        let ext_lower = ext.to_ascii_lowercase();
        if REJECTED_EXTS.contains(&ext_lower.as_str()) {
            return false;
        }
    }
    if size_bytes < 100 * 1024 {
        return false;
    }
    if duration_ms > 0 && duration_ms < 2_000 {
        return false;
    }
    if header_bytes.len() < 4 {
        return false;
    }

    let head_slice = &header_bytes[..header_bytes.len().min(24)];
    let head_text = String::from_utf8_lossy(head_slice);
    let trimmed = head_text.trim_start();
    let lower = trimmed.to_ascii_lowercase();
    if lower.starts_with("<!doctype") || lower.starts_with("<html") || trimmed.starts_with("{\"") {
        return false;
    }
    true
}

/// Inspects magic bytes and returns a short container label when recognized.
pub fn detect_magic_container(header_bytes: &[u8]) -> &'static str {
    if header_bytes.len() >= 12 && &header_bytes[4..8] == b"ftyp" {
        return "MP4/ISOBMFF";
    }
    if header_bytes.len() >= 4 && header_bytes[..4] == [0x1A, 0x45, 0xDF, 0xA3] {
        return "MKV/WebM";
    }
    if header_bytes.len() >= 4 && &header_bytes[..4] == b"fLaC" {
        return "FLAC";
    }
    if header_bytes.len() >= 4 && &header_bytes[..4] == b"OggS" {
        return "OGG/Opus";
    }
    if header_bytes.len() >= 12 && &header_bytes[..4] == b"RIFF" && &header_bytes[8..12] == b"WAVE" {
        return "WAV";
    }
    if header_bytes.len() >= 3 && &header_bytes[..3] == b"ID3" {
        return "MP3";
    }
    if header_bytes.len() >= 2 && header_bytes[0] == 0xFF && (header_bytes[1] & 0xE0) == 0xE0 {
        return "MP3/AAC";
    }
    if header_bytes.len() >= 4 && &header_bytes[..4] == b"%PDF" {
        return "PDF";
    }
    if header_bytes.len() >= 8 && header_bytes[..8] == [0x89, b'P', b'N', b'G', 0x0D, 0x0A, 0x1A, 0x0A] {
        return "PNG";
    }
    if header_bytes.len() >= 3 && header_bytes[..3] == [0xFF, 0xD8, 0xFF] {
        return "JPEG";
    }
    "UNKNOWN"
}

/// Sanitizes an arbitrary string into a safe cross-filesystem filename (max 120 chars).
pub fn sanitize_filename(raw: &str) -> String {
    let mut cleaned = String::with_capacity(raw.len());
    for ch in raw.chars() {
        match ch {
            '/' | '\\' | ':' | '*' | '?' | '"' | '<' | '>' | '|' | '\n' | '\r' | '\t' => {
                cleaned.push('_');
            }
            _ => cleaned.push(ch),
        }
    }
    let trimmed = cleaned.trim().trim_matches('.');
    if trimmed.is_empty() {
        "OneCraft_Export".to_string()
    } else {
        trimmed.chars().take(120).collect()
    }
}

/// Computes lowercase hex SHA-256 digest.
pub fn sha256_hex(bytes: &[u8]) -> String {
    let digest = Sha256::digest(bytes);
    let mut out = String::with_capacity(64);
    for b in digest {
        out.push_str(&format!("{:02x}", b));
    }
    out
}

/// Constant-time-style case-insensitive SHA-256 verification.
pub fn verify_sha256(bytes: &[u8], expected_hex: &str) -> bool {
    let actual = sha256_hex(bytes);
    let expected = expected_hex.trim().to_ascii_lowercase();
    if actual.len() != expected.len() {
        return false;
    }
    let mut diff = 0u8;
    for (a, b) in actual.bytes().zip(expected.bytes()) {
        diff |= a ^ b;
    }
    diff == 0
}

#[derive(Debug, Deserialize)]
pub struct MediaSearchItem {
    pub id: String,
    pub title: String,
    pub artist: String,
    #[serde(default)]
    pub album: String,
}

#[derive(Debug, Serialize)]
pub struct RankedMediaHit {
    pub id: String,
    pub score: i32,
}

/// Fast fuzzy & token media ranking engine for library search.
pub fn rank_media_query(query: &str, items: &[MediaSearchItem]) -> Vec<RankedMediaHit> {
    let q = query.trim().to_ascii_lowercase();
    if q.is_empty() {
        return items
            .iter()
            .map(|it| RankedMediaHit {
                id: it.id.clone(),
                score: 1,
            })
            .collect();
    }
    let tokens: Vec<&str> = q.split_whitespace().collect();
    let mut hits = Vec::new();

    for item in items {
        let title_l = item.title.to_ascii_lowercase();
        let artist_l = item.artist.to_ascii_lowercase();
        let album_l = item.album.to_ascii_lowercase();

        let mut score = 0i32;
        if title_l == q {
            score += 120;
        } else if title_l.starts_with(&q) {
            score += 90;
        } else if title_l.contains(&q) {
            score += 70;
        }
        if artist_l.contains(&q) {
            score += 45;
        }
        if album_l.contains(&q) {
            score += 25;
        }

        let mut matched_tokens = 0usize;
        for tok in &tokens {
            if title_l.contains(tok) {
                score += 18;
                matched_tokens += 1;
            } else if artist_l.contains(tok) || album_l.contains(tok) {
                score += 10;
                matched_tokens += 1;
            }
        }
        if matched_tokens == tokens.len() && tokens.len() > 1 {
            score += 20;
        }

        if score == 0 && is_subsequence(&q, &title_l) {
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
    let mut h_chars = haystack.chars();
    for n in needle.chars() {
        if !h_chars.any(|h| h == n) {
            return false;
        }
    }
    true
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_media_and_rejects_html() {
        assert!(validate_media_candidate("clip.mp4", b"\x00\x00\x00\x18ftypisom", 250_000, 12_000));
        assert!(!validate_media_candidate("bad.mp4", b"<!DOCTYPE html><html>", 250_000, 12_000));
        assert!(!validate_media_candidate("script.js", b"console.log(1)", 250_000, 12_000));
        assert!(!validate_media_candidate("tiny.mp3", b"ID3\x04\x00", 12_000, 12_000));
    }

    #[test]
    fn sanitizes_filenames() {
        assert_eq!(sanitize_filename("  My:Video/2026*?.mp4  "), "My_Video_2026__.mp4");
        assert_eq!(sanitize_filename("..."), "OneCraft_Export");
    }

    #[test]
    fn verifies_sha256_digest() {
        let hex = sha256_hex(b"onecraft");
        assert_eq!(hex.len(), 64);
        assert!(verify_sha256(b"onecraft", &hex.to_uppercase()));
        assert!(!verify_sha256(b"other", &hex));
    }

    #[test]
    fn ranks_media_hits() {
        let items = vec![
            MediaSearchItem { id: "1".into(), title: "Starboy".into(), artist: "The Weeknd".into(), album: "".into() },
            MediaSearchItem { id: "2".into(), title: "Midnight Star".into(), artist: "Various".into(), album: "".into() },
        ];
        let hits = rank_media_query("starboy", &items);
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].id, "1");
    }
}
