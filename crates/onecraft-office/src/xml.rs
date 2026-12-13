//! Shared safe OOXML XML escaping and Open Packaging Conventions (OPC) manifests.

/// Escape XML reserved characters (`&`, `<`, `>`, `"`, `'`).
pub fn escape_xml(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    for ch in input.chars() {
        match ch {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            '"' => out.push_str("&quot;"),
            '\'' => out.push_str("&apos;"),
            c if c.is_control() && !matches!(c, '\n' | '\r' | '\t') => {}
            c => out.push(c),
        }
    }
    out
}

/// Generate standard OPC `_rels/.rels` pointing to the main office document part.
pub fn ooxml_root_rels(main_part_target: &str) -> String {
    format!(
        concat!(
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>",
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">",
            "<Relationship Id=\"rId1\" ",
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" ",
            "Target=\"{target}\"/>",
            "</Relationships>"
        ),
        target = escape_xml(main_part_target)
    )
}
