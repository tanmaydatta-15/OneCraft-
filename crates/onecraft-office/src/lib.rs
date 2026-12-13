//! OneCraft Rust Office Engine (`onecraft-office`)
//! Pure-Rust offline logic for WordCraft, GridCraft, and DeckCraft:
//! - GridCraft spreadsheet formula evaluator (`=SUM`, `=AVERAGE`, `=MIN`, `=MAX`, `=COUNT`, `=IF`, `=ROUND`, `=ABS`) + RFC-4180 CSV parser/serializer
//! - WordCraft WYSIWYG sanitizer, live reading stats & OOXML `word/document.xml` generator
//! - DeckCraft non-overlapping 16:9 PPTX EMU layout geometry & OOXML `ppt/slides/slideN.xml` generator

use onecraft_types::{DocumentStats, PptxSlideGeometry};
use std::collections::HashMap;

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

/// Build spec-compliant OOXML `ppt/slides/slideN.xml` using guaranteed non-overlapping EMU coordinates.
pub fn build_pptx_slide_xml(title: &str, body_lines: &[String]) -> String {
    let g = default_pptx_slide_geometry();
    let title_xml = escape_xml(title.trim());
    let body_paragraphs: String = if body_lines.is_empty() {
        "<a:p><a:r><a:rPr lang=\"en-US\" sz=\"2000\"/><a:t></a:t></a:r></a:p>".to_string()
    } else {
        body_lines
            .iter()
            .map(|line| {
                format!(
                    "<a:p><a:r><a:rPr lang=\"en-US\" sz=\"2000\"/><a:t>{}</a:t></a:r></a:p>",
                    escape_xml(line)
                )
            })
            .collect::<Vec<_>>()
            .join("")
    };

    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<p:sld xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" ",
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" ",
            "xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\">",
            "<p:cSld><p:spTree>",
            "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>",
            "<p:grpSpPr/>",
            "<p:sp><p:nvSpPr><p:cNvPr id=\"2\" name=\"Title 1\"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>",
            "<p:spPr><a:xfrm><a:off x=\"{tx}\" y=\"{ty}\"/><a:ext cx=\"{tcx}\" cy=\"{tcy}\"/></a:xfrm></p:spPr>",
            "<p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang=\"en-US\" sz=\"3200\" b=\"1\"/><a:t>{title}</a:t></a:r></a:p></p:txBody></p:sp>",
            "<p:sp><p:nvSpPr><p:cNvPr id=\"3\" name=\"Content 2\"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>",
            "<p:spPr><a:xfrm><a:off x=\"{bx}\" y=\"{by}\"/><a:ext cx=\"{bcx}\" cy=\"{bcy}\"/></a:xfrm></p:spPr>",
            "<p:txBody><a:bodyPr/><a:lstStyle/>{body}</p:txBody></p:sp>",
            "</p:spTree></p:cSld></p:sld>"
        ),
        tx = g.title_x_emu,
        ty = g.title_y_emu,
        tcx = g.title_cx_emu,
        tcy = g.title_cy_emu,
        title = title_xml,
        bx = g.body_x_emu,
        by = g.body_y_emu,
        bcx = g.body_cx_emu,
        bcy = g.body_cy_emu,
        body = body_paragraphs
    )
}

/// Build clean OOXML `word/document.xml` from a WordCraft title and plain paragraphs.
pub fn build_docx_document_xml(title: &str, paragraphs: &[String]) -> String {
    let mut body = String::new();
    if !title.trim().is_empty() {
        body.push_str(&format!(
            "<w:p><w:r><w:rPr><w:b/><w:sz w:val=\"36\"/></w:rPr><w:t>{}</w:t></w:r></w:p>",
            escape_xml(title.trim())
        ));
    }
    for para in paragraphs {
        body.push_str(&format!(
            "<w:p><w:r><w:t xml:space=\"preserve\">{}</w:t></w:r></w:p>",
            escape_xml(para)
        ));
    }
    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">",
            "<w:body>{body}<w:sectPr/></w:body></w:document>"
        ),
        body = body
    )
}

/// Strip raw Markdown control prefixes (`#`, `**`, `__`, `` ` ``) for pure WYSIWYG WordCraft rendering.
pub fn strip_markdown_syntax(input: &str) -> String {
    input
        .lines()
        .map(|line| {
            let trimmed = line.trim_start();
            let without_heading = trimmed.trim_start_matches('#').trim_start();
            without_heading
                .replace("**", "")
                .replace("__", "")
                .replace('`', "")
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
        let prefix = format!("{func}(");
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
                "MIN" => Ok(vals
                    .into_iter()
                    .reduce(f64::min)
                    .unwrap_or(0.0)),
                "MAX" => Ok(vals
                    .into_iter()
                    .reduce(f64::max)
                    .unwrap_or(0.0)),
                "COUNT" => Ok(vals.len() as f64),
                _ => unreachable!(),
            };
        }
    }

    if upper.starts_with("ROUND(") && upper.ends_with(')') {
        let inner = &body[6..body.len() - 1];
        let parts: Vec<&str> = inner.split(',').map(|p| p.trim()).collect();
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

    if upper.starts_with("ABS(") && upper.ends_with(')') {
        let inner = &body[4..body.len() - 1];
        return Ok(evaluate_simple_expr(inner, cells)?.abs());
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

fn escape_xml(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    for ch in input.chars() {
        match ch {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            '"' => out.push_str("&quot;"),
            '\'' => out.push_str("&apos;"),
            c => out.push(c),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn gridcraft_formulas_and_csv_roundtrip() {
        let mut cells = HashMap::new();
        cells.insert("A1".to_string(), 10.0);
        cells.insert("A2".to_string(), 20.0);
        cells.insert("A3".to_string(), 30.0);
        assert_eq!(evaluate_formula("=SUM(A1:A3)", &cells).unwrap(), 60.0);
        assert_eq!(evaluate_formula("=AVERAGE(A1:A3)", &cells).unwrap(), 20.0);
        assert_eq!(evaluate_formula("=IF(A2>=20, A3*2, 0)", &cells).unwrap(), 60.0);
        assert_eq!(evaluate_formula("=ROUND(3.14159, 2)", &cells).unwrap(), 3.14);

        let csv = serialize_csv(&[
            vec!["Item".to_string(), "Notes, Q4".to_string()],
            vec!["Rust Core".to_string(), "100% \"Offline\"".to_string()],
        ]);
        let parsed = parse_csv(&csv);
        assert_eq!(parsed.len(), 2);
        assert_eq!(parsed[0][1], "Notes, Q4");
        assert_eq!(parsed[1][1], "100% \"Offline\"");
    }

    #[test]
    fn pptx_non_overlapping_xml_and_docx_xml() {
        let g = default_pptx_slide_geometry();
        assert_eq!(g.title_y_emu, 457_200);
        assert_eq!(g.body_y_emu, 1_828_800);
        assert!(g.title_y_emu + g.title_cy_emu < g.body_y_emu);

        let slide = build_pptx_slide_xml("Q4 Roadmap & Launch", &["Rust Core v4".to_string()]);
        assert!(slide.contains("y=\"457200\""));
        assert!(slide.contains("y=\"1828800\""));
        assert!(slide.contains("Q4 Roadmap &amp; Launch"));

        let doc = build_docx_document_xml("OneCraft", &["Offline <DOCX>".to_string()]);
        assert!(doc.contains("Offline &lt;DOCX&gt;"));
    }
}
