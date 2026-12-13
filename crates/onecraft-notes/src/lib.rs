//! OneCraft Rust Notes & Knowledge Engine (`onecraft-notes`)
//! - Offline scientific math parser & multi-line markdown equation solver
//! - Offline extractive TF sentence summarizer (zero cloud calls)
//! - Hashtag extractor, checklist progress calculator, and salted SHA-256 PIN lock verifier

use onecraft_types::SummaryResult;
use sha2::{Digest, Sha256};
use std::collections::{BTreeSet, HashMap, HashSet};

/// Evaluate a mathematical expression supporting `+`, `-`, `*`, `/`, `^`, `%`, parentheses,
/// `pi`, `e`, and functions (`sqrt`, `sin`, `cos`, `tan`, `abs`, `log`, `ln`).
pub fn eval_math_expression(input: &str) -> Result<f64, String> {
    let cleaned = input
        .replace('×', "*")
        .replace('÷', "/")
        .replace('−', "-")
        .replace(',', "");
    let tokens = tokenize_math(&cleaned)?;
    if tokens.is_empty() {
        return Err("Empty expression".to_string());
    }
    let mut pos = 0usize;
    let val = parse_add_sub(&tokens, &mut pos)?;
    if pos != tokens.len() {
        return Err("Unexpected trailing tokens".to_string());
    }
    if val.is_nan() || val.is_infinite() {
        return Err("Math domain error".to_string());
    }
    Ok(val)
}

/// Automatically solve a single line ending with `=` such as `"Total: 25 * 4 + sqrt(81) ="`.
pub fn solve_math_line(line: &str) -> Option<String> {
    let trimmed = line.trim();
    if !trimmed.ends_with('=') {
        return None;
    }
    let without_eq = trimmed.trim_end_matches('=').trim();
    if without_eq.is_empty() {
        return None;
    }
    let (prefix, expr) = match without_eq.rfind(':') {
        Some(idx) => (&without_eq[..=idx], without_eq[idx + 1..].trim()),
        None => ("", without_eq),
    };
    if expr.is_empty() {
        return None;
    }
    let value = eval_math_expression(expr).ok()?;
    let formatted = format_number(value);
    if prefix.is_empty() {
        Some(format!("{expr} = {formatted}"))
    } else {
        Some(format!("{prefix} {expr} = {formatted}"))
    }
}

/// Solve all math lines ending in `=` inside a multi-line note.
pub fn solve_math_lines_in_text(markdown: &str) -> String {
    markdown
        .lines()
        .map(|line| solve_math_line(line).unwrap_or_else(|| line.to_string()))
        .collect::<Vec<_>>()
        .join("\n")
}

/// Offline extractive summarizer using normalized TF sentence scoring with positional boost.
/// 100% local, zero cloud calls — powers `"✦ Summarise the video"` and NoteCraft digests.
pub fn summarize_text_offline(text: &str, max_bullets: usize) -> SummaryResult {
    let limit = max_bullets.clamp(1, 6);
    let stop_words: HashSet<&str> = [
        "the", "and", "for", "that", "this", "with", "from", "have", "were", "been", "are", "was",
        "will", "your", "about", "into", "their", "there", "what", "when", "which", "would",
        "could", "should", "they", "them", "then", "than", "also", "just", "very", "more", "most",
        "some", "such", "only", "over", "each", "like", "here",
    ]
    .into_iter()
    .collect();

    let sentences = split_sentences(text);
    if sentences.is_empty() {
        return SummaryResult {
            headline: "No transcript or notes available yet.".to_string(),
            bullets: Vec::new(),
            keywords: Vec::new(),
            sentence_count: 0,
        };
    }

    let mut freq: HashMap<String, usize> = HashMap::new();
    for s in &sentences {
        for word in extract_words(s) {
            if word.len() >= 3 && !stop_words.contains(word.as_str()) {
                *freq.entry(word).or_insert(0) += 1;
            }
        }
    }

    let mut scored: Vec<(usize, f64)> = sentences
        .iter()
        .enumerate()
        .map(|(idx, s)| {
            let words = extract_words(s);
            if words.is_empty() {
                return (idx, 0.0);
            }
            let sum: f64 = words
                .iter()
                .map(|w| freq.get(w).copied().unwrap_or(0) as f64)
                .sum();
            let positional_boost = if idx == 0 {
                1.25
            } else if idx + 1 == sentences.len() {
                1.10
            } else {
                1.0
            };
            (idx, (sum / (words.len() as f64).sqrt()) * positional_boost)
        })
        .collect();

    scored.sort_by(|a, b| b.1.partial_cmp(&a.1).unwrap_or(std::cmp::Ordering::Equal));
    let mut selected_indices: Vec<usize> = scored.into_iter().take(limit).map(|(i, _)| i).collect();
    selected_indices.sort_unstable();

    let bullets: Vec<String> = selected_indices
        .into_iter()
        .map(|i| sentences[i].clone())
        .collect();

    let mut kw: Vec<(String, usize)> = freq.into_iter().collect();
    kw.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    let keywords: Vec<String> = kw.into_iter().take(5).map(|(k, _)| k).collect();

    let headline = bullets
        .first()
        .cloned()
        .unwrap_or_else(|| sentences[0].clone());

    SummaryResult {
        headline,
        bullets,
        keywords,
        sentence_count: sentences.len(),
    }
}

