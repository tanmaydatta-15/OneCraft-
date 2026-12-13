//! GridCraft Pure-Rust Spreadsheet Engine:
//! - 20+ Excel-compatible functions (`SUM`, `AVERAGE`, `MIN`, `MAX`, `COUNT`, `MEDIAN`, `STDEV`, `IF`, `ROUND`, `FLOOR`, `CEIL`, `ABS`, `SQRT`, `POWER`, `MOD`, `PRODUCT`, `SUMIF`, `COUNTIF`)
//! - Multi-pass dependency evaluator for full sheets (`A1`..`Z99`)
//! - RFC-4180 CSV parser & serializer
//! - Number / currency / percentage formatter & OOXML `xl/worksheets/sheet1.xml` builder

use crate::xml::escape_xml;
use serde::{Deserialize, Serialize};
use std::collections::{BTreeMap, HashMap};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub enum CellNumberFormat {
    General,
    Integer,
    Decimal2,
    Percent,
    CurrencyUsd,
    CurrencyInr,
}

/// Format a numeric cell value cleanly for GridCraft display.
pub fn format_cell_number(value: f64, fmt: CellNumberFormat) -> String {
    match fmt {
        CellNumberFormat::General => {
            if (value - value.round()).abs() < 1e-9 && value.abs() < 1e12 {
                format!("{}", value.round() as i64)
            } else {
                format!("{value:.4}")
                    .trim_end_matches('0')
                    .trim_end_matches('.')
                    .to_string()
            }
        }
        CellNumberFormat::Integer => format!("{}", value.round() as i64),
        CellNumberFormat::Decimal2 => format!("{value:.2}"),
        CellNumberFormat::Percent => format!("{:.1}%", value * 100.0),
        CellNumberFormat::CurrencyUsd => format!("${value:.2}"),
        CellNumberFormat::CurrencyInr => format!("₹{value:.2}"),
    }
}

/// Evaluate an entire sheet (`cell_ref -> raw_string`) resolving multi-level formula dependencies.
pub fn evaluate_sheet_grid(raw_cells: &BTreeMap<String, String>) -> BTreeMap<String, String> {
    let mut numeric_env: HashMap<String, f64> = HashMap::new();
    let mut display: BTreeMap<String, String> = BTreeMap::new();

    // Pass 1: seed numeric literals and plain text
    for (k, raw) in raw_cells {
        let key = k.trim().to_ascii_uppercase();
        if !raw.trim().starts_with('=') {
            if let Ok(num) = raw.trim().parse::<f64>() {
                numeric_env.insert(key.clone(), num);
            }
            display.insert(key, raw.clone());
        }
    }

    // Pass 2..4: iterative dependency resolution (up to 4 hops, cycle-safe)
    for _ in 0..4 {
        let mut changed = false;
        for (k, raw) in raw_cells {
            let trimmed = raw.trim();
            if !trimmed.starts_with('=') {
                continue;
            }
            let key = k.trim().to_ascii_uppercase();
            if let Ok(val) = evaluate_formula(trimmed, &numeric_env) {
                let prev = numeric_env.insert(key.clone(), val);
                if prev.map(|p| (p - val).abs() > 1e-9).unwrap_or(true) {
                    changed = true;
                }
                display.insert(key, format_cell_number(val, CellNumberFormat::General));
            } else {
                display.insert(key, "#ERR!".to_string());
            }
        }
        if !changed {
            break;
        }
    }
    display
}

