//! OneCraft Rust Storage, Vault, Security & Delta OTA Patch Engine (`onecraft-storage`)
//!
//! - `vault`: Canonical document deduplicator, extension/MIME classifier, multi-key sorting & 30-day recycle bin
//! - `vcdiff`: Pure-Rust RFC 3284 VCDIFF (`xdelta3`) binary delta patch applier for fast OTA APK updates
//! - `security`: Iterated salted SHA-256 App Lock PIN derivation, constant-time verifier & semver OTA comparator

pub mod security;
pub mod vault;
pub mod vcdiff;

pub use security::{
    compare_semver, compute_lockout_cooldown_ms, derive_pin_hash_iterated,
    verify_pin_hash_iterated,
};
pub use vault::{
    classify_document_extension, compute_storage_analytics, compute_storage_breakdown,
    deduplicate_document_keys, format_storage_bytes, is_recycle_bin_expired,
    StorageAnalyticsInput, StorageAnalyticsSlice, StorageAnalyticsSummary,
    StorageCategoryBreakdown,
};
pub use vcdiff::{adler32_checksum, apply_vcdiff_patch, VcdiffError};