/// Extract normalized unique `#tags` from a NoteCraft document.
pub fn extract_note_tags(text: &str) -> Vec<String> {
    let mut tags = BTreeSet::new();
    for token in text.split_whitespace() {
        if let Some(stripped) = token.strip_prefix('#') {
            let clean: String = stripped
                .chars()
                .take_while(|c| c.is_ascii_alphanumeric() || *c == '_' || *c == '-')
                .collect();
            if clean.len() >= 2 {
                tags.insert(clean.to_ascii_lowercase());
            }
        }
    }
    tags.into_iter().collect()
}

/// Compute `(completed, total)` markdown/NoteCraft checklist counts (`- [x]` / `- [ ]`).
pub fn compute_checklist_progress(text: &str) -> (usize, usize) {
    let mut done = 0usize;
    let mut total = 0usize;
    for line in text.lines() {
        let t = line.trim_start();
        if t.starts_with("- [x]") || t.starts_with("- [X]") || t.starts_with("[x]") || t.starts_with("[X]") {
            done += 1;
            total += 1;
        } else if t.starts_with("- [ ]") || t.starts_with("[ ]") {
            total += 1;
        }
    }
    (done, total)
}

/// Compute a salted SHA-256 hex digest for offline NoteCraft section PIN locks.
pub fn hash_pin_salted(pin: &str, salt: &str) -> String {
    let mut hasher = Sha256::new();
    hasher.update(salt.as_bytes());
    hasher.update(b":");
    hasher.update(pin.as_bytes());
    hasher
        .finalize()
        .iter()
        .map(|b| format!("{b:02x}"))
        .collect()
}

/// Constant-time-style verification of a salted NoteCraft section PIN.
pub fn verify_pin_salted(pin: &str, salt: &str, expected_hex: &str) -> bool {
    let computed = hash_pin_salted(pin, salt);
    let expected = expected_hex.trim().to_ascii_lowercase();
    if computed.len() != expected.len() {
        return false;
    }
    let mut diff = 0u8;
    for (a, b) in computed.bytes().zip(expected.bytes()) {
        diff |= a ^ b;
    }
    diff == 0
}

fn format_number(value: f64) -> String {
    if (value - value.round()).abs() < 1e-9 && value.abs() < 1e12 {
        format!("{}", value.round() as i64)
    } else {
        format!("{value:.4}")
            .trim_end_matches('0')
            .trim_end_matches('.')
            .to_string()
    }
}

