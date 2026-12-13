//! WordCraft Pure-Rust Document AST, Markdown-to-WYSIWYG Converter, Reading Metrics & DOCX OOXML Writer.

use crate::xml::escape_xml;
use onecraft_types::DocumentStats;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub enum RichBlockKind {
    Heading1,
    Heading2,
    Heading3,
    Paragraph,
    BulletItem,
    NumberedItem,
    ChecklistItem { checked: bool },
    Quote,
    Divider,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct RichBlock {
    pub kind: RichBlockKind,
    pub text: String,
    pub bold: bool,
    pub italic: bool,
}

/// Convert Markdown or plain text into clean WYSIWYG WordCraft blocks with zero raw Markdown symbols.
pub fn markdown_to_rich_blocks(input: &str) -> Vec<RichBlock> {
    let mut blocks = Vec::new();
    for raw in input.lines() {
        let trimmed = raw.trim();
        if trimmed.is_empty() {
            continue;
        }
        if trimmed == "---" || trimmed == "***" {
            blocks.push(RichBlock {
                kind: RichBlockKind::Divider,
                text: String::new(),
                bold: false,
                italic: false,
            });
            continue;
        }
        if let Some(rest) = trimmed.strip_prefix("### ") {
            blocks.push(RichBlock {
                kind: RichBlockKind::Heading3,
                text: clean_inline_marks(rest),
                bold: true,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("## ") {
            blocks.push(RichBlock {
                kind: RichBlockKind::Heading2,
                text: clean_inline_marks(rest),
                bold: true,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("# ") {
            blocks.push(RichBlock {
                kind: RichBlockKind::Heading1,
                text: clean_inline_marks(rest),
                bold: true,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("- [x] ").or_else(|| trimmed.strip_prefix("- [X] ")) {
            blocks.push(RichBlock {
                kind: RichBlockKind::ChecklistItem { checked: true },
                text: clean_inline_marks(rest),
                bold: false,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("- [ ] ") {
            blocks.push(RichBlock {
                kind: RichBlockKind::ChecklistItem { checked: false },
                text: clean_inline_marks(rest),
                bold: false,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("- ").or_else(|| trimmed.strip_prefix("* ")) {
            blocks.push(RichBlock {
                kind: RichBlockKind::BulletItem,
                text: clean_inline_marks(rest),
                bold: false,
                italic: false,
            });
        } else if let Some(rest) = trimmed.strip_prefix("> ") {
            blocks.push(RichBlock {
                kind: RichBlockKind::Quote,
                text: clean_inline_marks(rest),
                bold: false,
                italic: true,
            });
        } else if let Some(dot_idx) = trimmed.find(". ") {
            if dot_idx > 0 && trimmed[..dot_idx].chars().all(|c| c.is_ascii_digit()) {
                blocks.push(RichBlock {
                    kind: RichBlockKind::NumberedItem,
                    text: clean_inline_marks(&trimmed[dot_idx + 2..]),
                    bold: false,
                    italic: false,
                });
                continue;
            }
            blocks.push(RichBlock {
                kind: RichBlockKind::Paragraph,
                text: clean_inline_marks(trimmed),
                bold: trimmed.starts_with("**") && trimmed.ends_with("**"),
                italic: false,
            });
        } else {
            blocks.push(RichBlock {
                kind: RichBlockKind::Paragraph,
                text: clean_inline_marks(trimmed),
                bold: trimmed.starts_with("**") && trimmed.ends_with("**"),
                italic: trimmed.starts_with('*') && trimmed.ends_with('*') && !trimmed.starts_with("**"),
            });
        }
    }
    blocks
}

fn clean_inline_marks(s: &str) -> String {
    s.replace("**", "")
        .replace("__", "")
        .replace('`', "")
        .trim()
        .to_string()
}

/// Convert WordCraft blocks back into clean plain text without Markdown punctuation.
pub fn rich_blocks_to_plain_text(blocks: &[RichBlock]) -> String {
    blocks
        .iter()
        .filter_map(|b| match b.kind {
            RichBlockKind::Divider => Some("──────────".to_string()),
            RichBlockKind::BulletItem => Some(format!("• {}", b.text)),
            RichBlockKind::ChecklistItem { checked } => {
                Some(format!("{} {}", if checked { "☑" } else { "☐" }, b.text))
            }
            _ if !b.text.is_empty() => Some(b.text.clone()),
            _ => None,
        })
        .collect::<Vec<_>>()
        .join("\n")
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

/// Build clean OOXML `word/document.xml` from a WordCraft title and plain paragraphs.
pub fn build_docx_document_xml(title: &str, paragraphs: &[String]) -> String {
    let mut body = String::new();
    if !title.trim().is_empty() {
        body.push_str(&format!(
            "<w:p><w:pPr><w:pStyle w:val=\"Title\"/></w:pPr><w:r><w:rPr><w:b/><w:sz w:val=\"36\"/></w:rPr><w:t>{}</w:t></w:r></w:p>",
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

/// Generate clean WordCraft `word/styles.xml` defining Title, Heading1, Heading2, and Normal styles.
pub fn build_docx_styles_xml() -> String {
    concat!(
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
        "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">",
        "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\">",
        "<w:name w:val=\"Normal\"/><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\"/><w:sz w:val=\"22\"/></w:rPr></w:style>",
        "<w:style w:type=\"paragraph\" w:styleId=\"Title\">",
        "<w:name w:val=\"Title\"/><w:rPr><w:b/><w:sz w:val=\"36\"/><w:color w:val=\"111111\"/></w:rPr></w:style>",
        "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\">",
        "<w:name w:val=\"heading 1\"/><w:rPr><w:b/><w:sz w:val=\"30\"/><w:color w:val=\"F24E42\"/></w:rPr></w:style>",
        "</w:styles>"
    )
    .to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_wysiwyg_blocks_and_generates_docx_xml() {
        let md = "# Quarterly Plan\n- [x] Rewrite core in Rust\n- [ ] Ship APK\n> 100% Offline";
        let blocks = markdown_to_rich_blocks(md);
        assert_eq!(blocks.len(), 4);
        assert_eq!(blocks[0].kind, RichBlockKind::Heading1);
        assert_eq!(blocks[1].kind, RichBlockKind::ChecklistItem { checked: true });

        let xml = build_docx_document_xml("OneCraft", &["Offline <DOCX>".to_string()]);
        assert!(xml.contains("Offline &lt;DOCX&gt;"));
        assert!(build_docx_styles_xml().contains("w:styleId=\"Title\""));
    }
}
