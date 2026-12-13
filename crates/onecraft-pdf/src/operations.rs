//! PDF page deck transformations, Bates numbering, page-range parsing, N-up layout,
//! booklet imposition, and ADF odd/even duplex interleaving.

use serde::{Deserialize, Serialize};
use std::collections::BTreeSet;

/// Single page entry inside PdfCraft's interactive Organize Pages deck.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PageDeckItem {
    pub source_page_index: usize,
    pub rotation_degrees: i32,
    pub is_blank: bool,
}

/// Stateful page-deck organizer supporting reorder, rotate, duplicate, delete, and reverse.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PageDeck {
    pub items: Vec<PageDeckItem>,
}

impl PageDeck {
    pub fn from_page_count(count: usize) -> Self {
        Self {
            items: (0..count)
                .map(|i| PageDeckItem {
                    source_page_index: i,
                    rotation_degrees: 0,
                    is_blank: false,
                })
                .collect(),
        }
    }

    pub fn reorder(&mut self, from: usize, to: usize) {
        if from < self.items.len() && to < self.items.len() && from != to {
            let item = self.items.remove(from);
            self.items.insert(to, item);
        }
    }

    pub fn rotate(&mut self, index: usize, delta_degrees: i32) {
        if let Some(item) = self.items.get_mut(index) {
            item.rotation_degrees = (item.rotation_degrees + delta_degrees).rem_euclid(360);
        }
    }

    pub fn duplicate(&mut self, index: usize) {
        if let Some(item) = self.items.get(index).cloned() {
            self.items.insert(index + 1, item);
        }
    }

    pub fn insert_blank(&mut self, index: usize) {
        let pos = index.min(self.items.len());
        self.items.insert(
            pos,
            PageDeckItem {
                source_page_index: 0,
                rotation_degrees: 0,
                is_blank: true,
            },
        );
    }

    pub fn delete(&mut self, index: usize) -> bool {
        if self.items.len() > 1 && index < self.items.len() {
            self.items.remove(index);
            true
        } else {
            false
        }
    }

    pub fn reverse(&mut self) {
        self.items.reverse();
    }
}

/// N-up placement rectangle on a target output sheet.
#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq)]
pub struct NupPlacement {
    pub source_page_index: usize,
    pub output_sheet_index: usize,
    pub x: f32,
    pub y: f32,
    pub width: f32,
    pub height: f32,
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

/// Interleave odd pages with optionally reversed even pages for double-sided ADF duplex scanning.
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

/// Move a page index cleanly inside a page order list.
pub fn reorder_page_indices(order: &[usize], from: usize, to: usize) -> Vec<usize> {
    let mut next = order.to_vec();
    if from < next.len() && to < next.len() && from != to {
        let item = next.remove(from);
        next.insert(to, item);
    }
    next
}

/// Split `total_pages` into chunks of `pages_per_split` 0-based page index vectors.
pub fn split_into_page_chunks(total_pages: usize, pages_per_split: usize) -> Vec<Vec<usize>> {
    if total_pages == 0 {
        return Vec::new();
    }
    let step = pages_per_split.max(1);
    let mut out = Vec::new();
    let mut start = 0usize;
    while start < total_pages {
        let end = (start + step).min(total_pages);
        out.push((start..end).collect());
        start = end;
    }
    out
}

/// Compute N-up grid coordinates (`cols x rows` per sheet) for Stirling PDF Multi-Page Layout.
pub fn compute_nup_placements(
    total_pages: usize,
    cols: usize,
    rows: usize,
    sheet_w: f32,
    sheet_h: f32,
    margin: f32,
) -> Vec<NupPlacement> {
    let c = cols.clamp(1, 4);
    let r = rows.clamp(1, 4);
    let per_sheet = c * r;
    let usable_w = (sheet_w - margin * 2.0).max(60.0);
    let usable_h = (sheet_h - margin * 2.0).max(60.0);
    let cell_w = usable_w / c as f32;
    let cell_h = usable_h / r as f32;

    (0..total_pages)
        .map(|idx| {
            let sheet = idx / per_sheet;
            let slot = idx % per_sheet;
            let col = slot % c;
            let row = slot / c;
            let x = margin + col as f32 * cell_w;
            let y = sheet_h - margin - (row + 1) as f32 * cell_h;
            NupPlacement {
                source_page_index: idx,
                output_sheet_index: sheet,
                x,
                y,
                width: cell_w,
                height: cell_h,
            }
        })
        .collect()
}

/// Build saddle-stitch booklet imposition pairs (`(left_page, right_page)` where `None` is blank pad).
pub fn build_booklet_imposition(total_pages: usize) -> Vec<(Option<usize>, Option<usize>)> {
    if total_pages == 0 {
        return Vec::new();
    }
    let padded = ((total_pages + 3) / 4) * 4;
    let mut pairs = Vec::with_capacity(padded / 2);
    let mut lo = 0usize;
    let mut hi = padded - 1;
    let mut front = true;
    while lo < hi {
        let left = if front { hi } else { lo };
        let right = if front { lo } else { hi };
        pairs.push((
            (left < total_pages).then_some(left),
            (right < total_pages).then_some(right),
        ));
        lo += 1;
        hi -= 1;
        front = !front;
    }
    pairs
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn deck_nup_and_booklet_work() {
        let mut deck = PageDeck::from_page_count(3);
        deck.rotate(1, 90);
        deck.duplicate(0);
        deck.reorder(3, 0);
        assert_eq!(deck.items.len(), 4);
        assert_eq!(deck.items[0].source_page_index, 2);

        let nup = compute_nup_placements(5, 2, 2, 612.0, 792.0, 18.0);
        assert_eq!(nup.len(), 5);
        assert_eq!(nup[0].output_sheet_index, 0);
        assert_eq!(nup[4].output_sheet_index, 1);

        let booklet = build_booklet_imposition(6);
        assert_eq!(booklet.len(), 4);
        assert_eq!(booklet[0], (None, Some(0)));
        assert_eq!(booklet[1], (Some(1), None));
    }
}
