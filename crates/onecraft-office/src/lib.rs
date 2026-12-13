//! OneCraft Rust Office Suite Engine (`onecraft-office`)
//!
//! Pure-Rust offline office workbench powering:
//! - `word`: WordCraft rich-document AST, Markdown/WYSIWYG normalizer, stats & OOXML DOCX builder
//! - `grid`: GridCraft 25+ formula evaluator, dependency resolver, RFC-4180 CSV & OOXML XLSX XML builder
//! - `deck`: DeckCraft slide deck model, non-overlapping 16:9 EMU geometry & OOXML PPTX XML builder
//! - `templates`: Full offline Document & Office Templates catalog (Word, Excel, PPT, Notes)
//! - `xml`: Safe OOXML escaping & shared package manifest builders

pub mod deck;
pub mod grid;
pub mod templates;
pub mod word;
pub mod xml;

pub use deck::{
    build_pptx_notes_xml, build_pptx_presentation_xml, build_pptx_slide_xml,
    default_pptx_slide_geometry, SlideDeck, SlideItem, SlideTheme,
};
pub use grid::{
    col_index_to_letters, evaluate_formula, evaluate_sheet_grid, format_cell_number,
    parse_cell_ref, parse_csv, serialize_csv, build_xlsx_sheet_xml, CellNumberFormat,
};
pub use templates::{builtin_templates, templates_by_category, OfficeTemplate};
pub use word::{
    analyze_document_stats, build_docx_document_xml, build_docx_styles_xml,
    markdown_to_rich_blocks, rich_blocks_to_plain_text, strip_markdown_syntax, RichBlock,
    RichBlockKind,
};
pub use xml::{escape_xml, ooxml_root_rels};
