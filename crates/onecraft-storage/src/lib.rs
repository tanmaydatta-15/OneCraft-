//! OneCraft Rust Storage & Document Vault Engine (`onecraft-storage`)
//! - Canonical-path + `(display_name, size_bytes)` document deduplicator
//! - Extension -> Docs category & MIME type classifier
//! - 30-day recycle bin retention check & human-readable storage formatter

use onecraft_types::{DocumentClassification, DocumentDedupKey};
use std::collections::HashSet;

const THIRTY_DAYS_MS: i64 = 30 * 24 * 60 * 60 * 1000;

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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn deduplicates_canonical_paths_and_name_size() {
        let items = vec![
            DocumentDedupKey {
                id: "old".to_string(),
                canonical_path: "/storage/emulated/0/Download/Spec.pdf".to_string(),
                display_name: "Spec.pdf".to_string(),
                size_bytes: 4096,
                modified_at: 100,
            },
            DocumentDedupKey {
                id: "new".to_string(),
                canonical_path: "/storage/emulated/0/Download/Spec.pdf".to_string(),
                display_name: "Spec.pdf".to_string(),
                size_bytes: 4096,
                modified_at: 200,
            },
            DocumentDedupKey {
                id: "dup_copy".to_string(),
                canonical_path: "/storage/emulated/0/Documents/Spec.pdf".to_string(),
                display_name: "spec.pdf".to_string(),
                size_bytes: 4096,
                modified_at: 150,
            },
            DocumentDedupKey {
                id: "sheet".to_string(),
                canonical_path: "/storage/emulated/0/Documents/Budget.xlsx".to_string(),
                display_name: "Budget.xlsx".to_string(),
                size_bytes: 8192,
                modified_at: 120,
            },
        ];
        let kept = deduplicate_document_keys(&items);
        assert_eq!(kept, vec!["new", "sheet"]);
    }

    #[test]
    fn classifies_extensions_and_formats_sizes() {
        assert_eq!(classify_document_extension("report.pdf").category, "PDF");
        assert_eq!(classify_document_extension("deck.pptx").category, "PPT");
        assert_eq!(classify_document_extension("budget.xlsx").category, "EXCEL");
        assert_eq!(classify_document_extension("notes.docx").category, "WORD");
        assert_eq!(format_storage_bytes(1_572_864), "1.5 MB");
        assert!(is_recycle_bin_expired(1_000, 1_000 + THIRTY_DAYS_MS));
    }
}
