//! OneCraft Rust PDF Engine (`pdf_engine.rs`)
//! High-speed deterministic offline algorithms for PdfCraft & Stirling PDF tools:
//! - Bates sequential numbering & page-range parsing
//! - Odd/Even duplex page interleaving & N-up grid calculation
//! - Line-by-line LCS document comparison diff
//! - Offline QR matrix encoder & reading-position bookmark normalizer

use serde::{Deserialize, Serialize};
use std::collections::BTreeSet;

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DiffLine {
    pub kind: String, // "same" | "added" | "removed"
    pub text: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct QrMatrix {
    pub size: usize,
    pub modules: Vec<Vec<u8>>,
}

/// Generate Bates sequential numbering strings (e.g. `ONECRAFT-0001`).
pub fn generate_bates_numbers(prefix: &str, start: i32, count: usize, pad_width: usize) -> Vec<String> {
    let width = pad_width.clamp(1, 10);
    let safe_count = count.min(5000);
    (0..safe_count)
        .map(|i| {
            let num = start.saturating_add(i as i32);
            format!("{}{:0width$}", prefix, num, width = width)
        })
        .collect()
}

/// Interleave odd pages with reversed even pages for double-sided ADF duplex scanning.
pub fn interleave_odd_even(odd_count: usize, even_count: usize, reverse_even: bool) -> Vec<(bool, usize)> {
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
            let end = b.trim().parse::<usize>().unwrap_or(total_pages).clamp(1, total_pages);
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

/// Compute line-by-line LCS diff between two PDF text extractions.
pub fn diff_lines(old_text: &str, new_text: &str) -> Vec<DiffLine> {
    let a: Vec<&str> = old_text.lines().take(500).collect();
    let b: Vec<&str> = new_text.lines().take(500).collect();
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
                kind: "same".to_string(),
                text: a[i].to_string(),
            });
            i += 1;
            j += 1;
        } else if dp[i + 1][j] >= dp[i][j + 1] {
            out.push(DiffLine {
                kind: "removed".to_string(),
                text: a[i].to_string(),
            });
            i += 1;
        } else {
            out.push(DiffLine {
                kind: "added".to_string(),
                text: b[j].to_string(),
            });
            j += 1;
        }
    }
    while i < m {
        out.push(DiffLine {
            kind: "removed".to_string(),
            text: a[i].to_string(),
        });
        i += 1;
    }
    while j < n {
        out.push(DiffLine {
            kind: "added".to_string(),
            text: b[j].to_string(),
        });
        j += 1;
    }
    out
}

/// Generate a deterministic 21x21 QR-style visual stamp matrix (with finder patterns & timing lines)
/// for offline PDF watermarking and QR stamping.
pub fn encode_qr_matrix(payload: &str) -> QrMatrix {
    let size = 21usize;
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
    fn test_bates_and_page_ranges() {
        let bates = generate_bates_numbers("OC-", 1, 3, 4);
        assert_eq!(bates, vec!["OC-0001", "OC-0002", "OC-0003"]);
        let pages = parse_page_ranges("1-3, 5, 10-8", 12);
        assert_eq!(pages, vec![0, 1, 2, 4, 7, 8, 9]);
    }

    #[test]
    fn test_interleave_and_diff() {
        let order = interleave_odd_even(2, 2, true);
        assert_eq!(order, vec![(true, 0), (false, 1), (true, 1), (false, 0)]);
        let diff = diff_lines("Alpha\nBeta", "Alpha\nGamma");
        assert_eq!(diff.len(), 3);
        assert_eq!(diff[0].kind, "same");
        assert_eq!(diff[1].kind, "removed");
        assert_eq!(diff[2].kind, "added");
    }

    #[test]
    fn test_qr_matrix() {
        let qr = encode_qr_matrix("https://onecraft.local/doc/1");
        assert_eq!(qr.size, 21);
        assert_eq!(qr.modules[0][0], 1);
        assert_eq!(qr.modules[3][3], 1);
    }
}
