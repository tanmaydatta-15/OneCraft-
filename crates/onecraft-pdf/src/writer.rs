//! Pure-Rust PDF 1.4 document writer with text wrapping, annotations, vector ink strokes,
//! watermarks, Bates stamps, and valid xref/trailer serialization.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq)]
pub struct PdfColorRgb {
    pub r: f32,
    pub g: f32,
    pub b: f32,
}

impl PdfColorRgb {
    pub const BLACK: Self = Self { r: 0.0, g: 0.0, b: 0.0 };
    pub const CORAL: Self = Self { r: 0.95, g: 0.36, b: 0.23 };
    pub const MUTED_GRAY: Self = Self { r: 0.45, g: 0.48, b: 0.52 };
    pub const HIGHLIGHT_YELLOW: Self = Self { r: 1.0, g: 0.93, b: 0.40 };
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PdfTextBlock {
    pub x: f32,
    pub y: f32,
    pub max_width: f32,
    pub font_size: f32,
    pub leading: f32,
    pub color: PdfColorRgb,
    pub text: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PdfStroke {
    pub points: Vec<(f32, f32)>,
    pub line_width: f32,
    pub color: PdfColorRgb,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PdfWatermarkConfig {
    pub text: String,
    pub font_size: f32,
    pub color: PdfColorRgb,
    pub diagonal: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PdfPageBuilder {
    pub width_pt: f32,
    pub height_pt: f32,
    pub text_blocks: Vec<PdfTextBlock>,
    pub strokes: Vec<PdfStroke>,
    pub highlight_rects: Vec<(f32, f32, f32, f32, PdfColorRgb)>,
    pub redaction_rects: Vec<(f32, f32, f32, f32)>,
    pub header_text: Option<String>,
    pub footer_text: Option<String>,
    pub bates_stamp: Option<String>,
    pub watermark: Option<PdfWatermarkConfig>,
}

impl PdfPageBuilder {
    /// Create a standard US Letter page (`612 x 792 pt`).
    pub fn letter() -> Self {
        Self {
            width_pt: 612.0,
            height_pt: 792.0,
            text_blocks: Vec::new(),
            strokes: Vec::new(),
            highlight_rects: Vec::new(),
            redaction_rects: Vec::new(),
            header_text: None,
            footer_text: None,
            bates_stamp: None,
            watermark: None,
        }
    }

    /// Create an ISO A4 page (`595.28 x 841.89 pt`).
    pub fn a4() -> Self {
        Self {
            width_pt: 595.28,
            height_pt: 841.89,
            ..Self::letter()
        }
    }

    pub fn add_text(&mut self, block: PdfTextBlock) -> &mut Self {
        self.text_blocks.push(block);
        self
    }

    pub fn add_stroke(&mut self, stroke: PdfStroke) -> &mut Self {
        if stroke.points.len() >= 2 {
            self.strokes.push(stroke);
        }
        self
    }

    pub fn add_highlight(&mut self, x: f32, y: f32, w: f32, h: f32, color: PdfColorRgb) -> &mut Self {
        self.highlight_rects.push((x, y, w, h, color));
        self
    }

    pub fn add_redaction(&mut self, x: f32, y: f32, w: f32, h: f32) -> &mut Self {
        self.redaction_rects.push((x, y, w, h));
        self
    }

    pub fn to_content_stream(&self) -> String {
        let mut s = String::new();

        // 1. Background highlights
        for (x, y, w, h, c) in &self.highlight_rects {
            s.push_str(&format!(
                "q {:.3} {:.3} {:.3} rg {:.2} {:.2} {:.2} {:.2} re f Q\n",
                c.r, c.g, c.b, x, y, w, h
            ));
        }

        // 2. Watermark layer
        if let Some(wm) = &self.watermark {
            let escaped = escape_pdf_literal(&wm.text);
            let cx = self.width_pt * 0.22;
            let cy = self.height_pt * 0.44;
            if wm.diagonal {
                s.push_str(&format!(
                    "q {:.3} {:.3} {:.3} rg BT /F1 {:.1} Tf 0.707 0.707 -0.707 0.707 {:.2} {:.2} Tm ({escaped}) Tj ET Q\n",
                    wm.color.r, wm.color.g, wm.color.b, wm.font_size, cx, cy
                ));
            } else {
                s.push_str(&format!(
                    "q {:.3} {:.3} {:.3} rg BT /F1 {:.1} Tf {:.2} {:.2} Td ({escaped}) Tj ET Q\n",
                    wm.color.r, wm.color.g, wm.color.b, wm.font_size, cx, cy
                ));
            }
        }

        // 3. Body text blocks with deterministic word-wrapping
        for block in &self.text_blocks {
            let approx_chars_per_line = ((block.max_width / (block.font_size * 0.54)).max(12.0)) as usize;
            let wrapped = wrap_text_lines(&block.text, approx_chars_per_line);
            s.push_str(&format!(
                "q {:.3} {:.3} {:.3} rg BT /F1 {:.1} Tf {:.2} {:.2} Td {:.2} TL\n",
                block.color.r, block.color.g, block.color.b, block.font_size, block.x, block.y, block.leading
            ));
            for (idx, line) in wrapped.iter().enumerate() {
                let esc = escape_pdf_literal(line);
                if idx == 0 {
                    s.push_str(&format!("({esc}) Tj\n"));
                } else {
                    s.push_str(&format!("T* ({esc}) Tj\n"));
                }
            }
            s.push_str("ET Q\n");
        }

        // 4. Vector freehand ink strokes
        for stroke in &self.strokes {
            s.push_str(&format!(
                "q {:.2} w 1 J 1 j {:.3} {:.3} {:.3} RG ",
                stroke.line_width.clamp(0.5, 24.0),
                stroke.color.r,
                stroke.color.g,
                stroke.color.b
            ));
            if let Some(&(x0, y0)) = stroke.points.first() {
                s.push_str(&format!("{x0:.2} {y0:.2} m "));
                for &(px, py) in stroke.points.iter().skip(1) {
                    s.push_str(&format!("{px:.2} {py:.2} l "));
                }
                s.push_str("S Q\n");
            }
        }

        // 5. Opaque redaction blackout boxes
        for (x, y, w, h) in &self.redaction_rects {
            s.push_str(&format!("q 0 0 0 rg {x:.2} {y:.2} {w:.2} {h:.2} re f Q\n"));
        }

        // 6. Header, Footer & Bates stamp
        if let Some(header) = &self.header_text {
            let esc = escape_pdf_literal(header);
            s.push_str(&format!(
                "q 0.45 0.48 0.52 rg BT /F1 9 Tf 54 {:.2} Td ({esc}) Tj ET Q\n",
                self.height_pt - 32.0
            ));
        }
        if let Some(footer) = &self.footer_text {
            let esc = escape_pdf_literal(footer);
            s.push_str(&format!(
                "q 0.45 0.48 0.52 rg BT /F1 9 Tf 54 24 Td ({esc}) Tj ET Q\n"
            ));
        }
        if let Some(bates) = &self.bates_stamp {
            let esc = escape_pdf_literal(bates);
            s.push_str(&format!(
                "q 0.85 0.18 0.16 rg BT /F1 9.5 Tf {:.2} 24 Td ({esc}) Tj ET Q\n",
                (self.width_pt - 140.0).max(54.0)
            ));
        }

        s
    }
}

/// Multi-page pure-Rust PDF 1.4 builder.
#[derive(Debug, Clone)]
pub struct PdfDocumentBuilder {
    pub title: String,
    pub author: String,
    pub pages: Vec<PdfPageBuilder>,
}

impl PdfDocumentBuilder {
    pub fn new(title: impl Into<String>) -> Self {
        Self {
            title: title.into(),
            author: "OneCraft".to_string(),
            pages: Vec::new(),
        }
    }

    pub fn with_author(mut self, author: impl Into<String>) -> Self {
        self.author = author.into();
        self
    }

    pub fn add_page(&mut self, page: PdfPageBuilder) -> &mut Self {
        self.pages.push(page);
        self
    }

    /// Serialize the full PDF 1.4 binary document with byte-accurate `xref` and `trailer`.
    pub fn build_bytes(&self) -> Vec<u8> {
        let pages: Vec<PdfPageBuilder> = if self.pages.is_empty() {
            vec![PdfPageBuilder::letter()]
        } else {
            self.pages.clone()
        };

        let mut out = Vec::<u8>::new();
        out.extend_from_slice(b"%PDF-1.4\n%\xE2\xE3\xCF\xD3\n");

        let mut offsets: Vec<usize> = vec![0];
        let page_count = pages.len();
        let kids: String = (0..page_count)
            .map(|i| format!("{} 0 R", 5 + i * 2))
            .collect::<Vec<_>>()
            .join(" ");

        let push_obj = |buf: &mut Vec<u8>, offs: &mut Vec<usize>, id: usize, body: &str| {
            offs.push(buf.len());
            buf.extend_from_slice(format!("{id} 0 obj\n{body}\nendobj\n").as_bytes());
        };

        push_obj(&mut out, &mut offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        push_obj(
            &mut out,
            &mut offsets,
            2,
            &format!("<< /Type /Pages /Kids [ {kids} ] /Count {page_count} >>"),
        );
        push_obj(
            &mut out,
            &mut offsets,
            3,
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        );
        push_obj(
            &mut out,
            &mut offsets,
            4,
            &format!(
                "<< /Title ({}) /Author ({}) /Producer (OneCraft Rust PDF Engine v4) >>",
                escape_pdf_literal(&self.title),
                escape_pdf_literal(&self.author)
            ),
        );

        for (i, page) in pages.iter().enumerate() {
            let page_id = 5 + i * 2;
            let content_id = page_id + 1;
            let stream = page.to_content_stream();

            push_obj(
                &mut out,
                &mut offsets,
                page_id,
                &format!(
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {:.2} {:.2}] /Resources << /Font << /F1 3 0 R >> >> /Contents {content_id} 0 R >>",
                    page.width_pt, page.height_pt
                ),
            );
            push_obj(
                &mut out,
                &mut offsets,
                content_id,
                &format!("<< /Length {} >>\nstream\n{}endstream", stream.len(), stream),
            );
        }

        let xref_offset = out.len();
        out.extend_from_slice(format!("xref\n0 {}\n", offsets.len()).as_bytes());
        out.extend_from_slice(b"0000000000 65535 f \n");
        for off in offsets.iter().skip(1) {
            out.extend_from_slice(format!("{off:010} 00000 n \n").as_bytes());
        }
        out.extend_from_slice(
            format!(
                "trailer\n<< /Size {} /Root 1 0 R /Info 4 0 R >>\nstartxref\n{xref_offset}\n%%EOF\n",
                offsets.len()
            )
            .as_bytes(),
        );
        out
    }
}

/// Convenience helper for generating a valid multi-page PDF 1.4 byte buffer from plain page strings.
pub fn build_minimal_pdf_bytes(title: &str, pages: &[String]) -> Vec<u8> {
    let mut doc = PdfDocumentBuilder::new(title);
    let safe_pages: Vec<String> = if pages.is_empty() {
        vec![String::new()]
    } else {
        pages.to_vec()
    };
    for (idx, text) in safe_pages.iter().enumerate() {
        let mut page = PdfPageBuilder::letter();
        page.add_text(PdfTextBlock {
            x: 54.0,
            y: 740.0,
            max_width: 504.0,
            font_size: 12.0,
            leading: 16.0,
            color: PdfColorRgb::BLACK,
            text: text.clone(),
        });
        page.footer_text = Some(format!("Page {} of {}", idx + 1, safe_pages.len()));
        doc.add_page(page);
    }
    doc.build_bytes()
}

fn wrap_text_lines(text: &str, max_chars: usize) -> Vec<String> {
    let mut out = Vec::new();
    for raw_line in text.lines() {
        if raw_line.trim().is_empty() {
            out.push(String::new());
            continue;
        }
        let mut current = String::new();
        for word in raw_line.split_whitespace() {
            if current.is_empty() {
                current.push_str(word);
            } else if current.len() + 1 + word.len() <= max_chars {
                current.push(' ');
                current.push_str(word);
            } else {
                out.push(current);
                current = word.to_string();
            }
        }
        if !current.is_empty() {
            out.push(current);
        }
    }
    out
}

fn escape_pdf_literal(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        match ch {
            '\\' => out.push_str("\\\\"),
            '(' => out.push_str("\\("),
            ')' => out.push_str("\\)"),
            c if c.is_ascii() && !c.is_ascii_control() => out.push(c),
            _ => out.push(' '),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::parser::inspect_pdf_bytes;

    #[test]
    fn builds_rich_annotated_pdf_with_valid_structure() {
        let mut doc = PdfDocumentBuilder::new("Q4 Report").with_author("Tanmay Datta");
        let mut p1 = PdfPageBuilder::a4();
        p1.add_highlight(50.0, 720.0, 200.0, 18.0, PdfColorRgb::HIGHLIGHT_YELLOW)
            .add_text(PdfTextBlock {
                x: 54.0,
                y: 724.0,
                max_width: 480.0,
                font_size: 13.0,
                leading: 18.0,
                color: PdfColorRgb::BLACK,
                text: "OneCraft Rust PDF writer builds real multi-page documents offline.".to_string(),
            })
            .add_stroke(PdfStroke {
                points: vec![(60.0, 600.0), (140.0, 620.0), (220.0, 595.0)],
                line_width: 2.5,
                color: PdfColorRgb::CORAL,
            })
            .add_redaction(54.0, 500.0, 120.0, 16.0);
        p1.bates_stamp = Some("DOC-000001".to_string());
        p1.watermark = Some(PdfWatermarkConfig {
            text: "CONFIDENTIAL".to_string(),
            font_size: 42.0,
            color: PdfColorRgb::MUTED_GRAY,
            diagonal: true,
        });
        doc.add_page(p1);

        let bytes = doc.build_bytes();
        let info = inspect_pdf_bytes(&bytes);
        assert!(info.valid_pdf);
        assert_eq!(info.estimated_pages, 1);
        assert_eq!(info.title.as_deref(), Some("Q4 Report"));
        assert_eq!(info.author.as_deref(), Some("Tanmay Datta"));
        assert!(info.has_eof);
    }
}
