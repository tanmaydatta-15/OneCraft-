//! DeckCraft Pure-Rust Presentation Engine:
//! - Guaranteed non-overlapping 16:9 widescreen EMU layout (`title_y = 457200`, `body_y = 1828800`)
//! - Slide Deck AST, themes, speaker notes & OOXML PPTX XML builders

use crate::xml::escape_xml;
use onecraft_types::PptxSlideGeometry;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SlideTheme {
    pub name: String,
    pub background_hex: String,
    pub title_hex: String,
    pub body_hex: String,
    pub accent_hex: String,
}

impl Default for SlideTheme {
    fn default() -> Self {
        Self {
            name: "OneCraft Light".to_string(),
            background_hex: "FFFFFF".to_string(),
            title_hex: "111111".to_string(),
            body_hex: "333842".to_string(),
            accent_hex: "F24E42".to_string(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SlideItem {
    pub title: String,
    pub bullets: Vec<String>,
    pub speaker_notes: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SlideDeck {
    pub title: String,
    pub theme: SlideTheme,
    pub slides: Vec<SlideItem>,
}

/// Guaranteed non-overlapping 16:9 widescreen PPTX layout in EMU (1 inch = 914,400 EMU).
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

/// Build OOXML `ppt/presentation.xml` for `slide_count` widescreen 16:9 slides (`12192000 x 6858000 EMU`).
pub fn build_pptx_presentation_xml(slide_count: usize) -> String {
    let sld_ids: String = (0..slide_count.max(1))
        .map(|i| format!("<p:sldId id=\"{}\" r:id=\"rId{}\"/>", 256 + i, i + 2))
        .collect::<Vec<_>>()
        .join("");
    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<p:presentation xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" ",
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" ",
            "xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\">",
            "<p:sldIdLst>{ids}</p:sldIdLst>",
            "<p:sldSz cx=\"12192000\" cy=\"6858000\" type=\"screen16x9\"/>",
            "<p:notesSz cx=\"6858000\" cy=\"9144000\"/>",
            "</p:presentation>"
        ),
        ids = sld_ids
    )
}

/// Build OOXML `ppt/notesSlides/notesSlideN.xml` for DeckCraft presenter speaker notes.
pub fn build_pptx_notes_xml(notes: &str) -> String {
    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<p:notes xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" ",
            "xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\">",
            "<p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>",
            "<p:grpSpPr/><p:sp><p:nvSpPr><p:cNvPr id=\"2\" name=\"Notes\"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>",
            "<p:spPr/><p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:t>{text}</a:t></a:r></a:p></p:txBody>",
            "</p:sp></p:spTree></p:cSld></p:notes>"
        ),
        text = escape_xml(notes.trim())
    )
}
