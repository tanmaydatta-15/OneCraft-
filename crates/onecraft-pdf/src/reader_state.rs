//! PdfCraft Reader Session state machine:
//! - Reading position persistence & progress percentage
//! - Two-Page Spread page pair calculator (cover-single vs book-spread, RTL manga mode)
//! - E-Ink grayscale/contrast 256-entry LUT curve
//! - Bounded Undo/Redo command stack

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub struct SpreadPair {
    pub left_page: Option<usize>,
    pub right_page: Option<usize>,
}

/// Compute Two-Page Spread pairs for wide screens/tablets and book/manga reading.
pub fn compute_spread_pairs(
    total_pages: usize,
    cover_page_single: bool,
    rtl_mode: bool,
) -> Vec<SpreadPair> {
    if total_pages == 0 {
        return Vec::new();
    }
    let mut pairs = Vec::new();
    let mut idx = 0usize;
    if cover_page_single {
        pairs.push(if rtl_mode {
            SpreadPair {
                left_page: Some(0),
                right_page: None,
            }
        } else {
            SpreadPair {
                left_page: None,
                right_page: Some(0),
            }
        });
        idx = 1;
    }
    while idx < total_pages {
        let first = Some(idx);
        let second = (idx + 1 < total_pages).then_some(idx + 1);
        if rtl_mode {
            pairs.push(SpreadPair {
                left_page: second,
                right_page: first,
            });
        } else {
            pairs.push(SpreadPair {
                left_page: first,
                right_page: second,
            });
        }
        idx += 2;
    }
    pairs
}

/// Generate a 256-entry E-Ink high-contrast paper LUT (`contrast` in `1.0..=2.5`, `paper_tint` in `0.0..=1.0`).
pub fn compute_eink_contrast_lut(contrast: f32, gamma: f32) -> [u8; 256] {
    let c = contrast.clamp(1.0, 2.5);
    let g = gamma.clamp(0.5, 2.2);
    let mut lut = [0u8; 256];
    for (i, slot) in lut.iter_mut().enumerate() {
        let norm = i as f32 / 255.0;
        let gamma_adj = norm.powf(g);
        let contrasted = ((gamma_adj - 0.5) * c + 0.5).clamp(0.0, 1.0);
        // Quantize gently to 16 crisp E-Ink grayscale levels
        let quantized = (contrasted * 15.0).round() / 15.0;
        *slot = (quantized * 255.0).round() as u8;
    }
    lut
}

/// Prioritized vertical-scroll bitmap prefetch & memory eviction plan for multi-page PDFs.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PdfVerticalScrollWindow {
    pub prefetch_pages: Vec<usize>,
    pub keep_min_page: usize,
    pub keep_max_page: usize,
    pub scroll_progress_pct: u8,
}

/// Plan prioritized vertical-scroll page rendering around `current_page` (current, +1, -1, +2, -2, ...)
/// plus safe bitmap eviction bounds so 100+ page documents scroll smoothly without OOM.
pub fn plan_vertical_prefetch_window(
    current_page: usize,
    total_pages: usize,
    radius: usize,
    evict_radius: usize,
) -> PdfVerticalScrollWindow {
    if total_pages == 0 {
        return PdfVerticalScrollWindow {
            prefetch_pages: Vec::new(),
            keep_min_page: 0,
            keep_max_page: 0,
            scroll_progress_pct: 0,
        };
    }
    let clamped = current_page.min(total_pages - 1);
    let r = radius.clamp(1, 10);
    let keep_r = evict_radius.max(r + 4);
    let mut order = Vec::with_capacity(r * 2 + 1);
    order.push(clamped);
    for step in 1..=r {
        if clamped + step < total_pages {
            order.push(clamped + step);
        }
        if let Some(prev) = clamped.checked_sub(step) {
            order.push(prev);
        }
    }
    let pct = if total_pages <= 1 {
        100
    } else {
        (((clamped as f32) / ((total_pages - 1) as f32)) * 100.0)
            .round()
            .clamp(0.0, 100.0) as u8
    };
    PdfVerticalScrollWindow {
        prefetch_pages: order,
        keep_min_page: clamped.saturating_sub(keep_r),
        keep_max_page: (clamped + keep_r).min(total_pages - 1),
        scroll_progress_pct: pct,
    }
}

