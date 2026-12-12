/*
 * OneCraft Rust Core — Scientific Math Solver, Spreadsheet Formula Engine,
 * Stirling PDF Pure Engines (Bates, Odd-Even Interleave, LCS Text Diff),
 * and ISO/IEC 18004 Offline QR Matrix Encoder (Zero External Dependencies).
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

use serde::Serialize;
use std::collections::HashMap;

// ============================================================================
// 1. Scientific Math Expression Solver (NoteCraft)
// ============================================================================

pub fn evaluate_math_expression(expression: &str) -> Option<f64> {
    let cleaned: String = expression
        .trim()
        .trim_end_matches('=')
        .replace('×', "*")
        .replace('÷', "/")
        .replace(' ', "")
        .to_ascii_lowercase();
    if cleaned.is_empty() {
        return None;
    }
    let bytes = cleaned.as_bytes();
    let mut parser = MathParser { bytes, pos: 0 };
    let val = parser.parse_expr()?;
    if parser.pos != bytes.len() || val.is_nan() || val.is_infinite() {
        None
    } else {
        Some(val)
    }
}

struct MathParser<'a> {
    bytes: &'a [u8],
    pos: usize,
}

impl<'a> MathParser<'a> {
    fn peek(&self) -> Option<u8> {
        self.bytes.get(self.pos).copied()
    }

    fn parse_expr(&mut self) -> Option<f64> {
        let mut x = self.parse_term()?;
        while let Some(b) = self.peek() {
            match b {
                b'+' => { self.pos += 1; x += self.parse_term()?; }
                b'-' => { self.pos += 1; x -= self.parse_term()?; }
                _ => break,
            }
        }
        Some(x)
    }

    fn parse_term(&mut self) -> Option<f64> {
        let mut x = self.parse_power()?;
        while let Some(b) = self.peek() {
            match b {
                b'*' => { self.pos += 1; x *= self.parse_power()?; }
                b'/' => {
                    self.pos += 1;
                    let d = self.parse_power()?;
                    if d == 0.0 { return None; }
                    x /= d;
                }
                b'%' => {
                    self.pos += 1;
                    let d = self.parse_power()?;
                    if d == 0.0 { return None; }
                    x %= d;
                }
                _ => break,
            }
        }
        Some(x)
    }

    fn parse_power(&mut self) -> Option<f64> {
        let mut x = self.parse_factor()?;
        if self.peek() == Some(b'^') {
            self.pos += 1;
            x = x.powf(self.parse_power()?);
        }
        Some(x)
    }

    fn parse_factor(&mut self) -> Option<f64> {
        match self.peek()? {
            b'+' => { self.pos += 1; self.parse_factor() }
            b'-' => { self.pos += 1; Some(-self.parse_factor()?) }
            b'(' => {
                self.pos += 1;
                let x = self.parse_expr()?;
                if self.peek() != Some(b')') { return None; }
                self.pos += 1;
                Some(x)
            }
            b if b.is_ascii_digit() || b == b'.' => {
                let start = self.pos;
                while let Some(c) = self.peek() {
                    if c.is_ascii_digit() || c == b'.' { self.pos += 1; } else { break; }
                }
                std::str::from_utf8(&self.bytes[start..self.pos]).ok()?.parse::<f64>().ok()
            }
            b if b.is_ascii_alphabetic() => {
                let start = self.pos;
                while let Some(c) = self.peek() {
                    if c.is_ascii_alphabetic() { self.pos += 1; } else { break; }
                }
                let ident = std::str::from_utf8(&self.bytes[start..self.pos]).ok()?;
                if ident == "pi" { return Some(std::f64::consts::PI); }
                if ident == "e" { return Some(std::f64::consts::E); }
                if self.peek() != Some(b'(') { return None; }
                self.pos += 1;
                let arg = self.parse_expr()?;
                if self.peek() != Some(b')') { return None; }
                self.pos += 1;
                match ident {
                    "sqrt" => Some(arg.sqrt()),
                    "abs" => Some(arg.abs()),
                    "sin" => Some(arg.to_radians().sin()),
                    "cos" => Some(arg.to_radians().cos()),
                    "tan" => Some(arg.to_radians().tan()),
                    "log" => Some(arg.log10()),
                    "ln" => Some(arg.ln()),
                    _ => None,
                }
            }
            _ => None,
        }
    }
}

pub fn format_math_result(value: f64) -> String {
    let rounded = value as i64;
    if (value - rounded as f64).abs() < 1e-9 {
        rounded.to_string()
    } else {
        let s = format!("{:.4}", value);
        s.trim_end_matches('0').trim_end_matches('.').to_string()
    }
}

pub fn solve_markdown_math_lines(markdown: &str) -> String {
    markdown
        .split('\n')
        .map(|line| {
            let trimmed = line.trim_end();
            if trimmed.ends_with('=') && trimmed.len() > 1 {
                let expr = trimmed[..trimmed.len() - 1].trim();
                let value = evaluate_math_expression(expr).or_else(|| {
                    let sep_idx = expr.rfind(':').max(expr.rfind('='));
                    sep_idx.and_then(|idx| evaluate_math_expression(expr[idx + 1..].trim()))
                });
                if let Some(v) = value {
                    format!("{} {}", trimmed, format_math_result(v))
                } else {
                    line.to_string()
                }
            } else {
                line.to_string()
            }
        })
        .collect::<Vec<_>>()
        .join("\n")
}

// ============================================================================
// 2. Spreadsheet Formula Evaluator (GridCraft)
// ============================================================================

pub fn evaluate_spreadsheet_formula(formula: &str, cells: &HashMap<String, f64>) -> Option<f64> {
    let expr = formula.trim();
    if !expr.starts_with('=') {
        return expr.parse::<f64>().ok();
    }
    let body = expr[1..].trim();
    let upper = body.to_ascii_uppercase();

    let scalar = |tok: &str| -> Option<f64> {
        let t = tok.trim();
        t.parse::<f64>().ok().or_else(|| cells.get(&t.to_ascii_uppercase()).copied())
    };

    if let Some(inner) = strip_func(body, &upper, "IF") {
        let parts: Vec<&str> = inner.split(',').map(|p| p.trim()).collect();
        if parts.len() == 3 {
            let cond = parts[0];
            let ops = [">=", "<=", "!=", "=", ">", "<"];
            let truth = if let Some(op) = ops.iter().find(|op| cond.contains(**op)) {
                let (l, r) = cond.split_once(op).unwrap_or(("", ""));
                let lv = scalar(l).unwrap_or(0.0);
                let rv = scalar(r).unwrap_or(0.0);
                match *op {
                    ">=" => lv >= rv,
                    "<=" => lv <= rv,
                    "!=" => (lv - rv).abs() > 1e-9,
                    "=" => (lv - rv).abs() <= 1e-9,
                    ">" => lv > rv,
                    "<" => lv < rv,
                    _ => false,
                }
            } else {
                scalar(cond).unwrap_or(0.0) != 0.0
            };
            return scalar(if truth { parts[1] } else { parts[2] });
        }
    }

    for fn_name in ["SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT"] {
        if let Some(inner) = strip_func(body, &upper, fn_name) {
            let vals = collect_cell_values(inner, cells);
            return match fn_name {
                "SUM" => Some(vals.iter().sum()),
                "AVERAGE" | "AVG" => {
                    if vals.is_empty() { Some(0.0) } else { Some(vals.iter().sum::<f64>() / vals.len() as f64) }
                }
                "MIN" => vals.into_iter().reduce(f64::min),
                "MAX" => vals.into_iter().reduce(f64::max),
                "COUNT" => Some(vals.len() as f64),
                _ => None,
            };
        }
    }

    scalar(body)
}

fn strip_func<'a>(body: &'a str, upper: &str, name: &str) -> Option<&'a str> {
    let prefix = format!("{}(", name);
    if upper.starts_with(&prefix) && body.ends_with(')') {
        Some(&body[prefix.len()..body.len() - 1])
    } else {
        None
    }
}

fn parse_cell_ref(r: &str) -> Option<(usize, usize)> {
    let s = r.trim().to_ascii_uppercase();
    let idx = s.find(|c: char| c.is_ascii_digit())?;
    if idx == 0 { return None; }
    let mut col = 0usize;
    for ch in s[..idx].chars() {
        if !ch.is_ascii_uppercase() { return None; }
        col = col * 26 + (ch as usize - 'A' as usize + 1);
    }
    let row = s[idx..].parse::<usize>().ok()?;
    Some((col, row))
}

fn col_name(mut col: usize) -> String {
    let mut chars = Vec::new();
    while col > 0 {
        let rem = (col - 1) % 26;
        chars.push((b'A' + rem as u8) as char);
        col = (col - 1) / 26;
    }
    chars.into_iter().rev().collect()
}

fn collect_cell_values(arg_str: &str, cells: &HashMap<String, f64>) -> Vec<f64> {
    let mut out = Vec::new();
    for raw_tok in arg_str.split(',') {
        let tok = raw_tok.trim();
        if let Some((a, b)) = tok.split_once(':') {
            if let (Some((c1, r1)), Some((c2, r2))) = (parse_cell_ref(a), parse_cell_ref(b)) {
                for c in c1.min(c2)..=c1.max(c2) {
                    for r in r1.min(r2)..=r1.max(r2) {
                        let key = format!("{}{}", col_name(c), r);
                        if let Some(&v) = cells.get(&key) {
                            out.push(v);
                        }
                    }
                }
            }
        } else if let Ok(v) = tok.parse::<f64>() {
            out.push(v);
        } else if let Some(&v) = cells.get(&tok.to_ascii_uppercase()) {
            out.push(v);
        }
    }
    out
}

// ============================================================================
// 3. Stirling PDF Pure Utilities (Bates, Odd-Even Interleave, LCS Text Diff)
// ============================================================================

pub fn format_bates_number(
    prefix: &str,
    suffix: &str,
    start_number: i32,
    zero_pad_digits: i32,
    page_index: i32,
) -> String {
    let number = (start_number + page_index).max(0);
    let digits = zero_pad_digits.clamp(1, 10) as usize;
    format!("{}{:0width$}{}", prefix, number, suffix, width = digits)
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
pub struct InterleaveStep {
    pub is_odd: bool,
    pub index: i32,
}

pub fn build_odd_even_interleave_order(
    odd_count: i32,
    even_count: i32,
    reverse_even: bool,
) -> Vec<InterleaveStep> {
    let odd_n = odd_count.max(0);
    let even_n = even_count.max(0);
    let even_order: Vec<i32> = if reverse_even {
        (0..even_n).rev().collect()
    } else {
        (0..even_n).collect()
    };
    let max_len = odd_n.max(even_n) as usize;
    let mut plan = Vec::with_capacity((odd_n + even_n) as usize);
    for i in 0..max_len {
        if (i as i32) < odd_n {
            plan.push(InterleaveStep { is_odd: true, index: i as i32 });
        }
        if let Some(&e_idx) = even_order.get(i) {
            plan.push(InterleaveStep { is_odd: false, index: e_idx });
        }
    }
    plan
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
pub struct DiffLine {
    pub kind: &'static str, // "UNCHANGED" | "ADDED" | "REMOVED"
    pub text: String,
}

pub fn compute_line_diff(lines_a: &[String], lines_b: &[String]) -> Vec<DiffLine> {
    let n = lines_a.len().min(300);
    let m = lines_b.len().min(300);
    let mut dp = vec![vec![0usize; m + 1]; n + 1];
    for i in (0..n).rev() {
        for j in (0..m).rev() {
            dp[i][j] = if lines_a[i] == lines_b[j] {
                dp[i + 1][j + 1] + 1
            } else {
                dp[i + 1][j].max(dp[i][j + 1])
            };
        }
    }
    let mut out = Vec::new();
    let (mut i, mut j) = (0usize, 0usize);
    while i < n && j < m {
        if lines_a[i] == lines_b[j] {
            out.push(DiffLine { kind: "UNCHANGED", text: lines_a[i].clone() });
            i += 1;
            j += 1;
        } else if dp[i + 1][j] >= dp[i][j + 1] {
            out.push(DiffLine { kind: "REMOVED", text: lines_a[i].clone() });
            i += 1;
        } else {
            out.push(DiffLine { kind: "ADDED", text: lines_b[j].clone() });
            j += 1;
        }
    }
    while i < n {
        out.push(DiffLine { kind: "REMOVED", text: lines_a[i].clone() });
        i += 1;
    }
    while j < m {
        out.push(DiffLine { kind: "ADDED", text: lines_b[j].clone() });
        j += 1;
    }
    out
}

// ============================================================================
// 4. Pure Rust ISO/IEC 18004 QR Code Matrix Encoder (Version 2–4, Level L)
// ============================================================================

struct QrVersionSpec {
    size: usize,
    data_codewords: usize,
    ec_codewords: usize,
    alignment_centers: [usize; 2],
}

const QR_SPECS: [QrVersionSpec; 3] = [
    QrVersionSpec { size: 25, data_codewords: 34, ec_codewords: 10, alignment_centers: [6, 18] },
    QrVersionSpec { size: 29, data_codewords: 55, ec_codewords: 15, alignment_centers: [6, 22] },
    QrVersionSpec { size: 33, data_codewords: 80, ec_codewords: 20, alignment_centers: [6, 26] },
];

/// Encodes UTF-8 text into a QR matrix, returning `(size, flat_modules_0_or_1)`.
pub fn encode_qr_matrix(text: &str) -> (usize, Vec<u8>) {
    let trimmed = text.trim();
    let src = if trimmed.is_empty() { b"OneCraft".as_slice() } else { trimmed.as_bytes() };
    let payload = &src[..src.len().min(76)];
    let spec = QR_SPECS
        .iter()
        .find(|s| payload.len() + 2 <= s.data_codewords)
        .unwrap_or(&QR_SPECS[2]);

    let mut bits = Vec::with_capacity(spec.data_codewords * 8);
    append_bits(&mut bits, 0b0100, 4); // Byte mode
    append_bits(&mut bits, payload.len() as u32, 8);
    for &b in payload {
        append_bits(&mut bits, b as u32, 8);
    }

    let max_bits = spec.data_codewords * 8;
    let term_len = 4.min(max_bits.saturating_sub(bits.len()));
    for _ in 0..term_len {
        bits.push(false);
    }
    while bits.len() % 8 != 0 {
        bits.push(false);
    }

    let mut data_bytes = vec![0u8; spec.data_codewords];
    let mut byte_idx = 0usize;
    let mut bit_idx = 0usize;
    while bit_idx + 8 <= bits.len() && byte_idx < spec.data_codewords {
        let mut v = 0u8;
        for b in 0..8 {
            v = (v << 1) | if bits[bit_idx + b] { 1 } else { 0 };
        }
        data_bytes[byte_idx] = v;
        byte_idx += 1;
        bit_idx += 8;
    }
    let mut toggle = true;
    while byte_idx < spec.data_codewords {
        data_bytes[byte_idx] = if toggle { 0xEC } else { 0x11 };
        toggle = !toggle;
        byte_idx += 1;
    }

    let ec_bytes = compute_reed_solomon(&data_bytes, spec.ec_codewords);
    let mut all_bits = Vec::with_capacity((data_bytes.len() + ec_bytes.len()) * 8);
    for &b in data_bytes.iter().chain(ec_bytes.iter()) {
        append_bits(&mut all_bits, b as u32, 8);
    }

    let size = spec.size;
    let mut modules = vec![0u8; size * size];
    let mut is_func = vec![false; size * size];

    place_finder(&mut modules, &mut is_func, size, 0, 0);
    place_finder(&mut modules, &mut is_func, size, size - 7, 0);
    place_finder(&mut modules, &mut is_func, size, 0, size - 7);

    // Timing patterns
    for i in 8..(size - 8) {
        let dark = u8::from(i % 2 == 0);
        set_func(&mut modules, &mut is_func, size, i, 6, dark);
        set_func(&mut modules, &mut is_func, size, 6, i, dark);
    }

    // Alignment pattern
    let ac = spec.alignment_centers[1];
    place_alignment(&mut modules, &mut is_func, size, ac, ac);

    // Reserve format areas + dark module
    for i in 0..9 {
        if i != 6 {
            reserve(&mut is_func, size, i, 8);
            reserve(&mut is_func, size, 8, i);
        }
    }
    for i in (size - 8)..size {
        reserve(&mut is_func, size, i, 8);
        reserve(&mut is_func, size, 8, i);
    }
    set_func(&mut modules, &mut is_func, size, 8, size - 8, 1);

    // Zig-zag data placement with mask pattern 0: (x + y) % 2 == 0
    let mut cursor = 0usize;
    let mut upward = true;
    let mut right = (size as isize) - 1;
    while right >= 1 {
        if right == 6 {
            right -= 1;
        }
        for step in 0..size {
            let y = if upward { size - 1 - step } else { step };
            for dx in 0..2 {
                let x = (right - dx) as usize;
                let idx = y * size + x;
                if !is_func[idx] {
                    let bit = all_bits.get(cursor).copied().unwrap_or(false);
                    cursor += 1;
                    let masked = bit ^ ((x + y) % 2 == 0);
                    modules[idx] = u8::from(masked);
                }
            }
        }
        upward = !upward;
        right -= 2;
    }

    // Format bits for EC Level L (01) + Mask 0 (000) -> 0x77C4
    let format_bits: u16 = 0x77C4;
    for i in 0..15 {
        let bit = ((format_bits >> i) & 1) as u8;
        match i {
            0..=5 => {
                modules[i * size + 8] = bit;
                modules[8 * size + (size - 1 - i)] = bit;
            }
            6 => {
                modules[7 * size + 8] = bit;
                modules[8 * size + (size - 7)] = bit;
            }
            7 => {
                modules[8 * size + 8] = bit;
                modules[8 * size + (size - 8)] = bit;
            }
            8 => {
                modules[8 * size + 7] = bit;
                modules[(size - 7) * size + 8] = bit;
            }
            _ => {
                modules[8 * size + (14 - i)] = bit;
                modules[(size - 15 + i) * size + 8] = bit;
            }
        }
    }

    (size, modules)
}

fn append_bits(bits: &mut Vec<bool>, val: u32, count: u32) {
    for i in (0..count).rev() {
        bits.push(((val >> i) & 1) != 0);
    }
}

fn set_func(modules: &mut [u8], is_func: &mut [bool], size: usize, x: usize, y: usize, dark: u8) {
    let idx = y * size + x;
    modules[idx] = dark;
    is_func[idx] = true;
}

fn reserve(is_func: &mut [bool], size: usize, x: usize, y: usize) {
    is_func[y * size + x] = true;
}

fn place_finder(modules: &mut [u8], is_func: &mut [bool], size: usize, ox: usize, oy: usize) {
    for dy in -1isize..=7 {
        for dx in -1isize..=7 {
            let x = ox as isize + dx;
            let y = oy as isize + dy;
            if x >= 0 && y >= 0 && (x as usize) < size && (y as usize) < size {
                let dark = (0..=6).contains(&dx)
                    && (0..=6).contains(&dy)
                    && (dx == 0 || dx == 6 || dy == 0 || dy == 6 || ((2..=4).contains(&dx) && (2..=4).contains(&dy)));
                set_func(modules, is_func, size, x as usize, y as usize, u8::from(dark));
            }
        }
    }
}

fn place_alignment(modules: &mut [u8], is_func: &mut [bool], size: usize, cx: usize, cy: usize) {
    for dy in -2isize..=2 {
        for dx in -2isize..=2 {
            let x = (cx as isize + dx) as usize;
            let y = (cy as isize + dy) as usize;
            let dist = dx.abs().max(dy.abs());
            set_func(modules, is_func, size, x, y, u8::from(dist != 1));
        }
    }
}

fn gf_mul(mut a: u8, mut b: u8) -> u8 {
    let mut res = 0u8;
    for _ in 0..8 {
        if (b & 1) != 0 {
            res ^= a;
        }
        let hi = (a & 0x80) != 0;
        a <<= 1;
        if hi {
            a ^= 0x1D;
        }
        b >>= 1;
    }
    res
}

fn compute_reed_solomon(data: &[u8], ec_count: usize) -> Vec<u8> {
    let mut gen = vec![0u8; ec_count];
    gen[ec_count - 1] = 1;
    let mut root = 1u8;
    for _ in 0..ec_count {
        for j in 0..ec_count {
            gen[j] = gf_mul(gen[j], root);
            if j + 1 < ec_count {
                gen[j] ^= gen[j + 1];
            }
        }
        root = gf_mul(root, 0x02);
    }

    let mut rem = vec![0u8; ec_count];
    for &b in data {
        let factor = b ^ rem[0];
        rem.rotate_left(1);
        rem[ec_count - 1] = 0;
        for j in 0..ec_count {
            rem[j] ^= gf_mul(gen[j], factor);
        }
    }
    rem
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn evaluates_scientific_math_and_lines() {
        assert!((evaluate_math_expression("2 + 3 * 4^2").unwrap() - 50.0).abs() < 1e-9);
        assert!((evaluate_math_expression("sqrt(144) + sin(90)").unwrap() - 13.0).abs() < 1e-9);
        assert_eq!(solve_markdown_math_lines("Budget: 120 * 3 ="), "Budget: 120 * 3 = 360");
    }

    #[test]
    fn evaluates_spreadsheet_formulas() {
        let mut cells = HashMap::new();
        cells.insert("A1".into(), 10.0);
        cells.insert("A2".into(), 20.0);
        cells.insert("A3".into(), 30.0);
        assert_eq!(evaluate_spreadsheet_formula("=SUM(A1:A3)", &cells), Some(60.0));
        assert_eq!(evaluate_spreadsheet_formula("=AVERAGE(A1:A3)", &cells), Some(20.0));
        assert_eq!(evaluate_spreadsheet_formula("=IF(A3>25, 1, 0)", &cells), Some(1.0));
    }

    #[test]
    fn computes_bates_interleave_diff_and_qr() {
        assert_eq!(format_bates_number("EXH-", "-C", 10, 5, 2), "EXH-00012-C");
        let plan = build_odd_even_interleave_order(2, 2, true);
        assert_eq!(plan.len(), 4);
        assert_eq!((plan[1].is_odd, plan[1].index), (false, 1));

        let diff = compute_line_diff(&["A".into(), "B".into()], &["A".into(), "C".into()]);
        assert!(diff.iter().any(|d| d.kind == "REMOVED" && d.text == "B"));
        assert!(diff.iter().any(|d| d.kind == "ADDED" && d.text == "C"));

        let (size, mods) = encode_qr_matrix("https://onecraft.local/doc");
        assert!(matches!(size, 25 | 29 | 33));
        assert_eq!(mods.len(), size * size);
        assert_eq!(mods[0], 1); // Top-left finder corner
    }
}
