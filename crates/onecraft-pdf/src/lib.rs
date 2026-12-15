//! OneCraft Rust PDF Engine (`onecraft-pdf`)
//!
//! Full offline pure-Rust PDF core modeled after `pdfcraft-android`:
//! - `parser`: PDF 1.4–1.7 binary tokenizer, object/dictionary inspector, xref & text stream extractor
//! - `writer`: Spec-compliant multi-page PDF 1.4 writer with text wrapping, annotations, strokes & watermarks
//! - `operations`: Page range parser, page deck manager, N-up/booklet imposition & ADF duplex interleaving
//! - `security`: Offline PII redaction engine, X.509 certificate fingerprints & permission bitmasks
//! - `diff`: Line-level and word-level LCS document comparison
//! - `qr`: Offline multi-version QR matrix encoder with mask scoring & SVG export
//! - `reader_state`: Reading position, E-Ink contrast LUT, Two-Page Spread pairs & undo/redo stack

pub mod diff;
pub mod operations;
pub mod parser;
pub mod qr;
pub mod reader_state;
pub mod security;
pub mod writer;

pub use diff::{diff_line_slices, diff_lines, diff_words, summarize_diff, DiffSummary, WordDiffToken};
pub use operations::{
    build_booklet_imposition, compute_nup_placements, format_bates_number, generate_bates_numbers,
    interleave_odd_even, parse_page_ranges, reorder_page_indices, split_into_page_chunks,
    NupPlacement, PageDeck, PageDeckItem,
};
pub use parser::{extract_text_operators, inspect_pdf_bytes, parse_xref_offsets, PdfObjectSummary};
pub use qr::{encode_qr_matrix, qr_to_ascii, qr_to_svg};
pub use reader_state::{
    compute_eink_contrast_lut, compute_spread_pairs, compute_vertical_scroll_page,
    plan_vertical_prefetch_window, PdfReaderSession, PdfUndoCommand, PdfUndoStack,
    PdfVerticalScrollWindow, SpreadPair,
};
pub use security::{
    build_signature_appearance, decode_pdf_permissions, encode_pdf_permissions,
    find_redaction_spans, format_cert_fingerprint, PdfPermissionFlags, SignatureAppearanceSpec,
};
pub use writer::{
    build_minimal_pdf_bytes, PdfColorRgb, PdfDocumentBuilder, PdfPageBuilder, PdfStroke,
    PdfTextBlock, PdfWatermarkConfig,
};
