//! Document Vault canonical deduplicator, MIME/category classifier, 30-day recycle bin, and storage breakdown.

use onecraft_types::{DocumentClassification, DocumentDedupKey};
use serde::{Deserialize, Serialize};
use std::collections::{BTreeMap, HashSet};

const THIRTY_DAYS_MS: i64 = 30 * 24 * 60 * 60 * 1000;

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct StorageCategoryBreakdown {
    pub category: String,
    pub file_count: usize,
    pub total_bytes: u64,
    pub formatted_size: String,
}

/// Deduplicate document entries by canonical path first, then `(display_name_lowercase, size_bytes)`,
/// preserving newest `modified_at` entry first and returning surviving document IDs.
pub fn deduplicate_document_keys(items: &[DocumentDedupKey]) -> Vec<String> {
    let mut sorted = items.to_vec();
    sorted.sort_by(|a, b| b.modified_at.cmp(&a.modified_at));

    let mut seen_paths: HashSet<String> = HashSet::new();
    let mut seen_name_size: HashSet<(String, i64)> = HashSet::new();
    let mut kept_ids = Vec::new();

    for item in sorted {
        let norm_path = normalize_canonical_path(&item.canonical_path);
        if !norm_path.is_empty() && !seen_paths.insert(norm_path) {
            continue;
        }
        let name_key = (item.display_name.trim().to_ascii_lowercase(), item.size_bytes);
        if !name_key.0.is_empty() && item.size_bytes > 0 && !seen_name_size.insert(name_key) {
            continue;
        }
        kept_ids.push(item.id);
    }
    kept_ids
}

fn normalize_canonical_path(path: &str) -> String {
    path.trim()
        .replace('\\', "/")
        .replace("//", "/")
        .to_ascii_lowercase()
}

/// Classify a file extension or filename into Docs category, MIME type, and badge label.
pub fn classify_document_extension(ext_or_name: &str) -> DocumentClassification {
    let ext = ext_or_name
        .trim()
        .rsplit('.')
        .next()
        .unwrap_or("")
        .to_ascii_lowercase();
    match ext.as_str() {
        "pdf" => DocumentClassification {
            category: "PDF".to_string(),
            mime_type: "application/pdf".to_string(),
            badge: "PDF".to_string(),
        },
        "doc" | "docx" | "odt" | "rtf" => DocumentClassification {
            category: "WORD".to_string(),
            mime_type: "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                .to_string(),
            badge: "DOC".to_string(),
        },
        "xls" | "xlsx" | "csv" | "tsv" | "ods" => DocumentClassification {
            category: "EXCEL".to_string(),
            mime_type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                .to_string(),
            badge: "XLS".to_string(),
        },
        "ppt" | "pptx" | "odp" => DocumentClassification {
            category: "PPT".to_string(),
            mime_type: "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                .to_string(),
            badge: "PPT".to_string(),
        },
        "txt" | "md" | "markdown" | "log" | "json" | "xml" => DocumentClassification {
            category: "TXT".to_string(),
            mime_type: "text/plain".to_string(),
            badge: "TXT".to_string(),
        },
        _ => DocumentClassification {
            category: "OTHER".to_string(),
            mime_type: "application/octet-stream".to_string(),
            badge: "FILE".to_string(),
        },
    }
}

/// Aggregate file counts and byte totals by document category for Vault storage telemetry.
pub fn compute_storage_breakdown(items: &[DocumentDedupKey]) -> Vec<StorageCategoryBreakdown> {
    let mut map: BTreeMap<String, (usize, u64)> = BTreeMap::new();
    for item in items {
        let cat = classify_document_extension(&item.display_name).category;
        let entry = map.entry(cat).or_insert((0, 0));
        entry.0 += 1;
        entry.1 = entry.1.saturating_add(item.size_bytes.max(0) as u64);
    }
    map.into_iter()
        .map(|(category, (file_count, total_bytes))| StorageCategoryBreakdown {
            category,
            file_count,
            total_bytes,
            formatted_size: format_storage_bytes(total_bytes),
        })
        .collect()
}

/// Returns `true` if a soft-deleted document has exceeded the 30-day offline recycle-bin window.
pub fn is_recycle_bin_expired(deleted_at_ms: i64, now_ms: i64) -> bool {
    deleted_at_ms > 0 && now_ms.saturating_sub(deleted_at_ms) >= THIRTY_DAYS_MS
}

/// Format byte sizes cleanly (`1.4 MB`, `820 KB`, `64 B`).
pub fn format_storage_bytes(bytes: u64) -> String {
    const KB: f64 = 1024.0;
    const MB: f64 = 1024.0 * 1024.0;
    const GB: f64 = 1024.0 * 1024.0 * 1024.0;
    let b = bytes as f64;
    if b >= GB {
        format!("{:.2} GB", b / GB)
    } else if b >= MB {
        format!("{:.1} MB", b / MB)
    } else if b >= KB {
        format!("{:.0} KB", b / KB)
    } else {
        format!("{bytes} B")
    }
}
