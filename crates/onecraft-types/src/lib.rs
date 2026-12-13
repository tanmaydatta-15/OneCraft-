//! Shared domain types and JSON IPC models for the OneCraft Rust workspace.

use serde::{Deserialize, Serialize};
use std::fmt;

/// Metadata describing an active crate inside the OneCraft Rust workspace.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CrateModuleInfo {
    pub id: String,
    pub crate_name: String,
    pub path: String,
    pub summary: String,
}

/// Result of inspecting file header magic bytes.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct MagicInspection {
    pub is_valid_media: bool,
    pub format: String,
    pub reason: String,
}

/// Input item for fuzzy media library search.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct MediaSearchItem {
    pub id: String,
    pub title: String,
    pub artist: String,
    #[serde(default)]
    pub album: String,
}

/// Ranked fuzzy search match returned to Kotlin UI.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct RankedMediaHit {
    pub id: String,
    pub score: i32,
}

/// Generic scored index match.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct ScoredMatch {
    pub index: usize,
    pub score: f64,
}

/// Timestamped lyric line for LRC parsing and synced playback.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct LrcLine {
    pub time_ms: i64,
    pub text: String,
}

/// Enriched lyric line with offline transliteration and RTL detection.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ParsedLyricLine {
    pub timestamp_ms: i64,
    pub text: String,
    pub romanized: String,
    pub is_rtl: bool,
}

/// Cleaned media title extracted from release/scene filenames.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CleanedTitle {
    pub clean_title: String,
    pub year: Option<String>,
    pub season_episode: Option<String>,
    pub wikipedia_query: String,
}

/// HTTP Range chunk slice for parallel downloads.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ChunkRange {
    pub index: usize,
    pub start: u64,
    pub end: u64,
}

/// Optimal offline output container routing decision.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ContainerDecision {
    pub container: String,
    pub extension: String,
    pub requires_remux: bool,
    pub reason: String,
}

/// Hardware/software codec diagnostic evaluation.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CodecCapabilityScore {
    pub codec: String,
    pub score: u8,
    pub tier: String,
    pub notes: String,
}

/// Line-level LCS diff entry for PDF / document comparisons.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DiffLine {
    pub kind: String, // "UNCHANGED" | "ADDED" | "REMOVED"
    pub text: String,
}

/// Offline QR matrix representation.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct QrMatrix {
    pub size: usize,
    pub modules: Vec<Vec<u8>>,
}

/// Pure-Rust PDF binary header and structure inspection summary.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PdfHeaderInfo {
    pub valid_pdf: bool,
    pub version: String,
    pub estimated_pages: usize,
    pub encrypted: bool,
    pub has_eof: bool,
    pub title: Option<String>,
    pub author: Option<String>,
}

/// Sensitive span detected for offline PDF redaction.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct RedactionMatch {
    pub kind: String,
    pub start: usize,
    pub end: usize,
    pub preview: String,
}

/// Guaranteed non-overlapping 16:9 widescreen PPTX OpenXML EMU geometry.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PptxSlideGeometry {
    pub title_x_emu: i64,
    pub title_y_emu: i64,
    pub title_cx_emu: i64,
    pub title_cy_emu: i64,
    pub body_x_emu: i64,
    pub body_y_emu: i64,
    pub body_cx_emu: i64,
    pub body_cy_emu: i64,
}

/// WordCraft live document reading statistics.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DocumentStats {
    pub words: usize,
    pub characters: usize,
    pub paragraphs: usize,
    pub reading_minutes: usize,
}

/// Offline extractive summarization output.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SummaryResult {
    pub headline: String,
    pub bullets: Vec<String>,
    pub keywords: Vec<String>,
    pub sentence_count: usize,
}

/// Document index candidate for canonical deduplication.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DocumentDedupKey {
    pub id: String,
    pub canonical_path: String,
    pub display_name: String,
    pub size_bytes: i64,
    pub modified_at: i64,
}

/// File extension classification for the Docs hub.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DocumentClassification {
    pub category: String,
    pub mime_type: String,
    pub badge: String,
}

/// Unified error type across OneCraft Rust crates.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum OneCraftError {
    InvalidInput(String),
    ParseError(String),
    MathError(String),
    SerializationError(String),
}

impl fmt::Display for OneCraftError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::InvalidInput(msg) => write!(f, "invalid input: {msg}"),
            Self::ParseError(msg) => write!(f, "parse error: {msg}"),
            Self::MathError(msg) => write!(f, "math error: {msg}"),
            Self::SerializationError(msg) => write!(f, "serialization error: {msg}"),
        }
    }
}

impl std::error::Error for OneCraftError {}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn error_display_formats_cleanly() {
        let err = OneCraftError::MathError("division by zero".to_string());
        assert_eq!(err.to_string(), "math error: division by zero");
    }
}
