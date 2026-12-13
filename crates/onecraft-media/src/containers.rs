//! Binary container inspection, MP4/FLAC/ID3v2/PNG header parsers, SHA-256, and filename sanitization.

use onecraft_types::MagicInspection;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

const REJECTED_EXTS: &[&str] = &[
    "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml", "map", "log", "tmp",
    "part", "bak", "ini", "cfg", "sh", "bat", "py", "kt", "java", "rs",
];

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct FlacStreamInfo {
    pub sample_rate_hz: u32,
    pub channels: u8,
    pub bits_per_sample: u8,
    pub total_samples: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct Id3v2Summary {
    pub major_version: u8,
    pub revision: u8,
    pub tag_size_bytes: u32,
}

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
    if header.len() >= 8 && &header[0..8] == b"\x89PNG\r\n\x1a\n" {
        return MagicInspection {
            is_valid_media: true,
            format: "PNG".to_string(),
            reason: "Valid PNG image".to_string(),
        };
    }
    if header.len() >= 3 && header[0] == 0xFF && header[1] == 0xD8 && header[2] == 0xFF {
        return MagicInspection {
            is_valid_media: true,
            format: "JPEG".to_string(),
            reason: "Valid JPEG image".to_string(),
        };
    }
    MagicInspection {
        is_valid_media: true,
        format: "UNKNOWN".to_string(),
        reason: "Unrecognized binary stream (not HTML error)".to_string(),
    }
}

pub fn detect_magic_container(header: &[u8]) -> String {
    inspect_magic_bytes(header).format
}

/// Extract ISO-BMFF 4-character major brand (`isom`, `mp42`, `M4A `, `avif`, `heic`).
pub fn parse_mp4_major_brand(header: &[u8]) -> Option<String> {
    if header.len() >= 12 && &header[4..8] == b"ftyp" {
        Some(String::from_utf8_lossy(&header[8..12]).trim().to_string())
    } else {
        None
    }
}

/// Parse FLAC `STREAMINFO` metadata block (minimum 42 bytes) for lossless audio telemetry.
pub fn parse_flac_stream_info(bytes: &[u8]) -> Option<FlacStreamInfo> {
    if bytes.len() < 42 || &bytes[0..4] != b"fLaC" {
        return None;
    }
    let block_type = bytes[4] & 0x7F;
    if block_type != 0 {
        return None;
    }
    let d = &bytes[8..42];
    let sample_rate_hz =
        ((d[10] as u32) << 12) | ((d[11] as u32) << 4) | ((d[12] as u32) >> 4);
    let channels = ((d[12] >> 1) & 0x07) + 1;
    let bits_per_sample = (((d[12] & 0x01) << 4) | ((d[13] >> 4) & 0x0F)) + 1;
    let total_samples = (((d[13] & 0x0F) as u64) << 32)
        | ((d[14] as u64) << 24)
        | ((d[15] as u64) << 16)
        | ((d[16] as u64) << 8)
        | (d[17] as u64);
    Some(FlacStreamInfo {
        sample_rate_hz,
        channels,
        bits_per_sample,
        total_samples,
    })
}

/// Parse 10-byte ID3v2 header with synchsafe tag length.
pub fn parse_id3v2_header(bytes: &[u8]) -> Option<Id3v2Summary> {
    if bytes.len() < 10 || &bytes[0..3] != b"ID3" {
        return None;
    }
    let size = (((bytes[6] & 0x7F) as u32) << 21)
        | (((bytes[7] & 0x7F) as u32) << 14)
        | (((bytes[8] & 0x7F) as u32) << 7)
        | ((bytes[9] & 0x7F) as u32);
    Some(Id3v2Summary {
        major_version: bytes[3],
        revision: bytes[4],
        tag_size_bytes: size,
    })
}

/// Parse PNG width and height from the IHDR chunk (`bytes[16..24]`).
pub fn parse_png_dimensions(bytes: &[u8]) -> Option<(u32, u32)> {
    if bytes.len() < 24 || &bytes[0..8] != b"\x89PNG\r\n\x1a\n" || &bytes[12..16] != b"IHDR" {
        return None;
    }
    let w = u32::from_be_bytes([bytes[16], bytes[17], bytes[18], bytes[19]]);
    let h = u32::from_be_bytes([bytes[20], bytes[21], bytes[22], bytes[23]]);
    Some((w, h))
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
