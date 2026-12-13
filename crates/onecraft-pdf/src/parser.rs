//! Pure-Rust PDF 1.4–1.7 binary parser, xref inspector, metadata reader, and text operator extractor.

use onecraft_types::PdfHeaderInfo;
use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;

/// Lightweight summary of a parsed indirect PDF object (`N G obj ... endobj`).
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PdfObjectSummary {
    pub object_id: u32,
    pub generation: u16,
    pub byte_offset: usize,
    pub object_type: Option<String>,
    pub has_stream: bool,
}

/// Inspect raw PDF bytes without external C/C++ libraries.
/// Detects `%PDF-x.y` version, `%%EOF`, `/Encrypt`, `/Type /Page` count, `/Title`, and `/Author`.
pub fn inspect_pdf_bytes(bytes: &[u8]) -> PdfHeaderInfo {
    if bytes.len() < 8 || &bytes[0..5] != b"%PDF-" {
        return PdfHeaderInfo {
            valid_pdf: false,
            version: String::new(),
            estimated_pages: 0,
            encrypted: false,
            has_eof: false,
            title: None,
            author: None,
        };
    }

    let version: String = bytes[5..bytes.len().min(12)]
        .iter()
        .take_while(|&&b| b.is_ascii_digit() || b == b'.')
        .map(|&b| b as char)
        .collect();

    let lossy = String::from_utf8_lossy(bytes);
    let has_eof = lossy.contains("%%EOF");
    let encrypted = lossy.contains("/Encrypt");

    let mut estimated_pages = 0usize;
    let mut search_from = 0usize;
    while let Some(rel) = lossy[search_from..].find("/Type") {
        let pos = search_from + rel + 5;
        let rest = lossy[pos..].trim_start();
        if let Some(after_page) = rest.strip_prefix("/Page") {
            if after_page.chars().next() != Some('s') {
                estimated_pages += 1;
            }
        }
        search_from = pos;
    }

    let title = extract_pdf_info_string(&lossy, "/Title");
    let author = extract_pdf_info_string(&lossy, "/Author");

    PdfHeaderInfo {
        valid_pdf: true,
        version: if version.is_empty() {
            "1.4".to_string()
        } else {
            version
        },
        estimated_pages,
        encrypted,
        has_eof,
        title,
        author,
    }
}

/// Scan indirect objects and return a sorted index of object metadata.
pub fn scan_indirect_objects(bytes: &[u8]) -> Vec<PdfObjectSummary> {
    let text = String::from_utf8_lossy(bytes);
    let mut out = Vec::new();
    let mut cursor = 0usize;
    while let Some(rel) = text[cursor..].find(" obj") {
        let obj_kw = cursor + rel;
        let line_start = text[..obj_kw].rfind('\n').map(|i| i + 1).unwrap_or(0);
        let header = text[line_start..obj_kw].trim();
        let parts: Vec<&str> = header.split_whitespace().collect();
        if parts.len() == 2 {
            if let (Ok(id), Ok(gen)) = (parts[0].parse::<u32>(), parts[1].parse::<u16>()) {
                let body_start = obj_kw + 4;
                let body_end = text[body_start..]
                    .find("endobj")
                    .map(|e| body_start + e)
                    .unwrap_or(text.len());
                let body = &text[body_start..body_end];
                let object_type = extract_type_name(body);
                let has_stream = body.contains("stream") && body.contains("endstream");
                out.push(PdfObjectSummary {
                    object_id: id,
                    generation: gen,
                    byte_offset: line_start,
                    object_type,
                    has_stream,
                });
                cursor = body_end;
                continue;
            }
        }
        cursor = obj_kw + 4;
    }
    out
}

/// Parse classical PDF `xref` section into an `(object_id -> byte_offset)` table.
pub fn parse_xref_offsets(bytes: &[u8]) -> BTreeMap<u32, usize> {
    let text = String::from_utf8_lossy(bytes);
    let mut table = BTreeMap::new();
    let Some(xref_pos) = text.rfind("xref") else {
        return table;
    };
    let mut lines = text[xref_pos + 4..].lines().map(str::trim).filter(|l| !l.is_empty());
    let Some(range_line) = lines.next() else {
        return table;
    };
    let mut parts = range_line.split_whitespace();
    let Ok(mut obj_id) = parts.next().unwrap_or("0").parse::<u32>() else {
        return table;
    };
    let Ok(count) = parts.next().unwrap_or("0").parse::<usize>() else {
        return table;
    };

    for _ in 0..count {
        let Some(entry) = lines.next() else {
            break;
        };
        if entry.starts_with("trailer") {
            break;
        }
        let cols: Vec<&str> = entry.split_whitespace().collect();
        if cols.len() >= 3 && cols[2] == "n" {
            if let Ok(offset) = cols[0].parse::<usize>() {
                table.insert(obj_id, offset);
            }
        }
        obj_id = obj_id.saturating_add(1);
    }
    table
}