/// Determine the dominant visible page during vertical scrolling (switches once >50% of the top page scrolls out).
pub fn compute_vertical_scroll_page(
    first_visible_idx: usize,
    first_item_offset_px: i32,
    first_item_height_px: i32,
    total_pages: usize,
) -> usize {
    if total_pages == 0 {
        return 0;
    }
    let last = total_pages - 1;
    let base = first_visible_idx.min(last);
    if first_item_height_px > 0 && first_item_offset_px > first_item_height_px / 2 && base < last {
        base + 1
    } else {
        base
    }
}

/// Persistent PdfCraft reading session state (vertical continuous scrolling enabled by default).
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PdfReaderSession {
    pub doc_id: String,
    pub total_pages: usize,
    pub current_page: usize,
    pub zoom_scale: f32,
    pub continuous_vertical_scroll: bool,
    pub eink_mode: bool,
    pub two_page_spread: bool,
    pub night_invert: bool,
    pub bookmarks: Vec<usize>,
}

impl PdfReaderSession {
    pub fn new(doc_id: impl Into<String>, total_pages: usize) -> Self {
        Self {
            doc_id: doc_id.into(),
            total_pages,
            current_page: 0,
            zoom_scale: 1.0,
            continuous_vertical_scroll: true,
            eink_mode: false,
            two_page_spread: false,
            night_invert: false,
            bookmarks: Vec::new(),
        }
    }

    pub fn jump_to_page(&mut self, page_index: usize) {
        if self.total_pages > 0 {
            self.current_page = page_index.min(self.total_pages - 1);
        }
    }

    pub fn progress_fraction(&self) -> f32 {
        if self.total_pages <= 1 {
            return 1.0;
        }
        (self.current_page as f32 / (self.total_pages - 1) as f32).clamp(0.0, 1.0)
    }

    pub fn toggle_bookmark(&mut self, page: usize) -> bool {
        if let Some(pos) = self.bookmarks.iter().position(|&p| p == page) {
            self.bookmarks.remove(pos);
            false
        } else {
            self.bookmarks.push(page);
            self.bookmarks.sort_unstable();
            true
        }
    }
}

/// Undo/Redo command entry for PdfCraft editor mutations.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PdfUndoCommand {
    pub id: String,
    pub kind: String,
    pub page_index: usize,
    pub payload_json: String,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct PdfUndoStack {
    undo: Vec<PdfUndoCommand>,
    redo: Vec<PdfUndoCommand>,
    max_depth: usize,
}

impl PdfUndoStack {
    pub fn with_capacity(max_depth: usize) -> Self {
        Self {
            undo: Vec::new(),
            redo: Vec::new(),
            max_depth: max_depth.max(8),
        }
    }

    pub fn push(&mut self, cmd: PdfUndoCommand) {
        self.redo.clear();
        if self.undo.len() >= self.max_depth {
            self.undo.remove(0);
        }
        self.undo.push(cmd);
    }

    pub fn undo(&mut self) -> Option<PdfUndoCommand> {
        let cmd = self.undo.pop()?;
        self.redo.push(cmd.clone());
        Some(cmd)
    }

    pub fn redo(&mut self) -> Option<PdfUndoCommand> {
        let cmd = self.redo.pop()?;
        self.undo.push(cmd.clone());
        Some(cmd)
    }

    pub fn can_undo(&self) -> bool {
        !self.undo.is_empty()
    }

    pub fn can_redo(&self) -> bool {
        !self.redo.is_empty()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn spread_eink_and_undo_stack_work() {
        let pairs = compute_spread_pairs(5, true, false);
        assert_eq!(pairs.len(), 3);
        assert_eq!(pairs[0], SpreadPair { left_page: None, right_page: Some(0) });
        assert_eq!(pairs[1], SpreadPair { left_page: Some(1), right_page: Some(2) });
        assert_eq!(pairs[2], SpreadPair { left_page: Some(3), right_page: Some(4) });

        let lut = compute_eink_contrast_lut(1.4, 1.1);
        assert_eq!(lut[0], 0);
        assert_eq!(lut[255], 255);

        let mut stack = PdfUndoStack::with_capacity(16);
        stack.push(PdfUndoCommand {
            id: "1".to_string(),
            kind: "ADD_STROKE".to_string(),
            page_index: 0,
            payload_json: "{}".to_string(),
        });
        assert!(stack.can_undo());
        assert_eq!(stack.undo().unwrap().id, "1");
        assert!(stack.can_redo());
        assert_eq!(stack.redo().unwrap().id, "1");
    }
}
