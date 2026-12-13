//! Line-level and word-level LCS diff engine for PdfCompareScreen and document auditing.

use onecraft_types::DiffLine;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct WordDiffToken {
    pub kind: String, // "UNCHANGED" | "ADDED" | "REMOVED"
    pub token: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct DiffSummary {
    pub unchanged: usize,
    pub added: usize,
    pub removed: usize,
    pub similarity_percent: f32,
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

/// Compute word-level LCS diff between two paragraphs.
pub fn diff_words(old_line: &str, new_line: &str) -> Vec<WordDiffToken> {
    let a: Vec<&str> = old_line.split_whitespace().take(300).collect();
    let b: Vec<&str> = new_line.split_whitespace().take(300).collect();
    diff_str_slices(&a, &b)
        .into_iter()
        .map(|d| WordDiffToken {
            kind: d.kind,
            token: d.text,
        })
        .collect()
}

/// Summarize added/removed/unchanged line counts and similarity percentage.
pub fn summarize_diff(lines: &[DiffLine]) -> DiffSummary {
    let mut unchanged = 0usize;
    let mut added = 0usize;
    let mut removed = 0usize;
    for l in lines {
        match l.kind.as_str() {
            "ADDED" => added += 1,
            "REMOVED" => removed += 1,
            _ => unchanged += 1,
        }
    }
    let total = unchanged + added + removed;
    let similarity_percent = if total == 0 {
        100.0
    } else {
        (unchanged as f32 / total as f32) * 100.0
    };
    DiffSummary {
        unchanged,
        added,
        removed,
        similarity_percent,
    }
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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn line_and_word_diffs_compute_summary() {
        let diff = diff_lines("Alpha\nBeta\nGamma", "Alpha\nDelta\nGamma");
        let summary = summarize_diff(&diff);
        assert_eq!(summary.unchanged, 2);
        assert_eq!(summary.removed, 1);
        assert_eq!(summary.added, 1);

        let wdiff = diff_words("Rust core fast", "Rust core ultra fast");
        assert!(wdiff.iter().any(|w| w.kind == "ADDED" && w.token == "ultra"));
    }
}