/// Extract human-readable text strings from uncompressed PDF content streams (`(...) Tj` and `[...] TJ`).
pub fn extract_text_operators(content_stream: &str) -> Vec<String> {
    let mut lines = Vec::new();
    let chars: Vec<char> = content_stream.chars().collect();
    let mut i = 0usize;
    let mut current_line = String::new();

    while i < chars.len() {
        if chars[i] == '(' {
            i += 1;
            let mut literal = String::new();
            let mut depth = 1i32;
            let mut escaped = false;
            while i < chars.len() && depth > 0 {
                let ch = chars[i];
                if escaped {
                    match ch {
                        'n' => literal.push('\n'),
                        'r' => literal.push('\r'),
                        't' => literal.push('\t'),
                        other => literal.push(other),
                    }
                    escaped = false;
                } else if ch == '\\' {
                    escaped = true;
                } else if ch == '(' {
                    depth += 1;
                    literal.push(ch);
                } else if ch == ')' {
                    depth -= 1;
                    if depth > 0 {
                        literal.push(ch);
                    }
                } else {
                    literal.push(ch);
                }
                i += 1;
            }
            if !literal.is_empty() {
                current_line.push_str(&literal);
            }
        } else if chars[i] == 'T' && i + 1 < chars.len() && matches!(chars[i + 1], '*' | 'd' | 'D') {
            let trimmed = current_line.trim();
            if !trimmed.is_empty() {
                lines.push(trimmed.to_string());
                current_line.clear();
            }
            i += 2;
        } else {
            i += 1;
        }
    }

    let trailing = current_line.trim();
    if !trailing.is_empty() {
        lines.push(trailing.to_string());
    }
    lines
}

fn extract_type_name(dict_text: &str) -> Option<String> {
    let idx = dict_text.find("/Type")?;
    let rest = dict_text[idx + 5..].trim_start();
    if !rest.starts_with('/') {
        return None;
    }
    let name: String = rest[1..]
        .chars()
        .take_while(|c| c.is_ascii_alphanumeric())
        .collect();
    if name.is_empty() {
        None
    } else {
        Some(name)
    }
}

fn extract_pdf_info_string(pdf_text: &str, key: &str) -> Option<String> {
    let idx = pdf_text.find(key)?;
    let rest = pdf_text[idx + key.len()..].trim_start();
    if !rest.starts_with('(') {
        return None;
    }
    let mut out = String::new();
    let mut escaped = false;
    for ch in rest[1..].chars() {
        if escaped {
            out.push(ch);
            escaped = false;
        } else if ch == '\\' {
            escaped = true;
        } else if ch == ')' {
            break;
        } else {
            out.push(ch);
        }
    }
    let trimmed = out.trim();
    if trimmed.is_empty() {
        None
    } else {
        Some(trimmed.to_string())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::writer::build_minimal_pdf_bytes;

    #[test]
    fn parses_objects_xref_and_text_operators() {
        let pdf = build_minimal_pdf_bytes(
            "OneCraft Architecture",
            &["Hello Rust PDF\nSecond Line".to_string()],
        );
        let info = inspect_pdf_bytes(&pdf);
        assert!(info.valid_pdf);
        assert_eq!(info.estimated_pages, 1);
        assert_eq!(info.title.as_deref(), Some("OneCraft Architecture"));

        let objs = scan_indirect_objects(&pdf);
        assert!(objs.len() >= 6);
        assert!(objs.iter().any(|o| o.object_type.as_deref() == Some("Catalog")));
        assert!(objs.iter().any(|o| o.has_stream));

        let xref = parse_xref_offsets(&pdf);
        assert!(xref.contains_key(&1));
        assert!(xref.contains_key(&5));

        let stream = "BT /F1 12 Tf 54 740 Td (Hello \\(Rust\\)) Tj T* (Line 2) Tj ET";
        let extracted = extract_text_operators(stream);
        assert_eq!(extracted, vec!["Hello (Rust)", "Line 2"]);
    }
}
