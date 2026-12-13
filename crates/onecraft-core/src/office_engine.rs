//! OneCraft Rust Office Engine (`office_engine.rs`)
//! Pure-Rust offline logic for WordCraft, GridCraft, and DeckCraft:
//! - GridCraft spreadsheet formula evaluator (`=SUM`, `=AVERAGE`, `=MIN`, `=MAX`, `=COUNT`, `=IF`, arithmetic)
//! - DeckCraft non-overlapping PPTX OpenXML EMU layout geometry (`y="457200"` title, `y="1828800"` body)
//! - WordCraft Markdown-to-plain-WYSIWYG sanitizer & word/reading-time analyzer

use serde::{Deserialize, Serialize};
use std::collections::HashMap;

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PptxSlideGeometry {
    pub title_x_emu: i64,
    pub title_y_emu: i64,
    pub title_cx_emu: i64,
    pub title_cy_emu: i64,
    pub body_x_emu: i64,
    pub body_y_emu: i64,
    pub body_cx_emu: i64,
    pub body_cy_emu: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct DocumentStats {
    pub words: usize,
    pub characters: usize,
    pub paragraphs: usize,
    pub reading_minutes: usize,
}

/// Guaranteed non-overlapping 16:9 widescreen PPTX layout in EMU (1 inch = 914,400 EMU).
/// Title occupies `y = 457200` (`0.5"`) height `1143000` (`1.25"`),
/// Body occupies `y = 1828800` (`2.0"`) height `4572000` (`5.0"`).
pub fn default_pptx_slide_geometry() -> PptxSlideGeometry {
    PptxSlideGeometry {
        title_x_emu: 685_800,
        title_y_emu: 457_200,
        title_cx_emu: 10_820_400,
        title_cy_emu: 1_143_000,
        body_x_emu: 685_800,
        body_y_emu: 1_828_800,
        body_cx_emu: 10_820_400,
        body_cy_emu: 4_572_000,
    }
}

/// Strip raw Markdown control prefixes (`#`, `**`, `__`, `- `) for pure WYSIWYG WordCraft rendering.
pub fn strip_markdown_syntax(input: &str) -> String {
    input
        .lines()
        .map(|line| {
            let trimmed = line.trim_start();
            let without_heading = trimmed.trim_start_matches('#').trim_start();
            without_heading
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
        })
        .collect::<Vec<_>>()
        .join("\n")
}

/// Compute WordCraft document reading metrics.
pub fn analyze_document_stats(text: &str) -> DocumentStats {
    let words = text.split_whitespace().count();
    let characters = text.chars().count();
    let paragraphs = text.lines().filter(|l| !l.trim().is_empty()).count();
    let reading_minutes = ((words + 199) / 200).max(if words > 0 { 1 } else { 0 });
    DocumentStats {
        words,
        characters,
        paragraphs,
        reading_minutes,
    }
}

/// Evaluate a GridCraft spreadsheet formula against a cell coordinate map (e.g. `A1` -> `12.5`).
pub fn evaluate_formula(expr: &str, cells: &HashMap<String, f64>) -> Result<f64, String> {
    let trimmed = expr.trim();
    if !trimmed.starts_with('=') {
        return trimmed
            .parse::<f64>()
            .map_err(|_| "Not a numeric value".to_string());
    }
    let body = trimmed[1..].trim();
    let upper = body.to_ascii_uppercase();

    for func in ["SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT"] {
        let prefix = format!("{}(", func);
        if upper.starts_with(&prefix) && upper.ends_with(')') {
            let inner = &body[prefix.len()..body.len() - 1];
            let vals = resolve_argument_values(inner, cells);
            return match func {
                "SUM" => Ok(vals.iter().sum()),
                "AVERAGE" | "AVG" => {
                    if vals.is_empty() {
                        Ok(0.0)
                    } else {
                        Ok(vals.iter().sum::<f64>() / vals.len() as f64)
                    }
                }
                "MIN" => Ok(vals.into_iter().fold(f64::INFINITY, f64::min).min(1e308)),
                "MAX" => Ok(vals.into_iter().fold(f64::NEG_INFINITY, f64::max).max(-1e308)),
                "COUNT" => Ok(vals.len() as f64),
                _ => unreachable!(),
            };
        }
    }

    if upper.starts_with("IF(") && upper.ends_with(')') {
        let inner = &body[3..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(|p| p.trim()).collect();
        if parts.len() == 3 {
            let cond = evaluate_condition(parts[0], cells);
            let branch = if cond { parts[1] } else { parts[2] };
            return evaluate_simple_expr(branch, cells);
        }
    }

    evaluate_simple_expr(body, cells)
}

fn evaluate_condition(cond: &str, cells: &HashMap<String, f64>) -> bool {
    for op in [">=", "<=", "!=", "=", ">", "<"] {
        if let Some((lhs, rhs)) = cond.split_once(op) {
            let l = evaluate_simple_expr(lhs, cells).unwrap_or(0.0);
            let r = evaluate_simple_expr(rhs, cells).unwrap_or(0.0);
            return match op {
                ">=" => l >= r,
                "<=" => l <= r,
                "!=" => (l - r).abs() > 1e-9,
                "=" => (l - r).abs() <= 1e-9,
                ">" => l > r,
                "<" => l < r,
                _ => false,
            };
        }
    }
    evaluate_simple_expr(cond, cells).unwrap_or(0.0) != 0.0
}

fn resolve_argument_values(inner: &str, cells: &HashMap<String, f64>) -> Vec<f64> {
    let mut out = Vec::new();
    for part in inner.split(',') {
        let token = part.trim().to_ascii_uppercase();
        if let Some((start, end)) = token.split_once(':') {
            if let (Some((c1, r1)), Some((c2, r2))) = (parse_cell_ref(start), parse_cell_ref(end)) {
                for c in c1.min(c2)..=c1.max(c2) {
                    for r in r1.min(r2)..=r1.max(r2) {
                        let key = format!("{}{}", col_index_to_letters(c), r);
                        if let Some(&v) = cells.get(&key) {
                            out.push(v);
                        }
                    }
                }
            }
        } else if let Some(&v) = cells.get(&token) {
            out.push(v);
        } else if let Ok(num) = token.parse::<f64>() {
            out.push(num);
        }
    }
    out
}

fn evaluate_simple_expr(expr: &str, cells: &HashMap<String, f64>) -> Result<f64, String> {
    let mut expanded = String::new();
    let chars: Vec<char> = expr.chars().collect();
    let mut i = 0;
    while i < chars.len() {
        if chars[i].is_ascii_alphabetic() {
            let start = i;
            while i < chars.len() && (chars[i].is_ascii_alphanumeric()) {
                i += 1;
            }
            let ident: String = chars[start..i].iter().collect();
            let key = ident.to_ascii_uppercase();
            let val = cells.get(&key).copied().unwrap_or(0.0);
            expanded.push_str(&val.to_string());
        } else {
            expanded.push(chars[i]);
            i += 1;
        }
    }
    crate::note_engine::eval_math_expression(&expanded)
}

fn parse_cell_ref(token: &str) -> Option<(usize, usize)> {
    let bytes = token.trim().as_bytes();
    let mut idx = 0;
    let mut col = 0usize;
    while idx < bytes.len() && bytes[idx].is_ascii_alphabetic() {
        let ch = bytes[idx].to_ascii_uppercase();
        col = col * 26 + ((ch - b'A') as usize + 1);
        idx += 1;
    }
    if col == 0 || idx >= bytes.len() {
        return None;
    }
    let row = token[idx..].parse::<usize>().ok()?;
    Some((col - 1, row))
}

fn col_index_to_letters(mut index: usize) -> String {
    let mut chars = Vec::new();
    loop {
        chars.push((b'A' + (index % 26) as u8) as char);
        if index < 26 {
            break;
        }
        index = (index / 26) - 1;
    }
    chars.into_iter().rev().collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_gridcraft_formulas() {
        let mut cells = HashMap::new();
        cells.insert("A1".to_string(), 10.0);
        cells.insert("A2".to_string(), 20.0);
        cells.insert("A3".to_string(), 30.0);
        assert_eq!(evaluate_formula("=SUM(A1:A3)", &cells).unwrap(), 60.0);
        assert_eq!(evaluate_formula("=AVERAGE(A1:A3)", &cells).unwrap(), 20.0);
        assert_eq!(evaluate_formula("=IF(A2>=20, A3*2, 0)", &cells).unwrap(), 60.0);
    }

    #[test]
    fn test_pptx_non_overlapping_geometry() {
        let g = default_pptx_slide_geometry();
        assert_eq!(g.title_y_emu, 457_200);
        assert_eq!(g.body_y_emu, 1_828_800);
        assert!(g.title_y_emu + g.title_cy_emu < g.body_y_emu);
    }

    #[test]
    fn test_strip_markdown_and_stats() {
        let cleaned = strip_markdown_syntax("## **Executive Summary**\nHello world");
        assert!(!cleaned.contains('#'));
        assert!(!cleaned.contains("**"));
        let stats = analyze_document_stats(&cleaned);
        assert_eq!(stats.words, 4);
        assert_eq!(stats.paragraphs, 2);
    }
}