fn split_sentences(text: &str) -> Vec<String> {
    let mut out = Vec::new();
    let mut current = String::new();
    for ch in text.chars() {
        if ch == '\n' {
            let trimmed = current.trim();
            if trimmed.len() >= 10 {
                out.push(trimmed.to_string());
            }
            current.clear();
        } else {
            current.push(ch);
            if matches!(ch, '.' | '!' | '?') {
                let trimmed = current.trim();
                if trimmed.len() >= 10 {
                    out.push(trimmed.to_string());
                }
                current.clear();
            }
        }
    }
    let trimmed = current.trim();
    if trimmed.len() >= 8 {
        out.push(trimmed.to_string());
    }
    out
}

fn extract_words(s: &str) -> Vec<String> {
    s.split(|c: char| !c.is_alphanumeric())
        .filter(|w| !w.is_empty())
        .map(|w| w.to_ascii_lowercase())
        .collect()
}

#[derive(Debug, Clone)]
enum MathTok {
    Num(f64),
    Ident(String),
    Plus,
    Minus,
    Star,
    Slash,
    Caret,
    Percent,
    LParen,
    RParen,
}

fn tokenize_math(s: &str) -> Result<Vec<MathTok>, String> {
    let mut out = Vec::new();
    let chars: Vec<char> = s.chars().collect();
    let mut i = 0;
    while i < chars.len() {
        let c = chars[i];
        if c.is_whitespace() {
            i += 1;
            continue;
        }
        if c.is_ascii_digit() || c == '.' {
            let start = i;
            while i < chars.len() && (chars[i].is_ascii_digit() || chars[i] == '.') {
                i += 1;
            }
            let num: f64 = chars[start..i]
                .iter()
                .collect::<String>()
                .parse()
                .map_err(|_| "Invalid number".to_string())?;
            out.push(MathTok::Num(num));
        } else if c.is_ascii_alphabetic() {
            let start = i;
            while i < chars.len() && chars[i].is_ascii_alphanumeric() {
                i += 1;
            }
            let ident: String = chars[start..i]
                .iter()
                .collect::<String>()
                .to_ascii_lowercase();
            out.push(MathTok::Ident(ident));
        } else {
            match c {
                '+' => out.push(MathTok::Plus),
                '-' => out.push(MathTok::Minus),
                '*' => out.push(MathTok::Star),
                '/' => out.push(MathTok::Slash),
                '^' => out.push(MathTok::Caret),
                '%' => out.push(MathTok::Percent),
                '(' => out.push(MathTok::LParen),
                ')' => out.push(MathTok::RParen),
                _ => return Err(format!("Unsupported symbol '{c}'")),
            }
            i += 1;
        }
    }
    Ok(out)
}

fn parse_add_sub(tokens: &[MathTok], pos: &mut usize) -> Result<f64, String> {
    let mut lhs = parse_mul_div(tokens, pos)?;
    while *pos < tokens.len() {
        match tokens[*pos] {
            MathTok::Plus => {
                *pos += 1;
                lhs += parse_mul_div(tokens, pos)?;
            }
            MathTok::Minus => {
                *pos += 1;
                lhs -= parse_mul_div(tokens, pos)?;
            }
            _ => break,
        }
    }
    Ok(lhs)
}

fn parse_mul_div(tokens: &[MathTok], pos: &mut usize) -> Result<f64, String> {
    let mut lhs = parse_pow(tokens, pos)?;
    while *pos < tokens.len() {
        match tokens[*pos] {
            MathTok::Star => {
                *pos += 1;
                lhs *= parse_pow(tokens, pos)?;
            }
            MathTok::Slash => {
                *pos += 1;
                let rhs = parse_pow(tokens, pos)?;
                if rhs == 0.0 {
                    return Err("Division by zero".to_string());
                }
                lhs /= rhs;
            }
            MathTok::Percent => {
                *pos += 1;
                let rhs = parse_pow(tokens, pos)?;
                lhs %= rhs;
            }
            _ => break,
        }
    }
    Ok(lhs)
}

fn parse_pow(tokens: &[MathTok], pos: &mut usize) -> Result<f64, String> {
    let base = parse_unary(tokens, pos)?;
    if *pos < tokens.len() && matches!(tokens[*pos], MathTok::Caret) {
        *pos += 1;
        let exp = parse_pow(tokens, pos)?;
        return Ok(base.powf(exp));
    }
    Ok(base)
}

