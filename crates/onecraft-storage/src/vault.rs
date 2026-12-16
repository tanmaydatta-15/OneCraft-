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

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct StorageAnalyticsInput {
    pub downloaded_video_bytes: u64,
    pub downloaded_video_count: usize,
    pub downloaded_audio_bytes: u64,
    pub downloaded_audio_count: usize,
    pub exported_media_bytes: u64,
    pub exported_media_count: usize,
    pub cached_documents_bytes: u64,
    pub cached_documents_count: usize,
    pub trashed_documents_bytes: u64,
    pub trashed_documents_count: usize,
    pub artwork_cache_bytes: u64,
    pub lyrics_cache_bytes: u64,
    pub temp_files_bytes: u64,
    pub temp_files_count: usize,
    pub device_total_bytes: u64,
    pub device_available_bytes: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct StorageAnalyticsSlice {
    pub id: String,
    pub label: String,
    pub bytes: u64,
    pub file_count: usize,
    pub percent: f32,
    pub formatted_size: String,
    pub reclaimable: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct StorageAnalyticsSummary {
    pub total_app_bytes: u64,
    pub formatted_total: String,
    pub downloaded_media_bytes: u64,
    pub cached_documents_bytes: u64,
    pub temporary_files_bytes: u64,
    pub reclaimable_bytes: u64,
    pub formatted_reclaimable: String,
    pub device_used_percent: f32,
    pub health_label: String,
    pub slices: Vec<StorageAnalyticsSlice>,
    pub sub_bars: Vec<StorageAnalyticsSlice>,
}

/// Computes Storage Analytics Dashboard percentages, donut slices, subcategory bars,
/// and reclaimable space health metrics in pure Rust.
pub fn compute_storage_analytics(input: &StorageAnalyticsInput) -> StorageAnalyticsSummary {
    let downloaded_media_bytes = input
        .downloaded_video_bytes
        .saturating_add(input.downloaded_audio_bytes)
        .saturating_add(input.exported_media_bytes);
    let downloaded_media_count = input
        .downloaded_video_count
        .saturating_add(input.downloaded_audio_count)
        .saturating_add(input.exported_media_count);

    let cached_docs_total = input
        .cached_documents_bytes
        .saturating_add(input.trashed_documents_bytes);
    let cached_docs_count = input
        .cached_documents_count
        .saturating_add(input.trashed_documents_count);

    let temp_total = input
        .temp_files_bytes
        .saturating_add(input.artwork_cache_bytes)
        .saturating_add(input.lyrics_cache_bytes);

    let total_app_bytes = downloaded_media_bytes
        .saturating_add(cached_docs_total)
        .saturating_add(temp_total);
    let reclaimable_bytes = temp_total.saturating_add(input.trashed_documents_bytes);

    let pct = |bytes: u64, denom: u64| -> f32 {
        if denom == 0 {
            0.0
        } else {
            ((bytes as f64 / denom as f64) * 100.0).clamp(0.0, 100.0) as f32
        }
    };

    let slices = vec![
        StorageAnalyticsSlice {
            id: "downloaded_media".to_string(),
            label: "Downloaded Media".to_string(),
            bytes: downloaded_media_bytes,
            file_count: downloaded_media_count,
            percent: pct(downloaded_media_bytes, total_app_bytes),
            formatted_size: format_storage_bytes(downloaded_media_bytes),
            reclaimable: false,
        },
        StorageAnalyticsSlice {
            id: "cached_documents".to_string(),
            label: "Cached Documents".to_string(),
            bytes: cached_docs_total,
            file_count: cached_docs_count,
            percent: pct(cached_docs_total, total_app_bytes),
            formatted_size: format_storage_bytes(cached_docs_total),
            reclaimable: input.trashed_documents_bytes > 0,
        },
        StorageAnalyticsSlice {
            id: "temporary_files".to_string(),
            label: "Temporary & Cache".to_string(),
            bytes: temp_total,
            file_count: input.temp_files_count,
            percent: pct(temp_total, total_app_bytes),
            formatted_size: format_storage_bytes(temp_total),
            reclaimable: true,
        },
    ];

    let max_sub = [
        input.downloaded_video_bytes,
        input.downloaded_audio_bytes,
        input.exported_media_bytes,
        input.cached_documents_bytes,
        input.artwork_cache_bytes,
        input.temp_files_bytes,
    ]
    .into_iter()
    .max()
    .unwrap_or(0);

    let sub_bars = vec![
        StorageAnalyticsSlice {
            id: "dl_video".to_string(),
            label: "Videos".to_string(),
            bytes: input.downloaded_video_bytes,
            file_count: input.downloaded_video_count,
            percent: pct(input.downloaded_video_bytes, max_sub),
            formatted_size: format_storage_bytes(input.downloaded_video_bytes),
            reclaimable: false,
        },
        StorageAnalyticsSlice {
            id: "dl_audio".to_string(),
            label: "Audio".to_string(),
            bytes: input.downloaded_audio_bytes,
            file_count: input.downloaded_audio_count,
            percent: pct(input.downloaded_audio_bytes, max_sub),
            formatted_size: format_storage_bytes(input.downloaded_audio_bytes),
            reclaimable: false,
        },
        StorageAnalyticsSlice {
            id: "exported".to_string(),
            label: "Converted".to_string(),
            bytes: input.exported_media_bytes,
            file_count: input.exported_media_count,
            percent: pct(input.exported_media_bytes, max_sub),
            formatted_size: format_storage_bytes(input.exported_media_bytes),
            reclaimable: false,
        },
        StorageAnalyticsSlice {
            id: "docs".to_string(),
            label: "Documents".to_string(),
            bytes: input.cached_documents_bytes,
            file_count: input.cached_documents_count,
            percent: pct(input.cached_documents_bytes, max_sub),
            formatted_size: format_storage_bytes(input.cached_documents_bytes),
            reclaimable: false,
        },
        StorageAnalyticsSlice {
            id: "artwork".to_string(),
            label: "Art & Lyrics".to_string(),
            bytes: input.artwork_cache_bytes.saturating_add(input.lyrics_cache_bytes),
            file_count: 0,
            percent: pct(
                input.artwork_cache_bytes.saturating_add(input.lyrics_cache_bytes),
                max_sub,
            ),
            formatted_size: format_storage_bytes(
                input.artwork_cache_bytes.saturating_add(input.lyrics_cache_bytes),
            ),
            reclaimable: true,
        },
        StorageAnalyticsSlice {
            id: "temp".to_string(),
            label: "Temp Files".to_string(),
            bytes: input.temp_files_bytes,
            file_count: input.temp_files_count,
            percent: pct(input.temp_files_bytes, max_sub),
            formatted_size: format_storage_bytes(input.temp_files_bytes),
            reclaimable: true,
        },
    ];

    let device_used_percent = if input.device_total_bytes > 0 {
        let used = input
            .device_total_bytes
            .saturating_sub(input.device_available_bytes);
        pct(used, input.device_total_bytes)
    } else {
        0.0
    };

    let health_label = if reclaimable_bytes >= 250 * 1024 * 1024 {
        "Cleanup Recommended".to_string()
    } else if device_used_percent >= 90.0 {
        "Device Storage Low".to_string()
    } else if reclaimable_bytes >= 50 * 1024 * 1024 {
        "Moderate Cache".to_string()
    } else {
        "Optimal Storage".to_string()
    };

    StorageAnalyticsSummary {
        total_app_bytes,
        formatted_total: format_storage_bytes(total_app_bytes),
        downloaded_media_bytes,
        cached_documents_bytes: cached_docs_total,
        temporary_files_bytes: temp_total,
        reclaimable_bytes,
        formatted_reclaimable: format_storage_bytes(reclaimable_bytes),
        device_used_percent,
        health_label,
        slices,
        sub_bars,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn storage_analytics_aggregates_slices_and_reclaimable_space() {
        let res = compute_storage_analytics(&StorageAnalyticsInput {
            downloaded_video_bytes: 300 * 1024 * 1024,
            downloaded_video_count: 5,
            downloaded_audio_bytes: 100 * 1024 * 1024,
            downloaded_audio_count: 20,
            exported_media_bytes: 50 * 1024 * 1024,
            exported_media_count: 3,
            cached_documents_bytes: 80 * 1024 * 1024,
            cached_documents_count: 14,
            trashed_documents_bytes: 20 * 1024 * 1024,
            trashed_documents_count: 2,
            artwork_cache_bytes: 30 * 1024 * 1024,
            lyrics_cache_bytes: 2 * 1024 * 1024,
            temp_files_bytes: 68 * 1024 * 1024,
            temp_files_count: 11,
            device_total_bytes: 128 * 1024 * 1024 * 1024,
            device_available_bytes: 40 * 1024 * 1024 * 1024,
        });
        assert_eq!(res.slices.len(), 3);
        assert_eq!(res.sub_bars.len(), 6);
        assert_eq!(res.downloaded_media_bytes, 450 * 1024 * 1024);
        assert_eq!(res.cached_documents_bytes, 100 * 1024 * 1024);
        assert_eq!(res.temporary_files_bytes, 100 * 1024 * 1024);
        assert_eq!(res.reclaimable_bytes, 120 * 1024 * 1024);
        assert_eq!(res.health_label, "Moderate Cache");
    }
}