/// Evaluate a single GridCraft formula against a numeric cell map (e.g. `"A1" -> 12.5`).
pub fn evaluate_formula(expr: &str, cells: &HashMap<String, f64>) -> Result<f64, String> {
    let trimmed = expr.trim();
    if !trimmed.starts_with('=') {
        return trimmed
            .parse::<f64>()
            .map_err(|_| "Not a numeric value".to_string());
    }
    let body = trimmed[1..].trim();
    let upper = body.to_ascii_uppercase();

    for func in ["SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT", "MEDIAN", "STDEV", "PRODUCT"] {
        let prefix = format!("{func}(");
        if upper.starts_with(&prefix) && upper.ends_with(')') {
            let inner = &body[prefix.len()..body.len() - 1];
            let vals = resolve_argument_values(inner, cells);
            return match func {
                "SUM" => Ok(vals.iter().sum()),
                "PRODUCT" => Ok(if vals.is_empty() { 0.0 } else { vals.iter().product() }),
                "AVERAGE" | "AVG" => Ok(if vals.is_empty() {
                    0.0
                } else {
                    vals.iter().sum::<f64>() / vals.len() as f64
                }),
                "MIN" => Ok(vals.into_iter().reduce(f64::min).unwrap_or(0.0)),
                "MAX" => Ok(vals.into_iter().reduce(f64::max).unwrap_or(0.0)),
                "COUNT" => Ok(vals.len() as f64),
                "MEDIAN" => Ok(compute_median(vals)),
                "STDEV" => Ok(compute_stdev(&vals)),
                _ => unreachable!(),
            };
        }
    }

    if upper.starts_with("SUMIF(") && upper.ends_with(')') {
        let inner = &body[6..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if parts.len() == 2 {
            let vals = resolve_argument_values(parts[0], cells);
            let crit = parts[1].trim_matches('"');
            return Ok(vals.into_iter().filter(|&v| matches_numeric_criteria(v, crit)).sum());
        }
    }

    if upper.starts_with("COUNTIF(") && upper.ends_with(')') {
        let inner = &body[8..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if parts.len() == 2 {
            let vals = resolve_argument_values(parts[0], cells);
            let crit = parts[1].trim_matches('"');
            return Ok(vals.into_iter().filter(|&v| matches_numeric_criteria(v, crit)).count() as f64);
        }
    }

    if upper.starts_with("ROUND(") && upper.ends_with(')') {
        let inner = &body[6..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if let Some(first) = parts.first() {
            let val = evaluate_simple_expr(first, cells)?;
            let digits = parts
                .get(1)
                .and_then(|d| d.parse::<i32>().ok())
                .unwrap_or(0)
                .clamp(0, 8);
            let factor = 10f64.powi(digits);
            return Ok((val * factor).round() / factor);
        }
    }

    if upper.starts_with("POWER(") && upper.ends_with(')') {
        let inner = &body[6..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if parts.len() == 2 {
            let base = evaluate_simple_expr(parts[0], cells)?;
            let exp = evaluate_simple_expr(parts[1], cells)?;
            return Ok(base.powf(exp));
        }
    }

    if upper.starts_with("MOD(") && upper.ends_with(')') {
        let inner = &body[4..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if parts.len() == 2 {
            let a = evaluate_simple_expr(parts[0], cells)?;
            let b = evaluate_simple_expr(parts[1], cells)?;
            if b == 0.0 {
                return Err("Division by zero".to_string());
            }
            return Ok(a % b);
        }
    }

    for (name, op) in [
        ("ABS(", f64::abs as fn(f64) -> f64),
        ("SQRT(", f64::sqrt as fn(f64) -> f64),
        ("FLOOR(", f64::floor as fn(f64) -> f64),
        ("CEIL(", f64::ceil as fn(f64) -> f64),
    ] {
        if upper.starts_with(name) && upper.ends_with(')') {
            let inner = &body[name.len()..body.len() - 1];
            return Ok(op(evaluate_simple_expr(inner, cells)?));
        }
    }

    if upper.starts_with("IF(") && upper.ends_with(')') {
        let inner = &body[3..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(str::trim).collect();
        if parts.len() == 3 {
            let cond = evaluate_condition(parts[0], cells);
            let branch = if cond { parts[1] } else { parts[2] };
            return evaluate_simple_expr(branch, cells);
        }
    }

    evaluate_simple_expr(body, cells)
}

fn matches_numeric_criteria(value: f64, criteria: &str) -> bool {
    let c = criteria.trim();
    for op in [">=", "<=", "!=", "=", ">", "<"] {
        if let Some(rest) = c.strip_prefix(op) {
            if let Ok(target) = rest.trim().parse::<f64>() {
                return match op {
                    ">=" => value >= target,
                    "<=" => value <= target,
                    "!=" => (value - target).abs() > 1e-9,
                    "=" => (value - target).abs() <= 1e-9,
                    ">" => value > target,
                    "<" => value < target,
                    _ => false,
                };
            }
        }
    }
    c.parse::<f64>().map(|t| (value - t).abs() <= 1e-9).unwrap_or(false)
}

fn compute_median(mut vals: Vec<f64>) -> f64 {
    if vals.is_empty() {
        return 0.0;
    }
    vals.sort_by(|a, b| a.partial_cmp(b).unwrap_or(std::cmp::Ordering::Equal));
    let mid = vals.len() / 2;
    if vals.len() % 2 == 1 {
        vals[mid]
    } else {
        (vals[mid - 1] + vals[mid]) / 2.0
    }
}

fn compute_stdev(vals: &[f64]) -> f64 {
    if vals.len() < 2 {
        return 0.0;
    }
    let mean = vals.iter().sum::<f64>() / vals.len() as f64;
    let var = vals.iter().map(|v| (v - mean).powi(2)).sum::<f64>() / (vals.len() - 1) as f64;
    var.sqrt()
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
            while i < chars.len() && chars[i].is_ascii_alphanumeric() {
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
    onecraft_notes::eval_math_expression(&expanded)
}

pub fn parse_cell_ref(token: &str) -> Option<(usize, usize)> {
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

pub fn col_index_to_letters(mut index: usize) -> String {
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

/// RFC-4180 CSV parser supporting quoted fields and escaped double quotes.
pub fn parse_csv(raw: &str) -> Vec<Vec<String>> {
    let mut rows = Vec::new();
    let mut current_row = Vec::new();
    let mut field = String::new();
    let mut in_quotes = false;
    let chars: Vec<char> = raw.chars().collect();
    let mut i = 0usize;

    while i < chars.len() {
        let ch = chars[i];
        if in_quotes {
            if ch == '"' {
                if i + 1 < chars.len() && chars[i + 1] == '"' {
                    field.push('"');
                    i += 2;
                    continue;
                }
                in_quotes = false;
            } else {
                field.push(ch);
            }
        } else {
            match ch {
                '"' => in_quotes = true,
                ',' => {
                    current_row.push(field.clone());
                    field.clear();
                }
                '\n' => {
                    current_row.push(field.clone());
                    field.clear();
                    rows.push(current_row.clone());
                    current_row.clear();
                }
                '\r' => {}
                _ => field.push(ch),
            }
        }
        i += 1;
    }

    if !field.is_empty() || !current_row.is_empty() {
        current_row.push(field);
        rows.push(current_row);
    }
    rows
}

/// RFC-4180 CSV serializer.
pub fn serialize_csv(rows: &[Vec<String>]) -> String {
    rows.iter()
        .map(|row| {
            row.iter()
                .map(|cell| {
                    if cell.contains(',') || cell.contains('"') || cell.contains('\n') {
                        format!("\"{}\"", cell.replace('"', "\"\""))
                    } else {
                        cell.clone()
                    }
                })
                .collect::<Vec<_>>()
                .join(",")
        })
        .collect::<Vec<_>>()
        .join("\n")
}

/// Build an OOXML `xl/worksheets/sheet1.xml` worksheet from 2D grid rows.
pub fn build_xlsx_sheet_xml(rows: &[Vec<String>]) -> String {
    let mut sheet_data = String::new();
    for (r_idx, row) in rows.iter().enumerate() {
        let row_num = r_idx + 1;
        sheet_data.push_str(&format!("<row r=\"{row_num}\">"));
        for (c_idx, raw) in row.iter().enumerate() {
            let cell_ref = format!("{}{}", col_index_to_letters(c_idx), row_num);
            let trimmed = raw.trim();
            if let Some(formula) = trimmed.strip_prefix('=') {
                sheet_data.push_str(&format!(
                    "<c r=\"{cell_ref}\"><f>{}</f></c>",
                    escape_xml(formula)
                ));
            } else if trimmed.parse::<f64>().is_ok() {
                sheet_data.push_str(&format!("<c r=\"{cell_ref}\"><v>{trimmed}</v></c>"));
            } else {
                sheet_data.push_str(&format!(
                    "<c r=\"{cell_ref}\" t=\"inlineStr\"><is><t>{}</t></is></c>",
                    escape_xml(raw)
                ));
            }
        }
        sheet_data.push_str("</row>");
    }
    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">",
            "<sheetData>{data}</sheetData></worksheet>"
        ),
        data = sheet_data
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn gridcraft_multi_pass_formulas_and_xlsx_xml() {
        let mut sheet = BTreeMap::new();
        sheet.insert("A1".to_string(), "10".to_string());
        sheet.insert("A2".to_string(), "20".to_string());
        sheet.insert("A3".to_string(), "30".to_string());
        sheet.insert("A4".to_string(), "=SUM(A1:A3)".to_string());
        sheet.insert("A5".to_string(), "=A4 * 2".to_string());
        sheet.insert("A6".to_string(), "=COUNTIF(A1:A3, \">=20\")".to_string());

        let evaluated = evaluate_sheet_grid(&sheet);
        assert_eq!(evaluated["A4"], "60");
        assert_eq!(evaluated["A5"], "120");
        assert_eq!(evaluated["A6"], "2");

        let xml = build_xlsx_sheet_xml(&[vec!["Total".to_string(), "=SUM(A1:A3)".to_string()]]);
        assert!(xml.contains("<f>SUM(A1:A3)</f>"));
    }
}