fn parse_unary(tokens: &[MathTok], pos: &mut usize) -> Result<f64, String> {
    if *pos < tokens.len() {
        match tokens[*pos] {
            MathTok::Plus => {
                *pos += 1;
                return parse_unary(tokens, pos);
            }
            MathTok::Minus => {
                *pos += 1;
                return Ok(-parse_unary(tokens, pos)?);
            }
            _ => {}
        }
    }
    parse_primary(tokens, pos)
}

fn parse_primary(tokens: &[MathTok], pos: &mut usize) -> Result<f64, String> {
    if *pos >= tokens.len() {
        return Err("Unexpected end of expression".to_string());
    }
    match &tokens[*pos] {
        MathTok::Num(n) => {
            *pos += 1;
            Ok(*n)
        }
        MathTok::Ident(name) => {
            let fn_name = name.clone();
            *pos += 1;
            match fn_name.as_str() {
                "pi" => Ok(std::f64::consts::PI),
                "e" => Ok(std::f64::consts::E),
                _ => {
                    if *pos < tokens.len() && matches!(tokens[*pos], MathTok::LParen) {
                        *pos += 1;
                        let arg = parse_add_sub(tokens, pos)?;
                        if *pos < tokens.len() && matches!(tokens[*pos], MathTok::RParen) {
                            *pos += 1;
                        }
                        match fn_name.as_str() {
                            "sqrt" => Ok(arg.sqrt()),
                            "abs" => Ok(arg.abs()),
                            "sin" => Ok(arg.to_radians().sin()),
                            "cos" => Ok(arg.to_radians().cos()),
                            "tan" => Ok(arg.to_radians().tan()),
                            "log" | "log10" => Ok(arg.log10()),
                            "ln" => Ok(arg.ln()),
                            _ => Err(format!("Unknown function '{fn_name}'")),
                        }
                    } else {
                        Err(format!("Unknown identifier '{fn_name}'"))
                    }
                }
            }
        }
        MathTok::LParen => {
            *pos += 1;
            let val = parse_add_sub(tokens, pos)?;
            if *pos < tokens.len() && matches!(tokens[*pos], MathTok::RParen) {
                *pos += 1;
            }
            Ok(val)
        }
        _ => Err("Invalid token in expression".to_string()),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn math_solver_handles_expressions_and_prefixed_lines() {
        assert_eq!(eval_math_expression("2 + 3 * 4^2").unwrap(), 50.0);
        assert_eq!(
            solve_math_line("Total: 15 * 4 =").unwrap(),
            "Total: 15 * 4 = 60"
        );
        assert_eq!(
            solve_math_lines_in_text("Budget\n25 * 4 + sqrt(81) ="),
            "Budget\n25 * 4 + sqrt(81) = 109"
        );
    }

    #[test]
    fn offline_summarizer_tags_checklists_and_pin_lock() {
        let sample = "OneCraft plays local 4K AV1 and HEVC videos with hardware decoding. \
                      The built-in Chrome-style browser sniffs media streams without tracking. \
                      Offline PDF tools let you annotate, sign, and OCR documents without cloud accounts. \
                      All features run smoothly on-device.";
        let res = summarize_text_offline(sample, 2);
        assert_eq!(res.bullets.len(), 2);
        assert!(!res.keywords.is_empty());
        assert_eq!(res.sentence_count, 4);

        assert_eq!(
            extract_note_tags("Plan #RustCore and #Offline_Docs #rustcore"),
            vec!["offline_docs", "rustcore"]
        );
        assert_eq!(
            compute_checklist_progress("- [x] Build Rust crates\n- [ ] Ship APK"),
            (1, 2)
        );
        let digest = hash_pin_salted("4829", "onecraft-salt");
        assert!(verify_pin_salted("4829", "onecraft-salt", &digest));
        assert!(!verify_pin_salted("0000", "onecraft-salt", &digest));
    }
}
