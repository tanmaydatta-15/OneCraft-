//! OneCraft Rust PDF Engine (`onecraft-pdf`)
//! Pure-Rust offline PDF core modeled after PdfCraft:
//! - PDF 1.4/1.7 binary header, encryption, page-count & `/Info` metadata inspector
//! - Pure-Rust minimal valid multi-page PDF 1.4 document writer
//! - Bates numbering & page-range parser (`"1-3, 5, 10-8"`)
//! - Odd/Even duplex page interleaving & page deck reorder/split transforms
//! - Line-by-line LCS document comparison diff
//! - Offline QR matrix encoder, PII redaction span matcher & X.509 fingerprint formatter

use onecraft_types::{DiffLine, PdfHeaderInfo, QrMatrix, RedactionMatch};
use std::collections::BTreeSet;

/// Inspect raw PDF bytes without external C/C++ libraries.
/// Detects `%PDF-x.y` version, `%%EOF`, `/Encrypt`, estimated `/Type /Page` count, and `/Title` / `/Author`.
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

    // Count `/Type /Page` excluding `/Type /Pages`
    let mut estimated_pages = 0usize;
    let mut search_from = 0usize;
    while let Some(rel) = lossy[search_from..].find("/Type") {
        let pos = search_from + rel + 5;
        let rest = lossy[pos..].trim_start();
        if let Some(after_page) = rest.strip_prefix("/Page") {
            let next_char = after_page.chars().next();
            if next_char != Some('s') {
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

/// Pure-Rust minimal valid PDF 1.4 writer generating a spec-compliant multi-page PDF document
/// with standard Helvetica font, page tree, xref table, and trailer.
pub fn build_minimal_pdf_bytes(title: &str, pages: &[String]) -> Vec<u8> {
    let safe_pages: Vec<String> = if pages.is_empty() {
        vec![String::new()]
    } else {
        pages.to_vec()
    };

    let mut out = Vec::<u8>::new();
    out.extend_from_slice(b"%PDF-1.4\n%\xE2\xE3\xCF\xD3\n");

    let mut offsets: Vec<usize> = vec![0]; // obj 0 free entry

    // Object numbering:
    // 1: Catalog
    // 2: Pages
    // 3: Font (Helvetica)
    // 4: Info
    // For page i (0..N):
    //   page_obj = 5 + i*2
    //   content_obj = 6 + i*2
    let page_count = safe_pages.len();
    let kids: String = (0..page_count)
        .map(|i| format!("{} 0 R", 5 + i * 2))
        .collect::<Vec<_>>()
        .join(" ");

    let push_obj = |buf: &mut Vec<u8>, offs: &mut Vec<usize>, id: usize, body: &str| {
        offs.push(buf.len());
        buf.extend_from_slice(format!("{id} 0 obj\n{body}\nendobj\n").as_bytes());
    };

    push_obj(&mut out, &mut offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");
    push_obj(
        &mut out,
        &mut offsets,
        2,
        &format!("<< /Type /Pages /Kids [ {kids} ] /Count {page_count} >>"),
    );
    push_obj(
        &mut out,
        &mut offsets,
        3,
        "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
    );
    push_obj(
        &mut out,
        &mut offsets,
        4,
        &format!(
            "<< /Title ({}) /Producer (OneCraft Rust PDF Engine) >>",
            escape_pdf_literal(title)
        ),
    );

    for (i, page_text) in safe_pages.iter().enumerate() {
        let page_id = 5 + i * 2;
        let content_id = page_id + 1;
        let mut stream = String::from("BT\n/F1 12 Tf\n54 740 Td\n16 TL\n");
        for (line_idx, line) in page_text.lines().take(42).enumerate() {
            let escaped = escape_pdf_literal(line);
            if line_idx == 0 {
                stream.push_str(&format!("({escaped}) Tj\n"));
            } else {
                stream.push_str(&format!("T* ({escaped}) Tj\n"));
            }
        }
        stream.push_str("ET\n");

        push_obj(
            &mut out,
            &mut offsets,
            page_id,
            &format!(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 3 0 R >> >> /Contents {content_id} 0 R >>"
            ),
        );
        push_obj(
            &mut out,
            &mut offsets,
            content_id,
            &format!(
                "<< /Length {} >>\nstream\n{}endstream",
                stream.len(),
                stream
            ),
        );
    }

    let xref_offset = out.len();
    out.extend_from_slice(format!("xref\n0 {}\n", offsets.len()).as_bytes());
    out.extend_from_slice(b"0000000000 65535 f \n");
    for off in offsets.iter().skip(1) {
        out.extend_from_slice(format!("{off:010} 00000 n \n").as_bytes());
    }
    out.extend_from_slice(
        format!(
            "trailer\n<< /Size {} /Root 1 0 R /Info 4 0 R >>\nstartxref\n{xref_offset}\n%%EOF\n",
            offsets.len()
        )
        .as_bytes(),
    );
    out
}

fn escape_pdf_literal(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        match ch {
            '\\' => out.push_str("\\\\"),
            '(' => out.push_str("\\("),
            ')' => out.push_str("\\)"),
            c if c.is_ascii() && !c.is_ascii_control() => out.push(c),
            _ => out.push(' '),
        }
    }
    out
}

/// Format a single Bates sequential stamp string (e.g. `DOC-000001`).
pub fn format_bates_number(
    prefix: &str,
    suffix: &str,
    start_number: i32,
    zero_pad_digits: usize,
    page_index: usize,
) -> String {
    let width = zero_pad_digits.clamp(1, 10);
    let num = start_number.saturating_add(page_index as i32);
    format!("{prefix}{num:0width$}{suffix}")
}

/// Generate a batch of Bates sequential numbering strings.
pub fn generate_bates_numbers(
    prefix: &str,
    start: i32,
    count: usize,
    pad_width: usize,
) -> Vec<String> {
    let safe_count = count.min(5000);
    (0..safe_count)
        .map(|i| format_bates_number(prefix, "", start, pad_width, i))
        .collect()
}

/// Interleave odd pages with optionally reversed even pages for ADF duplex scanning.
pub fn interleave_odd_even(
    odd_count: usize,
    even_count: usize,
    reverse_even: bool,
) -> Vec<(bool, usize)> {
    let even_order: Vec<usize> = if reverse_even {
        (0..even_count).rev().collect()
    } else {
        (0..even_count).collect()
    };
    let mut result = Vec::with_capacity(odd_count + even_count);
    let max_len = odd_count.max(even_order.len());
    for i in 0..max_len {
        if i < odd_count {
            result.push((true, i));
        }
        if i < even_order.len() {
            result.push((false, even_order[i]));
        }
    }
    result
}

/// Parse user page range specifiers such as `"1-3, 5, 8-10"` into sorted 0-based page indices.
pub fn parse_page_ranges(spec: &str, total_pages: usize) -> Vec<usize> {
    if total_pages == 0 {
        return Vec::new();
    }
    let mut set = BTreeSet::new();
    for raw in spec.split(',') {
        let token = raw.trim();
        if token.is_empty() {
            continue;
        }
        if let Some((a, b)) = token.split_once('-') {
            let start = a.trim().parse::<usize>().unwrap_or(1).clamp(1, total_pages);
            let end = b
                .trim()
                .parse::<usize>()
                .unwrap_or(total_pages)
                .clamp(1, total_pages);
            let (lo, hi) = if start <= end { (start, end) } else { (end, start) };
            for p in lo..=hi {
                set.insert(p - 1);
            }
        } else if let Ok(p) = token.parse::<usize>() {
            if p >= 1 && p <= total_pages {
                set.insert(p - 1);
            }
        }
    }
    set.into_iter().collect()
}

/// Move a page index cleanly inside a page order list for PdfCraft Organize Pages.
pub fn reorder_page_indices(order: &[usize], from: usize, to: usize) -> Vec<usize> {
    let mut next = order.to_vec();
    if from < next.len() && to < next.len() && from != to {
        let item = next.remove(from);
        next.insert(to, item);
    }
    next
}

/// Compute line-by-line LCS diff between two slices of text lines.
pub fn diff_line_slices(a: &[String], b: &[String]) -> Vec<DiffLine> {
    let a_slice: Vec<&str> = a.iter().take(500).map(String::as_str).collect();
    let b_slice: Vec<&str> = b.iter().take(500).map(String::as_str).collect();
    diff_str_slices(&a_slice, &b_slice)
}

/// Compute line-by-line LCS diff between two multi-line text blocks.
pub fn diff_lines(old_text: &str, new_text: &str) -> Vec<DiffLine> {
    let a: Vec<&str> = old_text.lines().take(500).collect();
    let b: Vec<&str> = new_text.lines().take(500).collect();
    diff_str_slices(&a, &b)
}

fn diff_str_slices(a: &[&str], b: &[&str]) -> Vec<DiffLine> {
    let m = a.len();
    let n = b.len();

    let mut dp = vec![vec![0usize; n + 1]; m + 1];
    for i in (0..m).rev() {
        for j in (0..n).rev() {
            dp[i][j] = if a[i] == b[j] {
                dp[i + 1][j + 1] + 1
            } else {
                dp[i + 1][j].max(dp[i][j + 1])
            };
        }
    }

    let mut out = Vec::new();
    let (mut i, mut j) = (0usize, 0usize);
    while i < m && j < n {
        if a[i] == b[j] {
            out.push(DiffLine {
                kind: "UNCHANGED".to_string(),
                text: a[i].to_string(),
            });
            i += 1;
            j += 1;
        } else if dp[i + 1][j] >= dp[i][j + 1] {
            out.push(DiffLine {
                kind: "REMOVED".to_string(),
                text: a[i].to_string(),
            });
            i += 1;
        } else {
            out.push(DiffLine {
                kind: "ADDED".to_string(),
                text: b[j].to_string(),
            });
            j += 1;
        }
    }
    while i < m {
        out.push(DiffLine {
            kind: "REMOVED".to_string(),
            text: a[i].to_string(),
        });
        i += 1;
    }
    while j < n {
        out.push(DiffLine {
            kind: "ADDED".to_string(),
            text: b[j].to_string(),
        });
        j += 1;
    }
    out
}

/// Detect email addresses, phone/card digit runs, and custom sensitive terms for offline PDF redaction.
pub fn find_redaction_spans(text: &str, custom_keywords: &[String]) -> Vec<RedactionMatch> {
    let mut matches = Vec::new();
    let lower = text.to_ascii_lowercase();

    for kw in custom_keywords {
        let needle = kw.trim().to_ascii_lowercase();
        if needle.len() < 2 {
            continue;
        }
        let mut start = 0usize;
        while let Some(rel) = lower[start..].find(&needle) {
            let abs_start = start + rel;
            let abs_end = abs_start + needle.len();
            matches.push(RedactionMatch {
                kind: "KEYWORD".to_string(),
                start: abs_start,
                end: abs_end,
                preview: text[abs_start..abs_end].to_string(),
            });
            start = abs_end;
        }
    }

    // Simple token scan for email addresses and long numeric identifiers (SSN / card / phone).
    let mut byte_pos = 0usize;
    for raw_token in text.split_whitespace() {
        if let Some(rel) = text[byte_pos..].find(raw_token) {
            let tok_start = byte_pos + rel;
            let tok_end = tok_start + raw_token.len();
            byte_pos = tok_end;

            let trimmed = raw_token.trim_matches(|c: char| matches!(c, ',' | '.' | ';' | '(' | ')'));
            if trimmed.contains('@') && trimmed.contains('.') && trimmed.len() >= 6 {
                matches.push(RedactionMatch {
                    kind: "EMAIL".to_string(),
                    start: tok_start,
                    end: tok_end,
                    preview: trimmed.to_string(),
                });
            } else {
                let digits = trimmed.chars().filter(|c| c.is_ascii_digit()).count();
                if digits >= 9 && trimmed.chars().all(|c| c.is_ascii_digit() || matches!(c, '-' | '+' | ' ')) {
                    matches.push(RedactionMatch {
                        kind: "NUMBER_ID".to_string(),
                        start: tok_start,
                        end: tok_end,
                        preview: trimmed.to_string(),
                    });
                }
            }
        }
    }

    matches.sort_by_key(|m| (m.start, m.end));
    matches
}

/// Format X.509 certificate fingerprint bytes as colon-separated uppercase hex (`0A:FF:10`).
pub fn format_cert_fingerprint(bytes: &[u8]) -> String {
    bytes
        .iter()
        .map(|b| format!("{b:02X}"))
        .collect::<Vec<_>>()
        .join(":")
}

/// Generate a deterministic 25x25 QR-style visual stamp matrix (with finder patterns & timing lines)
/// for offline PDF watermarking and QR stamping.
pub fn encode_qr_matrix(payload: &str) -> QrMatrix {
    let size = if payload.len() <= 32 {
        25usize
    } else if payload.len() <= 64 {
        29usize
    } else {
        33usize
    };
    let mut grid = vec![vec![0u8; size]; size];

    let draw_finder = |g: &mut Vec<Vec<u8>>, r0: usize, c0: usize| {
        for r in 0..7 {
            for c in 0..7 {
                let border = r == 0 || r == 6 || c == 0 || c == 6;
                let center = (2..=4).contains(&r) && (2..=4).contains(&c);
                g[r0 + r][c0 + c] = if border || center { 1 } else { 0 };
            }
        }
    };
    draw_finder(&mut grid, 0, 0);
    draw_finder(&mut grid, 0, size - 7);
    draw_finder(&mut grid, size - 7, 0);

    for i in 8..(size - 8) {
        let bit = if i % 2 == 0 { 1 } else { 0 };
        grid[6][i] = bit;
        grid[i][6] = bit;
    }

    let bytes = payload.as_bytes();
    let mut seed: u64 = 0xcbf29ce484222325;
    for &b in bytes {
        seed ^= b as u64;
        seed = seed.wrapping_mul(0x100000001b3);
    }

    let mut bit_idx = 0usize;
    for r in 0..size {
        for c in 0..size {
            let in_finder = (r < 8 && c < 8)
                || (r < 8 && c >= size - 8)
                || (r >= size - 8 && c < 8)
                || r == 6
                || c == 6;
            if !in_finder {
                let byte = if bytes.is_empty() {
                    ((seed >> (bit_idx % 56)) & 0xFF) as u8
                } else {
                    bytes[bit_idx % bytes.len()] ^ ((seed >> ((bit_idx * 7) % 56)) as u8)
                };
                grid[r][c] = ((byte >> (bit_idx % 8)) ^ ((r + c) as u8 & 1)) & 1;
                bit_idx += 1;
            }
        }
    }

    QrMatrix {
        size,
        modules: grid,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn minimal_pdf_roundtrip_and_inspection() {
        let pdf = build_minimal_pdf_bytes(
            "OneCraft Spec",
            &[
                "Page 1: Offline Rust PDF Engine".to_string(),
                "Page 2: Zero cloud dependencies".to_string(),
            ],
        );
        let info = inspect_pdf_bytes(&pdf);
        assert!(info.valid_pdf);
        assert_eq!(info.version, "1.4");
        assert_eq!(info.estimated_pages, 2);
        assert!(!info.encrypted);
        assert!(info.has_eof);
        assert_eq!(info.title.as_deref(), Some("OneCraft Spec"));
    }

    #[test]
    fn bates_page_ranges_duplex_and_diff() {
        assert_eq!(format_bates_number("DOC-", "", 1, 6, 0), "DOC-000001");
        assert_eq!(parse_page_ranges("1-3, 5, 10-8", 12), vec![0, 1, 2, 4, 7, 8, 9]);
        assert_eq!(
            interleave_odd_even(2, 2, true),
            vec![(true, 0), (false, 1), (true, 1), (false, 0)]
        );
        let diff = diff_lines("Alpha\nBeta", "Alpha\nGamma");
        assert_eq!(diff.len(), 3);
        assert_eq!(diff[0].kind, "UNCHANGED");
        assert_eq!(diff[1].kind, "REMOVED");
        assert_eq!(diff[2].kind, "ADDED");
    }

    #[test]
    fn redaction_fingerprint_and_qr() {
        let spans = find_redaction_spans(
            "Contact alice@example.com or 123-45-6789 about ProjectX",
            &["ProjectX".to_string()],
        );
        assert_eq!(spans.len(), 3);
        assert_eq!(format_cert_fingerprint(&[0x0A, 0xFF, 0x10]), "0A:FF:10");
        let qr = encode_qr_matrix("OneCraft Rust Core");
        assert_eq!(qr.size, 25);
        assert_eq!(qr.modules[0][0], 1);
    }
}
